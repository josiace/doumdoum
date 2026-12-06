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
    private const val KEY_FLAG_PREFIX = "flag_"
    private const val KEY_CACHE_PREFIX = "cache_"

    const val FLAG_BIOMETRIC = "biometric"
    const val FLAG_DYNAMIC_COLORS = "dynamic_colors"
    const val FLAG_DND_EXAMS = "dnd_exams"
    const val FLAG_DAILY_SUMMARY = "daily_summary"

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

    fun flag(context: Context, key: String, default: Boolean): Boolean =
        prefs(context).getBoolean(KEY_FLAG_PREFIX + key, default)

    fun setFlag(context: Context, key: String, value: Boolean) {
        prefs(context).edit().putBoolean(KEY_FLAG_PREFIX + key, value).apply()
    }

    fun cachePut(context: Context, key: String, value: String) {
        prefs(context).edit().putString(KEY_CACHE_PREFIX + key, value).apply()
    }

    fun cacheGet(context: Context, key: String): String? =
        prefs(context).getString(KEY_CACHE_PREFIX + key, null)

    fun clear(context: Context) {
        prefs(context).edit().clear().apply()
    }

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}
