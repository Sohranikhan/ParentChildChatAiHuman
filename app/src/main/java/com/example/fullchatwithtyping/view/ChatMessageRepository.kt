package com.example.fullchatwithtyping.view

import org.json.JSONObject

data class ChatMessage(
    val id: Int = 0,
    val text: String,
    val isUser: Boolean,
    val characterName: String
) {
    fun toJSON(): JSONObject {
        return JSONObject().apply {
            put("role", if (isUser) "user" else "assistant")
            put("content", text)
            put("characterName", characterName)
        }
    }


}