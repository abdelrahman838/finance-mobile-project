package com.example.mobilefinance.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ProfileDto(
    val id: String,
    val name: String,
    val email: String,
    @SerialName("created_at")
    val createdAt: String? = null
)

@Serializable
data class TransactionDto(
    @SerialName("transaction_id")
    val transactionId: Long = 0L,
    @SerialName("user_id")
    val userId: String,
    @SerialName("goal_id")
    val goalId: Long? = null,
    val type: String,
    val amount: Double,
    val category: String,
    val title: String,
    val description: String = "",
    val date: String,
    val time: String,
    @SerialName("created_at")
    val createdAt: String? = null
)

@Serializable
data class TransactionInsertDto(
    @SerialName("user_id")
    val userId: String,
    @SerialName("goal_id")
    val goalId: Long? = null,
    val type: String,
    val amount: Double,
    val category: String,
    val title: String,
    val description: String = "",
    val date: String,
    val time: String
)

@Serializable
data class TransactionUpdateDto(
    val type: String,
    val amount: Double,
    val category: String,
    val title: String,
    val description: String = "",
    val date: String,
    val time: String
)

@Serializable
data class GoalDto(
    @SerialName("goal_id")
    val goalId: Long = 0L,
    @SerialName("user_id")
    val userId: String,
    val title: String,
    val description: String = "",
    @SerialName("target_amount")
    val targetAmount: Double,
    @SerialName("current_amount")
    val currentAmount: Double = 0.0,
    val deadline: String? = null,
    val icon: String? = null,
    val color: String? = null,
    val category: String? = null,
    @SerialName("created_at")
    val createdAt: String? = null,
    @SerialName("updated_at")
    val updatedAt: String? = null
) {
    val isTargetExceeded: Boolean
        get() = currentAmount > targetAmount

    val excessAmount: Double
        get() = (currentAmount - targetAmount).coerceAtLeast(0.0)
}

@Serializable
data class GoalInsertDto(
    @SerialName("user_id")
    val userId: String,
    val title: String,
    val description: String = "",
    @SerialName("target_amount")
    val targetAmount: Double,
    val deadline: String? = null,
    val icon: String? = null,
    val color: String? = null,
    val category: String? = null
)

@Serializable
data class GoalUpdateDto(
    val title: String,
    val description: String = "",
    @SerialName("target_amount")
    val targetAmount: Double,
    val deadline: String? = null,
    val icon: String? = null,
    val color: String? = null,
    val category: String? = null
)

@Serializable
data class ContributeGoalParams(
    @SerialName("p_goal_id")
    val goalId: Long,
    @SerialName("p_amount")
    val amount: Double,
    @SerialName("p_date")
    val date: String? = null,
    @SerialName("p_time")
    val time: String? = null
)

@Serializable
data class WithdrawGoalParams(
    @SerialName("p_goal_id")
    val goalId: Long,
    @SerialName("p_amount")
    val amount: Double,
    @SerialName("p_date")
    val date: String? = null,
    @SerialName("p_time")
    val time: String? = null
)

@Serializable
data class DeleteGoalParams(
    @SerialName("p_goal_id")
    val goalId: Long,
    @SerialName("p_date")
    val date: String? = null,
    @SerialName("p_time")
    val time: String? = null
)
