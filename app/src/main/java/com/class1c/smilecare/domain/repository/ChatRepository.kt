package com.class1c.smilecare.domain.repository

import com.class1c.smilecare.domain.model.ChatReply
import com.class1c.smilecare.domain.model.Service

interface ChatRepository {
    suspend fun ask(question: String, services: List<Service>): ChatReply
}
