package com.example.mobilefinance.agent.tools

import com.example.mobilefinance.agent.tools.ToolArgs.money
import com.example.mobilefinance.agent.tools.ToolArgs.optDate
import com.example.mobilefinance.agent.tools.ToolArgs.optDouble
import com.example.mobilefinance.agent.tools.ToolArgs.optString
import com.example.mobilefinance.agent.tools.ToolArgs.prop
import com.example.mobilefinance.agent.tools.ToolArgs.requireLong
import com.example.mobilefinance.agent.tools.ToolArgs.requirePositiveAmount
import com.example.mobilefinance.agent.tools.ToolArgs.requireString
import com.example.mobilefinance.agent.tools.ToolArgs.schema
import com.example.mobilefinance.data.remote.SupabaseGoalRepository
import com.example.mobilefinance.data.remote.dto.GoalDto
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray

fun goalTools(repository: SupabaseGoalRepository): List<AgentTool> = listOf(
    ListGoalsTool(repository),
    CreateGoalTool(repository),
    UpdateGoalTool(repository),
    ContributeToGoalTool(repository),
    WithdrawFromGoalTool(repository),
    DeleteGoalTool(repository)
)

internal fun GoalDto.toToolJson(): JsonObject = buildJsonObject {
    put("goal_id", goalId)
    put("title", title)
    if (description.isNotBlank()) put("description", description)
    put("target_amount", targetAmount)
    put("current_amount", currentAmount)
    put("remaining", (targetAmount - currentAmount).coerceAtLeast(0.0))
    if (deadline != null) put("deadline", deadline)
    if (category != null) put("category", category)
}

private suspend fun SupabaseGoalRepository.findGoal(args: JsonObject): GoalDto {
    val id = args.requireLong("goal_id")
    return refresh().firstOrNull { it.goalId == id } ?: throw ToolArgumentException("No goal with id $id.")
}

private class ListGoalsTool(private val repo: SupabaseGoalRepository) : AgentTool {
    override val name = "list_goals"
    override val description = "List the user's savings goals with their ids, targets and saved amounts."
    override val parameters = schema { }
    override val requiresConfirmation = false
    override suspend fun describe(args: JsonObject) = "List goals"
    override suspend fun execute(args: JsonObject): JsonObject {
        val goals = repo.refresh()
        return buildJsonObject {
            putJsonArray("goals") { goals.forEach { add(it.toToolJson()) } }
        }
    }
}

private class CreateGoalTool(private val repo: SupabaseGoalRepository) : AgentTool {
    override val name = "create_goal"
    override val description = "Create a new savings goal. It starts with 0 saved."
    override val parameters = schema(required = listOf("title", "target_amount")) {
        prop("title", "string", "Goal name, e.g. 'New laptop'.")
        prop("target_amount", "number", "Positive amount to save.")
        prop("description", "string", "Optional note.")
        prop("deadline", "string", "Optional target date, YYYY-MM-DD.")
        prop("category", "string", "Optional free-text goal category, e.g. 'Tech' or 'Travel'.")
    }
    override val requiresConfirmation = true

    override suspend fun describe(args: JsonObject): String {
        val deadline = args.optDate("deadline")?.let { " by $it" }.orEmpty()
        return "Create goal \"${args.requireString("title")}\": target ${money(args.requirePositiveAmount("target_amount"))}$deadline"
    }

    override suspend fun execute(args: JsonObject): JsonObject {
        val created = repo.createGoal(
            title = args.requireString("title"),
            targetAmount = args.requirePositiveAmount("target_amount"),
            description = args.optString("description").orEmpty(),
            deadline = args.optDate("deadline"),
            category = args.optString("category")
        )
        return buildJsonObject {
            put("status", "created")
            put("goal", created.toToolJson())
        }
    }
}

private class UpdateGoalTool(private val repo: SupabaseGoalRepository) : AgentTool {
    override val name = "update_goal"
    override val description =
        "Change a goal's details (not its saved money). Only pass fields to change. Use contribute_to_goal / withdraw_from_goal to move money."
    override val parameters = schema(required = listOf("goal_id")) {
        prop("goal_id", "integer", "Id from list_goals.")
        prop("title", "string", "New name.")
        prop("target_amount", "number", "New positive target.")
        prop("description", "string", "New note.")
        prop("deadline", "string", "New deadline, YYYY-MM-DD.")
        prop("category", "string", "New category.")
    }
    override val requiresConfirmation = true

    private suspend fun merged(args: JsonObject): Pair<GoalDto, GoalDto> {
        val existing = repo.findGoal(args)
        val updated = existing.copy(
            title = args.optString("title") ?: existing.title,
            targetAmount = args.optDouble("target_amount")?.let { ToolArgs.positive("target_amount", it) }
                ?: existing.targetAmount,
            description = args.optString("description") ?: existing.description,
            deadline = args.optDate("deadline") ?: existing.deadline,
            category = args.optString("category") ?: existing.category
        )
        if (updated == existing) throw ToolArgumentException("No changes were given for goal ${existing.goalId}.")
        return existing to updated
    }

