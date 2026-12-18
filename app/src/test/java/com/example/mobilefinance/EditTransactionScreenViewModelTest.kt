package com.example.mobilefinance

import androidx.lifecycle.SavedStateHandle
import com.example.mobilefinance.data.local.dao.TransactionDao
import com.example.mobilefinance.data.local.entity.Transaction
import com.example.mobilefinance.data.local.entity.TransactionCategory as EntityCategory
import com.example.mobilefinance.data.local.entity.TransactionType as EntityType
import com.example.mobilefinance.data.remote.SupabaseTransactionRepository
import com.example.mobilefinance.data.remote.dto.TransactionDto
import com.example.mobilefinance.ui.screens.editTransaction.EditTransactionScreenViewModel
import com.example.mobilefinance.ui.screens.editTransaction.TransactionCategory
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
import org.mockito.kotlin.argumentCaptor
import org.mockito.kotlin.eq
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(MockitoJUnitRunner::class)
class EditTransactionScreenViewModelTest {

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

    private fun sampleDto(id: Long = 42L) = TransactionDto(
        transactionId = id,
        userId = "user-1",
        type = "EXPENSE",
        amount = 84.20,
        category = "FOOD",
        title = "Whole Foods Market",
        description = "Weekly groceries",
        date = "2026-10-23",
        time = "14:40"
    )

    @Test
    fun init_withTransactionIdAndSupabaseRepo_loadsTransactionIntoUiState() = runTest(testDispatcher) {
        whenever(supabaseRepository.getTransactionById(42L)).thenReturn(sampleDto(42L))

        val viewModel = EditTransactionScreenViewModel(
            savedStateHandle = SavedStateHandle(mapOf("transactionId" to 42L)),
            supabaseRepository = supabaseRepository
        )
        advanceUntilIdle()

        verify(supabaseRepository).getTransactionById(42L)
        val state = viewModel.uiState.value
        assertEquals(42L, state.transactionId)
        assertEquals("Whole Foods Market", state.merchantName)
        assertEquals("84.20", state.amount)
        assertTrue(state.isExpense)
        assertEquals(TransactionCategory.FOOD, state.selectedCategory)
        assertEquals("Weekly groceries", state.description)
        assertEquals("2026-10-23", state.rawDate)
        assertEquals("14:40", state.rawTime)
        assertFalse(state.isLoading)
        assertNull(state.formError)
    }

    @Test
    fun loadTransactionById_whenNotFound_setsFormError() = runTest(testDispatcher) {
        whenever(supabaseRepository.getTransactionById(99L)).thenReturn(null)

        val viewModel = EditTransactionScreenViewModel(
            savedStateHandle = SavedStateHandle(mapOf("transactionId" to 99L)),
            supabaseRepository = supabaseRepository
        )
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertEquals("Transaction not found", state.formError)
    }

    @Test
    fun updateTransaction_withInvalidInputs_setsErrorsAndNeverCallsUpdate() = runTest(testDispatcher) {
        whenever(supabaseRepository.getTransactionById(42L)).thenReturn(sampleDto(42L))

        val viewModel = EditTransactionScreenViewModel(
            savedStateHandle = SavedStateHandle(mapOf("transactionId" to 42L)),
            supabaseRepository = supabaseRepository
        )
        advanceUntilIdle()

        viewModel.onMerchantChange("  ")
        viewModel.onAmountChange("")
        viewModel.updateTransaction()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals("Enter an amount", state.amountError)
        assertEquals("Merchant name cannot be empty", state.merchantError)
        assertFalse(state.isUpdated)
        verify(supabaseRepository, never()).updateTransaction(
            any(), any(), any(), any(), any(), any(), any(), any()
        )
    }

    @Test
    fun updateTransaction_withSupabaseRepository_updatesFieldsAndMarksUpdated() = runTest(testDispatcher) {
        whenever(supabaseRepository.getTransactionById(42L)).thenReturn(sampleDto(42L))
        whenever(
            supabaseRepository.updateTransaction(
                transactionId = any(),
                type = any(),
                amount = any(),
                category = any(),
                title = any(),
                description = any(),
                date = any(),
                time = any()
            )
        ).thenReturn(sampleDto(42L).copy(amount = 95.00, title = "Trader Joe's"))

        val viewModel = EditTransactionScreenViewModel(
            savedStateHandle = SavedStateHandle(mapOf("transactionId" to 42L)),
            supabaseRepository = supabaseRepository
        )
        advanceUntilIdle()

        viewModel.onMerchantChange("  Trader Joe's  ")
        viewModel.onAmountChange("95.00")
        viewModel.onCategorySelected(TransactionCategory.SHOPPING)
        viewModel.onDescriptionChange("  Updated note  ")

        viewModel.updateTransaction()
        advanceUntilIdle()

        verify(supabaseRepository).updateTransaction(
            transactionId = eq(42L),
            type = eq("EXPENSE"),
            amount = eq(95.00),
            category = eq("SHOPPING"),
            title = eq("Trader Joe's"),
            description = eq("Updated note"),
            date = eq("2026-10-23"),
            time = eq("14:40")
        )
        assertTrue(viewModel.uiState.value.isUpdated)
        assertFalse(viewModel.uiState.value.isLoading)

        viewModel.onUpdateHandled()
        assertFalse(viewModel.uiState.value.isUpdated)
    }

