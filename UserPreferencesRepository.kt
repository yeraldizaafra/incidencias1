package com.incidentia.app.data.repository

import android.content.Context
import android.content.SharedPreferences

class UserPreferencesRepository(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("sesion", Context.MODE_PRIVATE)

    fun saveUserSession(userId: Long) {
        prefs.edit().putLong("usuario_id", userId).apply()
    }

    fun getSavedUserId(): Long {
        return prefs.getLong("usuario_id", -1)
    }

    fun clearSession() {
        prefs.edit().clear().apply()
    }
}
