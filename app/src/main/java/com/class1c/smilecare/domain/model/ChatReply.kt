package com.class1c.smilecare.domain.model

/** Assistant answer plus service IDs it suggests. IDs are validated against the real catalogue. */
data class ChatReply(
    val text: String,
    val suggestedServiceIds: List<String>
)
