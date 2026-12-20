package com.eduardo.freio

import android.content.Context

class Prefs(context: Context) {
    private val sp = context.getSharedPreferences("freio", Context.MODE_PRIVATE)

    init {
        // v2: liga WhatsApp e LinkedIn uma vez, mesmo pra quem já mexeu na lista
        if (!sp.getBoolean("migrated_v2", false)) {
            val current = sp.getStringSet("targets", null)?.toMutableSet()
            if (current != null) {
                current += Apps.ADDED_V2
                sp.edit().putStringSet("targets", current).apply()
            }
            sp.edit().putBoolean("migrated_v2", true).apply()
        }
    }

    var targets: Set<String>
        get() = sp.getStringSet("targets", null)?.toSet() ?: Apps.DEFAULT_TARGETS
        set(v) = sp.edit().putStringSet("targets", HashSet(v)).apply()

    /** Segundos de respiração antes de poder abrir. */
    var pauseSeconds: Int
        get() = sp.getInt("pause_seconds", 8)
        set(v) = sp.edit().putInt("pause_seconds", v).apply()

    /** Duração máxima de uma sessão contínua, em minutos. */
    var sessionLimitMin: Int
        get() = sp.getInt("session_limit_min", 10)
        set(v) = sp.edit().putInt("session_limit_min", v).apply()

    /** Quanto tempo o app fica bloqueado depois de estourar o limite. */
    var cooldownMin: Int
        get() = sp.getInt("cooldown_min", 30)
        set(v) = sp.edit().putInt("cooldown_min", v).apply()

    var blockShortForm: Boolean
        get() = sp.getBoolean("block_short_form", true)
        set(v) = sp.edit().putBoolean("block_short_form", v).apply()

    var grayscale: Boolean
        get() = sp.getBoolean("grayscale", true)
        set(v) = sp.edit().putBoolean("grayscale", v).apply()

    /** true = preto e branco desde o início da sessão; false = só a partir da metade. */
    var grayscaleFromStart: Boolean
        get() = sp.getBoolean("grayscale_from_start", false)
        set(v) = sp.edit().putBoolean("grayscale_from_start", v).apply()

    /** Bloqueia telas de configurações do próprio Freio e desinstalação. */
    var armored: Boolean
        get() = sp.getBoolean("armored", false)
        set(v) = sp.edit().putBoolean("armored", v).apply()

    var pauseRequestedAt: Long
        get() = sp.getLong("pause_requested_at", 0L)
        set(v) = sp.edit().putLong("pause_requested_at", v).apply()

    var pauseUntil: Long
        get() = sp.getLong("pause_until", 0L)
        set(v) = sp.edit().putLong("pause_until", v).apply()

    fun isPaused(now: Long = System.currentTimeMillis()) = now < pauseUntil

    fun blockedUntil(pkg: String) = sp.getLong("blocked_$pkg", 0L)
    fun setBlockedUntil(pkg: String, ts: Long) = sp.edit().putLong("blocked_$pkg", ts).apply()

    /** Configurações só podem ser afrouxadas com a proteção pausada (se blindado). */
    fun canEditRules() = !armored || isPaused()

    companion object {
        const val PAUSE_WAIT_MS = 10 * 60_000L       // espera obrigatória antes de pausar
        const val PAUSE_WINDOW_MS = 10 * 60_000L     // janela pra confirmar depois da espera
        const val PAUSE_DURATION_MS = 30 * 60_000L   // duração da pausa
        const val PAUSE_PHRASE = "eu escolho pausar agora"
    }
}
