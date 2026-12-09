package com.class1c.smilecare.data.remote.row

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Row of the Supabase `Inventory` table.
 *
 * Columns: `InventoryID`, `amount`, `UnitPrice`, `InventoryName`.
 *
 * `UnitPrice` is a bigint column, so prices are stored as whole cents
 * (e.g. RM 12.50 is stored as 1250) and converted back when read.
 *
 * `InventoryID` has a default so the app still works against a database where
 * the id migration has not been applied yet.
 */
@Serializable
data class InventoryRow(
    @SerialName("InventoryID") val inventoryID: String = "",
    val amount: Int,
    @SerialName("UnitPrice") val unitPrice: Long,
    @SerialName("InventoryName") val inventoryName: String,
)

/**
 * Insert payload. `InventoryID` is sent explicitly (computed from the highest
 * existing id) so creating an item does not depend on the sequence default or
 * its `USAGE` grant.
 */
@Serializable
data class InventoryInsertRow(
    @SerialName("InventoryID") val inventoryID: String,
    val amount: Int,
    @SerialName("UnitPrice") val unitPrice: Long,
    @SerialName("InventoryName") val inventoryName: String,
)
