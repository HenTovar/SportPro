package pe.edu.esan.sportpro.data.repository

import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.appcheck.FirebaseAppCheck
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.*
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import pe.edu.esan.sportpro.data.model.UserRole

interface SummaryKeyStore {
    suspend fun readKey(): String?
    suspend fun saveKey(value: String): Boolean
}

internal object SummaryKeyPolicy {
    fun mayReadOrWrite(role: UserRole?, active: Boolean) =
        active && role in listOf(UserRole.ADMIN, UserRole.ENTRENADOR)
    fun mayPrompt(role: UserRole?, active: Boolean) = active && role == UserRole.ADMIN
}

internal data class SummaryIdentity(val uid: String, val token: String, val project: String, val appCheck: String?)

/** REST + Firebase ID token keeps this shared document out of the SDK's disk cache/offline queue.
 * Authorization remains in existing Firestore rules (active admin/entrenador in users/{uid}).
 * Global config/ia is intentionally for a single-club demo; no academy isolation is provided.
 */
class FirestoreSummaryKeyStore internal constructor(
    private val identity: suspend () -> SummaryIdentity?,
    private val currentUid: () -> String?,
    baseClient: OkHttpClient
) : SummaryKeyStore {
    constructor() : this(::firebaseIdentity, { FirebaseAuth.getInstance().currentUser?.uid }, OkHttpClient())

    private val client = baseClient.newBuilder().cache(null)
        .callTimeout(5, TimeUnit.SECONDS).connectTimeout(3, TimeUnit.SECONDS)
        .readTimeout(5, TimeUnit.SECONDS).followRedirects(false).followSslRedirects(false)
        .retryOnConnectionFailure(false).build()
    internal val usesDiskCache: Boolean get() = client.cache != null

    private fun validKey(value: String) = value.isNotBlank() && value.length <= 512 && value.none { it.isWhitespace() }
    private fun document(id: SummaryIdentity): String {
        require(id.project.matches(Regex("[a-z0-9][a-z0-9-]{3,62}")))
        return "projects/${id.project}/databases/(default)/documents/config/ia"
    }
    private fun request(id: SummaryIdentity, key: String?): Request {
        val doc = document(id)
        val builder = Request.Builder().header("Authorization", "Bearer ${id.token}")
            .header("Cache-Control", "no-store").header("Pragma", "no-cache")
        id.appCheck?.takeIf { it.isNotBlank() }?.let { builder.header("X-Firebase-AppCheck", it) }
        if (key == null) return builder.url("https://firestore.googleapis.com/v1/$doc").get().build()
        val body = buildJsonObject {
            putJsonArray("writes") {
                add(buildJsonObject {
                    putJsonObject("update") {
                        put("name", doc)
                        putJsonObject("fields") {
                            putJsonObject("claudeApiKey") { put("stringValue", key) }
                            putJsonObject("updatedBy") { put("stringValue", id.uid) }
                        }
                    }
                    putJsonArray("updateTransforms") {
                        add(buildJsonObject { put("fieldPath", "updatedAt"); put("setToServerValue", "REQUEST_TIME") })
                    }
                })
            }
        }.toString()
        return builder.url("https://firestore.googleapis.com/v1/projects/${id.project}/databases/(default)/documents:commit")
            .post(body.toRequestBody("application/json; charset=utf-8".toMediaType())).build()
    }
    private suspend fun exchange(request: Request, read: Boolean): String? = suspendCancellableCoroutine { cont ->
        val call = client.newCall(request)
        cont.invokeOnCancellation { call.cancel() }
        call.enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                if (cont.isActive) cont.resumeWithException(IOException("Configuración no disponible"))
            }
            override fun onResponse(call: Call, response: Response) {
                val value = try { response.use {
                    if (read && it.code == 404) null
                    else {
                        if (!it.isSuccessful) throw IOException("Configuración no disponible")
                        if (!read) "OK" else {
                            val source = it.body?.source() ?: throw IOException("Configuración no disponible")
                            val buffer = okio.Buffer()
                            while (buffer.size < 8193 && source.read(buffer, 8193 - buffer.size) != -1L) { /* RAM, bounded */ }
                            require(buffer.size <= 8192)
                            Json.parseToJsonElement(buffer.readUtf8()).jsonObject["fields"]?.jsonObject
                                ?.get("claudeApiKey")?.jsonObject?.get("stringValue")?.jsonPrimitive
                                ?.content?.takeIf(::validKey)
                        }
                    }
                } } catch (_: Exception) {
                    if (cont.isActive) cont.resumeWithException(IOException("Configuración no disponible"))
                    return
                }
                if (cont.isActive) cont.resume(value)
            }
        })
    }
    override suspend fun readKey(): String? = try {
        withTimeoutOrNull(5_000) {
            val id = identity() ?: return@withTimeoutOrNull null
            if (currentUid() != id.uid) return@withTimeoutOrNull null
            val value = exchange(request(id, null), true)
            value.takeIf { currentUid() == id.uid }
        }
    } catch (e: CancellationException) { throw e }
    catch (_: Exception) { null }

    override suspend fun saveKey(value: String): Boolean {
        val key = value.trim()
        if (!validKey(key)) return false
        return try {
            withTimeoutOrNull(5_000) {
                val id = identity() ?: return@withTimeoutOrNull false
                if (currentUid() != id.uid) return@withTimeoutOrNull false
                exchange(request(id, key), false) == "OK" && currentUid() == id.uid
            } ?: false
        } catch (e: CancellationException) { throw e }
        catch (_: Exception) { false }
    }
}

private suspend fun firebaseIdentity(): SummaryIdentity? {
    val user = FirebaseAuth.getInstance().currentUser ?: return null
    val token = user.getIdToken(false).await().token?.takeIf { it.isNotBlank() } ?: return null
    val project = FirebaseApp.getInstance().options.projectId ?: return null
    // Keep App Check enforcement unchanged: a required but missing/invalid token is denied by Firebase.
    val attestation = try { FirebaseAppCheck.getInstance().getAppCheckToken(false).await().token }
        catch (e: CancellationException) { throw e } catch (_: Exception) { null }
    if (FirebaseAuth.getInstance().currentUser?.uid != user.uid) return null
    return SummaryIdentity(user.uid, token, project, attestation)
}
