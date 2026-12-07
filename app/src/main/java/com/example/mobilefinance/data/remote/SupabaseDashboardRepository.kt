package com.example.mobilefinance.data.remote

import com.example.mobilefinance.data.model.TransactionItem
import com.example.mobilefinance.data.model.TransactionType
import com.example.mobilefinance.ui.screens.dashboard.DashboardRepository
import com.example.mobilefinance.ui.screens.dashboard.DashboardTransaction
import com.example.mobilefinance.ui.screens.dashboard.DashboardTransactionKind
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map

class SupabaseDashboardRepository(
    private val transactionRepository: SupabaseTransactionRepository,
    private val authRepository: SupabaseAuthRepository
) : DashboardRepository {

    private val userNameState = MutableStateFlow("")

    override fun observeUserName(): Flow<String> = userNameState.asStateFlow()

    override fun observeTransactions(): Flow<List<DashboardTransaction>> =
        transactionRepository.observeTransactionsForCurrentUser().map { items ->
            items.mapNotNull { it.toDashboardTransaction() }
        }

    suspend fun refresh() {
        val profile = runCatching { authRepository.getCurrentProfile() }.getOrNull()
        if (profile != null) {
            userNameState.value = profile.name
        }
        runCatching { transactionRepository.refresh() }
    }

    private fun TransactionItem.toDashboardTransaction(): DashboardTransaction? {
        val millis = dateMillis ?: return null
        return DashboardTransaction(
            id = id,
            title = title,
            category = category,
            amount = amount,
            kind = if (type == TransactionType.INCOME) DashboardTransactionKind.INCOME else DashboardTransactionKind.EXPENSE,
            timestampMillis = millis
        )
    }
}
