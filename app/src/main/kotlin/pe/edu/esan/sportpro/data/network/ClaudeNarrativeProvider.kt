package pe.edu.esan.sportpro.data.network

import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.serialization.json.*
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import pe.edu.esan.sportpro.data.repository.FirestoreSummaryKeyStore

internal data class MessageReply(val status: Int, val body: String)
internal fun interface MessageTransport {
    suspend fun send(key: String, body: String): MessageReply
}

internal class ClaudeMessageTransport(private val clientOverride: OkHttpClient? = null) : MessageTransport {
    private val client by lazy {
        clientOverride ?: OkHttpClient.Builder().callTimeout(30, TimeUnit.SECONDS)
            .connectTimeout(30, TimeUnit.SECONDS).readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS).retryOnConnectionFailure(false)
            .followRedirects(false).followSslRedirects(false).build()
    }
    internal val configuredTimeoutMillis: Int get() = client.callTimeoutMillis
    override suspend fun send(key: String, body: String): MessageReply = suspendCancellableCoroutine { continuation ->
        val request = Request.Builder().url("https://api.anthropic.com/v1/messages")
            .header("x-api-key", key).header("anthropic-version", "2023-06-01")
            .post(body.toRequestBody("application/json; charset=utf-8".toMediaType())).build()
        val call = client.newCall(request)
        continuation.invokeOnCancellation { call.cancel() }
        call.enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                if (continuation.isActive) continuation.resumeWithException(IOException("Proveedor no disponible"))
            }
            override fun onResponse(call: Call, response: Response) {
                try {
                    response.use {
                        if (!continuation.isActive) return
                        // Error bodies may echo sensitive inputs; never expose or log them.
                        val bodyText = if (response.isSuccessful) response.body?.string().orEmpty() else ""
                        if (continuation.isActive) continuation.resume(MessageReply(response.code, bodyText))
                    }
                } catch (_: Exception) {
                    if (continuation.isActive) continuation.resumeWithException(IOException("Proveedor no disponible"))
                }
            }
        })
    }
}

class ClaudeNarrativeProvider internal constructor(
    private val keySource: suspend () -> String? = { FirestoreSummaryKeyStore().readKey() },
    private val transport: MessageTransport = ClaudeMessageTransport()
) : NarrativeProvider {
    override suspend fun generate(plan: AnonymousNarrative.Plan): String = generate(plan.claudeUserPrompt)

    override suspend fun generate(anonymousPrompt: String): String {
        val key = keySource()?.trim()?.takeIf { it.isNotBlank() && it.length <= 512 }
            ?: throw IOException("Claude no está configurado")
        val body = buildJsonObject {
            put("model", "claude-sonnet-5-5")
            put("max_tokens", 900)
            // Sonnet 5.5 rejects temperature. Without tools this setting produces text,
            // reserving the small output budget for the requested summary, not thinking.
            putJsonObject("thinking") { put("type", "between_tools") }
            put("system", ClaudeSummaryPrompt.SYSTEM)
            putJsonArray("messages") {
                add(buildJsonObject { put("role", "user"); put("content", anonymousPrompt) })
            }
        }.toString()
        val reply = transport.send(key, body)
        if (reply.status !in 200..299) throw IOException("Proveedor no disponible")
        val parsed = Json.parseToJsonElement(reply.body).jsonObject
        if (parsed["stop_reason"]?.jsonPrimitive?.content !in listOf("end_turn", "stop_sequence"))
            throw IOException("Respuesta incompleta")
        val text = parsed["content"]?.jsonArray.orEmpty().mapNotNull { element ->
            val block = element.jsonObject
            if (block["type"]?.jsonPrimitive?.content == "text") block["text"]?.jsonPrimitive?.content else null
        }.joinToString("\n").trim()
        if (text.isBlank() || text.contains(key)) throw IOException("Respuesta no válida")
        return text
    }
}
