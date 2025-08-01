package com.example.fullchatwithtyping.view


import android.util.Log
import androidx.lifecycle.LiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.fullchatwithtyping.SocketService
import com.example.fullchatwithtyping.data.Message
import com.example.fullchatwithtyping.data.RealChatRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.json.JSONObject
import androidx.lifecycle.MutableLiveData // Added import

class ChatViewModel(
    private val repository: RealChatRepository
) : ViewModel() {
    private val TAG = "ChatViewModel"

    private val _messages = MutableLiveData<List<Message>>(emptyList())
    val messages: LiveData<List<Message>> = _messages

    private val _conversations = MutableStateFlow<List<RealChatRepository.Conversation>>(emptyList())
    val conversations = _conversations.asStateFlow()

    private val _onlineUsers = MutableStateFlow<List<User>>(emptyList())
    val onlineUsers = _onlineUsers.asStateFlow()

    var currentUserId: String = ""
    var socketService: SocketService? = null

    private var currentReceiverId: String? = null

    // Reset messages for a new receiverId
    fun setReceiverId(receiverId: String) {
        if (currentReceiverId != receiverId) {
            Log.d(TAG, "Switching to receiverId: $receiverId, clearing messages")
            currentReceiverId = receiverId
            _messages.postValue(emptyList()) // Clear messages immediately
            loadMessages(receiverId)
        }
    }
    /** Load conversations (last messages per user) */
    fun loadConversations(currentUserId: String) {
        this.currentUserId = currentUserId
        viewModelScope.launch {
            try {
                Log.d(TAG, "Loading conversations for user: $currentUserId")
                val convs = repository.getAllConversations(currentUserId)
                _conversations.value = convs
                Log.d(TAG, "Loaded ${convs.size} conversations")
            } catch (e: Exception) {
                Log.e(TAG, "Error loading conversations: ${e.message}")
                _conversations.value = emptyList()
            }
        }
    }

    /** Handle incoming message from socket */
    fun handleIncomingMessage(data: JSONObject) {
        try {
            val message = Message(
                _id = data.optString("_id"),
                senderId = data.getString("senderId"),
                receiverId = data.getString("receiverId"),
                text = data.getString("text"),
                timestamp = data.getLong("timestamp")
            )

            viewModelScope.launch(Dispatchers.IO) {
                try {
                    repository.insertMessage(message.toEntity())
                    // Update UI on main thread after DB operation
                    viewModelScope.launch(Dispatchers.Main) {
                        _messages.value = _messages.value + message
                        // Refresh conversations to reflect new message
                        if (message.senderId == currentUserId || message.receiverId == currentUserId) {
                            loadConversations(currentUserId)
                        }
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Error saving incoming message: ${e.message}")
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error parsing incoming message: ${e.message}")
        }
    }

    /** Send message via socket service */
    fun sendMessage(receiverId: String, text: String) {
        val message = Message(
            senderId = currentUserId,
            receiverId = receiverId,
            text = text,
            timestamp = System.currentTimeMillis()
        )

        viewModelScope.launch(Dispatchers.IO) {
            try {
                // Save to local DB and server
                repository.insertMessage(message.toEntity())
                repository.saveMessageToServer(message.toEntity())
                // Update UI on main thread after DB operation
                viewModelScope.launch(Dispatchers.Main) {
                    _messages.value = _messages.value + message
                    // Refresh conversations to reflect new message
                    loadConversations(currentUserId)
                }
                // Send via SocketService if bound
                socketService?.sendMessage(
                    senderId = message.senderId,
                    receiverId = message.receiverId,
                    text = message.text,
                    timestamp = message.timestamp
                )
            } catch (e: Exception) {
                Log.e(TAG, "Error sending message: ${e.message}")
            }
        }
    }

    /** Update online users from SocketService callback */
    fun updateOnlineUsers(users: List<User>) {
        Log.d(TAG, "Updating online users: $users")
        _onlineUsers.value = users
    }

    /** Load messages from Room for specific user */
    fun loadMessages(otherUserId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                Log.d(TAG, "Loading messages between $currentUserId and $otherUserId")
                val localMsgs = repository.getMessagesBetweenUsers(currentUserId, otherUserId)
                    .map { it.toDomain() }
                // Update UI on main thread
                viewModelScope.launch(Dispatchers.Main) {
                    _messages.value = localMsgs
                    Log.d(TAG, "Loaded ${localMsgs.size} messages")
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error loading messages: ${e.message}")
                _messages.value = emptyList()
            }
        }
    }
}


//class ChatViewModel(
//    private val repository: RealChatRepository
//) : ViewModel() {
//
//    private val _messages = MutableStateFlow<List<Message>>(emptyList())
//    val messages = _messages.asStateFlow()
//
//    private lateinit var socket: Socket
//    var currentUserId: String = ""
//
//    fun connectSocket(userId: String?) {
//        try {
//            if (userId != null){
//                currentUserId = userId
//            }
//            socket = IO.socket("http://192.168.18.67:3000")
//            socket.connect()
//
//            // Join user-specific room
//            socket.emit("join", currentUserId)
//
//            // Listen for incoming messages
//            socket.on("receiveMessage") { args ->
//                if (args.isNotEmpty()) {
//                    val data = args[0] as JSONObject
//                    val message = Message(
//                        _id = data.optString("_id"),
//                        senderId = data.getString("senderId"),
//                        receiverId = data.getString("receiverId"),
//                        text = data.getString("text"), // FIX: use text field
//                        timestamp = data.getLong("timestamp")
//                    )
//
//                    viewModelScope.launch {
//                        // Save locally
//                        repository.insertMessage(message.toEntity())
//                        // Update state
//                        _messages.value = _messages.value + message
//                    }
//                }
//            }
//
//        } catch (e: Exception) {
//            e.printStackTrace()
//        }
//    }
//
//    fun sendMessage(senderId: String?, receiverId: String, text: String) {
//        val message = Message(
//            senderId = currentUserId,
//            receiverId = receiverId,
//            text = text,
//            timestamp = System.currentTimeMillis()
//        )
//
//        Log.d("message", message.toString())
//
//        // Send via socket
//        val json = JSONObject().apply {
//            put("senderId", message.senderId)
//            put("receiverId", message.receiverId)
//            put("text", message.text)
//            put("timestamp", message.timestamp)
//        }
//        socket.emit("sendMessage", json)
//
//        // Save locally and remotely
//        viewModelScope.launch {
//            repository.insertMessage(message.toEntity()) // Save to Room
//            repository.saveMessageToServer(message.toEntity())      // Save to MongoDB
//        }
//
//        // Update UI immediately
//        _messages.value = _messages.value + message
//    }
//
//    fun com.example.fullchatwithtyping.data.Message.toEntity(): RealMessageEntity {
//        return RealMessageEntity(
//            _id = this._id ?: "",  // Room requires non-null, fallback to empty string
//            senderId = this.senderId,
//            receiverId = this.receiverId,
//            text = this.text,
//            timestamp = this.timestamp
//        )
//    }
//
//    // Convert RealMessageEntity -> Message (optional for reading back)
//    fun RealMessageEntity.toDomain(): com.example.fullchatwithtyping.data.Message {
//        return Message(
//            _id = this._id,
//            senderId = this.senderId,
//            receiverId = this.receiverId,
//            text = this.text,
//            timestamp = this.timestamp
//        )
//    }
//
//    fun loadMessages(otherUserId: String) {
//        viewModelScope.launch {
//            val localMsgs = repository.getMessagesBetweenUsers(currentUserId, otherUserId)
//                .map { it.toDomain() }   // Convert each entity to domain model
//            _messages.value = localMsgs
//        }
//    }
//}
