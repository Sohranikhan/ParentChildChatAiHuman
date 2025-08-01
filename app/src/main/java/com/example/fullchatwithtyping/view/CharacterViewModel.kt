package com.example.fullchatwithtyping.view

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.fullchatwithtyping.data.CharacterData
import com.example.fullchatwithtyping.data.ChatMessageRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class SharedViewModel(
    private val repository: ChatMessageRepository
) : ViewModel() {
    private val _selectedCharacter = MutableStateFlow<CharacterData?>(null)
    val selectedCharacter: StateFlow<CharacterData?> = _selectedCharacter.asStateFlow()

    fun updateCharacter(character: CharacterData) {
        _selectedCharacter.value = character
    }
    private val _messages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val messages: StateFlow<List<ChatMessage>> = _messages.asStateFlow()

    init {
        viewModelScope.launch {
            _selectedCharacter.collectLatest { character ->
                if (character != null) {
                    repository.getMessagesByCharacter(character.name).collect { messages ->
                        _messages.value = messages.sortedBy { it.id }
                    }
                } else {
                    _messages.value = emptyList()
                }
            }
        }
    }


    fun getMessages(): List<ChatMessage> = _messages.value

    fun addMessage(message: ChatMessage) {
        viewModelScope.launch {
            try {
                repository.insertMessage(message)
            } catch (e: Exception) {
                Log.e("SharedViewModel", "Failed to add message", e)
            }
        }
    }

    fun updateMessage(message: ChatMessage) {
        viewModelScope.launch {
            try {
                repository.updateMessage(message)
                if (message.characterName == _selectedCharacter.value?.name) {
                    _messages.update { currentMessages ->
                        currentMessages.map { if (it.id == message.id) message else it }
                    }
                }
            } catch (e: Exception) {
                Log.e("SharedViewModel", "Failed to update message", e)
            }
        }
    }

    fun deleteMessage(message: ChatMessage) {
        viewModelScope.launch {
            try {
                repository.deleteMessage(message)
                if (message.characterName == _selectedCharacter.value?.name) {
                    _messages.update { currentMessages ->
                        currentMessages.filterNot { it.id == message.id }
                    }
                }
            } catch (e: Exception) {
                Log.e("SharedViewModel", "Failed to delete message", e)
            }
        }
    }

    fun clearMessagesByCharacter(characterName: String) {
        viewModelScope.launch {
            try {
                repository.clearMessagesByCharacter(characterName)
                if (characterName == _selectedCharacter.value?.name) {
                    _messages.value = emptyList()
                }
            } catch (e: Exception) {
                Log.e("SharedViewModel", "Failed to clear messages", e)
            }
        }
    }
}