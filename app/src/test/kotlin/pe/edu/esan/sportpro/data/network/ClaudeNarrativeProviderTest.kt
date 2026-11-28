package pe.edu.esan.sportpro.data.network

import android.util.Log
import java.io.ByteArrayOutputStream
import java.io.PrintStream
import java.io.IOException
import java.util.UUID
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.awaitCancellation
import kotlinx.serialization.json.*
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.*
import org.junit.Test
import org.mockito.Mockito
import pe.edu.esan.sportpro.data.model.*
import pe.edu.esan.sportpro.data.repository.SummaryKeyPolicy

class ClaudeNarrativeProviderTest {
    private val match=LiveMatch(id="private-match",teamA="private-a",teamB="private-b",status="in_progress")
    private val event=MatchEvent(id="private-event",typeLabel="Gol",countsGoal=true,minute=7,
        teamId=match.teamA,player="Private Person",note="private observation")
    private val summary="RESUMEN\nJugador 1 registró un gol.\nHECHOS CLAVE\n7 - TEAM_1 - Jugador 1 - Gol\nLECTURA DEL PARTIDO (interpretación, a revisar por el entrenador)\nSin datos suficientes para una lectura."
    private fun reply(text:String=summary,reason:String="end_turn")=buildJsonObject {
        put("stop_reason",reason);putJsonArray("content") {
            add(buildJsonObject {put("type","text");put("text",text)})
        }
    }.toString()

    @Test fun falseKey401FallsBackAndNeitherLogApiNorStreamsSeeKey()=runBlocking {
        val secret="sk-ant-invalid-"+UUID.randomUUID()
        val calls=AtomicInteger();var headerMatches=false
        val stdout=ByteArrayOutputStream();val stderr=ByteArrayOutputStream()
        val oldOut=System.out;val oldErr=System.err
        Mockito.mockStatic(Log::class.java).use { logging ->
            try {
                System.setOut(PrintStream(stdout));System.setErr(PrintStream(stderr))
                val client=OkHttpClient.Builder().addInterceptor { chain ->
                    calls.incrementAndGet();headerMatches=chain.request().header("x-api-key")==secret
                    assertEquals("https://api.anthropic.com/v1/messages",chain.request().url.toString())
                    assertEquals("2023-06-01",chain.request().header("anthropic-version"))
                    Response.Builder().request(chain.request()).protocol(Protocol.HTTP_1_1)
                        .code(401).message("Unauthorized").body(secret.toResponseBody()).build()
                }.build()
                val provider=ClaudeNarrativeProvider({secret},ClaudeMessageTransport(client))
                val result=NarrativeGenerator(provider).generate(match,listOf(event))
                assertEquals(NarrativeSource.TEMPLATE,result.source)
                assertTrue(result.text.contains("Marcador registrado: 1-0"))
                assertFalse((result.text+result.notice).contains(secret))
                assertEquals(1,calls.get());assertTrue(headerMatches)
                logging.verifyNoInteractions()
            } finally {System.setOut(oldOut);System.setErr(oldErr)}
        }
        assertFalse(stdout.toString().contains(secret));assertFalse(stderr.toString().contains(secret))
    }

    @Test fun exactModelPromptTokenBudgetAndAliasOnlyBodyAreSent()=runTest {
        var sent:JsonObject?=null
        val p=ClaudeNarrativeProvider({"synthetic-only"},MessageTransport {_,body ->
            sent=Json.parseToJsonElement(body).jsonObject;MessageReply(200,reply())
        })
        val result=NarrativeGenerator(p).generate(match,listOf(event))
        val body=requireNotNull(sent)
        assertEquals("claude-sonnet-5-5",body["model"]?.jsonPrimitive?.content)
        assertEquals(900,body["max_tokens"]?.jsonPrimitive?.int)
        assertFalse(body.containsKey("temperature"));assertEquals("between_tools",body["thinking"]?.jsonObject?.get("type")?.jsonPrimitive?.content)
        assertEquals(ClaudeSummaryPrompt.SYSTEM,body["system"]?.jsonPrimitive?.content)
        val user=body["messages"]!!.jsonArray.single().jsonObject["content"]!!.jsonPrimitive.content
        for(value in listOf(match.id,match.teamA,match.teamB,event.id,event.player,event.note))assertFalse(user.contains(value))
        assertTrue(user.contains("Jugador 1"));assertTrue(user.contains("TEAM_1"));assertTrue(user.contains("Eventos registrados (JSON"))
        assertEquals(NarrativeSource.AI,result.source);assertTrue(result.text.contains(event.player))
    }

    @Test fun noKeyDoesNotMakeAnyProviderRequest()=runTest {
        var calls=0
        val p=ClaudeNarrativeProvider({null},MessageTransport {_,_->calls++;MessageReply(200,reply())})
        assertEquals(NarrativeSource.TEMPLATE,NarrativeGenerator(p).generate(match,listOf(event)).source)
        assertEquals(0,calls)
    }
    @Test fun offlineAndMalformedResponsesUseLocalTemplateWithoutSecretExceptions()=runTest {
        for(fail in listOf(true,false)) {
            val p=ClaudeNarrativeProvider({"synthetic-only"},MessageTransport {_,_->
                if(fail)throw IOException("synthetic-sensitive-error") else MessageReply(200,"broken")
            })
            val result=NarrativeGenerator(p).generate(match,listOf(event))
            assertEquals(NarrativeSource.TEMPLATE,result.source)
            assertFalse((result.text+result.notice).contains("synthetic-sensitive-error"))
        }
    }
    @Test fun truncatedReplyIsNotPresentedAsAiDraft()=runTest {
        val p=ClaudeNarrativeProvider({"synthetic-only"},MessageTransport {_,_->MessageReply(200,reply(reason="max_tokens"))})
        assertEquals(NarrativeSource.TEMPLATE,NarrativeGenerator(p).generate(match,listOf(event)).source)
    }
    @Test fun timeBudgetFallsBackWithoutRetry()=runTest {
        var calls=0
        val p=ClaudeNarrativeProvider({"synthetic-only"},MessageTransport {_,_->calls++;awaitCancellation()})
        assertEquals(NarrativeSource.TEMPLATE,NarrativeGenerator(p,100).generate(match,listOf(event)).source)
        assertEquals(1,calls)
    }
    @Test fun transportHasHardThirtySecondCallTimeout() {
        assertEquals(30_000,ClaudeMessageTransport().configuredTimeoutMillis)
    }
    @Test fun onlyActiveStaffCanAccessAndOnlyAdminIsPrompted() {
        UserRole.values().forEach {role ->
            assertEquals(role in listOf(UserRole.ADMIN,UserRole.ENTRENADOR),SummaryKeyPolicy.mayReadOrWrite(role,true))
            assertEquals(role==UserRole.ADMIN,SummaryKeyPolicy.mayPrompt(role,true))
            assertFalse(SummaryKeyPolicy.mayReadOrWrite(role,false));assertFalse(SummaryKeyPolicy.mayPrompt(role,false))
        }
    }
}
