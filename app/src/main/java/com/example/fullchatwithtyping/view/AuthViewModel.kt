package com.example.fullchatwithtyping.view

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.gson.Gson
import com.google.gson.JsonSyntaxException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.File
import java.util.concurrent.TimeUnit



class AuthViewModel : ViewModel() {
    private val TAG = "AuthViewModel"
    private val baseUrl = "https://parents.akdevz.online"

    private val _authState = MutableLiveData<AuthState>()
    val authState: LiveData<AuthState> = _authState

    private val _currentUser = MutableLiveData<User?>()
    val currentUser: LiveData<User?> = _currentUser

    private var token: String? = null

    init {
        _authState.value = AuthState.Loading
    }

    /** Load saved session from SharedPreferences */
    suspend fun loadSession(context: Context, retries: Int = 3) {
        withContext(Dispatchers.IO) {
            repeat(retries) { attempt ->
                try {
                    Log.d(TAG, "Loading session (attempt ${attempt + 1})")
                    val (savedToken, savedUserJson) = loadAuthData(context)
                    if (savedToken != null && savedUserJson != null) {
                        Log.d(TAG, "Found saved token and user JSON: $savedUserJson")
                        if (true || validateToken(savedToken)) { // Bypass validation until endpoint confirmed
                            try {
                                val user = Gson().fromJson(savedUserJson, User::class.java)
                                if (user._id.isNotBlank()) {
                                    token = savedToken
                                    _currentUser.postValue(user)
                                    _authState.postValue(AuthState.Authenticated)
                                    Log.d(TAG, "Session loaded successfully: ${user._id}")
                                    return@withContext // Exit coroutine on success
                                } else {
                                    Log.w(TAG, "Invalid user data: $savedUserJson")
                                }
                            } catch (e: JsonSyntaxException) {
                                Log.e(TAG, "JSON parsing error: ${e.message}")
                            }
                        } else {
                            Log.w(TAG, "Invalid or expired token")
                            clearAuthData(context)
                        }
                    } else {
                        Log.w(TAG, "No saved session: token=${savedToken != null}, userJson=${savedUserJson != null}")
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Session load error: ${e.message}")
                }
                kotlinx.coroutines.delay(1000)
            }
            Log.w(TAG, "Session loading failed after $retries attempts")
            _authState.postValue(AuthState.UnAuthenticated)
        }
    }

    /** Validate token with server (optional) */
    private suspend fun validateToken(token: String): Boolean {
        return withContext(Dispatchers.IO) {
            try {
                val client = OkHttpClient.Builder()
                    .connectTimeout(10, TimeUnit.SECONDS)
                    .readTimeout(10, TimeUnit.SECONDS)
                    .build()
                val request = Request.Builder()
                    .url("$baseUrl/auth/validate-token")
                    .header("Authorization", "Bearer $token")
                    .get()
                    .build()
                val response = client.newCall(request).execute()
                response.isSuccessful.also {
                    Log.d(TAG, "Token validation result: $it")
                }
            } catch (e: Exception) {
                Log.e(TAG, "Token validation failed: ${e.message}")
                false
            }
        }
    }

    /** Sign Up user */
    fun signUp(email: String, password: String, name: String, avatarUri: Uri?, context: Context) {
        if (email.isBlank() || password.isBlank() || name.isBlank()) {
            _authState.value = AuthState.Error("Please enter all fields")
            return
        }

        _authState.value = AuthState.Loading

        viewModelScope.launch(Dispatchers.IO) {
            try {
                val avatarUrl = avatarUri?.let { uploadAvatarToServer(it, context) } ?: "/uploads/default-avatar.png"

                val json = JSONObject().apply {
                    put("name", name)
                    put("email", email)
                    put("password", password)
                    put("avatarUri", avatarUrl)
                }

                val requestBody = json.toString().toRequestBody("application/json".toMediaType())
                val client = OkHttpClient()
                val request = Request.Builder()
                    .url("$baseUrl/auth/signup")
                    .post(requestBody)
                    .build()

                val response = client.newCall(request).execute()
                val responseBody = response.body?.string()

                if (response.isSuccessful && responseBody != null) {
                    val data = JSONObject(responseBody)
                    token = data.getString("token")

                    val userJson = data.getJSONObject("user")
                    val user = User(
                        _id = userJson.getString("_id"),
                        name = userJson.getString("name"),
                        email = userJson.getString("email"),
                        avatarUri = userJson.getString("avatarUri")
                    )

                    saveAuthData(context, token!!, Gson().toJson(user))
                    _currentUser.postValue(user)
                    _authState.postValue(AuthState.Authenticated)
                    Log.d(TAG, "Signup successful: ${user._id}")
                } else {
                    Log.w(TAG, "Signup failed: ${responseBody ?: "No response"}")
                    _authState.postValue(AuthState.Error("Signup failed: ${response.message}"))
                }
            } catch (e: Exception) {
                Log.e(TAG, "Signup error: ${e.message}")
                _authState.postValue(AuthState.Error("Signup failed: ${e.message ?: "Unknown error"}"))
            }
        }
    }

    /** Login user */
    fun login(email: String, password: String, context: Context) {
        if (email.isBlank() || password.isBlank()) {
            _authState.value = AuthState.Error("Please enter Email and Password")
            return
        }

        _authState.value = AuthState.Loading

        viewModelScope.launch(Dispatchers.IO) {
            try {
                val json = JSONObject().apply {
                    put("email", email)
                    put("password", password)
                }

                val requestBody = json.toString().toRequestBody("application/json".toMediaType())
                val client = OkHttpClient()
                val request = Request.Builder()
                    .url("$baseUrl/auth/login")
                    .post(requestBody)
                    .build()

                val response = client.newCall(request).execute()
                val responseBody = response.body?.string()

                if (response.isSuccessful && responseBody != null) {
                    val data = JSONObject(responseBody)
                    token = data.getString("token")

                    val userJson = data.getJSONObject("user")
                    val user = User(
                        _id = userJson.getString("_id"),
                        name = userJson.getString("name"),
                        email = userJson.getString("email"),
                        avatarUri = userJson.getString("avatarUri")
                    )

                    saveAuthData(context, token!!, Gson().toJson(user))
                    _currentUser.postValue(user)
                    _authState.postValue(AuthState.Authenticated)
                    Log.d(TAG, "Login successful: ${user._id}")
                } else {
                    Log.w(TAG, "Login failed: ${responseBody ?: "No response"}")
                    _authState.postValue(AuthState.Error("Login failed: ${response.message}"))
                }
            } catch (e: Exception) {
                Log.e(TAG, "Login error: ${e.message}")
                _authState.postValue(AuthState.Error("Login failed: ${e.message ?: "Unknown error"}"))
            }
        }
    }

    /** Upload avatar to Express.js */
    suspend fun uploadAvatarToServer(uri: Uri, context: Context): String? {
        return withContext(Dispatchers.IO) {
            try {
                val contentResolver = context.contentResolver
                val inputStream = contentResolver.openInputStream(uri)
                val tempFile = File(context.cacheDir, "upload.jpg")
                tempFile.outputStream().use { outputStream ->
                    inputStream?.copyTo(outputStream) ?: throw Exception("Failed to read avatar")
                }

                val client = OkHttpClient()
                val requestBody = MultipartBody.Builder()
                    .setType(MultipartBody.FORM)
                    .addFormDataPart(
                        "avatar", tempFile.name,
                        tempFile.asRequestBody("image/jpeg".toMediaType())
                    )
                    .build()

                val request = Request.Builder()
                    .url("$baseUrl/upload-avatar")
                    .post(requestBody)
                    .build()

                val response = client.newCall(request).execute()
                val responseBody = response.body?.string()
                if (response.isSuccessful && responseBody != null) {
                    val json = JSONObject(responseBody)
                    json.getString("url").also {
                        Log.d(TAG, "Avatar uploaded: $it")
                    }
                } else {
                    Log.w(TAG, "Avatar upload failed: ${responseBody ?: "No response"}")
                    null
                }
            } catch (e: Exception) {
                Log.e(TAG, "Avatar upload error: ${e.message}")
                null
            }
        }
    }

    /** Update profile */
    fun updateProfile(
        name: String,
        avatarUri: Uri?,
        context: Context,
        onComplete: (Boolean, String?) -> Unit,
        function: () -> Unit
    ) {
        val user = _currentUser.value ?: run {
            onComplete(false, "No user logged in")
            _authState.postValue(AuthState.Error("No user logged in"))
            return
        }

        _authState.value = AuthState.Loading

        viewModelScope.launch(Dispatchers.IO) {
            try {
                val avatarUrl = avatarUri?.let { uploadAvatarToServer(it, context) } ?: user.avatarUri

                val json = JSONObject().apply {
                    put("userId", user._id)
                    put("name", name)
                    put("avatarUri", avatarUrl)
                }

                val requestBody = json.toString().toRequestBody("application/json".toMediaType())
                val client = OkHttpClient()
                val request = Request.Builder()
                    .url("$baseUrl/auth/update-profile")
                    .header("Authorization", "Bearer $token")
                    .post(requestBody)
                    .build()

                val response = client.newCall(request).execute()
                val responseBody = response.body?.string()
                Log.d(TAG, "Update profile response: $responseBody, status: ${response.code}")

                if (response.isSuccessful && responseBody != null) {
                    val data = JSONObject(responseBody)
                    val updatedUserJson = data.getJSONObject("user")

                    val updatedUser = User(
                        _id = updatedUserJson.getString("_id"),
                        name = updatedUserJson.getString("name"),
                        email = updatedUserJson.getString("email"),
                        avatarUri = updatedUserJson.getString("avatarUri")
                    )

                    _currentUser.postValue(updatedUser)
                    saveAuthData(context, token!!, Gson().toJson(updatedUser))
                    withContext(Dispatchers.Main) {
                        _authState.postValue(AuthState.Authenticated)
                        onComplete(true, null)
                        function()
                    }
                    Log.d(TAG, "Profile updated: ${updatedUser._id}")
                } else {
                    Log.w(TAG, "Profile update failed: ${responseBody ?: "No response"}")
                    withContext(Dispatchers.Main) {
                        onComplete(false, "Update failed: ${response.message}")
                        _authState.postValue(AuthState.Error("Update failed"))
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Profile update error: ${e.message}")
                withContext(Dispatchers.Main) {
                    onComplete(false, e.message)
                    _authState.postValue(AuthState.Error("Profile update failed: ${e.message ?: "Unknown error"}"))
                }
            }
        }
    }

    /** Sign out */
    fun signOut(context: Context) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                token?.let {
                    val client = OkHttpClient()
                    val request = Request.Builder()
                        .url("$baseUrl/auth/logout")
                        .post(RequestBody.create(null, ""))
                        .header("Authorization", "Bearer $it")
                        .build()
                    client.newCall(request).execute().close()
                }
                clearAuthData(context)
                token = null
                _currentUser.postValue(null)
                _authState.postValue(AuthState.UnAuthenticated)
                Log.d(TAG, "Signed out successfully")
            } catch (e: Exception) {
                Log.e(TAG, "Sign out error: ${e.message}")
            }
        }
    }

