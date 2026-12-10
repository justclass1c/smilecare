package com.class1c.smilecare.domain.model

/** Total quantity of one inventory item used inside a time window. */
data class ItemUsageSummary(
    val itemName: String,
    val usedQuantity: Int,
)
