package com.class1c.smilecare.data.repository

import com.class1c.smilecare.SupabaseConfig
import com.class1c.smilecare.domain.repository.StaffSecurityRepository
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class StaffSecurityRepositoryImpl @Inject constructor() : StaffSecurityRepository {
    private val client = HttpClient(OkHttp) { expectSuccess = true }
    private val json = Json { ignoreUnknownKeys = true }

    override suspend fun verifyEncryptionKey(key: String): Boolean {
        val body = buildJsonObject { put("key", key) }.toString()
        val responseText = client.post("${SupabaseConfig.URL}/functions/v1/$FUNCTION_NAME") {
            header("Authorization", "Bearer ${SupabaseConfig.ANON_KEY}")
            header("apikey", SupabaseConfig.ANON_KEY)
            contentType(ContentType.Application.Json)
            setBody(body)
        }.bodyAsText()

        val bodyJson = json.parseToJsonElement(responseText).jsonObject
        if (!bodyJson.containsKey("valid")) {
            error("Edge function did not return a verification result. Check that verify-staff-key is deployed.")
        }
        return bodyJson["valid"]?.jsonPrimitive?.boolean ?: false
    }

    private companion object {
        const val FUNCTION_NAME = "verify-staff-key"
    }
}
