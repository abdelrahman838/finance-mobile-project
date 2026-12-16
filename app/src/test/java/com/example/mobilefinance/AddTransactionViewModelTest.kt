package com.example.mobilefinance

import androidx.lifecycle.SavedStateHandle
import com.example.mobilefinance.data.local.dao.TransactionDao
import com.example.mobilefinance.data.local.entity.Transaction
import com.example.mobilefinance.data.local.entity.TransactionCategory as EntityCategory
import com.example.mobilefinance.data.local.entity.TransactionType as EntityType
import com.example.mobilefinance.data.remote.SupabaseTransactionRepository
import com.example.mobilefinance.data.remote.dto.TransactionDto
import com.example.mobilefinance.ui.screens.addTransaction.AddTransactionViewModel
import com.example.mobilefinance.ui.screens.addTransaction.TransactionCategory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mock
import org.mockito.junit.MockitoJUnitRunner
import org.mockito.kotlin.any
import org.mockito.kotlin.anyOrNull
import org.mockito.kotlin.argumentCaptor
import org.mockito.kotlin.eq
import org.mockito.kotlin.verify
import org.mockito.kotlin.verifyNoInteractions
import org.mockito.kotlin.whenever

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(MockitoJUnitRunner::class)
class AddTransactionViewModelTest {

    @Mock
    private lateinit var transactionDao: TransactionDao

    @Mock
    private lateinit var supabaseRepository: SupabaseTransactionRepository

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun init_readsUserIdFromSavedStateHandleAndInitializesDateTime() {
        val viewModel = AddTransactionViewModel(
            savedStateHandle = SavedStateHandle(mapOf("userId" to 7L)),
            transactionDao = transactionDao
        )

        val state = viewModel.uiState.value
        assertEquals(7L, state.userId)
        assertTrue(state.rawDate.isNotEmpty())
        assertTrue(state.rawTime.isNotEmpty())
        assertTrue(state.dateTime.isNotEmpty())
    }

    @Test
    fun onAmountChange_acceptsValidNumbersAndRejectsInvalidInput() {
        val viewModel = AddTransactionViewModel(supabaseRepository = supabaseRepository)

        viewModel.onAmountChange("42.50")
        assertEquals("42.50", viewModel.uiState.value.amount)

        viewModel.onAmountChange("abc")
        assertEquals("42.50", viewModel.uiState.value.amount)

        viewModel.onAmountChange("12.3.4")
        assertEquals("42.50", viewModel.uiState.value.amount)
    }

    @Test
    fun saveTransaction_withInvalidInputs_setsErrorsAndNeverCallsDependencies() = runTest(testDispatcher) {
        val viewModel = AddTransactionViewModel(
            transactionDao = transactionDao,
            supabaseRepository = supabaseRepository
        )
        viewModel.onMerchantChange("   ")
        viewModel.onAmountChange("0")

        viewModel.saveTransaction()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals("Enter an amount greater than 0", state.amountError)
        assertEquals("Merchant / Title cannot be empty", state.merchantError)
        assertFalse(state.isSaved)
        verifyNoInteractions(supabaseRepository, transactionDao)
    }

    @Test
    fun saveTransaction_withSupabaseRepository_insertsTrimmedValuesAndMarksSaved() = runTest(testDispatcher) {
        whenever(
            supabaseRepository.insertTransaction(
                type = any(),
                amount = any(),
                category = any(),
                title = any(),
                description = any(),
                date = any(),
                time = any(),
                goalId = anyOrNull()
            )
        ).thenReturn(
            TransactionDto(
                transactionId = 10L,
                userId = "user-1",
                type = "EXPENSE",
                amount = 84.20,
                category = "FOOD",
                title = "Whole Foods",
                description = "Groceries",
                date = "2026-10-23",
                time = "14:40"
            )
        )

        val viewModel = AddTransactionViewModel(supabaseRepository = supabaseRepository)
        viewModel.onMerchantChange("  Whole Foods  ")
        viewModel.onAmountChange("84.20")
        viewModel.onTypeChanged(isExpense = true)
        viewModel.onCategorySelected(TransactionCategory.FOOD)
        viewModel.onDescriptionChange("  Groceries  ")

        viewModel.saveTransaction()
        advanceUntilIdle()

        verify(supabaseRepository).insertTransaction(
            type = eq("EXPENSE"),
            amount = eq(84.20),
            category = eq("FOOD"),
            title = eq("Whole Foods"),
            description = eq("Groceries"),
            date = any(),
            time = any(),
            goalId = eq(null)
        )
        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertTrue(state.isSaved)
        assertNull(state.formError)

        viewModel.onSaveHandled()
        assertFalse(viewModel.uiState.value.isSaved)
    }

    @Test
    fun saveTransaction_whenSupabaseThrows_setsFormErrorAndDoesNotMarkSaved() = runTest(testDispatcher) {
        whenever(
            supabaseRepository.insertTransaction(
                type = any(),
                amount = any(),
                category = any(),
                title = any(),
                description = any(),
                date = any(),
                time = any(),
                goalId = anyOrNull()
            )
        ).thenThrow(RuntimeException("Supabase insert failed"))

        val viewModel = AddTransactionViewModel(supabaseRepository = supabaseRepository)
        viewModel.onMerchantChange("Coffee Shop")
        viewModel.onAmountChange("6.50")

        viewModel.saveTransaction()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertFalse(state.isSaved)
        assertEquals("Supabase insert failed", state.formError)
    }

    @Test
    fun saveTransaction_withRoomDaoFallback_insertsMappedEntity() = runTest(testDispatcher) {
        whenever(transactionDao.insertTransaction(any())).thenReturn(1L)

        val viewModel = AddTransactionViewModel(
            savedStateHandle = SavedStateHandle(mapOf("userId" to 5L)),
            transactionDao = transactionDao
        )
        viewModel.onMerchantChange("  Salary  ")
        viewModel.onAmountChange("3200.00")
        viewModel.onTypeChanged(isExpense = false)
        viewModel.onCategorySelected(TransactionCategory.MORE)
        viewModel.onDescriptionChange("  October paycheck  ")

        viewModel.saveTransaction()
        advanceUntilIdle()

        val captor = argumentCaptor<Transaction>()
        verify(transactionDao).insertTransaction(captor.capture())

        val inserted = captor.firstValue
        assertEquals(5L, inserted.userId)
        assertEquals(EntityType.INCOME, inserted.type)
        assertEquals(3200.00, inserted.amount, 0.001)
        assertEquals(EntityCategory.MORE, inserted.category)
        assertEquals("Salary", inserted.title)
        assertEquals("October paycheck", inserted.description)
        assertTrue(viewModel.uiState.value.isSaved)
    }

    @Test
    fun saveTransaction_whenRoomDaoThrows_setsFormError() = runTest(testDispatcher) {
        whenever(transactionDao.insertTransaction(any())).thenThrow(RuntimeException("Disk full"))

        val viewModel = AddTransactionViewModel(transactionDao = transactionDao)
        viewModel.onMerchantChange("Uber")
        viewModel.onAmountChange("18.50")

        viewModel.saveTransaction()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertFalse(state.isSaved)
        assertEquals("Disk full", state.formError)
    }
}
