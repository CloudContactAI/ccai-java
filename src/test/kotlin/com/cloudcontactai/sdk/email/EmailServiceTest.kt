package com.cloudcontactai.sdk.email

import com.cloudcontactai.sdk.CCAIClient
import com.cloudcontactai.sdk.common.CCAIConfig
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

class EmailServiceTest {
    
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
        
        val emailBaseUrlField = CCAIConfig::class.java.getDeclaredField("emailBaseUrl")
        emailBaseUrlField.isAccessible = true
        emailBaseUrlField.set(config, mockServer.url("/").toString().trimEnd('/'))
        
        client = CCAIClient(config)
    }
    
    @AfterEach
    fun tearDown() {
        mockServer.shutdown()
        client.close()
    }
    
    @Test
    fun `should send single email`() {
        val responseJson = """
            {
                "id": "email-123",
                "campaignId": "campaign-123",
                "status": "sent",
                "message": "Email sent successfully",
                "responseId": "resp-email-123"
            }
        """.trimIndent()
        
        mockServer.enqueue(MockResponse()
            .setResponseCode(200)
            .setBody(responseJson)
            .addHeader("Content-Type", "application/json"))
        
        val response = client.email.sendSingle(
            firstName = "John",
            lastName = "Doe",
            email = "john@example.com",
            subject = "Test Subject",
            htmlContent = "<h1>Test</h1>"
        )
        
        assertEquals("email-123", response.id)
        assertEquals("sent", response.status)
        assertEquals("resp-email-123", response.responseId)
    }
    
    @Test
    fun `should send bulk email`() {
        val responseJson = """
            {
                "id": "email-456",
                "campaignId": "campaign-456",
                "status": "sent",
                "message": "Emails sent successfully",
                "responseId": "resp-email-456"
            }
        """.trimIndent()
        
        mockServer.enqueue(MockResponse()
            .setResponseCode(200)
            .setBody(responseJson)
            .addHeader("Content-Type", "application/json"))
        
        val accounts = listOf(
            EmailAccount("John", "Doe", "john@example.com"),
            EmailAccount("Jane", "Smith", "jane@example.com")
        )
        
        val response = client.email.send(
            accounts = accounts,
            subject = "Bulk Subject",
            htmlContent = "<h1>Bulk Email</h1>"
        )
        
        assertEquals("email-456", response.id)
        assertEquals("sent", response.status)
        assertEquals("resp-email-456", response.responseId)
    }
    
    @Test
    fun `should get campaign status`() {
        val responseJson = """
            {
                "id": "campaign-123",
                "status": "completed",
                "totalEmails": 10,
                "sentEmails": 10,
                "failedEmails": 0
            }
        """.trimIndent()
        
        mockServer.enqueue(MockResponse()
            .setResponseCode(200)
            .setBody(responseJson)
            .addHeader("Content-Type", "application/json"))
        
        val status = client.email.getCampaignStatus("campaign-123")
        
        assertEquals("campaign-123", status.id)
        assertEquals("completed", status.status)
        assertEquals(10, status.sentEmails)
    }

    @Test
    fun `should send email to contact`() {
        mockServer.enqueue(MockResponse().setResponseCode(201)
            .setBody("""{"messageId":11,"campaignId":22,"contactId":"c 1","email":"a@b.com","subject":"Hi","senderEmail":"s@b.com","senderName":"S","replyEmail":"r@b.com","status":"PENDING"}""")
            .addHeader("Content-Type", "application/json"))

        val response = client.email.sendToContact("c 1", "Hi", "<p>Body</p>")

        val request = mockServer.takeRequest()
        assertEquals("POST", request.method)
        assertEquals("/contacts/c%201/send", request.path)
        assertEquals("test-client", request.getHeader("AccountId"))
        assertEquals("test-client", request.getHeader("ClientId"))
        val body = request.body.readUtf8()
        assertTrue(body.contains("\"subject\":\"Hi\""))
        assertFalse(body.contains("senderEmail"))
        assertFalse(body.contains("senderName"))
        assertFalse(body.contains("replyEmail"))
        assertEquals(11L, response.messageId)
        assertEquals(22L, response.campaignId)
        assertEquals("PENDING", response.status)
        assertEquals("a@b.com", response.email)
    }

    @Test
    fun `should send optional sender fields to contact`() {
        mockServer.enqueue(MockResponse().setResponseCode(201).setBody("""{"messageId":1}""")
            .addHeader("Content-Type", "application/json"))

        client.email.sendToContact("c1", "Hi", "x", "s@b.com", "Sender", "r@b.com")

        val body = mockServer.takeRequest().body.readUtf8()
        assertTrue(body.contains("\"senderEmail\":\"s@b.com\""))
        assertTrue(body.contains("\"senderName\":\"Sender\""))
        assertTrue(body.contains("\"replyEmail\":\"r@b.com\""))
    }

    @Test
    fun `should validate email to contact input without calling the API`() {
        assertThrows(IllegalArgumentException::class.java) { client.email.sendToContact("", "s", "m") }
        assertThrows(IllegalArgumentException::class.java) { client.email.sendToContact("c1", "", "m") }
        assertThrows(IllegalArgumentException::class.java) { client.email.sendToContact("c1", "s", "") }
        assertEquals(0, mockServer.requestCount)
    }

    @Test
    fun `should raise error when sending email to contact fails`() {
        mockServer.enqueue(MockResponse().setResponseCode(400).setBody("""{"error":"bad"}"""))
        val ex = assertThrows(com.cloudcontactai.sdk.common.CCAIException::class.java) {
            client.email.sendToContact("c1", "s", "m")
        }
        assertTrue(ex.message!!.contains("HTTP 400"))
    }

    @Test
    fun `should get senders`() {
        mockServer.enqueue(MockResponse().setResponseCode(200)
            .setBody("""[{"senderEmail":"a@b.com","senderName":"A","replyEmail":"r@b.com","default":true},{"senderEmail":"c@d.com","senderName":"C","replyEmail":"r@d.com","default":false}]""")
            .addHeader("Content-Type", "application/json"))

        val senders = client.email.getSenders()

        val request = mockServer.takeRequest()
        assertEquals("GET", request.method)
        assertEquals("/contacts/senders", request.path)
        assertEquals("test-client", request.getHeader("AccountId"))
        assertEquals(2, senders.size)
        assertEquals("a@b.com", senders[0].senderEmail)
        assertTrue(senders[0].isDefault)
        assertFalse(senders[1].isDefault)
    }
}
