package com.example.fullchatwithtyping.view

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExitToApp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults.topAppBarColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import coil.compose.rememberAsyncImagePainter
import com.example.fullchatwithtyping.ui.theme.PrimaryGreen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(authViewModel: AuthViewModel, navController: NavController) {
    val user by authViewModel.currentUser.observeAsState()
    val baseUrl = "https://parents.akdevz.online"
    // Safely handle avatar (convert String to Uri if exists)
    var avatarUri by remember {
        mutableStateOf<Uri?>(
            user?.avatarUri?.let { Uri.parse(it) }
        )
    }
    var name by remember { mutableStateOf(user?.name ?: "") }
    val email = user?.email ?: ""

    val context = LocalContext.current

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            avatarUri = uri
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Profile") },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { authViewModel.signOut(context) }) {
                        Icon(Icons.Default.ExitToApp, tint= Color.Yellow , contentDescription = "Exit")
                    }
                },
                colors = topAppBarColors(
                    containerColor = Color(1, 93, 80),
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White
                )
            )
        },
        content = { innerPadding ->
            Column(
                modifier = Modifier
                    .background(Color(0xFF2E2E2E))
                    .padding(innerPadding)
                    .padding(vertical = 20.dp)
                    .fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Avatar with Edit Button overlay
                Box(
                    modifier = Modifier.size(110.dp),
                    contentAlignment = Alignment.BottomEnd
                ) {
                    // Show remote image or selected image
                    Image(
                        painter = rememberAsyncImagePainter(
                            model = if (avatarUri.toString().startsWith("content:") || avatarUri.toString().startsWith("file:"))
                                avatarUri
                            else
                                "$baseUrl${avatarUri}",
                        ),
                        contentDescription = "Profile Picture",
                        modifier = Modifier
                            .size(100.dp)
                            .clip(CircleShape)
                            .border(2.dp, Color.Gray, CircleShape),
                        contentScale = ContentScale.Crop
                    )

                    IconButton(
                        onClick = { launcher.launch("image/*") },
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(PrimaryGreen)
                    ) {
                        Icon(Icons.Default.Edit, tint = Color.White, contentDescription = "Edit Avatar")
                    }
                }

                Spacer(Modifier.height(16.dp))

                // Name Input
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Name", color = Color.White) },
                    textStyle = TextStyle(color = Color.White),
                    colors = TextFieldDefaults.outlinedTextFieldColors(
                        focusedBorderColor = Color.White,
                        unfocusedBorderColor = Color.White,
                        cursorColor = Color.White,
                        focusedLabelColor = Color.White,
                        unfocusedLabelColor = Color.White,
                    )
                )

                Spacer(Modifier.height(8.dp))

                // Email (read-only)
                OutlinedTextField(
                    value = email,
                    onValueChange = {},
                    label = { Text("Email", color = Color.White) },
                    textStyle = TextStyle(color = Color.White),
                    enabled = false,
                    colors = TextFieldDefaults.outlinedTextFieldColors(
                        disabledBorderColor = Color.White,
                        disabledTextColor = Color.White,
                        disabledLabelColor = Color.White,
                        cursorColor = Color.White
                    )
                )

                Spacer(Modifier.height(16.dp))

                // Update Profile Button
                Button(
                    onClick = {
                        if (user != null) {
                            authViewModel.updateProfile(
                                name = name,
                                avatarUri = avatarUri,
                                context = context,
                                onComplete = { success, err ->
                                    if (!success) {
                                        Toast.makeText(context, err ?: "Profile update failed", Toast.LENGTH_SHORT).show()
                                    } else {
                                        Toast.makeText(context, "Profile updated!", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                function = {
                                    navController.popBackStack()
                                }
                            )
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PrimaryGreen,
                        contentColor = Color.White
                    )
                ) {
                    Text("Update Profile")
                }
            }
        }
    )
}
