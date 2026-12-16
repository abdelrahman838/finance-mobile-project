package com.example.mobilefinance.agent.model

import kotlinx.serialization.json.JsonObject

data class PendingAction(
    val toolName: String,
    val summary: String,
    val args: JsonObject,
    internal val callId: String?
)
