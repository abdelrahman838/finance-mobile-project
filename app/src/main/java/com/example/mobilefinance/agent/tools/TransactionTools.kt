package com.example.mobilefinance.agent.tools

import com.example.mobilefinance.agent.tools.ToolArgs.money
import com.example.mobilefinance.agent.tools.ToolArgs.optDate
import com.example.mobilefinance.agent.tools.ToolArgs.optDouble
import com.example.mobilefinance.agent.tools.ToolArgs.optEnum
import com.example.mobilefinance.agent.tools.ToolArgs.optLong
import com.example.mobilefinance.agent.tools.ToolArgs.optString
import com.example.mobilefinance.agent.tools.ToolArgs.optTime
import com.example.mobilefinance.agent.tools.ToolArgs.prop
import com.example.mobilefinance.agent.tools.ToolArgs.requireEnum
import com.example.mobilefinance.agent.tools.ToolArgs.requireLong
import com.example.mobilefinance.agent.tools.ToolArgs.requirePositiveAmount
import com.example.mobilefinance.agent.tools.ToolArgs.requireString
import com.example.mobilefinance.agent.tools.ToolArgs.schema
import com.example.mobilefinance.data.remote.SupabaseTransactionRepository
import com.example.mobilefinance.data.remote.dto.TransactionDto
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val PLAIN_CATEGORIES = ToolArgs.CATEGORIES - "GOALS"

fun transactionTools(
    repository: SupabaseTransactionRepository,
    now: () -> Date = { Date() }
): List<AgentTool> = listOf(
    GetBalanceTool(repository),
    ListTransactionsTool(repository),
    AddTransactionTool(repository, now),
    UpdateTransactionTool(repository),
    DeleteTransactionTool(repository)
)

internal fun TransactionDto.toToolJson(): JsonObject = buildJsonObject {
    put("transaction_id", transactionId)
    put("type", type)
    put("amount", amount)
    put("category", category)
    put("title", title)
    if (description.isNotBlank()) put("description", description)
    put("date", date)
    put("time", time)
    if (goalId != null) put("goal_id", goalId)
}

private fun TransactionDto.label(): String =
    "${type.lowercase()} \"$title\" ${money(amount)} (${category.lowercase()}, $date)"

private fun requireNotGoalLinked(dto: TransactionDto) {
    if (dto.goalId != null) {
        throw ToolArgumentException(
            "Transaction ${dto.transactionId} is linked to goal ${dto.goalId}. " +
                "Use contribute_to_goal or withdraw_from_goal instead of editing it."
        )
    }
}

private class GetBalanceTool(private val repo: SupabaseTransactionRepository) : AgentTool {
    override val name = "get_balance"
    override val description = "Get the user's current main balance (income minus expenses, excluding money saved in goals)."
    override val parameters = schema { }
    override val requiresConfirmation = false
    override suspend fun describe(args: JsonObject) = "Check balance"
    override suspend fun execute(args: JsonObject): JsonObject {
        val balance = repo.getUserBalance()
        return buildJsonObject { put("balance", balance) }
    }
}

private class ListTransactionsTool(private val repo: SupabaseTransactionRepository) : AgentTool {
    override val name = "list_transactions"
    override val description =
        "List the user's transactions, newest first, with optional filters. Also returns totals of all matching rows. " +
            "Use it to find a transaction_id before updating or deleting, and to answer spending questions."
    override val parameters = schema {
        prop("type", "string", "Only this type.", ToolArgs.TYPES)
        prop("category", "string", "Only this category.", ToolArgs.CATEGORIES)
        prop("from_date", "string", "Earliest date, inclusive, YYYY-MM-DD.")
        prop("to_date", "string", "Latest date, inclusive, YYYY-MM-DD.")
        prop("search", "string", "Case-insensitive text to match in the title or description.")
        prop("limit", "integer", "Maximum rows to return (default 20, max 50). Totals still cover all matches.")
    }
    override val requiresConfirmation = false
    override suspend fun describe(args: JsonObject) = "List transactions"

    override suspend fun execute(args: JsonObject): JsonObject {
        val type = args.optEnum("type", ToolArgs.TYPES)
        val category = args.optEnum("category", ToolArgs.CATEGORIES)
        val from = args.optDate("from_date")
        val to = args.optDate("to_date")
        val search = args.optString("search")?.lowercase(Locale.ROOT)
        val limit = (args.optLong("limit") ?: 20L).coerceIn(1L, 50L).toInt()

        val matches = repo.refresh().filter { t ->
            (type == null || t.type.equals(type, ignoreCase = true)) &&
                (category == null || t.category.equals(category, ignoreCase = true)) &&
                (from == null || t.date >= from) &&
                (to == null || t.date <= to) &&
                (search == null || t.title.lowercase(Locale.ROOT).contains(search) ||
                    t.description.lowercase(Locale.ROOT).contains(search))
        }
        return buildJsonObject {
            put("match_count", matches.size)
            put("total_expense", matches.filter { it.type.equals("EXPENSE", true) }.sumOf { it.amount })
            put("total_income", matches.filter { it.type.equals("INCOME", true) }.sumOf { it.amount })
            putJsonArray("transactions") { matches.take(limit).forEach { add(it.toToolJson()) } }
        }
    }
}

