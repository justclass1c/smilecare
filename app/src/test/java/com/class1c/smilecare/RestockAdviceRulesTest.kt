package com.class1c.smilecare

import com.class1c.smilecare.domain.model.Item
import com.class1c.smilecare.domain.model.ItemUsageSummary
import com.class1c.smilecare.domain.model.RestockAdviceRow
import com.class1c.smilecare.domain.model.RestockAdviceRules
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Test cases for the Inventory "Assistance" 7-day restock advice. */
class RestockAdviceRulesTest {

    private val gloves = Item(itemID = "IVT00003", itemName = "gloves", quantity = 198, price = 1f)
    private val mask = Item(itemID = "IVT00001", itemName = "mask", quantity = 30, price = 0.5f)

    @Test
    fun predictionsFromUsage_usesLastSevenDaysAsBaseline() {
        val usage = listOf(
            ItemUsageSummary("gloves", usedQuantity = 2),
            ItemUsageSummary("mask", usedQuantity = 40),
        )

        val predictions = RestockAdviceRules.predictionsFromUsage(usage)

        assertEquals(2, predictions["gloves"])
        assertEquals(40, predictions["mask"])
    }

    @Test
    fun rows_restockToPredictedNextSevenDays() {
        val usage = listOf(
            ItemUsageSummary("gloves", usedQuantity = 2),
            ItemUsageSummary("mask", usedQuantity = 40),
        )
        val predictions = RestockAdviceRules.predictionsFromUsage(usage)

        val rows = RestockAdviceRules.rows(usage, predictions, listOf(gloves, mask))

        // gloves: predicted 2, current 198 -> nothing to restock
        assertEquals(2, rows[0].predictedNext7Days)
        assertEquals(0, rows[0].restockQuantity)
        // mask: predicted 40, current 30 -> restock 10
        assertEquals(40, rows[1].predictedNext7Days)
        assertEquals(10, rows[1].restockQuantity)
    }

    @Test
    fun rows_usesTheAiPredictionInsteadOfOnlyTheUsage() {
        val usage = listOf(ItemUsageSummary("mask", usedQuantity = 20))
        val predictions = mapOf("mask" to 60)

        val rows = RestockAdviceRules.rows(usage, predictions, listOf(mask))

        assertEquals(1, rows.size)
        assertEquals(20, rows[0].amountUsed)
        assertEquals(60, rows[0].predictedNext7Days)
        // predicted 60, current stock 30 -> restock 30 to reach the prediction
        assertEquals(30, rows[0].restockQuantity)
    }

    @Test
    fun rows_missingPredictionFallsBackToUsage() {
        val usage = listOf(ItemUsageSummary("gloves", usedQuantity = 7))

        val rows = RestockAdviceRules.rows(
            usage = usage,
            predictions = emptyMap(),
            stock = listOf(gloves.copy(quantity = 3)),
        )

        assertEquals(7, rows[0].predictedNext7Days)
        assertEquals(4, rows[0].restockQuantity)
    }

    @Test
    fun buildSentence_matchesTheFixedFormatForTwoItems() {
        val rows = listOf(
            RestockAdviceRow("gloves", amountUsed = 2, restockQuantity = 40),
            RestockAdviceRow("mask", amountUsed = 5, restockQuantity = 20),
        )

        assertEquals(
            "base on the usage of item in last 7 days, the item that need to be " +
                "restock is gloves which need to restock 40, and mask need to restock 20.",
            RestockAdviceRules.buildSentence(rows),
        )
    }

    @Test
    fun buildSentence_withNothingToRestock() {
        val rows = listOf(RestockAdviceRow("gloves", amountUsed = 2, restockQuantity = 0))

        assertEquals(
            "base on the usage of item in last 7 days, no item need to be restock.",
            RestockAdviceRules.buildSentence(rows),
        )
    }

    @Test
    fun fixedFormat_isRecognised() {
        assertTrue(
            RestockAdviceRules.isFixedFormat(
                "base on the usage of item in last 7 days, the item that need to be " +
                    "restock is gloves which need to restock 40.",
            )
        )
        assertFalse(RestockAdviceRules.isFixedFormat("Buy more gloves."))
    }
}
