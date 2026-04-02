package com.resq.utils

import android.content.Context
import android.content.SharedPreferences

/**
 * Manages login session using SharedPreferences.
 */
class SessionManager(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("resq_session", Context.MODE_PRIVATE)

    companion object {
        private const val KEY_IS_LOGGED_IN = "is_logged_in"
        private const val KEY_USER_ID = "user_id"
        private const val KEY_USER_NAME = "user_name"
        private const val KEY_USERNAME = "username"
    }

    fun saveLogin(userId: Int, name: String, username: String) {
        prefs.edit().apply {
            putBoolean(KEY_IS_LOGGED_IN, true)
            putInt(KEY_USER_ID, userId)
            putString(KEY_USER_NAME, name)
            putString(KEY_USERNAME, username)
            apply()
        }
    }

    fun isLoggedIn(): Boolean = prefs.getBoolean(KEY_IS_LOGGED_IN, false)

    fun getUserName(): String = prefs.getString(KEY_USER_NAME, "Pengguna") ?: "Pengguna"

    fun getUsername(): String = prefs.getString(KEY_USERNAME, "") ?: ""

    fun getUserId(): Int = prefs.getInt(KEY_USER_ID, -1)

    fun logout() {
        prefs.edit().clear().apply()
    }
}
