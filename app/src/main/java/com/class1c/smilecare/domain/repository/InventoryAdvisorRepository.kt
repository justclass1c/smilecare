package com.class1c.smilecare.domain.repository

import com.class1c.smilecare.domain.model.Item
import com.class1c.smilecare.domain.model.ItemUsageSummary
import com.class1c.smilecare.domain.model.RestockAdvice

/** Asks the AI assistant for restock advice based on recent item usage. */
interface InventoryAdvisorRepository {
    suspend fun suggestRestock(
        usage: List<ItemUsageSummary>,
        stock: List<Item>,
    ): RestockAdvice
}
