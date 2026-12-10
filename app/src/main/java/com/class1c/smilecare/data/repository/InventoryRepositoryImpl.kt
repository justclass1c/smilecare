package com.class1c.smilecare.data.repository

import com.class1c.smilecare.data.remote.row.InventoryInsertRow
import com.class1c.smilecare.data.remote.row.InventoryRow
import com.class1c.smilecare.data.remote.row.ItemUsageSummaryRow
import com.class1c.smilecare.domain.model.Item
import com.class1c.smilecare.domain.model.ItemUsageSummary
import com.class1c.smilecare.domain.model.formatInventoryId
import com.class1c.smilecare.domain.repository.ItemRepository
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.from
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.roundToLong

/**
 * Supabase implementation backed by the `Inventory` table
 * (`InventoryID`, `amount`, `UnitPrice`, `InventoryName`).
 *
 * The id comes from the database. If the id migration has not been applied yet,
 * the app falls back to a stable `IVT00001`-style id based on row order.
 */
@Singleton
class InventoryRepositoryImpl @Inject constructor(
    private val supabase: SupabaseClient
) : ItemRepository {

    override suspend fun listItems(): List<Item> {
        return supabase.from(TABLE)
            .select()
            .decodeList<InventoryRow>()
            .mapIndexed { index, row ->
                Item(
                    itemID = row.inventoryID.ifBlank { formatInventoryId(index + 1) },
                    itemName = row.inventoryName,
                    quantity = row.amount,
                    price = row.unitPrice / 100f,
                )
            }
    }

    override suspend fun listUsageSince(sinceIso: String): List<ItemUsageSummary> {
        return supabase.from(ITEM_USAGE_TABLE).select {
            filter { gte("used_at", sinceIso) }
        }.decodeList<ItemUsageSummaryRow>()
            .groupBy { it.itemName.trim() }
            .map { (itemName, rows) ->
                ItemUsageSummary(
                    itemName = itemName,
                    usedQuantity = rows.sumOf { it.quantity },
                )
            }
            .filter { it.itemName.isNotBlank() && it.usedQuantity > 0 }
            .sortedBy { it.itemName.lowercase() }
    }

    override suspend fun insertItem(item: Item) {
        // Send the id explicitly instead of relying on the column default. This
        // keeps creation working even when the `anon` role has no USAGE on
        // `inventory_id_seq` (which would otherwise fail with error 42501).
        val inventoryID = item.itemID.ifBlank { nextItemId() }
        supabase.from(TABLE).insert(
            InventoryInsertRow(
                inventoryID = inventoryID,
                amount = item.quantity,
                unitPrice = (item.price * 100f).roundToLong(),
                inventoryName = item.itemName,
            )
        )
    }

    override suspend fun nextItemId(): String {
        val lastSequence = listItems()
            .mapNotNull { it.itemID.removePrefix("IVT").toIntOrNull() }
            .maxOrNull()
            ?: 0
        return formatInventoryId(lastSequence + 1)
    }

    override suspend fun updateItemAmount(itemName: String, quantity: Int) {
        supabase.from(TABLE).update(
            {
                set("amount", quantity)
            }
        ) {
            filter {
                eq("InventoryName", itemName)
            }
        }
    }

    override suspend fun deleteItem(itemName: String) {
        supabase.from(TABLE).delete {
            filter {
                eq("InventoryName", itemName)
            }
        }
    }

    private companion object {
        const val TABLE = "Inventory"
        const val ITEM_USAGE_TABLE = "item_usage"
    }
}
