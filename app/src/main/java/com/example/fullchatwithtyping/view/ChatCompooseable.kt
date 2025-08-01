package com.example.fullchatwithtyping.view

import android.util.Log
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonColors
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarDefaults.topAppBarColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.InspectableModifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import coil.compose.rememberAsyncImagePainter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import com.example.fullchatwithtyping.data.CharacterData
import timber.log.Timber

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatComposeable(sharedViewModel: SharedViewModel = viewModel(), navController: NavController
) {
    val client = remember { OkHttpClient() }
    var chatInput by remember { mutableStateOf("") }
    val messages by sharedViewModel.messages.collectAsState() // Collect StateFlow
    val selectedCharacter by sharedViewModel.selectedCharacter.collectAsState()
    val coroutineScope = rememberCoroutineScope()
    var editingMessage by remember { mutableStateOf<ChatMessage?>(null) }
    var editText by remember { mutableStateOf("") }
    val listState = rememberLazyListState()
    val focusManager = LocalFocusManager.current


    suspend fun getChatGptResponse(
        messages: JSONArray,
        selectedCharacter: CharacterData,
        client: OkHttpClient,
    ): String = withContext(Dispatchers.IO) {
        
        val mediaType = "application/json".toMediaType()

        // Create the system prompt for the character
        val systemPrompt = JSONObject().apply {
            put("role", "system")
            put("content", "You are ${selectedCharacter.name}, a ${selectedCharacter.behavior} who responds with their accent. Match the tone and style of a humble personality, and reflect the natural expressions of someone with that accent. Use emojis for a lively chat and keep responses short and meaningful.")
        }

        // Create the messages array, starting with the system prompt
        val messagesArray = JSONArray().apply {
            put(systemPrompt)
            // Add all messages from the input JSONArray
            for (i in 0 until messages.length()) {
                put(messages.getJSONObject(i))
            }
        }

        val jsonBody = JSONObject().apply {
            put("model", "gpt-3.5-turbo") // Use a more common model or make configurable
            put("messages", messagesArray)
        }

        val requestBody = jsonBody.toString().toRequestBody(mediaType)
//        Log.d("ChatGPT" , jsonBody.toString())

        val request = Request.Builder()
            .url(url)
            .post(requestBody)
            .header("Authorization", "Bearer $apiKey")
            .header("Content-Type", "application/json")
            .build()

        try {
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    Log.e(
                        "ChatGPT",
                        "Unsuccessful response: ${response.code} - ${response.message}"
                    )
                    return@withContext "Failed to get a valid response"
                }

                val responseBody = response.body?.string() ?: return@withContext "Empty response body"

                val json = JSONObject(responseBody)

                val choices = json.getJSONArray("choices")


                val messageObj = choices.getJSONObject(0).getJSONObject("message")

                messageObj.getString("content").trim()
            }
        }
            catch (e: Exception) {
            Log.e("ChatGPT", "Unexpected error in API call", e)
            "Error: ${e.message}"
        }
    }

    suspend fun sendChatMessage(
        chatInput: String,
        character: CharacterData,
        client: OkHttpClient,
        viewModel: SharedViewModel,
        onClearInput: () -> Unit
    ) {
        if (chatInput.isNotBlank()) {
            onClearInput()

            // Add user message to ViewModel
            val userMessage = ChatMessage(text = chatInput, isUser = true, characterName = character.name)
            viewModel.addMessage(userMessage)

            // Get conversation history from ViewModel
            val fullMessageList = JSONArray().apply {
                messages.forEach { put(it.toJSON()) }
                put(userMessage.toJSON())
            }

            // Send the message list to GPT
            val response = getChatGptResponse(fullMessageList, character, client)
            Log.d("ChatGPT",response)

            // Check for error in response
            val botMessage = if (response.startsWith("Error:") || response == "Failed to get a valid response") {
                ChatMessage(
                    text = "Sorry, I couldn't process your request. Please try again! 😔",
                    isUser = false,
                    characterName = character.name
                )
            } else {
                ChatMessage(text = response, isUser = false, characterName = character.name)
            }

            // Add bot response to ViewModel
            viewModel.addMessage(botMessage)
        }
    }
    fun onBackClick() {
        navController.popBackStack()
    }
    val sortedMessages = messages.sortedBy { it.id }
        Scaffold(
            topBar = {
                TopAppBar(

                    title = {
                        selectedCharacter?.let {
                            Row(
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Image(
                                    painter = rememberAsyncImagePainter(model = it.imagePath),
                                    contentDescription = "${it.name} Avatar",
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape),
                                    contentScale = ContentScale.Crop
                                )

                                Spacer(modifier = Modifier.width(12.dp))

                                Text(
                                    text = it.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White
                                )
                            }
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = { onBackClick() }) {
                            Icon(
                                imageVector = Icons.Default.ArrowBack,
                                contentDescription = "Back",
                                tint = Color.White
                            )
                        }
                    },
                    actions = {},
                    colors = topAppBarColors(
                        containerColor = Color(1,93,80),
                        navigationIconContentColor = Color.White,
                        titleContentColor = Color.White,
                        actionIconContentColor = Color.White
                    ),
                    scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()
                )
            },
                    content = { innerPadding ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .background(Color(0xFF1C1C1C))
                ) {
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        state = listState,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
//                        reverseLayout = true
                    ) {
                        items(sortedMessages, key = { it.id }) { message ->
                            ChatMessageCard(
                                message = message,
                                onDelete = { sharedViewModel.deleteMessage(message) }
                            )
                        }
                    }

                    if (editingMessage != null) {
                        AlertDialog(
                            onDismissRequest = { editingMessage = null },
                            title = { Text("Edit Message") },
                            text = {
                                TextField(
                                    value = editText,
                                    onValueChange = { editText = it },
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = TextFieldDefaults.colors(
                                        focusedContainerColor = Color(0xFF2E2E2E),
                                        unfocusedContainerColor = Color(0xFF3E3E3E),
                                        focusedIndicatorColor = Color.Transparent,
                                        unfocusedIndicatorColor = Color.Transparent,
                                        cursorColor = Color.White,
                                        focusedTextColor = Color.White,
                                        unfocusedTextColor = Color.Gray
                                    )
                                )
                            },
                            confirmButton = {
                                Button(
                                    onClick = {
                                        editingMessage?.let {
                                            sharedViewModel.updateMessage(it.copy(text = editText))
                                            editingMessage = null
                                        }
                                    }
                                ) { Text("Save") }
                            },
                            dismissButton = {
                                Button(onClick = { editingMessage = null }) {
                                    Text("Cancel")
                                }
                            }
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.Bottom,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 5.dp, vertical = 8.dp)
                    ) {
                        TextField(
                            value = chatInput,
                            onValueChange = { chatInput = it },
                            modifier = Modifier.weight(1f),
                            placeholder = { Text("Type a message...", color = Color.Gray) },
                            shape = RoundedCornerShape(50.dp),
                            keyboardOptions = KeyboardOptions.Default.copy(imeAction = ImeAction.Send),
                            keyboardActions = KeyboardActions(onSend = {
                                coroutineScope.launch {
                                    selectedCharacter?.let {
                                        sendChatMessage(
                                            chatInput,
                                            character = it,
                                            client,
                                            sharedViewModel
                                        ) { chatInput = "" }
                                    }
                                }
                            }),
                            colors = TextFieldDefaults.colors(
                                focusedContainerColor = Color(0xFF2E2E2E),
                                unfocusedContainerColor = Color(0xFF3E3E3E),
                                focusedIndicatorColor = Color.Transparent,
                                unfocusedIndicatorColor = Color.Transparent,
                                cursorColor = Color.White,
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.Gray
                            )
                        )
                        Spacer(modifier = Modifier.width(7.dp))
                        IconButton(
                            onClick = {
                                coroutineScope.launch {
                                    selectedCharacter?.let {
                                        sendChatMessage(
                                            chatInput,
                                            character = it,
                                            client,
                                            sharedViewModel
                                        ) {
                                            chatInput = ""
                                            focusManager.clearFocus()
                                        }
                                    }
                                    if (sortedMessages.isNotEmpty()) {
                                        listState.animateScrollToItem(sortedMessages.lastIndex)
                                    }
                                }
                            },
                            modifier = Modifier.height(55.dp).width(55.dp),
                            colors = IconButtonColors(
                                containerColor = Color(0xFF015D50),
                                contentColor = Color.LightGray,
                                disabledContainerColor = Color.Gray,
                                disabledContentColor = Color.Gray
                            ),
                            enabled = chatInput.isNotBlank(),
                        ) {
                                Icon(Icons.Default.Send, contentDescription = "Delete Message", tint = Color.White)
                        }
                    }

                        LaunchedEffect(sortedMessages.size) {
                            if (sortedMessages.isNotEmpty()) {
                                listState.animateScrollToItem(sortedMessages.lastIndex)
                            }
                        }

                }
            }
        )
    }




