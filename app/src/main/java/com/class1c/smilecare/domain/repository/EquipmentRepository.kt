package com.class1c.smilecare.domain.repository

import com.class1c.smilecare.domain.model.Equipment

interface EquipmentRepository {
    suspend fun listEquipment(): List<Equipment>

    suspend fun insertEquipment(equipment: Equipment)

    suspend fun updateEquipmentStatus(equipmentName: String, status: String)
<<<<<<< Updated upstream
=======

    suspend fun updateEquipmentMaintenanceDate(equipmentName: String, maintenanceDate: String)

    /** Marks the asset as under repair while maintenance is in progress. */
    suspend fun startEquipmentMaintenance(equipmentName: String)

    /** Ends maintenance and schedules the next check a month from today. */
    suspend fun completeEquipmentMaintenance(equipmentName: String)

    /** Deletes the asset from the Equipment table. */
    suspend fun deleteEquipment(equipmentName: String)
>>>>>>> Stashed changes
}
