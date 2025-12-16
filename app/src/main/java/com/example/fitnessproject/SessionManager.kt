package com.example.fitnessproject

import android.content.Context
import android.content.Intent
import android.content.SharedPreferences

class SessionManager (private val context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
    private val editor : SharedPreferences.Editor = prefs.edit()

    // Companion object to hold constants, making them accessible via SessionManager.KEY_USERNAME
    companion object {
        private const val PREF_NAME = "FitnessTrackerSession"
        private const val IS_LOGGED_IN = "IsLoggedIn"
        const val KEY_USERNAME = "username"
        const val KEY_USER_ID = "user_id"
        const val KEY_EMAIL = "email"
        private const val IS_FIRST_TIME_LAUNCH = "IsFirstTimeLaunch"
    }

    fun createdLoginSession(userId: Int,email: String?, username: String?) {
        editor.putBoolean(IS_LOGGED_IN, true)
        editor.putInt(KEY_USER_ID, userId)
        editor.putString(KEY_EMAIL, email)
        editor.putString(KEY_USERNAME, username)
        editor.apply() // use for asynchronous saving
    }

    fun setFirstTimeLaunch(isFirstTime: Boolean) {
        editor.putBoolean(IS_FIRST_TIME_LAUNCH, isFirstTime)
        editor.apply()
    }

    fun isFirstTimeLaunch(): Boolean {
        return prefs.getBoolean(IS_FIRST_TIME_LAUNCH, true)
    }

    fun checkLogin() {
        if (!isLoggedIn()) {
            redirectToLogin()
        }
    }

    fun getUserDetails() : HashMap<String, String?> {
        val user = HashMap<String, String?>()
        user[KEY_USER_ID] = prefs.getInt(KEY_USER_ID, -1).toString()
        user[KEY_USERNAME] = prefs.getString(KEY_USERNAME, null)
        user[KEY_EMAIL] = prefs.getString(KEY_EMAIL, null)
        return user
    }

    fun logoutUser() {
        editor.clear()
        editor.apply()
        redirectToLogin()
    }

    fun isLoggedIn(): Boolean {
        return prefs.getBoolean(IS_LOGGED_IN, false)
    }

    private fun redirectToLogin() {
        val intent = Intent(context, LoginActivity::class.java)
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK)
        context.startActivity(intent)
    }

    fun updateUsername(newUsername: String) {
        editor.putString(KEY_USERNAME, newUsername)
        editor.apply()
    }

    fun getUserId() : Int {
        return prefs.getInt(KEY_USER_ID, -1)
    }
}