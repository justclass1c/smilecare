package com.class1c.smilecare.domain.model

/** One row of the 7-day usage table shown by the Inventory assistance dialog. */
data class RestockAdviceRow(
    val itemName: String,
    val amountUsed: Int,
    /** AI prediction of how much this item is needed for the next 7 days. */
    val predictedNext7Days: Int = 0,
    val restockQuantity: Int = 0,
)

/** Advice returned for the Inventory "Assistance" dialog. */
data class RestockAdvice(
    val rows: List<RestockAdviceRow>,
    val summary: String,
)
