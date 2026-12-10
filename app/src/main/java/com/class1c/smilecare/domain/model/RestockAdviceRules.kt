package com.class1c.smilecare.domain.model

/**
 * Rules and formatting for the Inventory assistance advice.
 *
 * The restock table comes from the real `item_usage` rows. DeepSeek predicts
 * how much each item is needed for the next 7 days, and the restock quantity
 * tops the current stock up to that predicted need:
 *
 * `restockQuantity = max(0, predictedNext7Days - currentStock)`
 *
 * If the model omits an item, the last 7 days of usage is used as the
 * prediction.
 */
object RestockAdviceRules {

    /** Fallback prediction: assume the next 7 days match the last 7 days. */
    fun predictionsFromUsage(usage: List<ItemUsageSummary>): Map<String, Int> =
        usage.associate { summary ->
            summary.itemName.normalized() to summary.usedQuantity.coerceAtLeast(0)
        }

    /**
     * Builds the table rows from the real usage totals and the AI's predictions.
     * Missing predictions fall back to the amount used in the last 7 days.
     */
    fun rows(
        usage: List<ItemUsageSummary>,
        predictions: Map<String, Int>,
        stock: List<Item>,
    ): List<RestockAdviceRow> = usage.map { summary ->
        val currentStock = stock.firstOrNull {
            it.itemName.trim().equals(summary.itemName.trim(), ignoreCase = true)
        }?.quantity?.coerceAtLeast(0) ?: 0
        val predicted = predictions[summary.itemName.normalized()]
            ?.coerceAtLeast(0)
            ?: summary.usedQuantity.coerceAtLeast(0)

        RestockAdviceRow(
            itemName = summary.itemName,
            amountUsed = summary.usedQuantity,
            predictedNext7Days = predicted,
            restockQuantity = maxOf(0, predicted - currentStock),
        )
    }

    private fun String.normalized(): String = trim().lowercase()
}