@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ChatMessageCard(
    message: ChatMessage,
    onDelete: () -> Unit
) {
    val backgroundColor = if (message.isUser) Color(0xFF015D50) else Color(0xFF414040)


    var showDialog by remember { mutableStateOf(false) }

    if (showDialog) {
        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text("Delete Message") },
            text = { Text("Are you sure you want to delete this message?") },
            confirmButton = {
                TextButton(onClick = {
                    onDelete()
                    showDialog = false
                },
                    colors = ButtonColors(
                        containerColor = Color(134, 3, 41, 255),
                        contentColor = Color.White,
                        disabledContentColor = Color.Gray,
                        disabledContainerColor = Color.Gray
                    )
                    ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDialog = false }) {
                    Text("Cancel", color = Color.White)
                }
            },
            containerColor = Color(1,93,80),
            textContentColor = Color(200, 248, 241, 255),
            titleContentColor = Color.White
        )
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 4.dp),
        horizontalArrangement = if (message.isUser) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            color = backgroundColor,
            shape = RoundedCornerShape(16.dp),
            tonalElevation = 2.dp,
            shadowElevation = 2.dp,
            modifier = Modifier
                .combinedClickable(
                    onClick = {},
                    onLongClick = { showDialog = true }
                )
        ) {
            Row(
                modifier = Modifier
                    .padding(horizontal = 12.dp, vertical = 8.dp)
                    .widthIn(max = 280.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = message.text,
                    color = Color.White,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    }

}