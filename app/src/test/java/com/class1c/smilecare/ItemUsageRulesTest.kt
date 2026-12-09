package com.class1c.smilecare

import com.class1c.smilecare.domain.model.Item
import com.class1c.smilecare.domain.model.ItemUsageRules
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Test cases for adding items used on the Complete appointment screen. */
class ItemUsageRulesTest {

    private val gloves = Item(itemID = "IVT00001", itemName = "Gloves", quantity = 10, price = 0.5f)
    private val empty = Item(itemID = "IVT00002", itemName = "Mask", quantity = 0, price = 1f)

    @Test
    fun addItem_goesIntoTheList() {
        val result = ItemUsageRules.add(emptyList(), gloves, "2", "A00001")

        assertNull(result.error)
        assertEquals(1, result.items.size)
        assertEquals("IVT00001", result.items[0].itemID)
        assertEquals(2, result.items[0].quantity)
        assertEquals("Gloves", result.items[0].itemName)
    }

    @Test
    fun sameItemTwice_isAddedUp() {
        val first = ItemUsageRules.add(emptyList(), gloves, "2").items
        val result = ItemUsageRules.add(first, gloves, "3")

        assertEquals(1, result.items.size)
        assertEquals(5, result.items[0].quantity)
    }

    @Test
    fun noItemPicked_isAnError() {
        val result = ItemUsageRules.add(emptyList(), null, "1")

        assertEquals("Choose an item.", result.error)
        assertEquals(0, result.items.size)
    }

    @Test
    fun quantityMustBeAWholeNumberAbove0() {
        assertEquals("Enter a quantity of 1 or more.", ItemUsageRules.add(emptyList(), gloves, "").error)
        assertEquals("Enter a quantity of 1 or more.", ItemUsageRules.add(emptyList(), gloves, "0").error)
        assertEquals("Enter a quantity of 1 or more.", ItemUsageRules.add(emptyList(), gloves, "abc").error)
    }

    @Test
    fun cantUseMoreThanInStock_includingWhatIsAlreadyAdded() {
        assertEquals("Only 10 Gloves in stock.", ItemUsageRules.add(emptyList(), gloves, "11").error)

        val first = ItemUsageRules.add(emptyList(), gloves, "8").items
        val result = ItemUsageRules.add(first, gloves, "3")

        assertEquals("Only 10 Gloves in stock.", result.error)
        assertEquals(8, result.items[0].quantity) // list unchanged
    }

    @Test
    fun outOfStockItem_cantBeAdded() {
        assertEquals("Mask is out of stock.", ItemUsageRules.add(emptyList(), empty, "1").error)
    }
}
