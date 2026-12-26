package com.example.projectmobile

import android.content.Context
import android.content.SharedPreferences
import kotlin.math.ceil

class LoginCooldownManager(
    private val store: KeyValueStore,
    private val nowMs: () -> Long = System::currentTimeMillis
) {

    interface KeyValueStore {
        fun getInt(key: String, default: Int): Int
        fun getLong(key: String, default: Long): Long
        fun putInt(key: String, value: Int)
        fun putLong(key: String, value: Long)
    }

    private class SharedPrefsStore(private val prefs: SharedPreferences) : KeyValueStore {
        override fun getInt(key: String, default: Int): Int = prefs.getInt(key, default)
        override fun getLong(key: String, default: Long): Long = prefs.getLong(key, default)
        override fun putInt(key: String, value: Int) {
            prefs.edit().putInt(key, value).apply()
        }
        override fun putLong(key: String, value: Long) {
            prefs.edit().putLong(key, value).apply()
        }
    }

    fun remainingCooldownSeconds(): Int {
        val until = store.getLong(KEY_COOLDOWN_UNTIL_MS, 0L)
        if (until <= 0L) return 0
        val remainingMs = until - nowMs()
        if (remainingMs <= 0L) {
            store.putLong(KEY_COOLDOWN_UNTIL_MS, 0L)
            store.putInt(KEY_FAILED_ATTEMPTS, 0)
            return 0
        }
        return ceil(remainingMs / 1000.0).toInt()
    }

    fun isLocked(): Boolean = remainingCooldownSeconds() > 0

    fun recordFailure(): Int {
        if (isLocked()) return remainingCooldownSeconds()
        val attempts = store.getInt(KEY_FAILED_ATTEMPTS, 0) + 1
        return if (attempts >= MAX_ATTEMPTS) {
            store.putInt(KEY_FAILED_ATTEMPTS, 0)
            store.putLong(KEY_COOLDOWN_UNTIL_MS, nowMs() + COOLDOWN_MS)
            remainingCooldownSeconds()
        } else {
            store.putInt(KEY_FAILED_ATTEMPTS, attempts)
            0
        }
    }

    fun recordSuccess() {
        store.putInt(KEY_FAILED_ATTEMPTS, 0)
        store.putLong(KEY_COOLDOWN_UNTIL_MS, 0L)
    }

    companion object {
        const val MAX_ATTEMPTS = 5
        const val COOLDOWN_MS = 30_000L
        private const val PREFS_NAME = "LoginCooldownPrefs"
        private const val KEY_FAILED_ATTEMPTS = "failed_attempts"
        private const val KEY_COOLDOWN_UNTIL_MS = "cooldown_until_ms"

        fun fromContext(context: Context): LoginCooldownManager {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            return LoginCooldownManager(SharedPrefsStore(prefs))
        }
    }
}
