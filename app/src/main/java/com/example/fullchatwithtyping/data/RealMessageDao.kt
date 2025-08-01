package com.example.fullchatwithtyping.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface RealMessageDao {
    @Query("SELECT * FROM messages WHERE (senderId = :userId AND receiverId = :otherId) OR (senderId = :otherId AND receiverId = :userId) ORDER BY timestamp ASC")
    suspend fun getChatMessages(userId: String, otherId: String): List<RealMessageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: RealMessageEntity)

    @Query("SELECT * FROM messages")
    suspend fun getAllMessages(): List<RealMessageEntity>

}

