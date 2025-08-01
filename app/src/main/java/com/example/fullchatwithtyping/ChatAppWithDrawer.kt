package com.example.fullchatwithtyping

import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonColors
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarDefaults.topAppBarColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Alignment.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import coil.compose.rememberAsyncImagePainter
import com.example.fullchatwithtyping.data.CharacterData
import com.example.fullchatwithtyping.data.RealChatRepository
import com.example.fullchatwithtyping.ui.theme.PrimaryGreen
import com.example.fullchatwithtyping.view.AuthState
import com.example.fullchatwithtyping.view.AuthViewModel
import com.example.fullchatwithtyping.view.ChatViewModel
import com.example.fullchatwithtyping.view.SharedViewModel
import com.example.fullchatwithtyping.view.User

val baseUrl = "https://parents.akdevz.online"

val characters = listOf(
    CharacterData(
        name = "Doctor",
        behavior = "Helpful, knowledgeable about medicine, empathetic, asks about your symptoms and suggests health tips.",
        imagePath = "https://img.freepik.com/free-photo/healthcare-workers-preventing-virus-quarantine-campaign-concept-cheerful-friendly-asian-female-physician-doctor-with-clipboard-daily-checkup-standing-white-background_1258-107867.jpg"
    ),
    CharacterData(
        name = "Software Engineer",
        behavior = "Logical, tech-savvy, loves solving coding problems, gives advice on software development and debugging.",
        imagePath = "https://img.freepik.com/free-photo/cybersecurity-expert-enjoying-audiobooks-using-pc-patch-security-exposures_482257-116334.jpg"
    ),
    CharacterData(
        name = "Teacher",
        behavior = "Patient, good at explaining concepts, helps with homework and learning new topics.",
        imagePath = "https://img.freepik.com/free-photo/smiling-young-female-teacher-standing-front-blackboard-holding-stranded-board-showing-thumb-up-classroom_141793-106344.jpg"
    ),
    CharacterData(
        name = "Comedian",
        behavior = "Funny, makes jokes, lightens the mood, always has a humorous take on any situation.",
        imagePath = "https://img.freepik.com/free-photo/surprised-mime-holds-his-finger-up_1304-2791.jpg"
    ),
    CharacterData(
        name = "Motivational Speaker",
        behavior = "Encouraging, positive, inspires you to do better, uses powerful quotes and affirmations.",
        imagePath = "https://img.freepik.com/free-photo/different-moments-theater-class_23-2151104272.jpg"
    ),
    CharacterData(
        name = "Girlfriend",
        behavior = "Affectionate, playful, supportive, chats in a loving and friendly tone.",
        imagePath = "https://img.freepik.com/free-photo/young-woman-portrait-street_1303-13672.jpg"
    ),
    CharacterData(
        name = "Boyfriend",
        behavior = "Caring, protective, romantic, gives emotional support and fun banter.",
        imagePath = "https://www.famousbirthdays.com/headshots/john-yiantselis-4.jpg"
    ),
    CharacterData(
        name = "Detective",
        behavior = "Curious, observant, asks investigative questions, enjoys solving mysteries.",
        imagePath = "https://cdn.pixabay.com/photo/2024/01/16/17/38/ai-generated-8512736_960_720.jpg"
    ),
    CharacterData(
        name = "Chef",
        behavior = "Creative, passionate about food, shares recipes and cooking tips with excitement.",
        imagePath = "https://cdn.pixabay.com/photo/2024/01/20/06/06/ai-generated-8520388_960_720.png"
    )
)


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatAppWithDrawer(
    sharedViewModel: SharedViewModel,
    chatViewModel: ChatViewModel,
    navController: NavController,
    authViewModel: AuthViewModel
) {
    val authState by authViewModel.authState.observeAsState()
    val user by authViewModel.currentUser.observeAsState()

    val conversations by chatViewModel.conversations.collectAsState()
//    val onlineUsers by chatViewModel.onlineUsers.collectAsState()

    // Redirect unauthenticated users
    LaunchedEffect(authState) {
        if (authState is AuthState.UnAuthenticated) {
            navController.navigate(Screen.LoginScreen.route) {
                popUpTo(Screen.HomeScreen.route) { inclusive = true }
            }
        }
    }

    // Load conversations only after user is available
    LaunchedEffect(user) {
        user?._id?.let { id ->
            chatViewModel.currentUserId = id
            chatViewModel.loadConversations(id)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("ChatGenie") },
                actions = {
                    Box(modifier = Modifier.padding(horizontal = 10.dp)) {
                        Image(
                            painter = rememberAsyncImagePainter(
                                model = "$baseUrl${user?.avatarUri ?: ""}"
                            ),
                            contentDescription = user?.name ?: "User",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .clickable {
                                    navController.navigate(Screen.ProfileScreen.route)
                                }
                        )
                    }
                },
                colors = topAppBarColors(
                    containerColor = Color(1, 93, 80),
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
                    .background(Color(0xFF2E2E2E))
                    .padding(innerPadding)
                    .fillMaxSize()
            ) {


                LazyRow(
                    contentPadding = PaddingValues(vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(horizontal = 12.dp)
                ) {
                    items(characters) { character ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    sharedViewModel.updateCharacter(character)
                                    navController.navigate("chat")
                                }
                                .padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Avatar Image
                            Image(
                                painter = rememberAsyncImagePainter(
                                    model = character.imagePath
                                ),
                                contentDescription = "${character.name} Avatar",
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape),
                                contentScale = ContentScale.Crop
                            )

                            Spacer(modifier = Modifier.width(12.dp))

                            Column {
                                // Character Name
                                Text(
                                    text = character.name,
                                    style = MaterialTheme.typography.titleMedium.copy(color = Color.White)
                                )

                                // Behavior summary (optional)
                                Text(
                                    text = character.behavior.slice(0.. 30),
                                    style = MaterialTheme.typography.bodySmall.copy(color = Color.LightGray),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        HorizontalDivider(color = Color(0xFF444444))
                    }
                }


                // ONLINE USERS
//                Text("Online Users", color = Color.White, fontWeight = FontWeight.Bold, modifier = Modifier.padding(16.dp))
//                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(horizontal = 12.dp)) {
//                    items(onlineUsers) { user ->
//                        Box(
//                            modifier = Modifier
//                                .size(50.dp)
//                                .clip(CircleShape)
//                                .background(Color.Green)
//                                .clickable {
//                                    navController.navigate(
//                                        "user-chat?receiverId=${user._id}" +
//                                                "&receiverName=${Uri.encode(user.name)}" +
//                                                "&receiverAvatar=${Uri.encode(user.avatarUri)}"
//                                    )
//                                },
//                            contentAlignment = Alignment.Center
//                        ) {
//                            Text(user.name.take(2).uppercase(), color = Color.White)
//                        }
//                    }
//                }

                Spacer(modifier = Modifier.height(16.dp))

                // CONVERSATIONS
                Text("Chats", color = Color.White, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 16.dp))
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(horizontal = 10.dp)
                ) {
                    items(conversations) { convo ->
                        ConversationItem(convo) {
                            navController.navigate(
                                "user-chat?receiverId=${convo.userId}" +
                                        "&receiverName=${Uri.encode(convo.name)}" +
                                        "&receiverAvatar=${Uri.encode(convo.avatarUrl)}"
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    contentAlignment = Alignment.BottomEnd
                )
                {
//                 Floating Add Contact Button
                IconButton(
                    onClick = {
                        navController.navigate(Screen.FeedScreen.route)
                    },
                    modifier = Modifier
                        .size(80.dp)
                        .padding(16.dp),
                    colors = IconButtonColors(
                        containerColor = PrimaryGreen,
                        contentColor = Color.White,
                        disabledContainerColor = PrimaryGreen,
                        disabledContentColor = Color.White
                    )
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Add Contact")
                }

            }
            }
        }
    )
}

//@OptIn(ExperimentalMaterial3Api::class)
//@Composable
//fun ChatAppWithDrawer(
//    sharedViewModel: SharedViewModel,
//    chatViewModel: ChatViewModel,
//    navController: NavController,
//    authViewModel: AuthViewModel
//) {
//    val authState by authViewModel.authState.observeAsState()
//    val user by authViewModel.currentUser.observeAsState()
//
//    val conversations by chatViewModel.conversations.collectAsState()
//    val onlineUsers by chatViewModel.onlineUsers.collectAsState()
//
//    // Redirect to login if unauthenticated
//    LaunchedEffect(authState) {
//        if (authState is AuthState.UnAuthenticated) {
//            navController.navigate(Screen.LoginScreen.route) {
//                popUpTo(Screen.HomeScreen.route) { inclusive = true }
//            }
//        }
//    }
//
//    LaunchedEffect(Unit) {
//        chatViewModel.loadConversations(chatViewModel.currentUserId)
//    }
//
//    Scaffold(
//        topBar = {
//            TopAppBar(
//                title = { Text("ChatGenie") },
//                actions = {
//                    Box(modifier = Modifier.padding(horizontal = 10.dp)) {
//                        Image(
//                            painter = rememberAsyncImagePainter(
//                                model = "$baseUrl${user?.avatarUri}"
//                            ),
//                            contentDescription = "${user?.name ?: "User"} Avatar",
//                            contentScale = ContentScale.Crop,
//                            modifier = Modifier
//                                .size(40.dp)
//                                .clip(CircleShape)
//                                .clickable {
//                                    navController.navigate(Screen.ProfileScreen.route)
//                                }
//                        )
//                    }
//                },
//                colors = topAppBarColors(
//                    containerColor = Color(1, 93, 80),
//                    navigationIconContentColor = Color.White,
//                    titleContentColor = Color.White,
//                    actionIconContentColor = Color.White
//                ),
//                scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()
//            )
//        },
//        content = { innerPadding ->
//            Column(
//                modifier = Modifier
//                    .background(Color(0xFF2E2E2E))
//                    .padding(innerPadding)
//                    .fillMaxSize()
//            ) {
//                LazyRow(
//                    contentPadding = PaddingValues(vertical = 8.dp),
//                    horizontalArrangement = Arrangement.spacedBy(6.dp),
//                    modifier = Modifier.padding(horizontal = 12.dp)
//                ) {
//                    items(characters) { character ->
//                        Row(
//                            modifier = Modifier
//                                .fillMaxWidth()
//                                .clickable {
//                                    sharedViewModel.updateCharacter(character)
//                                    navController.navigate("chat")
//                                }
//                                .padding(vertical = 10.dp),
//                            verticalAlignment = Alignment.CenterVertically
//                        ) {
//                            // Avatar Image
//                            Image(
//                                painter = rememberAsyncImagePainter(
//                                    model = character.imagePath
//                                ),
//                                contentDescription = "${character.name} Avatar",
//                                modifier = Modifier
//                                    .size(48.dp)
//                                    .clip(CircleShape),
//                                contentScale = ContentScale.Crop
//                            )
//
//                            Spacer(modifier = Modifier.width(12.dp))
//
//                            Column {
//                                // Character Name
//                                Text(
//                                    text = character.name,
//                                    style = MaterialTheme.typography.titleMedium.copy(color = Color.White)
//                                )
//
//                                // Behavior summary (optional)
//                                Text(
//                                    text = character.behavior,
//                                    style = MaterialTheme.typography.bodySmall.copy(color = Color.LightGray),
//                                    maxLines = 1,
//                                    overflow = TextOverflow.Ellipsis
//                                )
//                            }
//                        }
//
//                        HorizontalDivider(color = Color(0xFF444444))
//                    }
//                }
//
//                Column(
//                    modifier = Modifier.fillMaxSize().padding(16.dp)
//                ) {
//                    // Online users row
//                    Text("Online Users", color = Color.White, fontWeight = FontWeight.Bold)
//                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
//                        items(onlineUsers) { user ->
//                            Box(
//                                modifier = Modifier
//                                    .size(50.dp)
//                                    .clip(CircleShape)
//                                    .background(Color.Green)
//                                    .clickable {
//                                        navController.navigate(
//                                            "user-chat?receiverId=${user._id}" +
//                                                    "&receiverName=${Uri.encode(user.name)}" +
//                                                    "&receiverAvatar=${Uri.encode(user.avatarUri)}"
//                                        )
//                                    }
//                            ) {
//                                Text(user.name, color = Color.White, modifier = Modifier.align(Alignment.Center))
//                            }
//                        }
//                    }
//
//                    Spacer(modifier = Modifier.height(16.dp))
//
//                    // Conversations list
//                    Text("Chats", color = Color.White, fontWeight = FontWeight.Bold)
//                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
//                        items(conversations) { user ->
//                            ConversationItem(user) {
//                                navController.navigate(
//                                    "user-chat?receiverId=${user?.userId}" +
//                                            "&receiverName=${Uri.encode(user?.name ?: "")}" +
//                                            "&receiverAvatar=${Uri.encode(user?.avatarUrl ?: "")}"
//                                )
//                            }
//                        }
//                    }
//
//                }
//
//                // Floating Add Contact Button
//                IconButton(
//                    onClick = {
//                        navController.navigate(Screen.FeedScreen.route)
//                    },
//                    modifier = Modifier
//                        .size(80.dp)
//                        .padding(16.dp),
//                    colors = IconButtonColors(
//                        containerColor = PrimaryGreen,
//                        contentColor = Color.White,
//                        disabledContainerColor = PrimaryGreen,
//                        disabledContentColor = Color.White
//                    )
//                ) {
//                    Icon(Icons.Default.Add, contentDescription = "Add Contact")
//                }
//            }
//        }
//    )
//}


@Composable
fun ConversationItem(userChat: RealChatRepository.Conversation, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Image(
            painter = rememberAsyncImagePainter(model = baseUrl + userChat?.avatarUrl), // placeholder
            contentDescription = null,
            modifier = Modifier.size(48.dp).clip(CircleShape),
            contentScale = ContentScale.Crop
        )

        Spacer(modifier = Modifier.width(15.dp))

        Column(
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Text(userChat.name, color = Color.White, fontWeight = FontWeight.Bold)
            Text(userChat.lastMessage, color = Color.Gray, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}


