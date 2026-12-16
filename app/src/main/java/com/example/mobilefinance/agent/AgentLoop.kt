package com.example.mobilefinance.agent

import com.example.mobilefinance.agent.model.PendingAction
import com.example.mobilefinance.agent.tools.ToolArgumentException
import com.example.mobilefinance.agent.tools.ToolRegistry
import com.example.mobilefinance.data.remote.ai.GeminiContent
import com.example.mobilefinance.data.remote.ai.GeminiFunctionCall
import com.example.mobilefinance.data.remote.ai.GeminiFunctionResponse
import com.example.mobilefinance.data.remote.ai.GeminiPart
import com.example.mobilefinance.data.remote.ai.LlmClient
import com.example.mobilefinance.data.remote.ai.LlmException
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

sealed interface AgentStep {
    data class Reply(val text: String) : AgentStep

    data class NeedsConfirmation(val action: PendingAction) : AgentStep

    data class Failed(val message: String) : AgentStep
}

class AgentLoop(
    private val llm: LlmClient,
    private val tools: ToolRegistry,
    private val systemPrompt: () -> String,
    private val maxSteps: Int = 5
) {
    private val history = mutableListOf<GeminiContent>()

    private val queuedCalls = ArrayDeque<GeminiFunctionCall>()

    private val responses = mutableListOf<GeminiPart>()

    private var stepsThisTurn = 0

    var pendingAction: PendingAction? = null
        private set

    var canRetry: Boolean = false
        private set

    suspend fun send(userText: String): AgentStep {
        if (pendingAction != null) return AgentStep.Failed("Confirm or cancel the pending action first.")
        val part = GeminiPart(text = userText)
        val last = history.lastOrNull()
        if (last?.role == USER) {
            history[history.lastIndex] = last.copy(parts = last.parts + part)
        } else {
            history += GeminiContent(role = USER, parts = listOf(part))
        }
        stepsThisTurn = 0
        return runModel()
    }

    suspend fun resolve(confirmed: Boolean): AgentStep {
        val action = pendingAction ?: return AgentStep.Failed("There is nothing to confirm.")
        pendingAction = null

        val result = if (confirmed) {
            runTool(action.toolName, action.args)
        } else {
            buildJsonObject {
                put("status", "declined")
                put("message", "The user declined this action. Do not retry it unless they ask again.")
            }
        }
        respond(action.toolName, action.callId, result)

        handleQueuedCalls()?.let { return it }
        flushResponses()
        return runModel()
    }

    suspend fun retry(): AgentStep {
        if (!canRetry) return AgentStep.Failed("There is nothing to retry.")
        stepsThisTurn = 0
        return runModel()
    }

    fun reset() {
        history.clear()
        queuedCalls.clear()
        responses.clear()
        pendingAction = null
        canRetry = false
        stepsThisTurn = 0
    }

    private suspend fun runModel(): AgentStep {
        canRetry = false
        while (true) {
            if (stepsThisTurn >= maxSteps) {
                return AgentStep.Reply(
                    "I stopped because I reached my step limit ($maxSteps steps) for one message. " +
                        "Try splitting the request into smaller parts."
                )
            }

            val reply = try {
                llm.generate(systemPrompt(), history.toList(), tools.declarations())
            } catch (e: LlmException) {
                canRetry = true
                return AgentStep.Failed(e.userMessage)
            }
            stepsThisTurn++
            history += reply

            val calls = reply.parts.mapNotNull { it.functionCall }
            if (calls.isEmpty()) {
                val text = reply.parts
                    .filter { it.thought != true }
                    .mapNotNull { it.text }
                    .joinToString("")
                    .trim()
                return AgentStep.Reply(text.ifEmpty { "Done." })
            }

            queuedCalls.clear()
            queuedCalls.addAll(calls)
            responses.clear()
            handleQueuedCalls()?.let { return it }
            flushResponses()
        }
    }

    private suspend fun handleQueuedCalls(): AgentStep? {
        while (queuedCalls.isNotEmpty()) {
            val call = queuedCalls.removeFirst()
            val tool = tools[call.name]
            if (tool == null) {
                respond(call.name, call.id, error("Unknown tool '${call.name}'."))
                continue
            }
            if (!tool.requiresConfirmation) {
                respond(call.name, call.id, runTool(call.name, call.args))
                continue
            }
            val summary = try {
                tool.describe(call.args)
            } catch (e: CancellationException) {
                throw e
            } catch (e: ToolArgumentException) {
                respond(call.name, call.id, error(e.message.orEmpty()))
                continue
            } catch (e: Exception) {
                respond(call.name, call.id, error("Could not prepare this action: ${e.message}"))
                continue
            }
            val action = PendingAction(call.name, summary, call.args, call.id)
            pendingAction = action
            return AgentStep.NeedsConfirmation(action)
        }
        return null
    }

    private suspend fun runTool(name: String, args: JsonObject): JsonObject {
        val tool = tools[name] ?: return error("Unknown tool '$name'.")
        return try {
            tool.execute(args)
        } catch (e: CancellationException) {
            throw e
        } catch (e: ToolArgumentException) {
            error(e.message.orEmpty())
        } catch (e: Exception) {
            error("The database rejected this action: ${e.message ?: e::class.simpleName}")
        }
    }

    private fun respond(name: String, id: String?, result: JsonObject) {
        responses += GeminiPart(functionResponse = GeminiFunctionResponse(name = name, response = result, id = id))
    }

    private fun flushResponses() {
        if (responses.isNotEmpty()) {
            history += GeminiContent(role = USER, parts = responses.toList())
            responses.clear()
        }
    }

    private fun error(message: String) = buildJsonObject { put("error", message) }

    private companion object {
        const val USER = "user"
    }
}
