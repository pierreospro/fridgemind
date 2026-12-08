package com.gardemanger.app

import com.gardemanger.app.data.FoodItem
import com.gardemanger.app.notifications.reminderText
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ScanMergeTest {
    private fun item(
        id: Long,
        name: String,
        quantity: String = "1",
        isConsumed: Boolean = false,
        catalogProductId: String? = null,
        expiryDate: String? = null,
    ) = FoodItem(
        id = id,
        name = name,
        quantity = quantity,
        isConsumed = isConsumed,
        catalogProductId = catalogProductId,
        expiryDate = expiryDate,
    )

    @Test
    fun newProductsBecomeInserts() {
        val plan = planScanMerge(emptyList(), listOf(item(0, "Milk", "2"), item(0, "Bread")))
        assertTrue(plan.updates.isEmpty())
        assertEquals(listOf("Milk", "Bread"), plan.inserts.map { it.name })
    }

    @Test
    fun sameNameBumpsQuantityInsteadOfInserting() {
        val plan = planScanMerge(
            existing = listOf(item(7, "Milk", "2")),
            drafts = listOf(item(0, "milk", "1")),
        )
        assertTrue(plan.inserts.isEmpty())
        assertEquals(7L, plan.updates.single().id)
        assertEquals("3", plan.updates.single().quantity)
    }

    @Test
    fun decimalQuantitiesRoundCleanly() {
        assertEquals("1.5", sumQuantities("0.5", "1"))
        assertEquals("0.3", sumQuantities("0.1", "0.2"))
        assertEquals("3", sumQuantities("1", "2"))
        assertNull(sumQuantities("abc", "1"))
        assertNull(sumQuantities("", "1"))
    }

    @Test
    fun unparsableExistingQuantityAdoptsTheScannedOne() {
        val plan = planScanMerge(
            existing = listOf(item(3, "Steak", "1kg")),
            drafts = listOf(item(0, "Steak", "2")),
        )
        assertEquals("2", plan.updates.single().quantity)
    }

    @Test
    fun consumedRowIsRestockedNotSummed() {
        val plan = planScanMerge(
            existing = listOf(item(9, "Eggs", "0", isConsumed = true, expiryDate = "2026-01-01")),
            drafts = listOf(item(0, "Eggs", "6")),
        )
        val restocked = plan.updates.single()
        assertEquals(9L, restocked.id)
        assertEquals("6", restocked.quantity)
        assertEquals(false, restocked.isConsumed)
        assertNull(restocked.expiryDate)
    }

    @Test
    fun duplicateDraftsAccumulateOnOneTarget() {
        val plan = planScanMerge(
            existing = emptyList(),
            drafts = listOf(item(0, "Bananas", "1"), item(0, "Bananas", "2"), item(0, "Bread")),
        )
        assertEquals(2, plan.inserts.size)
        assertEquals("3", plan.inserts.first { it.name == "Bananas" }.quantity)
        assertEquals(1, plan.inserts.count { it.name == "Bread" })
    }

    @Test
    fun urgentExpiryComparesDatesNotLabels() {
        val today = LocalDate.of(2026, 12, 1)
        assertTrue(isUrgentExpiry(item(1, "Yogurt", expiryDate = "2026-12-01"), today))
        assertTrue(isUrgentExpiry(item(1, "Yogurt", expiryDate = "2026-11-30"), today))
        assertTrue(!isUrgentExpiry(item(1, "Yogurt", expiryDate = "2026-12-05"), today))
        assertTrue(!isUrgentExpiry(item(1, "Yogurt", expiryDate = null), today))
        assertTrue(!isUrgentExpiry(item(1, "Yogurt", expiryDate = "2026-11-30", isConsumed = true), today))
    }
}

class ReminderTextTest {
    @Test
    fun englishPluralsReadCorrectly() {
        val (title, body) = reminderText(1, french = false)
        assertEquals("Use it soon", title)
        assertTrue(body.startsWith("1 item"))
        assertTrue(body.contains("is reaching its date"))
        val pluralBody = reminderText(3, french = false).second
        assertTrue(pluralBody.startsWith("3 items"))
        assertTrue(pluralBody.contains("are reaching their date"))
    }

    @Test
    fun frenchPluralsReadCorrectly() {
        val (title, body) = reminderText(1, french = true)
        assertEquals("À utiliser bientôt", title)
        assertTrue(body.startsWith("1 aliment "))
        assertTrue(body.contains("approche de sa date limite"))
        val pluralBody = reminderText(4, french = true).second
        assertTrue(pluralBody.startsWith("4 aliments "))
        assertTrue(pluralBody.contains("approchent de leur date limite"))
    }
}
