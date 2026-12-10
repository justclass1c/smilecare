package com.class1c.smilecare.data.remote.row

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Minimal `item_usage` projection used for the 7-day restock advice. */
@Serializable
data class ItemUsageSummaryRow(
    @SerialName("item_name") val itemName: String,
    val quantity: Int,
)