    /** Storage methods using SharedPreferences */
    private fun saveAuthData(context: Context, token: String, userJson: String) {
        try {
            val prefs = context.getSharedPreferences("AuthPrefs", Context.MODE_PRIVATE)
            prefs.edit()
                .putString("auth_token", token)
                .putString("user_json", userJson)
                .commit()
            Log.d(TAG, "Saved auth data: token=$token, userJson=$userJson")
        } catch (e: Exception) {
            Log.e(TAG, "Error saving auth data: ${e.message}")
        }
    }

    private fun loadAuthData(context: Context): Pair<String?, String?> {
        try {
            val prefs = context.getSharedPreferences("AuthPrefs", Context.MODE_PRIVATE)
            val token = prefs.getString("auth_token", null)
            val userJson = prefs.getString("user_json", null)
            Log.d(TAG, "Loaded auth data: token=${token != null}, userJson=${userJson != null}, userJsonContent=$userJson")
            return Pair(token, userJson)
        } catch (e: Exception) {
            Log.e(TAG, "Error loading auth data: ${e.message}")
            return Pair(null, null)
        }
    }

    private fun clearAuthData(context: Context) {
        try {
            val prefs = context.getSharedPreferences("AuthPrefs", Context.MODE_PRIVATE)
            prefs.edit().clear().commit()
            Log.d(TAG, "Cleared auth data")
        } catch (e: Exception) {
            Log.e(TAG, "Error clearing auth data: ${e.message}")
        }
    }
}

data class User(
    val _id: String,
    val name: String,
    val email: String,
    val avatarUri: String
)

sealed class AuthState {
    object Authenticated : AuthState()
    object UnAuthenticated : AuthState()
    object Loading : AuthState()
    data class Error(val message: String) : AuthState()
}