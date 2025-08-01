package com.example.fullchatwithtyping.data

import android.util.Log
import com.example.fullchatwithtyping.view.User
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import okhttp3.OkHttpClient
import okhttp3.Request

class RealChatRepository(
    private val messageDao: RealMessageDao,
    private val baseUrl: String = "http://192.168.18.67:3000"
) {
    private val client = OkHttpClient()
    private val TAG = "RealChatRepository"

    suspend fun insertMessage(message: RealMessageEntity) {
        withContext(Dispatchers.IO) { // Ensure DB operations are off main thread
            messageDao.insertMessage(message)
        }
    }

    suspend fun getMessagesBetweenUsers(userId: String, otherId: String): List<RealMessageEntity> {
        return withContext(Dispatchers.IO) { // Ensure DB operations are off main thread
            messageDao.getChatMessages(userId, otherId)
        }
    }

    data class Conversation(
        val userId: String,
        val name: String,
        val avatarUrl: String,
        val lastMessage: String,
        val timestamp: Long
    )

    suspend fun getAllConversations(userId: String): List<Conversation> = withContext(Dispatchers.IO) {
        try {
            val allMessages = messageDao.getAllMessages()
            if (allMessages.isEmpty()) {
                Log.d(TAG, "No messages found for user: $userId")
                return@withContext emptyList()
            }

            // Group messages by conversation partner
            val grouped = allMessages.groupBy { if (it.senderId == userId) it.receiverId else it.senderId }

            // Fetch user info for each conversation concurrently
            grouped.map { (otherUserId, msgs) ->
                async {
                    val lastMsg = msgs.maxByOrNull { it.timestamp }
                    if (lastMsg == null) {
                        Log.w(TAG, "No messages for conversation with user: $otherUserId")
                        return@async null
                    }

                    val user = try {
                        fetchUserFromApi(otherUserId)
                    } catch (e: Exception) {
                        Log.e(TAG, "Failed to fetch user $otherUserId: ${e.message}")
                        User(_id = otherUserId, name = "Unknown", avatarUri = "", email = "")
                    }

                    Conversation(
                        userId = otherUserId,
                        name = user.name,
                        avatarUrl = user.avatarUri,
                        lastMessage = lastMsg.text,
                        timestamp = lastMsg.timestamp
                    )
                }
            }.awaitAll()
                .filterNotNull() // Remove null conversations
                .sortedByDescending { it.timestamp }
        } catch (e: Exception) {
            Log.e(TAG, "Error in getAllConversations: ${e.message}")
            emptyList() // Return empty list on failure
        }
    }

    suspend fun fetchUserFromApi(userId: String): User = withContext(Dispatchers.IO) {
        try {
            val request = Request.Builder()
                .url("$baseUrl/users/$userId")
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    throw Exception("Failed to fetch user: ${response.code} ${response.message}")
                }

                val body = response.body?.string() ?: throw Exception("Empty response body")
                val json = JSONObject(body)

                User(
                    _id = json.getString("_id"),
                    name = json.getString("name"),
                    avatarUri = json.optString("avatarUri", ""),
                    email = json.optString("email", "")
                )
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error fetching user $userId: ${e.message}")
            throw e // Rethrow to let caller handle
        }
    }

    suspend fun saveMessageToServer(message: RealMessageEntity) {
        withContext(Dispatchers.IO) {
            try {
                val json = JSONObject().apply {
                    put("senderId", message.senderId)
                    put("receiverId", message.receiverId)
                    put("text", message.text)
                    put("timestamp", message.timestamp)
                }
                val requestBody = json.toString().toRequestBody("application/json".toMediaType())
                val request = Request.Builder()
                    .url("$baseUrl/messages")
                    .post(requestBody)
                    .build()
                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        Log.e(TAG, "Failed to save message: ${response.code} ${response.message}")
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error saving message to server: ${e.message}")
            }
        }
    }
}

data class User(
    val _id: String,
    val name: String,
    val avatarUri: String,
    val email: String
)
