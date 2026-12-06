package com.class1c.smilecare.data.repository

import com.class1c.smilecare.BuildConfig
import com.class1c.smilecare.domain.model.ChatReply
import com.class1c.smilecare.domain.model.Service
import com.class1c.smilecare.domain.repository.ChatRepository
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ChatRepositoryImpl @Inject constructor() : ChatRepository {

    private val client = HttpClient(OkHttp) {
        expectSuccess = true
    }
    private val json = Json { ignoreUnknownKeys = true }

    override suspend fun ask(question: String, services: List<Service>): ChatReply {
        val key = BuildConfig.DEEPSEEK_API_KEY
        if (key.isBlank()) {
            error("DeepSeek API key is missing. Add DEEPSEEK_API_KEY to local.properties.")
        }

        val catalogue = services.joinToString("\n") { service ->
            "${service.serviceID} | ${service.serviceName} | ${service.description} | " +
                "RM %.2f".format(service.price) + " | ${service.duration} min"
        }
        val safeQuestion = question.take(1000)

        val body = buildJsonObject {
            put("model", "deepseek-flash")
            putJsonArray("messages") {
                add(kotlinx.serialization.json.buildJsonObject {
                    put("role", "system")
                    put("content", systemPrompt)
                })
                add(kotlinx.serialization.json.buildJsonObject {
                    put("role", "user")
                    put("content", "Available services:\n$catalogue\n\nPatient question: $safeQuestion")
                })
            }
            putJsonObject("response_format") {
                put("type", "json_object")
            }
            put("temperature", JsonPrimitive(0.4))
        }.toString()

        val response = client.post("https://api.deepseek.com/chat/completions") {
            header("Authorization", "Bearer $key")
            contentType(ContentType.Application.Json)
            setBody(body)
        }.bodyAsText()

        val content = json.parseToJsonElement(response)
            .jsonObject["choices"]?.jsonArray?.firstOrNull()
            ?.jsonObject?.get("message")?.jsonObject?.get("content")?.jsonPrimitive?.content
            ?: error("Unexpected DeepSeek response")

        val cleaned = content
            .trim()
            .removePrefix("```json")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()

        val parsed = runCatching { json.parseToJsonElement(cleaned).jsonObject }
            .getOrElse { return ChatReply(content, emptyList()) }

        val replyText = parsed["reply"]?.jsonPrimitive?.content ?: content
        val suggested = parsed["serviceIds"]?.jsonArray
            ?.mapNotNull { runCatching { it.jsonPrimitive.content }.getOrNull() }
            ?: emptyList()
        val validIds = services.map { it.serviceID }.toSet()

        return ChatReply(
            text = replyText,
            suggestedServiceIds = suggested.filter { it in validIds }.distinct().take(3)
        )
    }

    private val systemPrompt = """
        You are the SmileCare clinic assistant. Help patients choose dental services.
        Recommend ONLY services from the provided catalogue, using their exact IDs.
        Return at most 3 suggestions. Do not diagnose or give medical advice.
        For pain, emergencies, or uncertainty, advise seeing a dentist.
        Reply as a JSON object with this shape:
        {"reply":"a short friendly answer","serviceIds":["S001"]}
    """.trimIndent()
}
