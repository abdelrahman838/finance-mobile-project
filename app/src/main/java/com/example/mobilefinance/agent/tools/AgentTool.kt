package com.example.mobilefinance.agent.tools

import com.example.mobilefinance.data.remote.ai.GeminiFunctionDeclaration
import kotlinx.serialization.json.JsonObject

interface AgentTool {
    val name: String
    val description: String

    val parameters: JsonObject
    val requiresConfirmation: Boolean

    suspend fun describe(args: JsonObject): String

    suspend fun execute(args: JsonObject): JsonObject

    fun declaration() = GeminiFunctionDeclaration(name, description, parameters)
}

class ToolArgumentException(message: String) : IllegalArgumentException(message)
