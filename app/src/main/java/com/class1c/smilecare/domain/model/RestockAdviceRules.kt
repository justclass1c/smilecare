package com.class1c.smilecare.domain.model

/**
 * Rules and formatting for the Inventory assistance advice.
 *
 * The 7-day usage table always comes from the real `item_usage` rows. DeepSeek
 * predicts how much each item is needed for the next 7 days, and the restock
 * quantity tops the current stock up to that predicted need:
 *
 * `restockQuantity = max(0, predictedNext7Days - currentStock)`
 *
 * If the model omits an item, the last 7 days of usage is used as the
 * prediction. This object is also the deterministic fallback for the summary.
 */
object RestockAdviceRules {

    /** Start of the fixed summary sentence required by the clinic. */
    const val SUMMARY_PREFIX = "base on the usage of item in last 7 days"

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

    /**
     * Produces the fixed sentence, e.g.
     * `base on the usage of item in last 7 days, the item that need to be
     * restock is gloves which need to restock 40, and mask need to restock 20.`
     */
    fun buildSentence(rows: List<RestockAdviceRow>): String {
        val restock = rows.filter { it.restockQuantity > 0 }
        if (restock.isEmpty()) {
            return "$SUMMARY_PREFIX, no item need to be restock."
        }

        return buildString {
            append("$SUMMARY_PREFIX, the item that need to be restock is ")
            restock.forEachIndexed { index, row ->
                if (index > 0) {
                    append(", ")
                    if (index == restock.lastIndex) {
                        append("and ")
                    }
                }
                append(row.itemName)
                append(if (index == 0) " which need to restock " else " need to restock ")
                append(row.restockQuantity)
                if (index == restock.lastIndex) {
                    append(".")
                }
            }
        }
    }

    /** True when the model reply already follows the required wording. */
    fun isFixedFormat(summary: String): Boolean {
        val cleaned = summary.trim().lowercase()
        return cleaned.startsWith(SUMMARY_PREFIX) && cleaned.contains("restock")
    }

    private fun String.normalized(): String = trim().lowercase()
}