private class AddTransactionTool(
    private val repo: SupabaseTransactionRepository,
    private val now: () -> Date
) : AgentTool {
    override val name = "add_transaction"
    override val description =
        "Add one income or expense transaction. Do not use this to save into a goal: use contribute_to_goal."
    override val parameters = schema(required = listOf("type", "amount", "category", "title")) {
        prop("type", "string", "EXPENSE for money spent, INCOME for money received.", ToolArgs.TYPES)
        prop("amount", "number", "Positive amount, without sign.")
        prop("category", "string", "Best matching category; MORE if none fits.", PLAIN_CATEGORIES)
        prop("title", "string", "Short merchant or source name, e.g. 'Uber' or 'Salary'.")
        prop("description", "string", "Optional note.")
        prop("date", "string", "YYYY-MM-DD. Omit for today.")
        prop("time", "string", "HH:mm, 24-hour. Omit for now.")
    }
    override val requiresConfirmation = true

    private data class Parsed(
        val type: String, val amount: Double, val category: String, val title: String,
        val description: String, val date: String, val time: String
    )

    private fun parse(args: JsonObject): Parsed {
        val date = now()
        return Parsed(
            type = args.requireEnum("type", ToolArgs.TYPES),
            amount = args.requirePositiveAmount("amount"),
            category = args.requireEnum("category", PLAIN_CATEGORIES),
            title = args.requireString("title"),
            description = args.optString("description").orEmpty(),
            date = args.optDate("date") ?: SimpleDateFormat("yyyy-MM-dd", Locale.US).format(date),
            time = args.optTime("time") ?: SimpleDateFormat("HH:mm", Locale.US).format(date)
        )
    }

    override suspend fun describe(args: JsonObject): String {
        val p = parse(args)
        return "Add ${p.type.lowercase()} \"${p.title}\": ${money(p.amount)} · ${p.category.lowercase()} · ${p.date} ${p.time}"
    }

    override suspend fun execute(args: JsonObject): JsonObject {
        val p = parse(args)
        val created = repo.insertTransaction(p.type, p.amount, p.category, p.title, p.description, p.date, p.time)
        return buildJsonObject {
            put("status", "added")
            put("transaction", created.toToolJson())
        }
    }
}

private class UpdateTransactionTool(private val repo: SupabaseTransactionRepository) : AgentTool {
    override val name = "update_transaction"
    override val description =
        "Change fields of an existing transaction. Only pass the fields to change. Find the transaction_id with list_transactions first."
    override val parameters = schema(required = listOf("transaction_id")) {
        prop("transaction_id", "integer", "Id from list_transactions.")
        prop("type", "string", "New type.", ToolArgs.TYPES)
        prop("amount", "number", "New positive amount.")
        prop("category", "string", "New category.", PLAIN_CATEGORIES)
        prop("title", "string", "New title.")
        prop("description", "string", "New note.")
        prop("date", "string", "New date, YYYY-MM-DD.")
        prop("time", "string", "New time, HH:mm.")
    }
    override val requiresConfirmation = true

    private suspend fun merged(args: JsonObject): Pair<TransactionDto, TransactionDto> {
        val id = args.requireLong("transaction_id")
        val existing = repo.getTransactionById(id) ?: throw ToolArgumentException("No transaction with id $id.")
        requireNotGoalLinked(existing)
        val updated = existing.copy(
            type = args.optEnum("type", ToolArgs.TYPES) ?: existing.type,
            amount = args.optDouble("amount")?.let { ToolArgs.positive("amount", it) } ?: existing.amount,
            category = args.optEnum("category", PLAIN_CATEGORIES) ?: existing.category,
            title = args.optString("title") ?: existing.title,
            description = args.optString("description") ?: existing.description,
            date = args.optDate("date") ?: existing.date,
            time = args.optTime("time") ?: existing.time
        )
        if (updated == existing) throw ToolArgumentException("No changes were given for transaction $id.")
        return existing to updated
    }

    override suspend fun describe(args: JsonObject): String {
        val (before, after) = merged(args)
        return "Update #${before.transactionId}: ${before.label()} → ${after.label()}"
    }

    override suspend fun execute(args: JsonObject): JsonObject {
        val (_, u) = merged(args)
        val saved = repo.updateTransaction(u.transactionId, u.type, u.amount, u.category, u.title, u.description, u.date, u.time)
        return buildJsonObject {
            put("status", "updated")
            put("transaction", saved.toToolJson())
        }
    }
}

private class DeleteTransactionTool(private val repo: SupabaseTransactionRepository) : AgentTool {
    override val name = "delete_transaction"
    override val description = "Delete one transaction by id. Find the id with list_transactions first."
    override val parameters = schema(required = listOf("transaction_id")) {
        prop("transaction_id", "integer", "Id from list_transactions.")
    }
    override val requiresConfirmation = true

    private suspend fun find(args: JsonObject): TransactionDto {
        val id = args.requireLong("transaction_id")
        val existing = repo.getTransactionById(id) ?: throw ToolArgumentException("No transaction with id $id.")
        requireNotGoalLinked(existing)
        return existing
    }

    override suspend fun describe(args: JsonObject) = "Delete ${find(args).label()}"

    override suspend fun execute(args: JsonObject): JsonObject {
        val existing = find(args)
        repo.deleteTransaction(existing.transactionId)
        return buildJsonObject {
            put("status", "deleted")
            put("transaction_id", existing.transactionId)
        }
    }
}
