package com.vybe.app.data

import android.content.Context
import android.content.SharedPreferences

object Prefs {
    private lateinit var sp: SharedPreferences

    fun init(ctx: Context) {
        if (!::sp.isInitialized) sp = ctx.getSharedPreferences("vybe", Context.MODE_PRIVATE)
    }

    var amoled: Boolean
        get() = sp.getBoolean("amoled", false)
        set(v) = sp.edit().putBoolean("amoled", v).apply()
    var lastTab: Int
        get() = sp.getInt("tab", 0)
        set(v) = sp.edit().putInt("tab", v).apply()
    var libTab: Int
        get() = sp.getInt("libTab", 0)
        set(v) = sp.edit().putInt("libTab", v).apply()
    var sortKey: String
        get() = sp.getString("sortKey", "TITLE") ?: "TITLE"
        set(v) = sp.edit().putString("sortKey", v).apply()
    var sortAsc: Boolean
        get() = sp.getBoolean("sortAsc", true)
        set(v) = sp.edit().putBoolean("sortAsc", v).apply()
    var shuffle: Boolean
        get() = sp.getBoolean("shuffle", false)
        set(v) = sp.edit().putBoolean("shuffle", v).apply()
    var repeat: Int
        get() = sp.getInt("repeat", 0)
        set(v) = sp.edit().putInt("repeat", v).apply()
    var speed: Float
        get() = sp.getFloat("speed", 1f)
        set(v) = sp.edit().putFloat("speed", v).apply()
    var queue: String
        get() = sp.getString("queue", "") ?: ""
        set(v) = sp.edit().putString("queue", v).apply()
    var queueIndex: Int
        get() = sp.getInt("queueIndex", 0)
        set(v) = sp.edit().putInt("queueIndex", v).apply()
    var queuePos: Long
        get() = sp.getLong("queuePos", 0L)
        set(v) = sp.edit().putLong("queuePos", v).apply()
}
