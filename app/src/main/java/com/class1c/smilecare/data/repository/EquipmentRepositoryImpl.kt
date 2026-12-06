package com.class1c.smilecare.data.repository

import com.class1c.smilecare.data.remote.row.EquipmentInsertRow
import com.class1c.smilecare.data.remote.row.EquipmentRow
import com.class1c.smilecare.domain.model.Equipment
import com.class1c.smilecare.domain.repository.EquipmentRepository
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.from
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Supabase implementation backed by the `Equipment` table
 * (`EquipmentName`, `Location`, `Status`).
 */
@Singleton
class EquipmentRepositoryImpl @Inject constructor(
    private val supabase: SupabaseClient
) : EquipmentRepository {

    override suspend fun listEquipment(): List<Equipment> {
        return supabase.from(TABLE)
            .select()
            .decodeList<EquipmentRow>()
            .map { row ->
                Equipment(
                    equipmentID = "",
                    equipmentName = row.equipmentName,
                    location = row.location,
                    status = row.status,
                )
            }
    }

    override suspend fun insertEquipment(equipment: Equipment) {
        supabase.from(TABLE).insert(
            EquipmentInsertRow(
                equipmentName = equipment.equipmentName,
                location = equipment.location,
            )
        )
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

<<<<<<< Updated upstream
=======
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

>>>>>>> Stashed changes
    private companion object {
        const val TABLE = "Equipment"
    }
}
