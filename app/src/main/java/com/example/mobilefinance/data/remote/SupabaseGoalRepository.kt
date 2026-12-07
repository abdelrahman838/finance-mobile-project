package com.example.mobilefinance.data.remote

import com.example.mobilefinance.data.remote.dto.GoalDto
import com.example.mobilefinance.data.remote.dto.GoalInsertDto
import com.example.mobilefinance.data.remote.dto.GoalUpdateDto
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

class SupabaseGoalRepository(
    private val client: SupabaseClient = SupabaseClientProvider.client,
    private val transactionRepository: SupabaseTransactionRepository? = null
) {

    private val goalsState = MutableStateFlow<List<GoalDto>>(emptyList())

    fun observeGoals(): Flow<List<GoalDto>> = goalsState.asStateFlow()

    suspend fun refresh(): List<GoalDto> {
        val uid = client.auth.currentUserOrNull()?.id ?: run {
            goalsState.value = emptyList()
            return emptyList()
        }
        val rows = client.postgrest["goals"]
            .select {
                filter { eq("user_id", uid) }
                order("created_at", Order.DESCENDING)
            }
            .decodeList<GoalDto>()
        goalsState.value = rows
        return rows
    }

    suspend fun createGoal(
        title: String,
        targetAmount: Double,
        description: String = "",
        deadline: String? = null,
        icon: String? = null,
        color: String? = null,
        category: String? = null
    ): GoalDto {
        val uid = client.auth.currentUserOrNull()?.id
            ?: error("User must be logged in to create a goal.")
        val created = client.postgrest["goals"]
            .insert(
                GoalInsertDto(
                    userId = uid,
                    title = title.trim(),
                    description = description.trim(),
                    targetAmount = targetAmount,
                    deadline = deadline,
                    icon = icon,
                    color = color,
                    category = category
                )
            ) {
                select()
            }
            .decodeSingle<GoalDto>()
        refresh()
        return created
    }

    suspend fun updateGoal(
        goalId: Long,
        title: String,
        targetAmount: Double,
        description: String = "",
        deadline: String? = null,
        icon: String? = null,
        color: String? = null,
        category: String? = null
    ): GoalDto {
        val updated = client.postgrest["goals"]
            .update(
                GoalUpdateDto(
                    title = title.trim(),
                    description = description.trim(),
                    targetAmount = targetAmount,
                    deadline = deadline,
                    icon = icon,
                    color = color,
                    category = category
                )
            ) {
                filter { eq("goal_id", goalId) }
                select()
            }
            .decodeSingle<GoalDto>()
        refresh()
        return updated
    }

    /**
     * Atomically contributes [amount] from main balance to [goalId].
     * Fails with an error containing "INSUFFICIENT_BALANCE" if main balance is too low.
     * Exceeding target_amount is allowed.
     */
    suspend fun contributeToGoal(
        goalId: Long,
        amount: Double,
        date: String? = null,
        time: String? = null
    ): GoalDto {
        val updated = client.postgrest
            .rpc(
                function = "contribute_to_goal",
                parameters = buildJsonObject {
                    put("p_goal_id", goalId)
                    put("p_amount", amount)
                    if (!date.isNullOrBlank()) put("p_date", date)
                    if (!time.isNullOrBlank()) put("p_time", time)
                }
            )
            .decodeSingle<GoalDto>()
        refresh()
        transactionRepository?.refresh()
        return updated
    }

    /**
     * Atomically withdraws [amount] from [goalId] back to main balance.
     */
    suspend fun withdrawFromGoal(
        goalId: Long,
        amount: Double,
        date: String? = null,
        time: String? = null
    ): GoalDto {
        val updated = client.postgrest
            .rpc(
                function = "withdraw_from_goal",
                parameters = buildJsonObject {
                    put("p_goal_id", goalId)
                    put("p_amount", amount)
                    if (!date.isNullOrBlank()) put("p_date", date)
                    if (!time.isNullOrBlank()) put("p_time", time)
                }
            )
            .decodeSingle<GoalDto>()
        refresh()
        transactionRepository?.refresh()
        return updated
    }

    /**
     * Atomically deletes [goalId] and refunds any saved money back to main balance
     * via an INCOME transaction. Returns the refunded amount.
     */
    suspend fun deleteGoalWithRefund(
        goalId: Long,
        date: String? = null,
        time: String? = null
    ): Double {
        val refunded = client.postgrest
            .rpc(
                function = "delete_goal_with_refund",
                parameters = buildJsonObject {
                    put("p_goal_id", goalId)
                    if (!date.isNullOrBlank()) put("p_date", date)
                    if (!time.isNullOrBlank()) put("p_time", time)
                }
            )
            .decodeAs<Double>()
        refresh()
        transactionRepository?.refresh()
        return refunded
    }
}
