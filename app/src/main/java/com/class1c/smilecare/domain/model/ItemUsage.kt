package com.class1c.smilecare.domain.model

/**
 * Join entity recording which items were consumed by an appointment.
 *
 * Composite primary key: (appointmentID, itemID).
 * Both fields are foreign keys: appointmentID -> Appointment, itemID -> Item.
 */
data class ItemUsage(
    val appointmentID: String, // a primary and foreign key
    val itemID: String, // a primary and foreign key
    val quantity: Int = 1, // how many were used in this visit
    val itemName: String = "", // copied when saved, so it still shows if the item is deleted later
)
