package com.example.mobilefinance

import com.example.mobilefinance.data.local.entity.Transaction
import com.example.mobilefinance.data.local.entity.TransactionCategory
import com.example.mobilefinance.data.local.entity.TransactionType as EntityTransactionType
import com.example.mobilefinance.data.mapper.RoomTransactionMapper
import com.example.mobilefinance.data.model.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.Calendar

/**
 * Pure-logic JUnit tests for [RoomTransactionMapper]. These run entirely in memory on
 * plain entity objects (no database, no mocks) and focus on the mapper's own rules:
 * absolute amounts, the title fallback chain, category display names and date parsing.
 */
class TransactionMapperTest {

    private fun entity(
        title: String = "Coffee",
        description: String = "",
        amount: Double = 10.0,
        type: EntityTransactionType = EntityTransactionType.EXPENSE,
        category: TransactionCategory = TransactionCategory.FOOD,
        date: String = "2026-10-23",
        time: String = "14:40"
    ) = Transaction(
        transactionId = 1,
        userId = 1,
        type = type,
        amount = amount,
        category = category,
        title = title,
        description = description,
        date = date,
        time = time
    )

    @Test
    fun map_usesAbsoluteValueOfAmount() {
        val item = RoomTransactionMapper.map(entity(amount = -84.20))
        assertEquals(84.20, item.amount, 0.0)
    }

    @Test
    fun map_fallsBackToDescriptionWhenTitleIsBlank() {
        val item = RoomTransactionMapper.map(entity(title = "   ", description = "Weekly groceries"))
        assertEquals("Weekly groceries", item.title)
    }

    @Test
    fun map_fallsBackToUntitledWhenTitleAndDescriptionAreBlank() {
        val item = RoomTransactionMapper.map(entity(title = "", description = ""))
        assertEquals("Untitled", item.title)
    }

    @Test
    fun map_mapsIncomeType() {
        val item = RoomTransactionMapper.map(entity(type = EntityTransactionType.INCOME))
        assertEquals(TransactionType.INCOME, item.type)
    }

    @Test
    fun map_mapsExpenseType() {
        val item = RoomTransactionMapper.map(entity(type = EntityTransactionType.EXPENSE))
        assertEquals(TransactionType.EXPENSE, item.type)
    }

    @Test
    fun map_givesEveryCategoryANonBlankDisplayName() {
        TransactionCategory.values().forEach { category ->
            val item = RoomTransactionMapper.map(entity(category = category))
            assertFalse("category $category mapped to a blank name", item.category.isBlank())
        }
    }

    @Test
    fun map_mapsTravelCategoryToReadableName() {
        val item = RoomTransactionMapper.map(entity(category = TransactionCategory.TRAVEL))
        assertEquals("Travel", item.category)
    }

    @Test
    fun parseDateTime_parsesSlashDateFormat() {
        val millis = RoomTransactionMapper.parseDateTime("23/10/2026", "14:40")!!
        val cal = Calendar.getInstance().apply { timeInMillis = millis }
        assertEquals(2026, cal.get(Calendar.YEAR))
        assertEquals(Calendar.OCTOBER, cal.get(Calendar.MONTH))
        assertEquals(23, cal.get(Calendar.DAY_OF_MONTH))
    }

    @Test
    fun parseDateTime_parsesDateEvenWhenTimeIsBlank() {
        assertNotNull(RoomTransactionMapper.parseDateTime("2026-10-23", ""))
    }

    @Test
    fun parseDateTime_returnsNullForBlankDate() {
        assertNull(RoomTransactionMapper.parseDateTime("", "14:40"))
    }

    @Test
    fun parseDateTime_returnsNullForImpossibleCalendarDate() {
        // The mapper parses non-leniently, so month 13 / day 45 must not resolve.
        assertNull(RoomTransactionMapper.parseDateTime("2026-13-45", "14:40"))
    }

    @Test
    fun parseDateTime_returnsNullForJunk() {
        assertNull(RoomTransactionMapper.parseDateTime("not a date", "nonsense"))
    }
}
