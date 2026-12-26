package io.github.breezewind.isle

import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import java.util.concurrent.TimeUnit

/** All network tests use a loopback server and a fixed throwaway label. */
class ConnectionTest {
    private lateinit var api: Connection
    private val server = MockWebServer()
    private val room = Room.enter(Journal(5000,whale="小满"),5000)
    @Before fun start() {
        server.start()
        api = Connection(server.url("/fake").toString())
    }
    @After fun finish() { server.shutdown() }
    @Test fun sendsCorrectRequestAndAcceptsPlainReply() {
        server.enqueue(MockResponse().setBody("""{"choices":[{"message":{"content":" 我刚画好尾巴。 "}}]}"""))
        assertEquals("我刚画好尾巴。",api.reply("test-only",room,"在画啥？"))
        val q = server.takeRequest(2,TimeUnit.SECONDS)!!
        assertEquals("Bearer test-only",q.getHeader("Authorization"))
        assertEquals("POST",q.method)
        val data = JSONObject(q.body.readUtf8())
        assertFalse(data.toString().contains("test-only"))
        assertEquals("deepseek-flash", data.getString("model"))
        assertEquals("在画啥？",data.getJSONArray("messages").getJSONObject(1).getString("content"))
    }
    @Test fun errorsAreActionableAndNeverShowRawBodies() {
        for (code in listOf(401,402,403,429,503)) {
            server.enqueue(MockResponse().setResponseCode(code).setBody("not for display"))
            val error=assertThrows(ServiceFailure::class.java) { api.reply("test-only",room,"问候") }
            assertFalse(error.explanation.contains("not for display"))
            assertFalse(error.explanation.contains("test-only"))
        }
    }
    @Test fun refusesRedirectInsteadOfSendingTwice() {
        server.enqueue(MockResponse().setResponseCode(307).setHeader("Location",server.url("/other")))
        assertThrows(ServiceFailure::class.java) { api.reply("test-only",room,"问候") }
        assertEquals(1,server.requestCount)
    }
    @Test fun emptyAnswerIsNotSuccess() {
        server.enqueue(MockResponse().setBody("""{"choices":[{"message":{"content":"  "}}]}"""))
        assertThrows(ServiceFailure::class.java) { api.reply("test-only",room,"问候") }
    }
    @Test fun oversizeAnswerIsRejected() {
        server.enqueue(MockResponse().setBody("x".repeat(262145)))
        assertThrows(ServiceFailure::class.java) { api.reply("test-only",room,"问候") }
    }
}