    override suspend fun describe(args: JsonObject): String {
        val (before, after) = merged(args)
        val changes = buildList {
            if (before.title != after.title) add("name \"${before.title}\" → \"${after.title}\"")
            if (before.targetAmount != after.targetAmount) add("target ${money(before.targetAmount)} → ${money(after.targetAmount)}")
            if (before.description != after.description) add("note → \"${after.description}\"")
            if (before.deadline != after.deadline) add("deadline → ${after.deadline}")
            if (before.category != after.category) add("category → ${after.category}")
        }
        return "Update goal \"${before.title}\": ${changes.joinToString(", ")}"
    }

    override suspend fun execute(args: JsonObject): JsonObject {
        val (_, g) = merged(args)
        val saved = repo.updateGoal(g.goalId, g.title, g.targetAmount, g.description, g.deadline, g.icon, g.color, g.category)
        return buildJsonObject {
            put("status", "updated")
            put("goal", saved.toToolJson())
        }
    }
}

private class ContributeToGoalTool(private val repo: SupabaseGoalRepository) : AgentTool {
    override val name = "contribute_to_goal"
    override val description =
        "Move money from the main balance into a goal. Fails if the balance is too low. Saving past the target is allowed."
    override val parameters = schema(required = listOf("goal_id", "amount")) {
        prop("goal_id", "integer", "Id from list_goals.")
        prop("amount", "number", "Positive amount to move into the goal.")
    }
    override val requiresConfirmation = true

    override suspend fun describe(args: JsonObject): String {
        val goal = repo.findGoal(args)
        val amount = args.requirePositiveAmount("amount")
        return "Move ${money(amount)} from balance into \"${goal.title}\" (${money(goal.currentAmount)} → ${money(goal.currentAmount + amount)} of ${money(goal.targetAmount)})"
    }

    override suspend fun execute(args: JsonObject): JsonObject {
        val goal = repo.findGoal(args)
        val updated = repo.contributeToGoal(goal.goalId, args.requirePositiveAmount("amount"))
        return buildJsonObject {
            put("status", "contributed")
            put("goal", updated.toToolJson())
        }
    }
}

private class WithdrawFromGoalTool(private val repo: SupabaseGoalRepository) : AgentTool {
    override val name = "withdraw_from_goal"
    override val description = "Move money out of a goal back to the main balance. Cannot exceed the goal's saved amount."
    override val parameters = schema(required = listOf("goal_id", "amount")) {
        prop("goal_id", "integer", "Id from list_goals.")
        prop("amount", "number", "Positive amount to take out of the goal.")
    }
    override val requiresConfirmation = true

    private suspend fun check(args: JsonObject): Pair<GoalDto, Double> {
        val goal = repo.findGoal(args)
        val amount = args.requirePositiveAmount("amount")
        if (amount > goal.currentAmount) {
            throw ToolArgumentException("Goal \"${goal.title}\" only has ${money(goal.currentAmount)} saved.")
        }
        return goal to amount
    }

    override suspend fun describe(args: JsonObject): String {
        val (goal, amount) = check(args)
        return "Withdraw ${money(amount)} from \"${goal.title}\" back to balance (${money(goal.currentAmount)} → ${money(goal.currentAmount - amount)})"
    }

    override suspend fun execute(args: JsonObject): JsonObject {
        val (goal, amount) = check(args)
        val updated = repo.withdrawFromGoal(goal.goalId, amount)
        return buildJsonObject {
            put("status", "withdrawn")
            put("goal", updated.toToolJson())
        }
    }
}

private class DeleteGoalTool(private val repo: SupabaseGoalRepository) : AgentTool {
    override val name = "delete_goal"
    override val description = "Delete a goal. Any money saved in it is refunded to the main balance."
    override val parameters = schema(required = listOf("goal_id")) {
        prop("goal_id", "integer", "Id from list_goals.")
    }
    override val requiresConfirmation = true

    override suspend fun describe(args: JsonObject): String {
        val goal = repo.findGoal(args)
        val refund = if (goal.currentAmount > 0) " and refund ${money(goal.currentAmount)} to balance" else ""
        return "⚠ Delete goal \"${goal.title}\"$refund. This cannot be undone."
    }

    override suspend fun execute(args: JsonObject): JsonObject {
        val goal = repo.findGoal(args)
        val refunded = repo.deleteGoalWithRefund(goal.goalId)
        return buildJsonObject {
            put("status", "deleted")
            put("goal_id", goal.goalId)
            put("refunded", refunded)
        }
    }
}
