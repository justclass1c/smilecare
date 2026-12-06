package com.class1c.smilecare.data.remote.row

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// row of item_usage: an item used in a completed appointment.
// inventory_id is null if the item was deleted from the inventory later
@Serializable
data class ItemUsageRow(
    @SerialName("appointment_id") val appointmentId: String,
    @SerialName("inventory_id") val inventoryId: String? = null,
    @SerialName("item_name") val itemName: String,
    val quantity: Int,
)
