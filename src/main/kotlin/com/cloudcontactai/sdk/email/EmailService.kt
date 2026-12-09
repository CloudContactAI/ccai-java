package com.cloudcontactai.sdk.email

import com.cloudcontactai.sdk.common.ApiClient
import com.cloudcontactai.sdk.common.CCAIConfig

class EmailService(private val config: CCAIConfig, private val apiClient: ApiClient) {
    
    fun sendSingle(
        firstName: String,
        lastName: String,
        email: String,
        subject: String,
        htmlContent: String,
        textContent: String? = null,
        senderEmail: String = "noreply@cloudcontactai.com",
        replyEmail: String = "noreply@cloudcontactai.com",
        senderName: String = "CloudContactAI"
    ): EmailResponse {
        val account = EmailAccount(
            firstName = firstName,
            lastName = lastName,
            email = email
        )
        
        return send(
            accounts = listOf(account),
            subject = subject,
            htmlContent = htmlContent,
            senderEmail = senderEmail,
            replyEmail = replyEmail,
            senderName = senderName
        )
    }
    
    fun send(
        accounts: List<EmailAccount>,
        subject: String,
        htmlContent: String,
        senderEmail: String = "noreply@cloudcontactai.com",
        replyEmail: String = "noreply@cloudcontactai.com",
        senderName: String = "CloudContactAI"
    ): EmailResponse {
        val campaign = EmailCampaign(
            subject = subject,
            title = subject,
            message = htmlContent,
            senderEmail = senderEmail,
            replyEmail = replyEmail,
            senderName = senderName,
            accounts = accounts
        )
        
        val headers = mapOf(
            "AccountId" to config.clientId,
            "ClientId" to config.clientId
        )
        
        return apiClient.request(
            method = "POST",
            endpoint = "/campaigns",
            data = campaign,
            baseUrl = config.emailBaseUrl,
            headers = headers,
            responseClass = EmailResponse::class.java
        )
    }
    
    /**
     * Sends a single email to an existing contact using the account's default campaign.
     * [senderEmail], [senderName] and [replyEmail] are optional; the account defaults are used when omitted.
     * The email is queued and delivered asynchronously.
     */
    @JvmOverloads
    fun sendToContact(
        contactId: String,
        subject: String,
        message: String,
        senderEmail: String? = null,
        senderName: String? = null,
        replyEmail: String? = null
    ): EmailContactResponse {
        require(contactId.isNotBlank()) { "Contact ID is required" }
        require(subject.isNotBlank()) { "Subject is required" }
        require(message.isNotBlank()) { "Message content is required" }

        val encodedId = java.net.URLEncoder.encode(contactId, "UTF-8").replace("+", "%20")
        return apiClient.request(
            method = "POST",
            endpoint = "/contacts/$encodedId/send",
            data = ContactEmailRequest(
                subject = subject,
                message = message,
                senderEmail = senderEmail?.takeIf { it.isNotEmpty() },
                senderName = senderName?.takeIf { it.isNotEmpty() },
                replyEmail = replyEmail?.takeIf { it.isNotEmpty() }
            ),
            baseUrl = config.emailBaseUrl,
            headers = mapOf("AccountId" to config.clientId, "ClientId" to config.clientId),
            responseClass = EmailContactResponse::class.java
        )
    }

    /** Lists the senders available for the account. */
    fun getSenders(): List<EmailSender> {
        val senders = apiClient.request(
            method = "GET",
            endpoint = "/contacts/senders",
            baseUrl = config.emailBaseUrl,
            headers = mapOf("AccountId" to config.clientId, "ClientId" to config.clientId),
            responseClass = Array<EmailSender>::class.java
        )
        return senders.toList()
    }

    fun getCampaignStatus(campaignId: String): EmailCampaignStatus {
        val headers = mapOf(
            "AccountId" to config.clientId,
            "ClientId" to config.clientId
        )
        
        return apiClient.request(
            method = "GET",
            endpoint = "/campaigns/$campaignId/status",
            baseUrl = config.emailBaseUrl,
            headers = headers,
            responseClass = EmailCampaignStatus::class.java
        )
    }
}
