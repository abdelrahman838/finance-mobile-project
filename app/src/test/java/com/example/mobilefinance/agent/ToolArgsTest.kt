package com.example.mobilefinance.agent

import com.example.mobilefinance.agent.tools.ToolArgs
import com.example.mobilefinance.agent.tools.ToolArgs.optDate
import com.example.mobilefinance.agent.tools.ToolArgs.optLong
import com.example.mobilefinance.agent.tools.ToolArgs.optTime
import com.example.mobilefinance.agent.tools.ToolArgs.requireEnum
import com.example.mobilefinance.agent.tools.ToolArgs.requirePositiveAmount
import com.example.mobilefinance.agent.tools.ToolArgumentException
import com.example.mobilefinance.data.remote.ai.GeminiClient
import com.example.mobilefinance.data.remote.ai.GeminiGenerateResponse
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test

class ToolArgsTest {
    private fun args(json: String): JsonObject = Json.parseToJsonElement(json).jsonObject

    @Test
    fun amount_mustBePositive() {
        assertEquals(50.0, args("""{"amount": 50}""").requirePositiveAmount("amount"), 0.0)
        assertEquals(12.5, args("""{"amount": "12.5"}""").requirePositiveAmount("amount"), 0.0)
        assertThrows(ToolArgumentException::class.java) { args("""{"amount": -5}""").requirePositiveAmount("amount") }
        assertThrows(ToolArgumentException::class.java) { args("""{"amount": 0}""").requirePositiveAmount("amount") }
        assertThrows(ToolArgumentException::class.java) { args("""{}""").requirePositiveAmount("amount") }
    }

    @Test
    fun enum_isCaseInsensitive_andRejectsUnknown() {
        assertEquals("FOOD", args("""{"c": "food"}""").requireEnum("c", ToolArgs.CATEGORIES))
        assertThrows(ToolArgumentException::class.java) { args("""{"c": "PIZZA"}""").requireEnum("c", ToolArgs.CATEGORIES) }
    }

    @Test
    fun date_mustBeRealIsoDate() {
        assertEquals("2026-12-07", args("""{"d": "2026-12-07"}""").optDate("d"))
        assertNull(args("""{}""").optDate("d"))
        assertThrows(ToolArgumentException::class.java) { args("""{"d": "2026-02-30"}""").optDate("d") }
        assertThrows(ToolArgumentException::class.java) { args("""{"d": "07/12/2026"}""").optDate("d") }
    }

    @Test
    fun time_mustBe24HourHHmm() {
        assertEquals("09:30", args("""{"t": "09:30"}""").optTime("t"))
        assertThrows(ToolArgumentException::class.java) { args("""{"t": "9:30 PM"}""").optTime("t") }
    }

    @Test
    fun ids_acceptWholeNumbersInAnyForm() {
        assertEquals(12L, args("""{"id": 12}""").optLong("id"))
        assertEquals(12L, args("""{"id": 12.0}""").optLong("id"))
        assertEquals(12L, args("""{"id": "12"}""").optLong("id"))
        assertThrows(ToolArgumentException::class.java) { args("""{"id": 1.5}""").optLong("id") }
    }

    @Test
    fun geminiResponse_keepsThoughtSignatureAndCallId() {
        val body = """
            {"candidates":[{"content":{"role":"model","parts":[{"functionCall":{"name":"add_transaction",
            "args":{"amount":50},"id":"call_1"},"thoughtSignature":"abc"}]},"finishReason":"STOP"}],
            "usageMetadata":{"totalTokenCount":229}}
        """.trimIndent()
        val part = GeminiClient.json.decodeFromString(GeminiGenerateResponse.serializer(), body)
            .candidates.single().content!!.parts.single()
        assertEquals("abc", part.thoughtSignature)
        assertEquals("call_1", part.functionCall!!.id)
    }

    @Test
    fun retryDelay_isReadFromRateLimitError() {
        val body = """{"error":{"code":429,"details":[{"@type":"x.RetryInfo","retryDelay":"36.4s"}]}}"""
        assertEquals(37, GeminiClient.retryDelaySeconds(body))
        assertNull(GeminiClient.retryDelaySeconds("""{"error":{"code":429}}"""))
    }
}
