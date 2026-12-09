package com.cloudcontactai.sdk.email

import com.fasterxml.jackson.annotation.JsonIgnoreProperties
import com.fasterxml.jackson.annotation.JsonInclude
import com.fasterxml.jackson.annotation.JsonProperty

@JsonIgnoreProperties(ignoreUnknown = true)
data class EmailAccount(
    @JsonProperty("firstName") val firstName: String,
    @JsonProperty("lastName") val lastName: String,
    @JsonProperty("email") val email: String,
    @JsonProperty("customAccountId") val customAccountId: String? = null,
    @JsonProperty("data") val customFields: Map<String, String> = emptyMap()
)

@JsonIgnoreProperties(ignoreUnknown = true)
data class EmailCampaign(
    @JsonProperty("subject") val subject: String,
    @JsonProperty("title") val title: String,
    @JsonProperty("message") val message: String,
    @JsonProperty("senderEmail") val senderEmail: String,
    @JsonProperty("replyEmail") val replyEmail: String,
    @JsonProperty("senderName") val senderName: String,
    @JsonProperty("accounts") val accounts: List<EmailAccount>,
    @JsonProperty("campaignType") val campaignType: String = "EMAIL",
    @JsonProperty("addToList") val addToList: String = "noList",
    @JsonProperty("contactInput") val contactInput: String = "accounts",
    @JsonProperty("fromType") val fromType: String = "single",
    @JsonProperty("senders") val senders: List<Any> = emptyList()
)

@JsonIgnoreProperties(ignoreUnknown = true)
data class EmailResponse(
    @JsonProperty("id") val id: String,
    @JsonProperty("campaignId") val campaignId: String? = null,
    @JsonProperty("status") val status: String,
    @JsonProperty("message") val message: String? = null,
    @JsonProperty("responseId") val responseId: String? = null
)

@JsonIgnoreProperties(ignoreUnknown = true)
data class EmailCampaignStatus(
    @JsonProperty("id") val id: String,
    @JsonProperty("status") val status: String,
    @JsonProperty("totalEmails") val totalEmails: Int,
    @JsonProperty("sentEmails") val sentEmails: Int,
    @JsonProperty("failedEmails") val failedEmails: Int = 0
)

@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonIgnoreProperties(ignoreUnknown = true)
data class ContactEmailRequest(
    @JsonProperty("subject") val subject: String,
    @JsonProperty("message") val message: String,
    @JsonProperty("senderEmail") val senderEmail: String? = null,
    @JsonProperty("senderName") val senderName: String? = null,
    @JsonProperty("replyEmail") val replyEmail: String? = null
)

/** Response of sending a single email to a contact. The email is queued (PENDING) and delivered asynchronously. */
@JsonIgnoreProperties(ignoreUnknown = true)
data class EmailContactResponse(
    @JsonProperty("messageId") val messageId: Long,
    @JsonProperty("campaignId") val campaignId: Long? = null,
    @JsonProperty("contactId") val contactId: String? = null,
    @JsonProperty("email") val email: String? = null,
    @JsonProperty("subject") val subject: String? = null,
    @JsonProperty("senderEmail") val senderEmail: String? = null,
    @JsonProperty("senderName") val senderName: String? = null,
    @JsonProperty("replyEmail") val replyEmail: String? = null,
    @JsonProperty("status") val status: String? = null
)

/** A sender available for the account. */
@JsonIgnoreProperties(ignoreUnknown = true)
data class EmailSender(
    @JsonProperty("senderEmail") val senderEmail: String,
    @JsonProperty("senderName") val senderName: String? = null,
    @JsonProperty("replyEmail") val replyEmail: String? = null,
    @JsonProperty("default") val isDefault: Boolean = false
)
