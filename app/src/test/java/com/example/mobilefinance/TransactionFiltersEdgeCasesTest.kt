package com.example.mobilefinance

import com.example.mobilefinance.data.model.TransactionItem
import com.example.mobilefinance.data.model.TransactionType
import com.example.mobilefinance.ui.screens.transactions.DateRange
import com.example.mobilefinance.ui.screens.transactions.SortOrder
import com.example.mobilefinance.ui.screens.transactions.TransactionFilter
import com.example.mobilefinance.ui.screens.transactions.applyFilter
import com.example.mobilefinance.ui.screens.transactions.groupForDisplay
import com.example.mobilefinance.util.DAY_MILLIS
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

/**
 * Extra pure-logic JUnit coverage for the transaction filtering/grouping in
 * [com.example.mobilefinance.ui.screens.transactions.TransactionFilters], complementing
 * [TransactionFiltersTest]. Items are built against a fixed "now" so every assertion is
 * deterministic (sort orders, date-range boundaries and display grouping).
 */
class TransactionFiltersEdgeCasesTest {

    // Noon today, so "yesterday" and "within the week" calculations never straddle midnight.
    private val now = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 12)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    private fun item(
        id: Long,
        title: String,
        amount: Double,
        type: TransactionType = TransactionType.EXPENSE,
        category: String = "Other",
        dateMillis: Long? = now
    ) = TransactionItem(id, title, amount, type, category, dateMillis = dateMillis)

    private val items = listOf(
        item(1, "Coffee", 6.40, dateMillis = now),
        item(2, "Salary", 3200.0, TransactionType.INCOME, "Income", dateMillis = now - DAY_MILLIS),
        item(3, "Rent", 1500.0, category = "Bills", dateMillis = now - 3 * DAY_MILLIS),
        item(4, "Old Trip", 200.0, category = "Travel", dateMillis = now - 40 * DAY_MILLIS)
    )

    @Test
    fun oldestSort_putsEarliestDateFirst() {
        val result = items.applyFilter(TransactionFilter(sort = SortOrder.OLDEST), now)
        assertEquals("Old Trip", result.first().title)
    }

    @Test
    fun lowestSort_putsSmallestAmountFirst() {
        val result = items.applyFilter(TransactionFilter(sort = SortOrder.LOWEST), now)
        assertEquals(6.40, result.first().amount, 0.0)
    }

    @Test
    fun newestSort_breaksTiesByIdDescending() {
        val a = item(10, "A", 1.0, dateMillis = now)
        val b = item(11, "B", 1.0, dateMillis = now)
        val result = listOf(a, b).applyFilter(TransactionFilter(sort = SortOrder.NEWEST), now)
        assertEquals(11L, result.first().id)
    }

    @Test
    fun query_matchesCategoryTextCaseInsensitively() {
        val result = items.applyFilter(TransactionFilter(query = "bills"), now)
        assertEquals(listOf("Rent"), result.map { it.title })
    }

    @Test
    fun thisWeekRange_excludesItemsOlderThanSevenDays() {
        val result = items.applyFilter(TransactionFilter(dateRange = DateRange.THIS_WEEK), now)
        assertTrue(result.none { it.title == "Old Trip" })
        assertTrue(result.any { it.title == "Coffee" })
    }

    @Test
    fun groupForDisplay_returnsEmptyForEmptyList() {
        assertTrue(emptyList<TransactionItem>().groupForDisplay(SortOrder.NEWEST, now).isEmpty())
    }

    @Test
    fun groupForDisplay_usesASingleBucketForAmountSorts() {
        val groups = items.groupForDisplay(SortOrder.HIGHEST, now)
        assertEquals(1, groups.size)
        assertEquals("All results", groups.first().label)
    }

    @Test
    fun groupForDisplay_labelsTodayAndYesterday() {
        val sorted = items.applyFilter(TransactionFilter(sort = SortOrder.NEWEST), now)
        val labels = sorted.groupForDisplay(SortOrder.NEWEST, now).map { it.label }
        assertTrue(labels.contains("Today"))
        assertTrue(labels.contains("Yesterday"))
    }

    @Test
    fun groupForDisplay_putsUndatedItemsInNoDateGroup() {
        val withUndated = items + item(99, "No date item", 5.0, dateMillis = null)
        val groups = withUndated.groupForDisplay(SortOrder.NEWEST, now)
        assertTrue(groups.any { it.label == "No date" })
    }

    @Test
    fun groupTotal_sumsSignedAmountsWithinGroup() {
        val sameDay = listOf(
            item(1, "Pay", 100.0, TransactionType.INCOME, dateMillis = now),
            item(2, "Buy", 30.0, TransactionType.EXPENSE, dateMillis = now)
        )
        val group = sameDay.groupForDisplay(SortOrder.NEWEST, now).first()
        assertEquals(70.0, group.total, 0.001) // +100 income, -30 expense
    }
}
