package com.eduardo.freio

import android.app.Activity
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.text.InputType
import android.view.View
import android.view.ViewGroup
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {

    private lateinit var prefs: Prefs
    private lateinit var db: Db
    private lateinit var content: LinearLayout
    private val handler = Handler(Looper.getMainLooper())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = Prefs(this)
        db = Db(this)
        window.statusBarColor = Color.parseColor(Ui.BG)
        window.navigationBarColor = Color.parseColor(Ui.BG)

        val scroll = ScrollView(this).apply {
            setBackgroundColor(Color.parseColor(Ui.BG))
            fitsSystemWindows = true
        }
        content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(24), dp(20), dp(48))
        }
        scroll.addView(content)
        setContentView(scroll)
    }

    override fun onResume() {
        super.onResume()
        render()
    }

    override fun onPause() {
        super.onPause()
        handler.removeCallbacksAndMessages(null)
    }

    private fun dp(v: Int) = Ui.dp(this, v)

    private fun render() {
        handler.removeCallbacksAndMessages(null)
        content.removeAllViews()

        content.addView(Ui.tv(this, "Freio", 34f, bold = true))
        content.addView(Ui.tv(this, "Menos scroll automático, mais escolha.", 15f, color = Ui.MUTED))

        renderStatus()
        renderToday()
        renderWeek()
        renderPauseFlow()
        renderApps()
        renderRules()
        renderExtras()
    }

    // ---------------- status ----------------

    private fun serviceEnabled(): Boolean {
        if (FreioService.running) return true
        val am = getSystemService(ACCESSIBILITY_SERVICE) as android.view.accessibility.AccessibilityManager
        val inList = am.getEnabledAccessibilityServiceList(android.accessibilityservice.AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
            .any { it.resolveInfo?.serviceInfo?.packageName == packageName }
        if (inList) return true
        val enabled = Settings.Secure.getString(contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES)
            ?: return false
        return enabled.contains(packageName)
    }

    private fun renderStatus() {
        val now = System.currentTimeMillis()
        val card = when {
            !serviceEnabled() -> card(Ui.BAD)
            prefs.isPaused(now) -> card(Ui.WARN)
            else -> card(Ui.GOOD)
        }
        when {
            !serviceEnabled() -> {
                card.addView(Ui.tv(this, "Proteção desligada", 18f, bold = true))
                card.addView(
                    Ui.tv(
                        this,
                        "Ative o Freio em Acessibilidade.\n\nNo Android 13+, se aparecer \"configuração restrita\": " +
                            "Configurações → Apps → Freio → ⋮ (canto superior) → Permitir configurações restritas. " +
                            "Depois volte e ative.",
                        14f
                    ),
                    lp(top = 6)
                )
                val b = Ui.btn(this, "Abrir Acessibilidade", "#FFFFFF", "#0B0D12")
                b.setOnClickListener { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
                card.addView(b, lpH(48, top = 12))
                val info = Ui.btn(this, "Abrir informações do app", "#00000000", "#FFFFFF")
                info.setOnClickListener {
                    startActivity(
                        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
                            .setData(android.net.Uri.parse("package:$packageName"))
                    )
                }
                card.addView(info, lpH(44, top = 4))
            }
            prefs.isPaused(now) -> {
                card.addView(Ui.tv(this, "Proteção pausada até ${Ui.hhmm(prefs.pauseUntil)}", 18f, bold = true))
            }
            else -> {
                card.addView(Ui.tv(this, "Proteção ativa", 18f, bold = true))
                if (prefs.armored) card.addView(Ui.tv(this, "Modo blindado ligado", 14f), lp(top = 4))
            }
        }
        card.addView(
            Ui.tv(
                this,
                "Diagnóstico: ativado=${if (serviceEnabled()) "sim" else "não"} · rodando agora=${if (FreioService.running) "sim" else "não"}",
                12f
            ),
            lp(top = 10)
        )
        content.addView(card, lp(top = 18))
        // se ainda não está ativo, confere de novo a cada 2s
        if (!serviceEnabled() || !FreioService.running) {
            handler.postDelayed({ render() }, 2000)
        }
    }

    // ---------------- estatísticas ----------------

    private fun renderToday() {
        section("Hoje")
        val from = Ui.startOfDay()
        val to = from + DAY_MS
        val attempts = db.count(Events.ATTEMPT, from, to)
        val gaveUp = db.count(Events.GAVE_UP, from, to)
        val pct = if (attempts > 0) (gaveUp * 100 / attempts) else 0

        val grid = card(Ui.CARD)
        statRow(grid, "Pegou o celular", "${db.count(Events.PICKUP, from, to)}x")
        statRow(grid, "Tentou abrir redes", "${attempts}x")
        statRow(grid, "Desistiu (o número que importa)", "${gaveUp}x · $pct%", Ui.GOOD)
        statRow(grid, "Abriu mesmo assim", "${db.count(Events.OPENED, from, to)}x")
        statRow(grid, "Maior sessão contínua", Ui.duration(db.longestSession(from, to)))
        statRow(grid, "Tempo total em sessões", Ui.duration(db.totalSession(from, to)))
        statRow(grid, "Limites estourados", "${db.count(Events.LIMIT_HIT, from, to)}x")
        statRow(grid, "Reels/Shorts barrados", "${db.count(Events.SHORTS_BLOCKED, from, to)}x")
        statRow(grid, "Motivo mais comum", db.topReason(from, to) ?: "—")
        content.addView(grid, lp(top = 8))
    }

    private fun renderWeek() {
        section("Últimos 7 dias")
        val box = card(Ui.CARD)
        for (i in 0 until 7) {
            val from = Ui.startOfDay(i)
            val to = from + DAY_MS
            val a = db.count(Events.ATTEMPT, from, to)
            val g = db.count(Events.GAVE_UP, from, to)
            val longest = Ui.duration(db.longestSession(from, to))
            val label = if (i == 0) "Hoje" else Ui.dayLabel(from)
            box.addView(Ui.tv(this, label, 14f, bold = true), lp(top = if (i == 0) 0 else 10))
            box.addView(
                Ui.tv(this, "$a tentativas · $g desistências · maior sessão $longest", 13f, color = Ui.MUTED)
            )
        }
        content.addView(box, lp(top = 8))
    }

    // ---------------- pausa com espera ----------------

    private fun renderPauseFlow() {
        section("Pausar proteção")
        val box = card(Ui.CARD)
        val now = System.currentTimeMillis()
        val req = prefs.pauseRequestedAt
        val waitEnd = req + Prefs.PAUSE_WAIT_MS
        val windowEnd = waitEnd + Prefs.PAUSE_WINDOW_MS

        when {
            prefs.isPaused(now) -> {
                box.addView(Ui.tv(this, "Pausado até ${Ui.hhmm(prefs.pauseUntil)}.", 15f))
                val b = Ui.btn(this, "Retomar agora", Ui.GOOD)
                b.setOnClickListener {
                    prefs.pauseUntil = 0L
                    render()
                }
                box.addView(b, lpH(48, top = 10))
            }

            req == 0L || now > windowEnd -> {
                box.addView(
                    Ui.tv(
                        this,
                        "Pausar não é instantâneo de propósito. Você digita uma frase, espera 10 minutos " +
                            "e só então pode pausar por 30 min. Se a vontade passar nesse meio tempo, ótimo.",
                        14f, color = Ui.MUTED
                    )
                )
                box.addView(Ui.tv(this, "Digite: \"${Prefs.PAUSE_PHRASE}\"", 14f), lp(top = 10))
                val input = EditText(this).apply {
                    setTextColor(Color.WHITE)
                    setHintTextColor(Color.parseColor(Ui.MUTED))
                    hint = "frase"
                    inputType = InputType.TYPE_CLASS_TEXT
                }
                box.addView(input, lp(top = 4))
                val b = Ui.btn(this, "Começar espera de 10 min", "#2A2E3A")
                b.setOnClickListener {
                    if (input.text.toString().trim().lowercase() == Prefs.PAUSE_PHRASE) {
                        prefs.pauseRequestedAt = System.currentTimeMillis()
                        render()
                    } else {
                        Toast.makeText(this, "Frase diferente. Digite exatamente.", Toast.LENGTH_SHORT).show()
                    }
                }
                box.addView(b, lpH(48, top = 8))
            }

            now < waitEnd -> {
                val countdown = Ui.tv(this, "", 22f, bold = true)
                box.addView(Ui.tv(this, "Espera em andamento", 15f, color = Ui.MUTED))
                box.addView(countdown, lp(top = 4))
                box.addView(
                    Ui.tv(this, "Ainda quer mesmo? Vai beber uma água enquanto isso.", 14f, color = Ui.MUTED),
                    lp(top = 4)
                )
                val cancel = Ui.btn(this, "Desisti de pausar", Ui.GOOD)
                cancel.setOnClickListener {
                    prefs.pauseRequestedAt = 0L
                    render()
                }
                box.addView(cancel, lpH(48, top = 10))

                val update = object : Runnable {
                    override fun run() {
                        val left = waitEnd - System.currentTimeMillis()
                        if (left <= 0) {
                            render()
                            return
                        }
                        countdown.text = String.format("%02d:%02d", left / 60_000, (left / 1000) % 60)
                        handler.postDelayed(this, 1000)
                    }
                }
                handler.post(update)
            }

            else -> {
                box.addView(
                    Ui.tv(this, "Espera concluída. Você tem até ${Ui.hhmm(windowEnd)} pra confirmar.", 14f)
                )
                val b = Ui.btn(this, "Pausar por 30 min", Ui.WARN)
                b.setOnClickListener {
                    prefs.pauseUntil = System.currentTimeMillis() + Prefs.PAUSE_DURATION_MS
                    prefs.pauseRequestedAt = 0L
                    render()
                }
                box.addView(b, lpH(48, top = 10))
                val cancel = Ui.btn(this, "Não precisa mais", Ui.GOOD)
                cancel.setOnClickListener {
                    prefs.pauseRequestedAt = 0L
                    render()
                }
                box.addView(cancel, lpH(48, top = 8))
            }
        }
        content.addView(box, lp(top = 8))
    }

    // ---------------- apps ----------------

    private fun renderApps() {
        section("Apps com pausa")
        val box = card(Ui.CARD)
        val editable = prefs.canEditRules()
        if (!editable) lockedNote(box)
        val current = prefs.targets.toMutableSet()
        Apps.KNOWN.forEach { (pkg, name) ->
            val cb = CheckBox(this).apply {
                text = name
                setTextColor(Color.WHITE)
                isChecked = pkg in current
                isEnabled = editable
                setOnCheckedChangeListener { _, checked ->
                    val set = prefs.targets.toMutableSet()
                    if (checked) set += pkg else set -= pkg
                    prefs.targets = set
                }
            }
            box.addView(cb)
        }
        content.addView(box, lp(top = 8))
    }

    // ---------------- regras ----------------

    private fun renderRules() {
        section("Regras")
        val box = card(Ui.CARD)
        val editable = prefs.canEditRules()
        if (!editable) lockedNote(box)

        val pause = numberField(box, "Segundos de respiração antes de abrir", prefs.pauseSeconds, editable)
        val limit = numberField(box, "Limite por sessão (min)", prefs.sessionLimitMin, editable)
        val cooldown = numberField(box, "Bloqueio depois do limite (min)", prefs.cooldownMin, editable)

        val shorts = switchRow(box, "Bloquear Reels e Shorts", prefs.blockShortForm, editable)
        val gray = switchRow(box, "Tela preto e branco durante a sessão", prefs.grayscale, editable)
        val grayStart = switchRow(box, "   ↳ desde o início (senão, só da metade em diante)", prefs.grayscaleFromStart, editable)

        if (editable) {
            val save = Ui.btn(this, "Salvar regras")
            save.setOnClickListener {
                prefs.pauseSeconds = pause.text.toString().toIntOrNull()?.coerceIn(0, 120) ?: prefs.pauseSeconds
                prefs.sessionLimitMin = limit.text.toString().toIntOrNull()?.coerceIn(1, 240) ?: prefs.sessionLimitMin
                prefs.cooldownMin = cooldown.text.toString().toIntOrNull()?.coerceIn(1, 24 * 60) ?: prefs.cooldownMin
                prefs.blockShortForm = shorts.isChecked
                prefs.grayscale = gray.isChecked
                prefs.grayscaleFromStart = grayStart.isChecked
                Toast.makeText(this, "Salvo", Toast.LENGTH_SHORT).show()
                render()
            }
            box.addView(save, lpH(48, top = 12))
        }
        content.addView(box, lp(top = 8))
    }

    // ---------------- extras ----------------

    private fun renderExtras() {
        section("Proteções extras")
        val box = card(Ui.CARD)

        // escala de cinza
        val grayOk = Grayscale.hasPermission(this)
        box.addView(Ui.tv(this, "Escala de cinza automática", 15f, bold = true))
        if (grayOk) {
            box.addView(Ui.tv(this, "Liberada ✅", 14f, color = Ui.MUTED))
            val test = Ui.btn(this, "Testar preto e branco (5 s)", "#2A2E3A")
            test.setOnClickListener {
                Grayscale.set(this, true)
                handler.postDelayed({ Grayscale.set(this, false) }, 5000)
            }
            box.addView(test, lpH(44, top = 8))
        } else {
            box.addView(
                Ui.tv(
                    this,
                    "Precisa liberar uma vez pelo computador (ADB). Comando:",
                    14f, color = Ui.MUTED
                )
            )
            val cmd = TextView(this).apply {
                text = "adb shell pm grant $packageName android.permission.WRITE_SECURE_SETTINGS"
                setTextColor(Color.parseColor("#C9D4FF"))
                textSize = 12f
                typeface = android.graphics.Typeface.MONOSPACE
                setTextIsSelectable(true)
            }
            box.addView(cmd, lp(top = 4))
        }

        // modo blindado
        box.addView(Ui.tv(this, "Modo blindado", 15f, bold = true), lp(top = 18))
        box.addView(
            Ui.tv(
                this,
                "Bloqueia as telas do sistema que mostram o Freio (desligar acessibilidade, forçar parada, " +
                    "desinstalar) e trava as regras. Só dá pra mexer pausando com a espera de 10 min.",
                14f, color = Ui.MUTED
            )
        )
        if (prefs.armored) {
            if (prefs.isPaused()) {
                val off = Ui.btn(this, "Desligar modo blindado", "#2A2E3A")
                off.setOnClickListener {
                    prefs.armored = false
                    render()
                }
                box.addView(off, lpH(48, top = 8))
            } else {
                box.addView(Ui.tv(this, "Ligado. Pause a proteção para desligar.", 14f), lp(top = 6))
            }
        } else {
            val on = Ui.btn(this, "Ligar modo blindado", Ui.ACCENT)
            on.setOnClickListener {
                prefs.armored = true
                render()
            }
            box.addView(on, lpH(48, top = 8))
        }

        // admin do dispositivo
        val dpm = getSystemService(DEVICE_POLICY_SERVICE) as DevicePolicyManager
        val admin = ComponentName(this, AdminReceiver::class.java)
        box.addView(Ui.tv(this, "Proteção contra desinstalar", 15f, bold = true), lp(top = 18))
        if (dpm.isAdminActive(admin)) {
            box.addView(Ui.tv(this, "Ativa ✅ (desinstalar exige desativar o admin antes)", 14f, color = Ui.MUTED))
        } else {
            val b = Ui.btn(this, "Ativar administrador do dispositivo", "#2A2E3A")
            b.setOnClickListener {
                val intent = Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN)
                    .putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, admin)
                    .putExtra(
                        DevicePolicyManager.EXTRA_ADD_EXPLANATION,
                        "Assim o Freio não pode ser desinstalado num impulso."
                    )
                startActivity(intent)
            }
            box.addView(b, lpH(48, top = 8))
        }

        content.addView(box, lp(top = 8))
    }

    // ---------------- helpers de UI ----------------

    private fun section(title: String) {
        content.addView(Ui.tv(this, title, 20f, bold = true), lp(top = 26))
    }

    private fun card(color: String) = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        background = Ui.rounded(this@MainActivity, color, 18)
        setPadding(dp(16), dp(14), dp(16), dp(14))
    }

    private fun statRow(parent: LinearLayout, label: String, value: String, valueColor: String = "#FFFFFF") {
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        row.addView(
            Ui.tv(this, label, 14f, color = Ui.MUTED),
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        )
        row.addView(Ui.tv(this, value, 15f, bold = true, color = valueColor))
        parent.addView(row, lp(top = 6))
    }

    private fun numberField(parent: LinearLayout, label: String, value: Int, enabled: Boolean): EditText {
        parent.addView(Ui.tv(this, label, 14f, color = Ui.MUTED), lp(top = 10))
        val e = EditText(this).apply {
            setText(value.toString())
            setTextColor(Color.WHITE)
            inputType = InputType.TYPE_CLASS_NUMBER
            isEnabled = enabled
        }
        parent.addView(e)
        return e
    }

    private fun switchRow(parent: LinearLayout, label: String, value: Boolean, enabled: Boolean): CheckBox {
        val cb = CheckBox(this).apply {
            text = label
            setTextColor(Color.WHITE)
            isChecked = value
            isEnabled = enabled
        }
        parent.addView(cb, lp(top = 8))
        return cb
    }

    private fun lockedNote(parent: LinearLayout) {
        parent.addView(
            Ui.tv(this, "🔒 Travado pelo modo blindado. Pause a proteção para alterar.", 13f, color = Ui.MUTED),
            lp(top = 0)
        )
    }

    private fun lp(top: Int = 0) = LinearLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
    ).apply { topMargin = dp(top) }

    private fun lpH(height: Int, top: Int = 0) = LinearLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT, dp(height)
    ).apply { topMargin = dp(top) }

    companion object {
        private const val DAY_MS = 24 * 60 * 60_000L
    }
}
