package com.class1c.smilecare.data.remote.row

import com.class1c.smilecare.domain.model.STATUS_OPERATIONAL
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Row of the Supabase `Equipment` table.
 *
 * Columns: `EquipmentID`, `EquipmentName`, `MaintenanceDate`, `Status`.
 *
 * `MaintenanceDate` is a `date` column and arrives as `yyyy-MM-dd`.
 */
@Serializable
data class EquipmentRow(
    @SerialName("EquipmentID") val equipmentID: String = "",
    @SerialName("EquipmentName") val equipmentName: String,
    @SerialName("MaintenanceDate") val maintenanceDate: String = "",
    @SerialName("Status") val status: String = STATUS_OPERATIONAL,
)

/**
 * Insert payload. `EquipmentID` is sent explicitly (computed from the highest
 * existing id) so creating an asset does not depend on the sequence default or
 * its `USAGE` grant.
 */
@Serializable
data class EquipmentInsertRow(
    @SerialName("EquipmentID") val equipmentID: String,
    @SerialName("EquipmentName") val equipmentName: String,
    @SerialName("MaintenanceDate") val maintenanceDate: String,
    @SerialName("Status") val status: String = STATUS_OPERATIONAL,
)
