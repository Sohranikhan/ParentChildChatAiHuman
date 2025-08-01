package com.example.fullchatwithtyping.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.fullchatwithtyping.view.ChatMessage

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Entity(tableName = "chat_messages")
data class ChatMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val text: String,
    val isUser: Boolean,
    val characterName: String,
    val timestamp: Long = System.currentTimeMillis()
)


class ChatMessageRepository(private val dao: ChatMessageDao) {
    fun getMessagesByCharacter(characterName: String): Flow<List<ChatMessage>> {
        return dao.getMessagesByCharacter(characterName).map { entities ->
            entities.map { ChatMessage(it.id, it.text, it.isUser, it.characterName) }
        }
    }

    suspend fun insertMessage(message: ChatMessage) {
        dao.insertMessage(ChatMessageEntity(text = message.text, isUser = message.isUser, characterName = message.characterName))
    }

    suspend fun updateMessage(message: ChatMessage) {
        dao.updateMessage(ChatMessageEntity(id = message.id, text = message.text, isUser = message.isUser, characterName = message.characterName))
    }

    suspend fun deleteMessage(message: ChatMessage) {
        dao.deleteMessage(ChatMessageEntity(id = message.id, text = message.text, isUser = message.isUser, characterName = message.characterName))
    }

    suspend fun clearMessagesByCharacter(characterName: String) {
        dao.clearMessagesByCharacter(characterName)
    }

    suspend fun getMessageById(id: Int): ChatMessage? {
        return dao.getMessageById(id)?.let { ChatMessage(it.id, it.text, it.isUser, it.characterName) }
    }
}