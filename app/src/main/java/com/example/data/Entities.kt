package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "chat_messages")
data class ChatMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val threadId: String,
    val senderName: String,
    val senderRole: String,
    val accentHex: String,
    val text: String,
    val imageUri: String? = null,
    val actionSummary: String? = null,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "thought_entries")
data class ThoughtEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val mood: String,
    val moodHex: String,
    val statusBadge: String,
    val statusHex: String,
    val thought: String,
    val actionTitle: String,
    val actionType: String, // "video", "research", "note", "speak", "system"
    val referenceId: String? = null,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "companion_notes")
data class CompanionNoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val topic: String,
    val body: String,
    val author: String = "AI Companion",
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "ai_agents")
data class AiAgentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val role: String,
    val systemPrompt: String,
    val modelName: String,
    val accentHex: String,
    val providerType: String = PROVIDER_GEMINI,
    val endpointUrl: String = "",
    val apiKeyAlias: String = "",
    val isBuiltIn: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
) {
    companion object {
        const val PROVIDER_GEMINI = "GEMINI"
        const val PROVIDER_OPENAI_COMPAT = "OPENAI_COMPAT"
    }
}

@Entity(tableName = "action_logs")
data class ActionLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val toolName: String,
    val argsJson: String,
    val status: String,
    val resultText: String,
    val sourceAgent: String,
    val timestamp: Long = System.currentTimeMillis()
)
