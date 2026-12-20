package com.eduardo.freio

import android.accessibilityservice.AccessibilityService
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import android.widget.Toast

/**
 * Coração do app. Escuta qual app está na frente e:
 *  1. mostra a pausa antes de abrir um app monitorado;
 *  2. conta o tempo da sessão e bloqueia ao estourar o limite;
 *  3. tira você de Reels/Shorts;
 *  4. (modo blindado) impede desligar o Freio por impulso.
 */
class FreioService : AccessibilityService() {

    private lateinit var prefs: Prefs
    private lateinit var db: Db
    private lateinit var overlay: Overlay
    private val handler = Handler(Looper.getMainLooper())

    private var foregroundPkg: String? = null

    // sessão atual (app liberado depois da pausa)
    private var sessionPkg: String? = null
    private var sessionStart = 0L
    private var sessionLeftAt = 0L
    private var warned = false

    private var grayscaleOn = false
    private var lastShortCheck = 0L
    private var lastGuardCheck = 0L
    private var lastGuardToast = 0L
    private var receiverRegistered = false

    private val unlockReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action == Intent.ACTION_USER_PRESENT) db.log(Events.PICKUP)
        }
    }

    private val ticker = object : Runnable {
        override fun run() {
            try {
                tick()
            } catch (e: Exception) {
                Log.e(TAG, "tick", e)
            }
            handler.postDelayed(this, TICK_MS)
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        prefs = Prefs(this)
        db = Db(this)
        overlay = Overlay(this)

        val filter = IntentFilter(Intent.ACTION_USER_PRESENT)
        if (Build.VERSION.SDK_INT >= 33) {
            registerReceiver(unlockReceiver, filter, Context.RECEIVER_EXPORTED)
        } else {
            registerReceiver(unlockReceiver, filter)
        }
        receiverRegistered = true

        handler.post(ticker)
        running = true
        Log.i(TAG, "Freio ligado")
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        if (!::prefs.isInitialized) return
        val pkg = event.packageName?.toString() ?: return
        try {
            when (event.eventType) {
                AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED -> onWindowChanged(pkg)
                AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED -> onContentChanged(pkg)
            }
        } catch (e: Exception) {
            Log.e(TAG, "evento", e)
        }
    }

    // ---------------- troca de app ----------------

    private fun onWindowChanged(pkg: String) {
        if (pkg == packageName || isTransient(pkg)) return
        foregroundPkg = pkg
        val now = System.currentTimeMillis()

        // saiu do app enquanto a pausa estava aberta (ex.: apertou home) -> conta como desistência
        if (overlay.mode == Overlay.Mode.PAUSE && overlay.pkg != pkg) {
            val left = overlay.pkg
            overlay.dismiss()
            db.log(Events.GAVE_UP, left, "saiu")
        }

        checkGuarded(pkg)

        if (prefs.isPaused(now)) {
            if (sessionPkg != null) endSession(now)
            return
        }

        // saiu do app da sessão: marca o horário (volta rápida não reinicia a sessão)
        if (sessionPkg != null && pkg != sessionPkg && sessionLeftAt == 0L) {
            sessionLeftAt = now
            setGrayscale(false) // fora do app, a tela volta a ter cor
        }

        handleTarget(pkg, now)
        checkShortForm(pkg)
    }

    private fun onContentChanged(pkg: String) {
        if (pkg == packageName) return
        checkGuarded(pkg)
        if (prefs.isPaused()) return
        checkShortForm(pkg)
    }

    private fun handleTarget(pkg: String, now: Long) {
        if (pkg !in prefs.targets) return
        val name = Apps.label(pkg)

        // ainda em bloqueio depois de estourar o limite
        val blockedUntil = prefs.blockedUntil(pkg)
        if (now < blockedUntil) {
            db.log(Events.BLOCKED_ATTEMPT, pkg)
            goHome()
            overlay.showBlocked(name, blockedUntil, "Ainda bloqueado")
            return
        }

        // voltando pro app da sessão atual
        if (sessionPkg == pkg) {
            if (sessionLeftAt != 0L && now - sessionLeftAt > GRACE_MS) {
                endSession(sessionLeftAt)
            } else {
                sessionLeftAt = 0L
                tick() // reaplica o preto e branco na hora, se for o caso
                return
            }
        }

        if (overlay.isShowing) return

        db.log(Events.ATTEMPT, pkg)
        val today = Ui.startOfDay()
        val tomorrow = today + DAY_MS
        val attempts = db.count(Events.ATTEMPT, today, tomorrow)
        val gaveUp = db.count(Events.GAVE_UP, today, tomorrow)
        val stats = "Hoje: $attempts tentativas · você desistiu $gaveUp vezes"

        overlay.showPause(
            pkg = pkg,
            appName = name,
            seconds = prefs.pauseSeconds,
            statsLine = stats,
            onGiveUp = {
                db.log(Events.GAVE_UP, pkg)
                goHome()
            },
            onOpen = { reason ->
                db.log(Events.OPENED, pkg, reason)
                startSession(pkg)
                toast("Sessão liberada por ${prefs.sessionLimitMin} min")
            }
        )
    }

    // ---------------- sessão ----------------

    private fun startSession(pkg: String) {
        val now = System.currentTimeMillis()
        if (sessionPkg != null) endSession(now)
        sessionPkg = pkg
        sessionStart = now
        sessionLeftAt = 0L
        warned = false
        if (prefs.grayscale && prefs.grayscaleFromStart) setGrayscale(true)
    }

    private fun endSession(endTs: Long) {
        val pkg = sessionPkg ?: return
        if (endTs - sessionStart > 5_000) db.addSession(pkg, sessionStart, endTs)
        sessionPkg = null
        sessionLeftAt = 0L
        setGrayscale(false)
    }

    private fun tick() {
        val pkg = sessionPkg ?: return
        val now = System.currentTimeMillis()

        if (sessionLeftAt != 0L) {
            if (now - sessionLeftAt > GRACE_MS) endSession(sessionLeftAt)
            return
        }

        val elapsed = now - sessionStart
        val limit = prefs.sessionLimitMin * 60_000L

        if (prefs.grayscale && (prefs.grayscaleFromStart || elapsed >= limit / 2)) setGrayscale(true)

        if (!warned && limit > 120_000 && elapsed >= limit - 60_000) {
            warned = true
            toast("Falta 1 minuto no ${Apps.label(pkg)}")
        }

        if (elapsed >= limit) {
            val until = now + prefs.cooldownMin * 60_000L
            db.log(Events.LIMIT_HIT, pkg)
            prefs.setBlockedUntil(pkg, until)
            endSession(now)
            goHome()
            overlay.showBlocked(Apps.label(pkg), until)
        }
    }

    // ---------------- Reels / Shorts ----------------

    private fun checkShortForm(pkg: String) {
        if (!prefs.blockShortForm) return
        val ids = Apps.SHORT_FORM_IDS[pkg] ?: return
        if (overlay.isShowing) return
        val now = System.currentTimeMillis()
        if (now - lastShortCheck < 600) return
        lastShortCheck = now

        val root = rootInActiveWindow ?: return
        val found = ids.any { id ->
            root.findAccessibilityNodeInfosByViewId(id).any { it.isVisibleToUser }
        }
        if (found) {
            db.log(Events.SHORTS_BLOCKED, pkg)
            performGlobalAction(GLOBAL_ACTION_BACK)
            lastShortCheck = now + 1500 // evita voltar várias vezes seguidas
            toast(if (pkg == "com.google.android.youtube") "Shorts bloqueado 🚫" else "Reels bloqueado 🚫")
        }
    }

    // ---------------- modo blindado ----------------

    private fun checkGuarded(pkg: String) {
        if (pkg !in Apps.GUARDED) return
        if (!prefs.armored || prefs.isPaused()) return
        val now = System.currentTimeMillis()
        if (now - lastGuardCheck < 400) return
        lastGuardCheck = now

        val root = rootInActiveWindow ?: return
        val hits = root.findAccessibilityNodeInfosByText(getString(R.string.app_name))
        if (hits.isNotEmpty()) {
            performGlobalAction(GLOBAL_ACTION_HOME)
            if (now - lastGuardToast > 4000) {
                lastGuardToast = now
                toast("Modo blindado. Pra mexer no Freio, pause a proteção dentro do app.")
            }
        }
    }

    // ---------------- util ----------------

    private fun isTransient(pkg: String) =
        pkg == "com.android.systemui" || pkg == "android" ||
            pkg.contains("inputmethod") || pkg.contains("keyboard") || pkg.contains(".ime")

    private fun goHome() {
        performGlobalAction(GLOBAL_ACTION_HOME)
    }

    private fun setGrayscale(on: Boolean) {
        if (on == grayscaleOn) return
        if (Grayscale.set(this, on)) grayscaleOn = on
    }

    private fun toast(msg: String) {
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
    }

    override fun onInterrupt() {}

    override fun onDestroy() {
        running = false
        handler.removeCallbacksAndMessages(null)
        if (::overlay.isInitialized) overlay.dismiss()
        if (grayscaleOn) Grayscale.set(this, false)
        if (receiverRegistered) {
            try {
                unregisterReceiver(unlockReceiver)
            } catch (_: Exception) {
            }
        }
        super.onDestroy()
    }

    companion object {
        @Volatile
        var running = false
        private const val TAG = "Freio"
        private const val TICK_MS = 10_000L
        private const val GRACE_MS = 60_000L // sair e voltar em até 1 min continua a mesma sessão
        private const val DAY_MS = 24 * 60 * 60_000L
    }
}
