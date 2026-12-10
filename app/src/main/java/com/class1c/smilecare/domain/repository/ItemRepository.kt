package com.class1c.smilecare.domain.repository

import com.class1c.smilecare.domain.model.Item
import com.class1c.smilecare.domain.model.ItemUsageSummary

interface ItemRepository {
    suspend fun listItems(): List<Item>

    /** Total quantity used per item since [sinceIso] (ISO-8601 timestamp). */
    suspend fun listUsageSince(sinceIso: String): List<ItemUsageSummary>

    suspend fun insertItem(item: Item)

    /** Returns the next free inventory id, e.g. `IVT00004`. */
    suspend fun nextItemId(): String

    suspend fun updateItemAmount(itemName: String, quantity: Int)

    suspend fun deleteItem(itemName: String)
}
