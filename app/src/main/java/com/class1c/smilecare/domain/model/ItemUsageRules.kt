package com.class1c.smilecare.domain.model

// rules for the "Items used" list on the Complete appointment screen.
// the db checks the stock again when the appointment is completed
object ItemUsageRules {

    data class AddResult(val items: List<ItemUsage>, val error: String?)

    // adds [item] to the list. the same item twice is added up, and the total
    // can't be more than what is in stock
    fun add(current: List<ItemUsage>, item: Item?, quantityText: String, appointmentID: String = ""): AddResult {
        if (item == null) return AddResult(current, "Choose an item.")

        val quantity = quantityText.trim().toIntOrNull()
        if (quantity == null || quantity < 1) return AddResult(current, "Enter a quantity of 1 or more.")
        if (item.quantity <= 0) return AddResult(current, "${item.itemName} is out of stock.")

        val alreadyAdded = current.firstOrNull { it.itemID == item.itemID }?.quantity ?: 0
        val total = alreadyAdded + quantity
        if (total > item.quantity) return AddResult(current, "Only ${item.quantity} ${item.itemName} in stock.")

        val updated = if (alreadyAdded > 0) {
            current.map { if (it.itemID == item.itemID) it.copy(quantity = total) else it }
        } else {
            current + ItemUsage(appointmentID, item.itemID, quantity, item.itemName)
        }
        return AddResult(updated, null)
    }
}
