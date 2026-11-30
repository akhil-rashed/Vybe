package com.vybe.app.playback

import android.content.Context
import android.content.SharedPreferences
import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.media3.common.Player

/** Real Android audio effects attached to the ExoPlayer audio session. */
object Fx {
    private lateinit var sp: SharedPreferences
    private var eq: Equalizer? = null
    private var bass: BassBoost? = null
    private var loud: LoudnessEnhancer? = null

    val presets = listOf("Normal", "Rock", "Pop", "Classical", "Jazz")
    private val presetDb = mapOf(
        "Normal" to intArrayOf(0, 0, 0, 0, 0),
        "Rock" to intArrayOf(5, 3, -1, 3, 5),
        "Pop" to intArrayOf(-1, 2, 4, 2, -1),
        "Classical" to intArrayOf(4, 3, -1, 3, 4),
        "Jazz" to intArrayOf(3, 2, -2, 2, 4)
    )
    const val MAX_GAIN_MB = 600 // +6 dB hard cap

    var eqEnabled by mutableStateOf(false)
    var preset by mutableStateOf("Normal")
    val levels = mutableStateListOf(0, 0, 0, 0, 0) // millibels, -1500..1500
    var bassEnabled by mutableStateOf(false)
    var bassStrength by mutableIntStateOf(0) // 0..1000
    var gainEnabled by mutableStateOf(false)
    var gainMb by mutableIntStateOf(0) // 0..MAX_GAIN_MB

    var attached by mutableStateOf(false)
    var eqAvail by mutableStateOf(true)
    var bassAvail by mutableStateOf(true)
    var gainAvail by mutableStateOf(true)

    fun init(ctx: Context) {
        if (::sp.isInitialized) return
        sp = ctx.getSharedPreferences("vybe_fx", Context.MODE_PRIVATE)
        eqEnabled = sp.getBoolean("eqOn", false)
        preset = sp.getString("preset", "Normal") ?: "Normal"
        val saved = (sp.getString("levels", "") ?: "").split(',').mapNotNull { it.toIntOrNull() }
        if (saved.size == 5) saved.forEachIndexed { i, v -> levels[i] = v }
        bassEnabled = sp.getBoolean("bassOn", false)
        bassStrength = sp.getInt("bass", 0)
        gainEnabled = sp.getBoolean("gainOn", false)
        gainMb = sp.getInt("gain", 0).coerceIn(0, MAX_GAIN_MB)
    }

    fun attach(sessionId: Int) {
        release()
        if (sessionId <= 0) return
        eq = try { Equalizer(0, sessionId) } catch (t: Throwable) { null }
        bass = try { BassBoost(0, sessionId) } catch (t: Throwable) { null }
        loud = try { LoudnessEnhancer(sessionId) } catch (t: Throwable) { null }
        eqAvail = eq != null
        bassAvail = bass != null
        gainAvail = loud != null
        attached = true
        apply()
    }

    fun release() {
        try { eq?.release() } catch (e: Throwable) {}
        try { bass?.release() } catch (e: Throwable) {}
        try { loud?.release() } catch (e: Throwable) {}
        eq = null; bass = null; loud = null
        attached = false
    }

    fun apply() {
        try {
            eq?.let { e ->
                val n = e.numberOfBands.toInt()
                val r = e.bandLevelRange
                for (b in 0 until n) {
                    val src = if (n <= 1) 0 else Math.round(b * 4f / (n - 1))
                    val lvl = levels[src].coerceIn(r[0].toInt(), r[1].toInt())
                    e.setBandLevel(b.toShort(), lvl.toShort())
                }
                e.setEnabled(eqEnabled)
            }
        } catch (e: Throwable) {}
        try {
            bass?.let { b ->
                if (b.strengthSupported) b.setStrength(bassStrength.coerceIn(0, 1000).toShort())
                b.setEnabled(bassEnabled)
            }
        } catch (e: Throwable) {}
        try {
            loud?.let { l ->
                l.setTargetGain(gainMb.coerceIn(0, MAX_GAIN_MB))
                l.setEnabled(gainEnabled && gainMb > 0)
            }
        } catch (e: Throwable) {}
    }

    fun applyPreset(name: String) {
        val db = presetDb[name] ?: return
        preset = name
        db.forEachIndexed { i, v -> levels[i] = v * 100 }
        eqEnabled = true
        commit()
    }

    fun commit() {
        apply()
        sp.edit()
            .putBoolean("eqOn", eqEnabled)
            .putString("preset", preset)
            .putString("levels", levels.joinToString(","))
            .putBoolean("bassOn", bassEnabled)
            .putInt("bass", bassStrength)
            .putBoolean("gainOn", gainEnabled)
            .putInt("gain", gainMb)
            .apply()
    }
}

/** Lives in the process (not the Activity), so it still fires when the UI is closed. */
object SleepTimer {
    var endsAt by mutableLongStateOf(0L)
        private set
    var player: Player? = null
    private val handler = Handler(Looper.getMainLooper())
    private val fire = Runnable {
        player?.pause()
        endsAt = 0L
    }

    fun set(minutes: Int) {
        handler.removeCallbacks(fire)
        if (minutes <= 0) {
            endsAt = 0L
            return
        }
        endsAt = System.currentTimeMillis() + minutes * 60_000L
        handler.postDelayed(fire, minutes * 60_000L)
    }

    fun cancel() = set(0)
}
