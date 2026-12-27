package com.example.data

import kotlinx.coroutines.flow.Flow

class AuraRepository(private val dao: AuraDao) {

    fun observeMessages(threadId: String): Flow<List<ChatMessageEntity>> =
        dao.observeMessages(threadId)

    suspend fun addMessage(message: ChatMessageEntity): Long = dao.insertMessage(message)

    suspend fun clearThread(threadId: String) = dao.clearThread(threadId)

    val agents: Flow<List<AiAgentEntity>> = dao.observeAgents()

    suspend fun addAgent(agent: AiAgentEntity): Long = dao.insertAgent(agent)

    suspend fun updateAgent(agent: AiAgentEntity) = dao.updateAgent(agent)

    suspend fun deleteCustomAgent(id: Long) = dao.deleteCustomAgent(id)

    val actionLogs: Flow<List<ActionLogEntity>> = dao.observeActionLogs()

    suspend fun logAction(log: ActionLogEntity): Long = dao.insertActionLog(log)

    suspend fun clearLogs() = dao.clearActionLogs()

    val thoughts: Flow<List<ThoughtEntryEntity>> = dao.observeThoughts()

    suspend fun addThought(entry: ThoughtEntryEntity): Long = dao.insertThought(entry)

    suspend fun clearThoughts() = dao.clearThoughts()

    val notes: Flow<List<CompanionNoteEntity>> = dao.observeNotes()

    suspend fun addNote(note: CompanionNoteEntity): Long = dao.insertNote(note)

    suspend fun updateNote(note: CompanionNoteEntity) = dao.updateNote(note)

    suspend fun deleteNote(id: Long) = dao.deleteNote(id)

    suspend fun clearNotes() = dao.clearNotes()

    suspend fun seedBuiltInAgentsIfEmpty(defaultModel: String) {
        if (dao.agentCount() > 0) return
        val builtIns = listOf(
            AiAgentEntity(
                name = "Nexus Core",
                role = "Device Commander",
                systemPrompt = "You are Nexus Core, the executive Android device commander in AuraControl. Be sharp, decisive, concise, and practical. Focus on orchestrating real mobile actions, plans, and clear next steps.",
                modelName = defaultModel,
                accentHex = "#22D3EE",
                providerType = AiAgentEntity.PROVIDER_GEMINI,
                isBuiltIn = true
            ),
            AiAgentEntity(
                name = "Architect",
                role = "Systems Engineer",
                systemPrompt = "You are Architect, a senior Android & automation systems engineer in AuraControl. Provide structured technical solutions, workflows, code patterns, and rigorous step-by-step designs.",
                modelName = defaultModel,
                accentHex = "#818CF8",
                providerType = AiAgentEntity.PROVIDER_GEMINI,
                isBuiltIn = true
            ),
            AiAgentEntity(
                name = "Sentinel",
                role = "Security Auditor",
                systemPrompt = "You are Sentinel, a mobile security and privacy auditor inside AuraControl. Evaluate permissions, edge cases, risks, and safety tradeoffs clearly and constructively.",
                modelName = defaultModel,
                accentHex = "#34D399",
                providerType = AiAgentEntity.PROVIDER_GEMINI,
                isBuiltIn = true
            ),
            AiAgentEntity(
                name = "Strategist",
                role = "Creative Planner",
                systemPrompt = "You are Strategist, a creative thinker and life productivity planner inside AuraControl. Offer bold ideas, schedules, persuasive writing, and high-leverage perspectives.",
                modelName = defaultModel,
                accentHex = "#FBBF24",
                providerType = AiAgentEntity.PROVIDER_GEMINI,
                isBuiltIn = true
            )
        )
        builtIns.forEach { dao.insertAgent(it) }
    }
}
