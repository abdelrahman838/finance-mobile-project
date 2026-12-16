package com.example.mobilefinance.agent.tools

import com.example.mobilefinance.data.remote.ai.GeminiFunctionDeclaration

class ToolRegistry(tools: List<AgentTool>) {
    private val byName: Map<String, AgentTool> = tools.associateBy { it.name }

    init {
        require(byName.size == tools.size) { "Duplicate tool names in registry." }
    }

    operator fun get(name: String): AgentTool? = byName[name]

    fun declarations(): List<GeminiFunctionDeclaration> = byName.values.map { it.declaration() }
}
