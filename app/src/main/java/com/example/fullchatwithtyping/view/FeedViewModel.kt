package com.example.fullchatwithtyping.view

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray

data class Message(
    val _id: String,
    val senderId: String,
    val receiverId: String,
    val text: String,
    val timestamp: Long = System.currentTimeMillis()
)
class FeedViewModel : ViewModel() {
    private val _users = MutableLiveData<List<User>>()
    val users: LiveData<List<User>> get() = _users

    fun fetchRandomUsers() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val client = OkHttpClient()
                val request = Request.Builder()
                    .url("https://parents.akdevz.online/users")
                    .get()
                    .build()

                val response = client.newCall(request).execute()
                if (response.isSuccessful) {
                    val json = JSONArray(response.body?.use { it.string() } ?: "[]")
                    val list = mutableListOf<User>()
                    for (i in 0 until json.length()) {
                        val obj = json.getJSONObject(i)
                        list.add(User(
                            _id = obj.getString("_id"),
                            name = obj.getString("name"),
                            email = obj.getString("email"),
                            avatarUri = obj.getString("avatarUri"),
//                            password = obj.getString("password")
                        ))
                    }
                    _users.postValue(list)
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }


}

//
//class FeedViewModel : ViewModel() {
//
//
//    private val _users = MutableLiveData<List<User>>()
//    val users: LiveData<List<User>> = _users
//
//    fun fetchRandomUsers(currentUid: String) {
//        firestore.collection("users")
//            .get()
//            .addOnSuccessListener { result ->
//                val allUsers = result.documents.mapNotNull { it.toObject(User::class.java) }
//                    .filter { it.uid != currentUid } // exclude current user
//                    .shuffled() // random order
//                _users.value = allUsers
//            }
//    }
//}
