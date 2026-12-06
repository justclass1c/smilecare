package com.class1c.smilecare.data.repository

import com.class1c.smilecare.BuildConfig
import com.class1c.smilecare.domain.model.Item
import com.class1c.smilecare.domain.model.ItemUsageSummary
import com.class1c.smilecare.domain.model.RestockAdvice
import com.class1c.smilecare.domain.model.RestockAdviceRules
import com.class1c.smilecare.domain.repository.InventoryAdvisorRepository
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
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject
import javax.inject.Inject
import javax.inject.Singleton

/**
 * DeepSeek implementation of [InventoryAdvisorRepository].
 *
 * The app sends the real 7-day usage totals and current stock. DeepSeek V4.1
 * Flash 1017 (official model id `deepseek-flash`) predicts how much of each
 * item is needed for the next 7 days. The app then sets the restock quantity
 * to `max(0, predictedNext7Days - currentStock)`, so the stock is topped up to
 * the predicted need. The table and fixed summary sentence are built in the
 * app so the output always keeps the required format.
 */
@Singleton
class InventoryAdvisorRepositoryImpl @Inject constructor() : InventoryAdvisorRepository {

    private val client = HttpClient(OkHttp) {
        expectSuccess = true
    }
    private val json = Json { ignoreUnknownKeys = true }

    override suspend fun suggestRestock(
        usage: List<ItemUsageSummary>,
        stock: List<Item>,
    ): RestockAdvice {
        val key = BuildConfig.DEEPSEEK_API_KEY
        if (key.isBlank()) {
            error("DeepSeek API key is missing. Add DEEPSEEK_API_KEY to local.properties.")
        }

        if (usage.isEmpty()) {
            return RestockAdvice(
                rows = emptyList(),
                summary = RestockAdviceRules.buildSentence(emptyList()),
            )
        }

        val fallbackPredictions = RestockAdviceRules.predictionsFromUsage(usage)
        val usageText = usage.joinToString("\n") { summary ->
            "item=${summary.itemName}; amount_used_last_7_days=${summary.usedQuantity}"
        }
        val stockText = usage.joinToString("\n") { summary ->
            val currentStock = stock.firstOrNull {
                it.itemName.trim().equals(summary.itemName.trim(), ignoreCase = true)
            }?.quantity ?: 0
            "item=${summary.itemName}; current_stock=$currentStock"
        }

        val body = buildJsonObject {
            put("model", MODEL)
            putJsonArray("messages") {
                add(buildJsonObject {
                    put("role", "system")
                    put("content", systemPrompt)
                })
                add(buildJsonObject {
                    put("role", "user")
                    put(
                        "content",
                        "Item usage in the last 7 days:\n$usageText\n\n" +
                            "Current stock:\n$stockText",
                    )
                })
            }
            putJsonObject("response_format") {
                put("type", "json_object")
            }
            put("temperature", JsonPrimitive(0.2))
        }.toString()

        val response = client.post(ENDPOINT) {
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

        val parsed = runCatching { json.parseToJsonElement(cleaned).jsonObject }.getOrNull()
        val modelPredictions = parsed?.let(::readPredictions).orEmpty()

        // Start from the last 7 days of usage so a missing model row still has a
        // prediction, then let DeepSeek override each item it answered.
        val predictions = fallbackPredictions.toMutableMap()
        modelPredictions.forEach { (itemName, quantity) ->
            predictions[itemName] = quantity
        }

        val rows = RestockAdviceRules.rows(usage, predictions, stock)
        return RestockAdvice(
            rows = rows,
            summary = RestockAdviceRules.buildSentence(rows),
        )
    }

    private fun readPredictions(parsed: kotlinx.serialization.json.JsonObject): Map<String, Int> {
        return parsed["items"]?.jsonArray
            ?.mapNotNull { element ->
                val item = runCatching { element.jsonObject }.getOrNull() ?: return@mapNotNull null
                val name = item["item"]?.jsonPrimitive?.content?.trim()
                    ?.takeIf { it.isNotBlank() }
                    ?: return@mapNotNull null
                val predicted = item["predictedNext7Days"]?.jsonPrimitive?.intOrNull
                    ?: item["predicted_next_7_days"]?.jsonPrimitive?.intOrNull
                    ?: return@mapNotNull null
                name.lowercase() to predicted.coerceIn(0, MAX_PREDICTION)
            }
            ?.toMap()
            .orEmpty()
    }

    private val systemPrompt = """
        You are the SmileCare inventory assistant.
        You receive how much of each item was used in the last 7 days and the
        current stock.

        Predict how many units of each item the clinic will need for the next
        7 days, based on the last 7 days of usage. The app will restock each
        item up to that predicted quantity:

        restockQuantity = max(0, predictedNext7Days - current stock)

        Rules:
        - Base the prediction on the item usage in the last 7 days.
        - predictedNext7Days must be a whole number of units.
        - Use only the exact item names supplied by the user. Never invent items.
        - If usage is stable, predictedNext7Days should be close to the amount
          used in the last 7 days.

        Reply with JSON only, in this shape:
        {"items":[{"item":"gloves","predictedNext7Days":152}]}
    """.trimIndent()

    private companion object {
        const val MODEL = "deepseek-flash"
        const val ENDPOINT = "https://api.deepseek.com/chat/completions"
        const val MAX_PREDICTION = 100_000
    }
}
