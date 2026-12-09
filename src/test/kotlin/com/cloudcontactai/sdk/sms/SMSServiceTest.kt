package com.cloudcontactai.sdk.sms

import com.cloudcontactai.sdk.CCAIClient
import com.cloudcontactai.sdk.common.CCAIConfig
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

class SMSServiceTest {
    
    private lateinit var mockServer: MockWebServer
    private lateinit var client: CCAIClient
    
    @BeforeEach
    fun setup() {
        mockServer = MockWebServer()
        mockServer.start()
        
        val config = CCAIConfig(
            clientId = "test-client",
            apiKey = "test-key"
        )
        
        val baseUrlField = CCAIConfig::class.java.getDeclaredField("baseUrl")
        baseUrlField.isAccessible = true
        baseUrlField.set(config, mockServer.url("/").toString().trimEnd('/'))
        
        client = CCAIClient(config)
    }
    
    @AfterEach
    fun tearDown() {
        mockServer.shutdown()
        client.close()
    }
    
    @Test
    fun `should send single SMS`() {
        val responseJson = """
            {
                "id": "msg-123",
                "campaignId": "campaign-123",
                "status": "sent",
                "message": "SMS sent successfully",
                "responseId": "resp-123"
            }
        """.trimIndent()
        
        mockServer.enqueue(MockResponse()
            .setResponseCode(200)
            .setBody(responseJson)
            .addHeader("Content-Type", "application/json"))
        
        val response = client.sms.sendSingle(
            firstName = "John",
            lastName = "Doe",
            phone = "+15551234567",
            message = "Test message",
            title = "Test Campaign"
        )
        
        assertEquals("campaign-123", response.campaignId)
        assertEquals("msg-123", response.id)
        assertEquals("sent", response.status)
        assertEquals("resp-123", response.responseId)
    }
    
    @Test
    fun `should send bulk SMS`() {
        val responseJson = """
            {
                "id": "msg-456",
                "campaignId": "campaign-456",
                "status": "sent",
                "message": "Bulk SMS sent successfully",
                "responseId": "resp-456"
            }
        """.trimIndent()
        
        mockServer.enqueue(MockResponse()
            .setResponseCode(200)
            .setBody(responseJson)
            .addHeader("Content-Type", "application/json"))
        
        val accounts = listOf(
            Account("John", "Doe", "+15551234567"),
            Account("Jane", "Smith", "+15559876543")
        )
        
        val response = client.sms.send(
            accounts = accounts,
            message = "Bulk message",
            title = "Bulk Campaign"
        )
        
        assertEquals("campaign-456", response.campaignId)
        assertEquals("msg-456", response.id)
        assertEquals("resp-456", response.responseId)
    }
    
    @Test
    fun `should get campaign status`() {        val responseJson = """
            {
                "id": "campaign-123",
                "status": "completed",
                "totalMessages": 10,
                "sentMessages": 10,
                "failedMessages": 0
            }
        """.trimIndent()
        
        mockServer.enqueue(MockResponse()
            .setResponseCode(200)
            .setBody(responseJson)
            .addHeader("Content-Type", "application/json"))
        
        val status = client.sms.getCampaignStatus("campaign-123")
        
        assertEquals("campaign-123", status.id)
        assertEquals("completed", status.status)
        assertEquals(10, status.sentMessages)
    }

    @Test
    fun `should send with template id`() {
        val responseJson = """
            {
                "id": "msg-tpl-1",
                "campaignId": "campaign-tpl-1",
                "status": "sent"
            }
        """.trimIndent()

        mockServer.enqueue(MockResponse()
            .setResponseCode(200)
            .setBody(responseJson)
            .addHeader("Content-Type", "application/json"))

        val accounts = listOf(Account("John", "Doe", "+15551234567"))
        val response = client.sms.sendWithTemplate(
            accounts = accounts,
            templateId = 12345L,
            title = "Template Campaign"
        )

        assertEquals("campaign-tpl-1", response.campaignId)
        assertEquals("msg-tpl-1", response.id)

        val recorded = mockServer.takeRequest()
        val body = recorded.body.readUtf8()
        assertTrue(body.contains("\"templateId\":12345"))
        assertTrue(body.contains("\"message\":\"\""))
    }

    @Test
    fun `should send single with template id`() {
        val responseJson = """{"id":"msg-tpl-2","campaignId":"campaign-tpl-2","status":"sent"}"""

        mockServer.enqueue(MockResponse()
            .setResponseCode(200)
            .setBody(responseJson)
            .addHeader("Content-Type", "application/json"))

        val response = client.sms.sendSingleWithTemplate(
            firstName = "Jane",
            lastName = "Smith",
            phone = "+15559876543",
            templateId = 99L,
            title = "Single Template Campaign"
        )

        assertEquals("msg-tpl-2", response.id)

        val recorded = mockServer.takeRequest()
        val body = recorded.body.readUtf8()
        assertTrue(body.contains("\"templateId\":99"))
    }

    @Test
    fun `should send SMS to contact`() {
        mockServer.enqueue(MockResponse().setResponseCode(200)
            .setBody("""{"id": "msg-1", "status": "SENT"}""")
            .addHeader("Content-Type", "application/json"))

        val response = client.sms.sendToContact("contact 1/x", "Hi there")

        val request = mockServer.takeRequest()
        assertEquals("POST", request.method)
        assertEquals("/v2/messages/contact/contact%201%2Fx/send", request.path)
        assertEquals("Bearer test-key", request.getHeader("Authorization"))
        val body = request.body.readUtf8()
        assertTrue(body.contains("\"message\":\"Hi there\""))
        assertFalse(body.contains("pictureFileKey"))
        assertEquals("msg-1", response.id)
        assertEquals("SENT", response.status)
    }

    @Test
    fun `should send MMS to contact with picture file key`() {
        mockServer.enqueue(MockResponse().setResponseCode(200)
            .setBody("""{"id": 7}""")
            .addHeader("Content-Type", "application/json"))

        val response = client.sms.sendToContact("c1", "MMS", "client/campaign/pic.png")

        val body = mockServer.takeRequest().body.readUtf8()
        assertTrue(body.contains("\"pictureFileKey\":\"client/campaign/pic.png\""))
        assertEquals("7", response.id)
    }

    @Test
    fun `should validate SMS to contact input without calling the API`() {
        assertThrows(IllegalArgumentException::class.java) { client.sms.sendToContact("", "msg") }
        assertThrows(IllegalArgumentException::class.java) { client.sms.sendToContact("c1", "") }
        assertEquals(0, mockServer.requestCount)
    }

    @Test
    fun `should raise errors when sending SMS to contact fails`() {
        for (code in listOf(404, 400, 426)) {
            mockServer.enqueue(MockResponse().setResponseCode(code).setBody("""{"error":"x"}"""))
            val ex = assertThrows(com.cloudcontactai.sdk.common.CCAIException::class.java) {
                client.sms.sendToContact("c1", "msg")
            }
            assertTrue(ex.message!!.contains("HTTP $code"))
        }
    }
}
