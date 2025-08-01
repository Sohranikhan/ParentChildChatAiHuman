package com.example.fullchatwithtyping.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Update
import androidx.room.Delete
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ChatMessageDao {
    @Insert
    suspend fun insertMessage(message: ChatMessageEntity)

    @Update
    suspend fun updateMessage(message: ChatMessageEntity)

    @Delete
    suspend fun deleteMessage(message: ChatMessageEntity)

    @Query("SELECT * FROM chat_messages WHERE characterName = :characterName ORDER BY timestamp DESC")
    fun getMessagesByCharacter(characterName: String): Flow<List<ChatMessageEntity>>

    @Query("DELETE FROM chat_messages WHERE characterName = :characterName")
    suspend fun clearMessagesByCharacter(characterName: String)

    @Query("SELECT * FROM chat_messages WHERE id = :id")
    suspend fun getMessageById(id: Int): ChatMessageEntity?
}