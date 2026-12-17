package com.example.aplikasiaplikasiusulanmahasiswav.data

import android.content.Context
import android.content.SharedPreferences

class SessionManager(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun isSeeded(): Boolean = prefs.getBoolean(KEY_IS_SEEDED, false)

    fun markSeeded() {
        prefs.edit().putBoolean(KEY_IS_SEEDED, true).commit()
    }

    fun isLoggedIn(): Boolean = prefs.getBoolean(KEY_IS_LOGGED_IN, false)

    fun getLoggedInUserId(): String? = prefs.getString(KEY_LOGGED_IN_USER_ID, null)

    fun saveSession(isLoggedIn: Boolean, userId: String?) {
        prefs.edit()
            .putBoolean(KEY_IS_LOGGED_IN, isLoggedIn)
            .putString(KEY_LOGGED_IN_USER_ID, if (isLoggedIn) userId else null)
            .commit()
    }

    companion object {
        private const val PREFS_NAME = "siap_pbl_session_prefs"
        private const val KEY_IS_SEEDED = "is_database_seeded"
        private const val KEY_IS_LOGGED_IN = "is_logged_in"
        private const val KEY_LOGGED_IN_USER_ID = "logged_in_user_id"
    }
}
