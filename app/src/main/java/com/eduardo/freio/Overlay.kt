package com.eduardo.freio

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.text.SpannableString
import android.text.style.ForegroundColorSpan
import android.text.style.StyleSpan
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.view.animation.AccelerateDecelerateInterpolator
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

/**
 * Telas desenhadas por cima de tudo (TYPE_ACCESSIBILITY_OVERLAY: não precisa
 * da permissão "sobrepor a outros apps", só do serviço de acessibilidade).
 * Precisa receber o contexto do AccessibilityService.
 */
class Overlay(private val ctx: Context) {

    enum class Mode { PAUSE, BLOCKED }

    private val wm = ctx.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val handler = Handler(Looper.getMainLooper())
    private var root: View? = null
    private var animator: ValueAnimator? = null

    var mode: Mode? = null
        private set
    var pkg: String? = null
        private set
    val isShowing: Boolean get() = root != null

    private fun dp(v: Int) = Ui.dp(ctx, v)

    /** Tela de pausa: respiração + "por que agora?" + decidir. */
    fun showPause(
        pkg: String,
        appName: String,
        seconds: Int,
        gaveUpToday: Int,
        onGiveUp: () -> Unit,
        onOpen: (reason: String) -> Unit,
    ) {
        dismiss()
        this.pkg = pkg
        mode = Mode.PAUSE

        var remaining = seconds
        var selectedReason: String? = null

        val container = KeyCatcher(ctx) {
            dismiss()
            onGiveUp()
        }
        container.setBackgroundColor(Color.parseColor("#FA0B0D12"))
        val col = column(container)

        col.addView(Ui.tv(ctx, "Você ia abrir o $appName", 14f, color = Ui.MUTED, center = true))

        // círculo de respiração: anel externo fixo + círculo interno que pulsa
        val outer = FrameLayout(ctx).apply {
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#15171C"))
            }
        }
        val inner = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#20232B"))
                setStroke(dp(2), Color.parseColor("#D5D8E0"))
            }
        }
        val breath = Ui.tv(ctx, "inspira…", 24f, bold = true, center = true)
        val count = Ui.tv(ctx, "", 13f, color = Ui.MUTED, center = true)
        inner.addView(breath)
        inner.addView(count)
        outer.addView(inner, FrameLayout.LayoutParams(dp(180), dp(180), Gravity.CENTER))
        col.addView(outer, LinearLayout.LayoutParams(dp(240), dp(240)).apply { topMargin = dp(32) })

        animator = ValueAnimator.ofFloat(0.8f, 1f).apply {
            duration = 4000
            repeatMode = ValueAnimator.REVERSE
            repeatCount = ValueAnimator.INFINITE
            interpolator = AccelerateDecelerateInterpolator()
            addUpdateListener {
                val sc = it.animatedValue as Float
                inner.scaleX = sc
                inner.scaleY = sc
            }
            addListener(object : AnimatorListenerAdapter() {
                var inhale = true
                override fun onAnimationRepeat(animation: Animator) {
                    inhale = !inhale
                    breath.text = if (inhale) "inspira…" else "solta…"
                }
            })
            start()
        }

        col.addView(Ui.tv(ctx, "Por que agora?", 24f, bold = true, center = true), wrap(top = 32))

        val openBtn = Ui.btn(ctx, "", "#00000000", "#8A90A0")
        fun refreshOpen() {
            val ready = remaining <= 0 && selectedReason != null
            openBtn.isEnabled = ready
            count.text = if (remaining > 0) "${remaining} s" else ""
            openBtn.text = when {
                remaining > 0 -> "Abrir mesmo assim · ${remaining} s"
                selectedReason == null -> "Escolha um motivo pra abrir"
                else -> "Abrir mesmo assim"
            }
            openBtn.setTextColor(Color.parseColor(if (ready) "#F2F3F7" else "#8A90A0"))
        }

        val chips = mutableListOf<Button>()
        fun styleChip(b: Button, selected: Boolean) {
            b.background = GradientDrawable().apply {
                cornerRadius = dp(999).toFloat()
                setColor(Color.parseColor(if (selected) "#20232B" else "#00000000"))
                setStroke(dp(1), Color.parseColor(if (selected) "#D5D8E0" else "#2A2E3A"))
            }
            b.setTextColor(Color.parseColor(if (selected) "#F2F3F7" else "#C9CEDA"))
        }
        listOf(listOf("Tédio", "Ansiedade", "Hábito"), listOf("Algo específico")).forEach { rowItems ->
            val row = LinearLayout(ctx).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER
            }
            rowItems.forEach { reason ->
                val b = Button(ctx).apply {
                    text = reason
                    isAllCaps = false
                    textSize = 14f
                    stateListAnimator = null
                    minWidth = 0
                    minimumWidth = 0
                    setPadding(dp(16), 0, dp(16), 0)
                }
                styleChip(b, false)
                b.setOnClickListener {
                    selectedReason = reason
                    chips.forEach { other -> styleChip(other, other === b) }
                    refreshOpen()
                }
                chips += b
                row.addView(b, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(44)).apply {
                    setMargins(dp(4), dp(4), dp(4), dp(4))
                })
            }
            col.addView(row, wrap(top = 4))
        }

        val reinforce = TextView(ctx).apply {
            textSize = 15f
            gravity = Gravity.CENTER
            setTextColor(Color.parseColor("#B7BCC8"))
            text = if (gaveUpToday > 0) {
                val n = if (gaveUpToday == 1) "1 vez" else "$gaveUpToday vezes"
                val full = "Você já deixou pra lá $n hoje."
                SpannableString(full).apply {
                    val i = full.indexOf(n)
                    setSpan(ForegroundColorSpan(Color.parseColor("#5FD39A")), i, i + n.length, 0)
                    setSpan(StyleSpan(Typeface.BOLD), i, i + n.length, 0)
                }
            } else {
                "Toda vitória começa com uma pausa."
            }
        }
        col.addView(reinforce, wrap(top = 20))

        // empurra os botões pra baixo
        col.addView(View(ctx), LinearLayout.LayoutParams(1, 0, 1f))

        val giveUp = Ui.btn(ctx, "Deixa pra lá", "#1F8F5F")
        giveUp.textSize = 17f
        giveUp.typeface = Typeface.DEFAULT_BOLD
        giveUp.background = Ui.rounded(ctx, "#1F8F5F", 18)
        giveUp.setOnClickListener {
            dismiss()
            onGiveUp()
        }
        col.addView(giveUp, full(height = 58, top = 24))

        openBtn.setOnClickListener {
            val r = selectedReason ?: return@setOnClickListener
            if (remaining > 0) return@setOnClickListener
            dismiss()
            onOpen(r)
        }
        col.addView(openBtn, full(height = 48, top = 6))

        refreshOpen()
        val tick = object : Runnable {
            override fun run() {
                remaining--
                refreshOpen()
                if (remaining > 0) handler.postDelayed(this, 1000)
            }
        }
        if (remaining > 0) handler.postDelayed(tick, 1000)

        add(container)
    }

    /** Tela de bloqueio: aparece por alguns segundos e some sozinha. */
    fun showBlocked(appName: String, until: Long, title: String = "Limite atingido") {
        dismiss()
        mode = Mode.BLOCKED

        val container = KeyCatcher(ctx) { dismiss() }
        container.setBackgroundColor(Color.parseColor("#FA0B0D12"))
        val col = column(container)

        col.addView(View(ctx), LinearLayout.LayoutParams(1, 0, 1f))
        col.addView(Ui.tv(ctx, title, 30f, bold = true, center = true))
        col.addView(
            Ui.tv(ctx, "$appName libera de novo às ${Ui.hhmm(until)}.", 17f, color = "#F2F3F7", center = true),
            wrap(top = 14)
        )
        col.addView(
            Ui.tv(
                ctx,
                "Você decidiu esse limite antes, com a cabeça fria. Bora fazer outra coisa.",
                15f, color = Ui.MUTED, center = true
            ),
            wrap(top = 10)
        )
        col.addView(View(ctx), LinearLayout.LayoutParams(1, 0, 1f))
        val ok = Ui.btn(ctx, "Ok", "#F2F3F7", "#0B0D12")
        ok.background = Ui.rounded(ctx, "#F2F3F7", 18)
        ok.setOnClickListener { dismiss() }
        col.addView(ok, full(height = 54, top = 28))

        add(container)
        handler.postDelayed({ if (mode == Mode.BLOCKED) dismiss() }, 7000)
    }

    fun dismiss() {
        handler.removeCallbacksAndMessages(null)
        animator?.cancel()
        animator = null
        root?.let {
            try {
                wm.removeView(it)
            } catch (e: Exception) {
                Log.w(TAG, "removeView falhou", e)
            }
        }
        root = null
        mode = null
        pkg = null
    }

    // ---------- helpers ----------

    private fun column(container: FrameLayout): LinearLayout {
        val scroll = ScrollView(ctx).apply { isFillViewport = true }
        val col = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(24), dp(64), dp(24), dp(36))
        }
        scroll.addView(col, FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
        ))
        container.addView(scroll, FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
        ))
        return col
    }

    private fun wrap(top: Int = 0) = LinearLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
    ).apply { topMargin = dp(top) }

    private fun full(height: Int, top: Int) = LinearLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT, dp(height)
    ).apply { topMargin = dp(top) }

    private fun add(v: View) {
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        )
        try {
            wm.addView(v, params)
            root = v
            v.requestFocus()
        } catch (e: Exception) {
            Log.e(TAG, "addView falhou", e)
            root = null
            mode = null
            pkg = null
        }
    }

    /** Captura o botão "voltar": na pausa, voltar = desistir. */
    private class KeyCatcher(ctx: Context, private val onBack: () -> Unit) : FrameLayout(ctx) {
        init {
            isFocusable = true
            isFocusableInTouchMode = true
        }

        override fun dispatchKeyEvent(event: KeyEvent): Boolean {
            if (event.keyCode == KeyEvent.KEYCODE_BACK) {
                if (event.action == KeyEvent.ACTION_UP) onBack()
                return true
            }
            return super.dispatchKeyEvent(event)
        }
    }

    companion object {
        private const val TAG = "Freio.Overlay"
    }
}
