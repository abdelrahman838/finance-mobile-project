package com.example.mobilefinance.data.remote.ai

import com.example.mobilefinance.BuildConfig
import io.ktor.client.HttpClient
import io.ktor.client.engine.android.Android
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import kotlinx.coroutines.delay
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

interface LlmClient {
    suspend fun generate(
        systemInstruction: String,
        history: List<GeminiContent>,
        tools: List<GeminiFunctionDeclaration>
    ): GeminiContent
}

class LlmException(val userMessage: String, cause: Throwable? = null) : Exception(userMessage, cause)

class GeminiClient(
    private val apiKey: String = BuildConfig.GEMINI_API_KEY.trim(),
    private val model: String = BuildConfig.GEMINI_MODEL.trim(),
    private val httpClient: HttpClient = defaultHttpClient
) : LlmClient {
    override suspend fun generate(
        systemInstruction: String,
        history: List<GeminiContent>,
        tools: List<GeminiFunctionDeclaration>
    ): GeminiContent {
        if (apiKey.isBlank()) {
            throw LlmException("GEMINI_API_KEY is missing from local.properties.")
        }
        val body = json.encodeToString(
            GeminiGenerateRequest.serializer(),
            GeminiGenerateRequest(
                systemInstruction = GeminiContent(parts = listOf(GeminiPart(text = systemInstruction))),
                contents = history,
                tools = if (tools.isEmpty()) emptyList() else listOf(GeminiTool(tools)),
                generationConfig = GeminiGenerationConfig(temperature = 0.2)
            )
        )

        var (status, text) = post(body)
        if (status == 503 || status == 500) {
            delay(2_000L)
            val retried = post(body)
            status = retried.first
            text = retried.second
        }
        if (status == 503) {
            throw LlmException("Gemini is busy right now. Try again in a few seconds.")
        }
        if (status == 429) {
            val waitSeconds = retryDelaySeconds(text)
            if (waitSeconds != null && waitSeconds <= MAX_AUTO_RETRY_SECONDS) {
                delay(waitSeconds * 1000L + 500L)
                val retried = post(body)
                status = retried.first
                text = retried.second
            }
        }

        if (status == 429) {
            val wait = retryDelaySeconds(text)
            throw LlmException(
                if (wait != null) "Gemini free-tier limit reached. Try again in about $wait seconds."
                else "Gemini free-tier limit reached. Try again in a minute."
            )
        }
        if (status !in 200..299) {
            throw LlmException("Gemini returned an error ($status): ${errorMessage(text)}")
        }

        val response = runCatching {
            json.decodeFromString(GeminiGenerateResponse.serializer(), text)
        }.getOrElse { throw LlmException("Could not read Gemini's reply.", it) }

        val candidate = response.candidates.firstOrNull()
            ?: throw LlmException("Gemini returned no answer (it may have been blocked).")
        val content = candidate.content
        if (content == null || content.parts.isEmpty()) {
            throw LlmException("Gemini returned an empty answer (reason: ${candidate.finishReason ?: "unknown"}).")
        }
        return content.copy(role = "model")
    }

    private suspend fun post(body: String): Pair<Int, String> {
        return try {
            val response = httpClient.post("$BASE_URL/models/$model:generateContent") {
                header("x-goog-api-key", apiKey)
                contentType(ContentType.Application.Json)
                setBody(body)
            }
            response.status.value to response.bodyAsText()
        } catch (e: Exception) {
            throw LlmException("Could not reach Gemini. Check your internet connection.", e)
        }
    }

    private fun errorMessage(body: String): String = runCatching {
        json.parseToJsonElement(body).jsonObject["error"]!!.jsonObject["message"]!!.jsonPrimitive.content
    }.getOrDefault(body.take(200))

    companion object {
        private const val BASE_URL = "https://generativelanguage.googleapis.com/v1beta"
        private const val MAX_AUTO_RETRY_SECONDS = 15

        val json = Json {
            ignoreUnknownKeys = true
            explicitNulls = false
            encodeDefaults = true
        }

        private val defaultHttpClient by lazy {
            HttpClient(Android) {
                engine {
                    connectTimeout = 15_000
                    socketTimeout = 60_000
                }
            }
        }

        internal fun retryDelaySeconds(body: String): Int? = runCatching {
            json.parseToJsonElement(body).jsonObject["error"]!!.jsonObject["details"]!!.jsonArray
                .firstNotNullOfOrNull { it.jsonObject["retryDelay"]?.jsonPrimitive?.content }
                ?.removeSuffix("s")
                ?.toDouble()
                ?.let { kotlin.math.ceil(it).toInt() }
        }.getOrNull()
    }
}
