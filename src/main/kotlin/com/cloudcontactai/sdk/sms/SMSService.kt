package com.cloudcontactai.sdk.sms

import com.cloudcontactai.sdk.common.ApiClient
import com.cloudcontactai.sdk.common.CCAIConfig

class SMSService(private val config: CCAIConfig, private val apiClient: ApiClient) {

    fun sendSingle(
        firstName: String,
        lastName: String,
        phone: String,
        message: String,
        title: String
    ): SMSResponse {
        val account = Account(
            firstName = firstName,
            lastName = lastName,
            phone = phone
        )

        return send(listOf(account), message, title)
    }

    fun sendSingle(
        firstName: String,
        lastName: String,
        phone: String,
        message: String,
        title: String,
        senderPhone: String
    ): SMSResponse {
        val account = Account(
            firstName = firstName,
            lastName = lastName,
            phone = phone
        )

        return send(listOf(account), message, title, senderPhone)
    }

    fun sendSingle(
        firstName: String,
        lastName: String,
        phone: String,
        message: String,
        title: String,
        customData: String,
        senderPhone: String? = null
    ): SMSResponse {
        val account = Account(
            firstName = firstName,
            lastName = lastName,
            phone = phone,
            customData = customData
        )

        return send(listOf(account), message, title, senderPhone)
    }

    fun send(
        accounts: List<Account>,
        message: String,
        title: String,
        senderPhone: String? = null,
        templateId: Long? = null
    ): SMSResponse {
        val campaign = SMSCampaign(
            accounts = accounts,
            message = message,
            title = title,
            senderPhone = senderPhone,
            templateId = templateId
        )

        val headers = mapOf("ForceNewCampaign" to "false")

        return apiClient.request(
            method = "POST",
            endpoint = "/clients/${config.clientId}/campaigns/direct",
            data = campaign,
            headers = headers,
            responseClass = SMSResponse::class.java
        )
    }

    fun sendWithTemplate(
        accounts: List<Account>,
        templateId: Long,
        title: String,
        senderPhone: String? = null
    ): SMSResponse {
        return send(accounts, "", title, senderPhone, templateId)
    }

    fun sendSingleWithTemplate(
        firstName: String,
        lastName: String,
        phone: String,
        templateId: Long,
        title: String,
        senderPhone: String? = null
    ): SMSResponse {
        val account = Account(firstName = firstName, lastName = lastName, phone = phone)
        return sendWithTemplate(listOf(account), templateId, title, senderPhone)
    }

    /**
     * Sends a single SMS (or MMS when [pictureFileKey] is set) to an existing contact.
     * [contactId] is the contact's id (the contact's userClientId is also accepted by the API).
     */
    @JvmOverloads
    fun sendToContact(
        contactId: String,
        message: String,
        pictureFileKey: String? = null
    ): SMSResponse {
        require(contactId.isNotBlank()) { "Contact ID is required" }
        require(message.isNotBlank()) { "Message is required" }

        val encodedId = java.net.URLEncoder.encode(contactId, "UTF-8").replace("+", "%20")
        return apiClient.request(
            method = "POST",
            endpoint = "/v2/messages/contact/$encodedId/send",
            data = ContactMessageRequest(message, pictureFileKey?.takeIf { it.isNotEmpty() }),
            responseClass = SMSResponse::class.java
        )
    }

    fun getCampaignStatus(campaignId: String): SMSCampaignStatus {
        return apiClient.request(
            method = "GET",
            endpoint = "/campaigns/$campaignId/status",
            responseClass = SMSCampaignStatus::class.java
        )
    }
}