    @Test
    fun updateTransaction_whenSupabaseThrows_setsFormError() = runTest(testDispatcher) {
        whenever(supabaseRepository.getTransactionById(42L)).thenReturn(sampleDto(42L))
        whenever(
            supabaseRepository.updateTransaction(
                any(), any(), any(), any(), any(), any(), any(), any()
            )
        ).thenThrow(RuntimeException("Update rejected"))

        val viewModel = EditTransactionScreenViewModel(
            savedStateHandle = SavedStateHandle(mapOf("transactionId" to 42L)),
            supabaseRepository = supabaseRepository
        )
        advanceUntilIdle()

        viewModel.updateTransaction()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertFalse(state.isUpdated)
        assertEquals("Update rejected", state.formError)
    }

    @Test
    fun deleteTransaction_withSupabaseRepository_deletesAndMarksDeleted() = runTest(testDispatcher) {
        whenever(supabaseRepository.getTransactionById(42L)).thenReturn(sampleDto(42L))

        val viewModel = EditTransactionScreenViewModel(
            savedStateHandle = SavedStateHandle(mapOf("transactionId" to 42L)),
            supabaseRepository = supabaseRepository
        )
        advanceUntilIdle()

        viewModel.onShowDeleteConfirmation()
        assertTrue(viewModel.uiState.value.showDeleteConfirmation)

        viewModel.deleteTransaction()
        advanceUntilIdle()

        verify(supabaseRepository).deleteTransaction(42L)
        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertFalse(state.showDeleteConfirmation)
        assertTrue(state.isDeleted)

        viewModel.onDeleteHandled()
        assertFalse(viewModel.uiState.value.isDeleted)
    }

    @Test
    fun loadUpdateAndDelete_withRoomDaoFallback_callsDaoMethodsCorrectly() = runTest(testDispatcher) {
        val roomTx = Transaction(
            transactionId = 15L,
            userId = 2L,
            type = EntityType.EXPENSE,
            amount = 50.0,
            category = EntityCategory.BILLS,
            title = "Internet Bill",
            description = "Monthly",
            date = "2026-10-20",
            time = "10:00"
        )
        whenever(transactionDao.getTransactionById(15L)).thenReturn(roomTx)

        val viewModel = EditTransactionScreenViewModel(
            savedStateHandle = SavedStateHandle(mapOf("transactionId" to 15L)),
            transactionDao = transactionDao
        )
        advanceUntilIdle()

        assertEquals("Internet Bill", viewModel.uiState.value.merchantName)
        assertEquals(TransactionCategory.BILLS, viewModel.uiState.value.selectedCategory)

        // Update via Room DAO
        viewModel.onAmountChange("60.00")
        viewModel.updateTransaction()
        advanceUntilIdle()

        val updateCaptor = argumentCaptor<Transaction>()
        verify(transactionDao).updateTransaction(updateCaptor.capture())
        assertEquals(15L, updateCaptor.firstValue.transactionId)
        assertEquals(60.0, updateCaptor.firstValue.amount, 0.001)
        assertTrue(viewModel.uiState.value.isUpdated)

        // Delete via Room DAO
        viewModel.deleteTransaction()
        advanceUntilIdle()

        verify(transactionDao).deleteTransaction(roomTx)
        assertTrue(viewModel.uiState.value.isDeleted)
    }

    @Test
    fun goalLinkedTransaction_isReadOnly_updateAndDeleteDoNothing() = runTest(testDispatcher) {
        val goalRow = sampleDto(7L).copy(goalId = 3L, category = "GOALS", title = "Goal Contribution")
        whenever(supabaseRepository.getTransactionById(7L)).thenReturn(goalRow)

        val viewModel = EditTransactionScreenViewModel(
            savedStateHandle = SavedStateHandle(mapOf("transactionId" to 7L)),
            supabaseRepository = supabaseRepository
        )
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.isGoalTransfer)

        viewModel.updateTransaction()
        viewModel.deleteTransaction()
        advanceUntilIdle()

        verify(supabaseRepository, never()).updateTransaction(
            any(), any(), any(), any(), any(), any(), any(), any()
        )
        verify(supabaseRepository, never()).deleteTransaction(any())
        assertFalse(viewModel.uiState.value.isUpdated)
        assertFalse(viewModel.uiState.value.isDeleted)
    }

    @Test
    fun plainTransaction_isNotGoalTransfer() = runTest(testDispatcher) {
        whenever(supabaseRepository.getTransactionById(42L)).thenReturn(sampleDto(42L))

        val viewModel = EditTransactionScreenViewModel(
            savedStateHandle = SavedStateHandle(mapOf("transactionId" to 42L)),
            supabaseRepository = supabaseRepository
        )
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isGoalTransfer)
    }
}
