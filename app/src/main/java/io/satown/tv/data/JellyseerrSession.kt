package io.satown.tv.data

import android.content.Context

private const val PREFS = "jellyseerr_session"
private const val KEY_URL = "server_url"
private const val KEY_EMAIL = "email"
private const val KEY_COOKIE = "session_cookie"

class JellyseerrSession(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    var serverUrl: String
        get() = prefs.getString(KEY_URL, "") ?: ""
        set(v) = prefs.edit().putString(KEY_URL, v).apply()

    var email: String
        get() = prefs.getString(KEY_EMAIL, "") ?: ""
        set(v) = prefs.edit().putString(KEY_EMAIL, v).apply()

    // Persisted connect.sid value so the user stays logged in across app restarts
    var sessionCookie: String
        get() = prefs.getString(KEY_COOKIE, "") ?: ""
        set(v) = prefs.edit().putString(KEY_COOKIE, v).apply()

    val isConfigured get() = serverUrl.isNotBlank()
    val isLoggedIn get() = isConfigured && sessionCookie.isNotBlank()

    fun clear() = prefs.edit().clear().apply()
}
