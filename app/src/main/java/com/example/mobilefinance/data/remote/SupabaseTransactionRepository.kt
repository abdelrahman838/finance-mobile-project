package com.example.mobilefinance.data.remote

import com.example.mobilefinance.data.mapper.RoomTransactionMapper
import com.example.mobilefinance.data.model.TransactionItem
import com.example.mobilefinance.data.model.TransactionType
import com.example.mobilefinance.data.remote.dto.TransactionDto
import com.example.mobilefinance.data.remote.dto.TransactionInsertDto
import com.example.mobilefinance.data.remote.dto.TransactionUpdateDto
import com.example.mobilefinance.data.repository.TransactionRepository
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlin.math.abs

open class SupabaseTransactionRepository(
    clientProvider: () -> SupabaseClient = { SupabaseClientProvider.client }
) : TransactionRepository {
    constructor(client: SupabaseClient) : this({ client })

    private val client: SupabaseClient by lazy(clientProvider)

    protected val transactionsState = MutableStateFlow<List<TransactionDto>>(emptyList())

    override fun observeTransactions(): Flow<List<TransactionItem>> =
        transactionsState.map { list -> list.map { it.toTransactionItem() } }

    override fun observeTransactionsForUser(userId: Int): Flow<List<TransactionItem>> =
        observeTransactions()

    open fun observeTransactionsForCurrentUser(): Flow<List<TransactionItem>> =
        observeTransactions()

    open suspend fun refresh(): List<TransactionDto> {
        val uid = client.auth.currentUserOrNull()?.id ?: run {
            transactionsState.value = emptyList()
            return emptyList()
        }
        val rows = client.postgrest["transactions"]
            .select {
                filter { eq("user_id", uid) }
                order("date", Order.DESCENDING)
                order("time", Order.DESCENDING)
                order("transaction_id", Order.DESCENDING)
            }
            .decodeList<TransactionDto>()
        transactionsState.value = rows
        return rows
    }

    open suspend fun getTransactionById(transactionId: Long): TransactionDto? {
        return client.postgrest["transactions"]
            .select {
                filter { eq("transaction_id", transactionId) }
                limit(1)
            }
            .decodeList<TransactionDto>()
            .firstOrNull()
    }

    open suspend fun insertTransaction(
        type: String,
        amount: Double,
        category: String,
        title: String,
        description: String,
        date: String,
        time: String,
        goalId: Long? = null
    ): TransactionDto {
        val uid = client.auth.currentUserOrNull()?.id
            ?: error("User must be logged in to add a transaction.")
        val created = client.postgrest["transactions"]
            .insert(
                TransactionInsertDto(
                    userId = uid,
                    goalId = goalId,
                    type = type,
                    amount = amount,
                    category = category,
                    title = title,
                    description = description,
                    date = date,
                    time = time
                )
            ) {
                select()
            }
            .decodeSingle<TransactionDto>()
        refresh()
        return created
    }

    open suspend fun updateTransaction(
        transactionId: Long,
        type: String,
        amount: Double,
        category: String,
        title: String,
        description: String,
        date: String,
        time: String
    ): TransactionDto {
        val updated = client.postgrest["transactions"]
            .update(
                TransactionUpdateDto(
                    type = type,
                    amount = amount,
                    category = category,
                    title = title,
                    description = description,
                    date = date,
                    time = time
                )
            ) {
                filter { eq("transaction_id", transactionId) }
                select()
            }
            .decodeSingle<TransactionDto>()
        refresh()
        return updated
    }

    open suspend fun deleteTransaction(transactionId: Long) {
        client.postgrest["transactions"]
            .delete {
                filter { eq("transaction_id", transactionId) }
            }
        refresh()
    }

    open suspend fun getUserBalance(): Double {
        return client.postgrest.rpc("get_user_balance").decodeAs<Double>()
    }

    private fun TransactionDto.toTransactionItem(): TransactionItem = TransactionItem(
        id = transactionId,
        title = title.ifBlank { description.ifBlank { "Untitled" } },
        amount = abs(amount),
        type = if (type.equals("INCOME", ignoreCase = true)) TransactionType.INCOME else TransactionType.EXPENSE,
        category = category.toDisplayCategory(),
        note = description,
        dateMillis = RoomTransactionMapper.parseDateTime(date, time)
    )

    private fun String.toDisplayCategory(): String = when (uppercase()) {
        "FOOD" -> "Food"
        "TRANSPORT" -> "Transport"
        "BILLS" -> "Bills"
        "SHOPPING" -> "Shopping"
        "FUN" -> "Fun"
        "HEALTH" -> "Health"
        "TRAVEL" -> "Travel"
        "GOALS" -> "Goals"
        "MORE" -> "More"
        else -> replaceFirstChar { it.uppercase() }
    }
}
