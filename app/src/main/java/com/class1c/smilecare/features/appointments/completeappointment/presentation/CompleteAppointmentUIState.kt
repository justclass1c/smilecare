package com.class1c.smilecare.features.appointments.completeappointment.presentation

import com.class1c.smilecare.domain.model.Appointment
import com.class1c.smilecare.domain.model.Item
import com.class1c.smilecare.domain.model.ItemUsage
import com.class1c.smilecare.domain.model.Service

data class CompleteAppointmentUIState(
    val appointment: Appointment? = null,
    val services: List<Service> = emptyList(), // whole catalogue so the dentist can pick what was done
    val selectedServiceIds: Set<String> = emptySet(),
    val clinicalNotes: String = "",

    // items used: the 2 input fields, and the list added so far
    val inventory: List<Item> = emptyList(), // Tan's inventory, with the stock left
    val selectedItemId: String = "",
    val quantityText: String = "",
    val itemsUsed: List<ItemUsage> = emptyList(),

    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val isComplete: Boolean = false,
    val errorMessage: String? = null,

    // errors:
    val invalidServices: String? = null,
    val invalidNotes: String? = null,
    val invalidItem: String? = null, // problem with the item being added (no item, bad quantity, not enough stock)
    val invalidItems: String? = null, // no items added when pressing complete
)
