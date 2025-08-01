package com.example.fullchatwithtyping.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "messages")
data class RealMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val _id: String,
    val senderId: String,
    val receiverId: String,
    val text: String,
    val timestamp: Long
) {
    fun toDomain(): Message = Message(
        _id = (_id ?: "") as String,
        senderId = senderId,
        receiverId = receiverId,
        text = text,
        timestamp = timestamp
    )
}

data class Message(
    val _id: String = "",
    val senderId: String,
    val receiverId: String,
    val text: String,
    val timestamp: Long
) {
    fun toEntity(): RealMessageEntity = RealMessageEntity(
        _id = _id,
        senderId = senderId,
        receiverId = receiverId,
        text = text,
        timestamp = timestamp
    )
}
