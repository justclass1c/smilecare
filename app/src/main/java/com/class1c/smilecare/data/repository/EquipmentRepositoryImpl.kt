package com.class1c.smilecare.data.repository

import com.class1c.smilecare.data.remote.row.EquipmentInsertRow
import com.class1c.smilecare.data.remote.row.EquipmentRow
import com.class1c.smilecare.domain.model.Equipment
import com.class1c.smilecare.domain.model.STATUS_OPERATIONAL
import com.class1c.smilecare.domain.model.STATUS_UNDER_REPAIR
import com.class1c.smilecare.domain.model.defaultMaintenanceDate
import com.class1c.smilecare.domain.model.formatEquipmentId
import com.class1c.smilecare.domain.model.parseMaintenanceDate
import com.class1c.smilecare.domain.model.resolveEquipmentStatus
import com.class1c.smilecare.domain.repository.EquipmentRepository
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.from
import javax.inject.Inject
import javax.inject.Singleton
import java.time.LocalDate

/**
 * Supabase implementation backed by the `Equipment` table
 * (`EquipmentID`, `EquipmentName`, `MaintenanceDate`, `Status`).
 *
 * The status shown to the user is derived from the maintenance date; only
 * `Under repair` is persisted while maintenance is in progress. The id comes
 * from the database, with a stable row-order fallback if the id migration has
 * not been applied yet.
 */
@Singleton
class EquipmentRepositoryImpl @Inject constructor(
    private val supabase: SupabaseClient
) : EquipmentRepository {

    override suspend fun listEquipment(): List<Equipment> {
        val today = LocalDate.now()
        val rows = supabase.from(TABLE)
            .select()
            .decodeList<EquipmentRow>()

        val legacyDates = mutableListOf<Pair<String, String>>()
        val equipment = rows.mapIndexed { index, row ->
            val parsedDate = parseMaintenanceDate(row.maintenanceDate)
            val maintenanceDate = parsedDate ?: defaultMaintenanceDate(today).also { date ->
                legacyDates += row.equipmentName to date.toString()
            }
            Equipment(
                equipmentID = row.equipmentID.ifBlank { formatEquipmentId(index + 1) },
                equipmentName = row.equipmentName,
                maintenanceDate = maintenanceDate.toString(),
                status = resolveEquipmentStatus(row.status, maintenanceDate.toString(), today),
            )
        }

        // If the maintenance-date migration has not been applied (or an old row
        // has no date), save a sensible default so the countdown does not keep
        // sliding forward.
        legacyDates.forEach { (name, date) ->
            runCatching { updateEquipmentMaintenanceDate(name, date) }
        }

        return equipment
    }

    override suspend fun insertEquipment(equipment: Equipment) {
        val maintenanceDate = parseMaintenanceDate(equipment.maintenanceDate)
            ?: defaultMaintenanceDate()
        // Send the id explicitly instead of relying on the column default. This
        // keeps creation working even when the `anon` role has no USAGE on
        // `equipment_id_seq` (which would otherwise fail with error 42501).
        val equipmentID = equipment.equipmentID.ifBlank { nextEquipmentId() }
        supabase.from(TABLE).insert(
            EquipmentInsertRow(
                equipmentID = equipmentID,
                equipmentName = equipment.equipmentName,
                maintenanceDate = maintenanceDate.toString(),
                status = STATUS_OPERATIONAL,
            )
        )
    }

    override suspend fun nextEquipmentId(): String {
        val lastSequence = listEquipment()
            .mapNotNull { it.equipmentID.removePrefix("E").toIntOrNull() }
            .maxOrNull()
            ?: 0
        return formatEquipmentId(lastSequence + 1)
    }

    override suspend fun updateEquipmentStatus(equipmentName: String, status: String) {
        supabase.from(TABLE).update(
            {
                set("Status", status)
            }
        ) {
            filter {
                eq("EquipmentName", equipmentName)
            }
        }
    }

    override suspend fun updateEquipmentMaintenanceDate(
        equipmentName: String,
        maintenanceDate: String,
    ) {
        supabase.from(TABLE).update(
            {
                set("MaintenanceDate", maintenanceDate)
            }
        ) {
            filter {
                eq("EquipmentName", equipmentName)
            }
        }
    }

    override suspend fun startEquipmentMaintenance(equipmentName: String) {
        updateEquipmentStatus(equipmentName, STATUS_UNDER_REPAIR)
    }

    override suspend fun completeEquipmentMaintenance(equipmentName: String) {
        updateEquipmentMaintenanceDate(equipmentName, defaultMaintenanceDate().toString())
        updateEquipmentStatus(equipmentName, STATUS_OPERATIONAL)
    }

    override suspend fun deleteEquipment(equipmentName: String) {
        supabase.from(TABLE).delete {
            filter {
                eq("EquipmentName", equipmentName)
            }
        }
    }

    private companion object {
        const val TABLE = "Equipment"
    }
}
