package pe.edu.esan.sportpro.data.repository

import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.PrintStream
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.*
import okhttp3.*
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.*
import org.junit.Test

class SummaryKeyRestTest {
    private val id = SummaryIdentity("staff-id", "synthetic-id-token", "demo-project", "synthetic-appcheck")
    private fun client(reply: (Request) -> Pair<Int, String>) = OkHttpClient.Builder().addInterceptor { chain ->
        val (code, body) = reply(chain.request())
        Response.Builder().request(chain.request()).protocol(Protocol.HTTP_1_1).code(code).message("test")
            .body(body.toResponseBody()).build()
    }.build()
    private fun doc(key: String) = buildJsonObject { putJsonObject("fields") {
        putJsonObject("claudeApiKey") { put("stringValue", key) }
    } }.toString()

    @Test fun globalReadUsesIdTokenAppCheckAndNoCache() = runBlocking {
        var calls = 0
        val store = FirestoreSummaryKeyStore({ id }, { id.uid }, client {
            calls++
            assertEquals("GET", it.method)
            assertEquals("https://firestore.googleapis.com/v1/projects/demo-project/databases/(default)/documents/config/ia", it.url.toString())
            assertEquals("Bearer ${id.token}", it.header("Authorization"))
            assertEquals(id.appCheck, it.header("X-Firebase-AppCheck"))
            assertEquals("no-store", it.header("Cache-Control"))
            assertEquals("no-cache", it.header("Pragma"))
            200 to doc("synthetic-provider-key")
        })
        assertFalse(store.usesDiskCache)
        repeat(2) { assertEquals("synthetic-provider-key", store.readKey()) }
        assertEquals(2, calls)
    }
    @Test fun commitUsesOnlyExistingSchemaAndServerTimestamp() = runBlocking {
        var calls = 0
        val store = FirestoreSummaryKeyStore({ id }, { id.uid }, client {
            calls++
            assertEquals("POST", it.method)
            assertTrue(it.url.toString().endsWith("/documents:commit"))
            assertFalse(it.url.toString().contains("synthetic-provider-key"))
            val buffer = okio.Buffer(); it.body!!.writeTo(buffer)
            val write = Json.parseToJsonElement(buffer.readUtf8()).jsonObject["writes"]!!.jsonArray.single().jsonObject
            val update = write["update"]!!.jsonObject
            assertEquals("projects/demo-project/databases/(default)/documents/config/ia", update["name"]!!.jsonPrimitive.content)
            val fields = update["fields"]!!.jsonObject
            assertEquals(setOf("claudeApiKey", "updatedBy"), fields.keys)
            assertEquals("synthetic-provider-key", fields["claudeApiKey"]!!.jsonObject["stringValue"]!!.jsonPrimitive.content)
            assertEquals(id.uid, fields["updatedBy"]!!.jsonObject["stringValue"]!!.jsonPrimitive.content)
            val transform = write["updateTransforms"]!!.jsonArray.single().jsonObject
            assertEquals("updatedAt", transform["fieldPath"]!!.jsonPrimitive.content)
            assertEquals("REQUEST_TIME", transform["setToServerValue"]!!.jsonPrimitive.content)
            200 to "{}"
        })
        assertTrue(store.saveKey("synthetic-provider-key")); assertEquals(1, calls)
    }
    @Test fun unauthenticatedOrChangedSessionMakesNoRequest() = runBlocking {
        var calls = 0
        val c = client { calls++; 200 to doc("synthetic") }
        for (store in listOf(FirestoreSummaryKeyStore({ null }, { null }, c), FirestoreSummaryKeyStore({ id }, { "other" }, c))) {
            assertNull(store.readKey()); assertFalse(store.saveKey("synthetic"))
        }
        assertEquals(0, calls)
    }
    @Test fun sessionSwitchDuringResponseDiscardsCredential() = runBlocking {
        var uid = id.uid
        val store = FirestoreSummaryKeyStore({ id }, { uid }, client { uid = "other"; 200 to doc("synthetic") })
        assertNull(store.readKey())
    }
    @Test fun deniedMalformedMissingAndOversizedResponsesFailClosed() = runBlocking {
        for ((code, body) in listOf(403 to doc("synthetic"), 404 to "", 200 to "bad", 200 to "{}", 200 to "x".repeat(8193), 200 to doc("bad whitespace"))) {
            val store = FirestoreSummaryKeyStore({ id }, { id.uid }, client { code to body })
            assertNull(store.readKey())
            if (code != 200) assertFalse(store.saveKey("synthetic"))
        }
    }
    @Test fun invalidKeyNeverReachesNetworkAndOfflineDoesNotEcho() = runBlocking {
        var calls = 0
        val store = FirestoreSummaryKeyStore({ id }, { id.uid }, client { calls++; throw IOException("sensitive-synthetic") })
        val out = ByteArrayOutputStream(); val err = ByteArrayOutputStream()
        val oldOut = System.out; val oldErr = System.err
        try {
            System.setOut(PrintStream(out)); System.setErr(PrintStream(err))
            for (value in listOf("", "bad key", "x".repeat(513))) assertFalse(store.saveKey(value))
            assertEquals(0, calls)
            assertNull(store.readKey()); assertFalse(store.saveKey("synthetic"))
        } finally { System.setOut(oldOut); System.setErr(oldErr) }
        assertEquals("", out.toString()); assertEquals("", err.toString())
    }
    @Test fun identityTimeoutIsBoundedAndUsesNoNetwork() = runTest {
        var calls = 0
        val store = FirestoreSummaryKeyStore({ awaitCancellation() }, { id.uid }, client { calls++; 200 to "{}" })
        assertNull(store.readKey()); assertFalse(store.saveKey("synthetic")); assertEquals(0, calls)
    }
}
