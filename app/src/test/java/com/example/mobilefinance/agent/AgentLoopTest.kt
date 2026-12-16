package com.example.mobilefinance.agent

import com.example.mobilefinance.agent.tools.AgentTool
import com.example.mobilefinance.agent.tools.ToolArgumentException
import com.example.mobilefinance.agent.tools.ToolRegistry
import com.example.mobilefinance.data.remote.ai.GeminiContent
import com.example.mobilefinance.data.remote.ai.GeminiFunctionCall
import com.example.mobilefinance.data.remote.ai.GeminiFunctionDeclaration
import com.example.mobilefinance.data.remote.ai.GeminiPart
import com.example.mobilefinance.data.remote.ai.LlmClient
import com.example.mobilefinance.data.remote.ai.LlmException
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AgentLoopTest {
    private class ScriptedLlm(vararg replies: Any) : LlmClient {
        val queue = ArrayDeque(replies.toList())
        val requests = mutableListOf<List<GeminiContent>>()
        override suspend fun generate(
            systemInstruction: String,
            history: List<GeminiContent>,
            tools: List<GeminiFunctionDeclaration>
        ): GeminiContent {
            requests += history.toList()
            return when (val next = queue.removeFirst()) {
                is GeminiContent -> next
                is Throwable -> throw next
                else -> error("bad script")
            }
        }
    }

    private class FakeTool(
        override val name: String,
        override val requiresConfirmation: Boolean,
        private val failWith: String? = null
    ) : AgentTool {
        val executed = mutableListOf<JsonObject>()
        override val description = name
        override val parameters = buildJsonObject { put("type", "object") }
        override suspend fun describe(args: JsonObject): String {
            failWith?.let { throw ToolArgumentException(it) }
            return "Do $name ${args["amount"]?.jsonPrimitive?.content.orEmpty()}".trim()
        }
        override suspend fun execute(args: JsonObject): JsonObject {
            failWith?.let { throw ToolArgumentException(it) }
            executed += args
            return buildJsonObject { put("ok", true) }
        }
    }

    private fun call(name: String, vararg args: Pair<String, Int>) = GeminiContent(
        role = "model",
        parts = listOf(
            GeminiPart(
                functionCall = GeminiFunctionCall(name, buildJsonObject { args.forEach { put(it.first, it.second) } }, id = "id_$name"),
                thoughtSignature = "sig_$name"
            )
        )
    )

    private fun text(t: String) = GeminiContent(role = "model", parts = listOf(GeminiPart(text = t)))

    private val read = FakeTool("get_balance", requiresConfirmation = false)
    private val write = FakeTool("add_transaction", requiresConfirmation = true)

    private fun loop(llm: LlmClient, maxSteps: Int = 5) =
        AgentLoop(llm, ToolRegistry(listOf(read, write)), systemPrompt = { "sys" }, maxSteps = maxSteps)

    private fun GeminiContent.responseNames() = parts.mapNotNull { it.functionResponse?.name }

    @Test
    fun plainTextReply_isReturned() = runTest {
        val result = loop(ScriptedLlm(text("Hello!"))).send("hi")
        assertEquals(AgentStep.Reply("Hello!"), result)
    }

    @Test
    fun readTool_runsWithoutConfirmation_andResultIsSentBack() = runTest {
        val llm = ScriptedLlm(call("get_balance"), text("You have 100."))
        val result = loop(llm).send("balance?")

        assertEquals(AgentStep.Reply("You have 100."), result)
        assertEquals(1, read.executed.size)
        val secondRequest = llm.requests[1]
        assertEquals("sig_get_balance", secondRequest[1].parts.single().thoughtSignature)
        val responseTurn = secondRequest[2]
        assertEquals("user", responseTurn.role)
        assertEquals(listOf("get_balance"), responseTurn.responseNames())
        assertEquals("id_get_balance", responseTurn.parts.single().functionResponse!!.id)
    }

    @Test
    fun writeTool_pausesForConfirmation_andRunsOnlyAfterConfirm() = runTest {
        val llm = ScriptedLlm(call("add_transaction", "amount" to 50), text("Added."))
        val agent = loop(llm)

        val step = agent.send("spent 50")
        assertTrue(step is AgentStep.NeedsConfirmation)
        assertEquals("Do add_transaction 50", (step as AgentStep.NeedsConfirmation).action.summary)
        assertTrue(write.executed.isEmpty())
        assertEquals(1, llm.requests.size)

        val after = agent.resolve(confirmed = true)
        assertEquals(AgentStep.Reply("Added."), after)
        assertEquals(1, write.executed.size)
    }

    @Test
    fun writeTool_declined_isNotExecuted_andModelIsTold() = runTest {
        val llm = ScriptedLlm(call("add_transaction", "amount" to 50), text("Okay, cancelled."))
        val agent = loop(llm)
        agent.send("spent 50")

        val after = agent.resolve(confirmed = false)

        assertEquals(AgentStep.Reply("Okay, cancelled."), after)
        assertTrue(write.executed.isEmpty())
        val response = llm.requests[1].last().parts.single().functionResponse!!
        assertEquals("declined", response.response["status"]!!.jsonPrimitive.content)
    }

    @Test
    fun invalidArgs_areReportedToModel_withoutAskingUser() = runTest {
        val bad = FakeTool("add_transaction", requiresConfirmation = true, failWith = "'amount' is required.")
        val llm = ScriptedLlm(call("add_transaction"), text("How much was it?"))
        val agent = AgentLoop(llm, ToolRegistry(listOf(bad)), { "sys" })

        val step = agent.send("spent some")

        assertEquals(AgentStep.Reply("How much was it?"), step)
        val response = llm.requests[1].last().parts.single().functionResponse!!
        assertEquals("'amount' is required.", response.response["error"]!!.jsonPrimitive.content)
    }

    @Test
    fun unknownTool_isReportedToModel() = runTest {
        val llm = ScriptedLlm(call("hack_db"), text("Sorry."))
        assertEquals(AgentStep.Reply("Sorry."), loop(llm).send("x"))
        assertTrue(llm.requests[1].last().parts.single().functionResponse!!.response.containsKey("error"))
    }

    @Test
    fun parallelCalls_readThenWrite_sendBothResponsesInOneTurn() = runTest {
        val both = GeminiContent(
            role = "model",
            parts = call("get_balance").parts + call("add_transaction", "amount" to 5).parts
        )
        val llm = ScriptedLlm(both, text("Done."))
        val agent = loop(llm)

        assertTrue(agent.send("x") is AgentStep.NeedsConfirmation)
        assertEquals(1, read.executed.size)
        assertEquals(AgentStep.Reply("Done."), agent.resolve(true))
        assertEquals(listOf("get_balance", "add_transaction"), llm.requests[1].last().responseNames())
    }

    @Test
    fun stopsAfterMaxSteps() = runTest {
        val llm = ScriptedLlm(call("get_balance"), call("get_balance"), call("get_balance"))
        val step = loop(llm, maxSteps = 2).send("loop forever")
        assertTrue(step is AgentStep.Reply)
        assertTrue((step as AgentStep.Reply).text.contains("step limit"))
        assertEquals(2, llm.requests.size)
    }

    @Test
    fun llmFailure_canBeRetried_withoutResendingUserMessage() = runTest {
        val llm = ScriptedLlm(LlmException("busy"), text("Back!"))
        val agent = loop(llm)

        assertEquals(AgentStep.Failed("busy"), agent.send("hi"))
        assertTrue(agent.canRetry)
        assertEquals(AgentStep.Reply("Back!"), agent.retry())
        assertEquals(1, llm.requests[1].count { it.role == "user" })
        assertFalse(agent.canRetry)
    }

    @Test
    fun newMessageAfterFailure_mergesIntoPendingUserTurn() = runTest {
        val llm = ScriptedLlm(LlmException("busy"), text("Ok"))
        val agent = loop(llm)
        agent.send("first")
        agent.send("second")

        val history = llm.requests[1]
        assertEquals(1, history.size)
        assertEquals(listOf("first", "second"), history.single().parts.map { it.text })
    }

    @Test
    fun reset_clearsHistoryAndPending() = runTest {
        val llm = ScriptedLlm(call("add_transaction", "amount" to 1), text("fresh"))
        val agent = loop(llm)
        agent.send("x")
        agent.reset()

        assertNull(agent.pendingAction)
        agent.send("new")
        assertEquals(1, llm.requests[1].size)
    }
}
