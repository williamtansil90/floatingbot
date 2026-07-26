package com.floatingpaste

import android.content.Context
import android.content.SharedPreferences

object PrefsManager {

    private const val PREFS_NAME = "floating_paste_prefs"

    const val KEY_BUTTON_1 = "button_1_text"
    const val KEY_BUTTON_2 = "button_2_text"
    const val KEY_BUTTON_3 = "button_3_text"

    const val DEFAULT_BUTTON_1 = "Hello"
    const val DEFAULT_BUTTON_2 = "World"
    const val DEFAULT_BUTTON_3 = "Good Night"

    private fun prefs(context: Context): SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getButtonText(context: Context, key: String): String {
        val default = when (key) {
            KEY_BUTTON_1 -> DEFAULT_BUTTON_1
            KEY_BUTTON_2 -> DEFAULT_BUTTON_2
            KEY_BUTTON_3 -> DEFAULT_BUTTON_3
            else -> ""
        }
        return prefs(context).getString(key, default) ?: default
    }

    fun setButtonText(context: Context, key: String, text: String) {
        prefs(context).edit().putString(key, text).apply()
    }

    fun getButtonLabel(context: Context, key: String): String {
        val text = getButtonText(context, key)
        return if (text.length <= 12) text else text.take(10) + "…"
    }
}
