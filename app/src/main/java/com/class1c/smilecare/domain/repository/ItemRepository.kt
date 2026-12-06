package com.class1c.smilecare.domain.repository

import com.class1c.smilecare.domain.model.Item
import com.class1c.smilecare.domain.model.ItemUsageSummary

interface ItemRepository {
    suspend fun listItems(): List<Item>

    /** Total quantity used per item since [sinceIso] (ISO-8601 timestamp). */
    suspend fun listUsageSince(sinceIso: String): List<ItemUsageSummary>

    suspend fun insertItem(item: Item)

    suspend fun updateItemAmount(itemName: String, quantity: Int)

    suspend fun deleteItem(itemName: String)
}
