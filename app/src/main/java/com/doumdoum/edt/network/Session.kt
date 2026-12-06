package com.doumdoum.edt.network

import android.content.Context

object Session {

    private const val PREFS = "decel_prefs"
    private const val KEY_TOKEN = "token"
    private const val KEY_EMAIL = "email"
    private const val KEY_FIRST_NAME = "first_name"
    private const val KEY_LAST_NAME = "last_name"
    private const val KEY_LEVEL = "level"
    private const val KEY_XP = "xp"
    private const val KEY_DC_BALANCE = "dc_balance"
    private const val KEY_IS_STAFF = "is_staff"

    fun token(context: Context): String? =
        prefs(context).getString(KEY_TOKEN, null)

    fun saveAuth(context: Context, token: String, user: DecelApi.User) {
        prefs(context).edit()
            .putString(KEY_TOKEN, token)
            .putString(KEY_EMAIL, user.email)
            .putString(KEY_FIRST_NAME, user.firstName)
            .putString(KEY_LAST_NAME, user.lastName)
            .putInt(KEY_LEVEL, user.level)
            .putInt(KEY_XP, user.xp)
            .putInt(KEY_DC_BALANCE, user.dcBalance)
            .putBoolean(KEY_IS_STAFF, user.isStaff)
            .apply()
    }

    fun user(context: Context): DecelApi.User {
        val p = prefs(context)
        return DecelApi.User(
            email = p.getString(KEY_EMAIL, "") ?: "",
            firstName = p.getString(KEY_FIRST_NAME, "") ?: "",
            lastName = p.getString(KEY_LAST_NAME, "") ?: "",
            level = p.getInt(KEY_LEVEL, 1),
            xp = p.getInt(KEY_XP, 0),
            dcBalance = p.getInt(KEY_DC_BALANCE, 0),
            isStaff = p.getBoolean(KEY_IS_STAFF, false)
        )
    }

    fun updateUser(context: Context, user: DecelApi.User) = saveAuth(context, token(context) ?: "", user)

    fun clear(context: Context) {
        prefs(context).edit().clear().apply()
    }

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}
