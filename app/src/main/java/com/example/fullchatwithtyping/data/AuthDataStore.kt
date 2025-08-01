package com.example.fullchatwithtyping.data


import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.fullchatwithtyping.view.AuthViewModel
import kotlinx.coroutines.flow.first


// Extension property for DataStore
val Context.authDataStore by preferencesDataStore(name = "auth_prefs")

object AuthPrefsKeys {
    val TOKEN = stringPreferencesKey("auth_token")
    val USER_JSON = stringPreferencesKey("auth_user")
}

suspend fun saveAuthData(context: Context, token: String, userJson: String) {
    context.authDataStore.edit { prefs ->
        prefs[AuthPrefsKeys.TOKEN] = token
        prefs[AuthPrefsKeys.USER_JSON] = userJson
    }
}

suspend fun loadAuthData(context: Context): Pair<String?, String?> {
    val prefs = context.authDataStore.data.first()
    return prefs[AuthPrefsKeys.TOKEN] to prefs[AuthPrefsKeys.USER_JSON]
}

suspend fun clearAuthData(context: Context) {
    context.authDataStore.edit { prefs -> prefs.clear() }
}
