package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface AuraDao {
    // Chat Messages
    @Query("SELECT * FROM chat_messages WHERE threadId = :threadId ORDER BY timestamp ASC, id ASC")
    fun observeMessages(threadId: String): Flow<List<ChatMessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: ChatMessageEntity): Long

    @Query("DELETE FROM chat_messages WHERE threadId = :threadId")
    suspend fun clearThread(threadId: String)

    // Thought & Activity Feed
    @Query("SELECT * FROM thought_entries ORDER BY timestamp DESC, id DESC LIMIT 120")
    fun observeThoughts(): Flow<List<ThoughtEntryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertThought(entry: ThoughtEntryEntity): Long

    @Query("DELETE FROM thought_entries")
    suspend fun clearThoughts()

    // Live Notepad Notes
    @Query("SELECT * FROM companion_notes ORDER BY updatedAt DESC, id DESC")
    fun observeNotes(): Flow<List<CompanionNoteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNote(note: CompanionNoteEntity): Long

    @Update
    suspend fun updateNote(note: CompanionNoteEntity)

    @Query("DELETE FROM companion_notes WHERE id = :id")
    suspend fun deleteNote(id: Long)

    @Query("DELETE FROM companion_notes")
    suspend fun clearNotes()

    // AI Agents (legacy table kept clean for schema compatibility)
    @Query("SELECT * FROM ai_agents ORDER BY isBuiltIn DESC, createdAt ASC")
    fun observeAgents(): Flow<List<AiAgentEntity>>

    @Query("SELECT COUNT(*) FROM ai_agents")
    suspend fun agentCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAgent(agent: AiAgentEntity): Long

    @Update
    suspend fun updateAgent(agent: AiAgentEntity)

    @Query("DELETE FROM ai_agents WHERE id = :id AND isBuiltIn = 0")
    suspend fun deleteCustomAgent(id: Long)

    // Action Logs
    @Query("SELECT * FROM action_logs ORDER BY timestamp DESC, id DESC LIMIT 100")
    fun observeActionLogs(): Flow<List<ActionLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertActionLog(log: ActionLogEntity): Long

    @Query("DELETE FROM action_logs")
    suspend fun clearActionLogs()
}
