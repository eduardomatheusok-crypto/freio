package com.eduardo.freio

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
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

    /** Tela de pausa: respiração + "por quê?" + decidir. */
    fun showPause(
        pkg: String,
        appName: String,
        seconds: Int,
        statsLine: String,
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
        container.setBackgroundColor(Color.parseColor("#F70B0D12"))
        val col = column(container)

        col.addView(Ui.tv(ctx, "Respira.", 34f, bold = true, center = true))

        val circle = View(ctx).apply {
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#405B8CFF"))
                setStroke(dp(2), Color.parseColor(Ui.ACCENT))
            }
        }
        col.addView(circle, LinearLayout.LayoutParams(dp(140), dp(140)).apply {
            topMargin = dp(20)
            bottomMargin = dp(10)
        })
        val breath = Ui.tv(ctx, "inspira…", 16f, color = Ui.MUTED, center = true)
        col.addView(breath)

        animator = ValueAnimator.ofFloat(0.55f, 1f).apply {
            duration = 4000
            repeatMode = ValueAnimator.REVERSE
            repeatCount = ValueAnimator.INFINITE
            interpolator = AccelerateDecelerateInterpolator()
            addUpdateListener {
                val s = it.animatedValue as Float
                circle.scaleX = s
                circle.scaleY = s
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

        col.addView(
            Ui.tv(ctx, "Você ia abrir o $appName.\nPor quê?", 20f, bold = true, center = true),
            wrap(top = 26)
        )

        val openBtn = Ui.btn(ctx, "", "#22252E", "#6B7080")
        fun refreshOpen() {
            val ready = remaining <= 0 && selectedReason != null
            openBtn.isEnabled = ready
            openBtn.text = when {
                remaining > 0 -> "Abrir mesmo assim (${remaining}s)"
                selectedReason == null -> "Escolha um motivo acima"
                else -> "Abrir mesmo assim"
            }
            openBtn.setTextColor(Color.parseColor(if (ready) "#FFFFFF" else "#6B7080"))
        }

        val reasons = listOf("Tédio", "Ansiedade", "Hábito / automático", "Algo específico")
        val reasonButtons = mutableListOf<Button>()
        reasons.chunked(2).forEach { pair ->
            val row = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL }
            pair.forEach { reason ->
                val b = Ui.btn(ctx, reason, "#1A1D25", "#D5D8E0")
                b.setOnClickListener {
                    selectedReason = reason
                    reasonButtons.forEach { other ->
                        other.background = Ui.rounded(ctx, if (other === b) "#2E4A8F" else "#1A1D25")
                    }
                    refreshOpen()
                }
                reasonButtons += b
                row.addView(b, LinearLayout.LayoutParams(0, dp(48), 1f).apply {
                    setMargins(dp(4), dp(4), dp(4), dp(4))
                })
            }
            col.addView(row, wrap(top = 6))
        }

        col.addView(Ui.tv(ctx, statsLine, 14f, color = Ui.MUTED, center = true), wrap(top = 18))

        val giveUp = Ui.btn(ctx, "Deixa pra lá ✋", Ui.GOOD)
        giveUp.textSize = 17f
        giveUp.setOnClickListener {
            dismiss()
            onGiveUp()
        }
        col.addView(giveUp, full(height = 58, top = 22))

        openBtn.setOnClickListener {
            val r = selectedReason ?: return@setOnClickListener
            if (remaining > 0) return@setOnClickListener
            dismiss()
            onOpen(r)
        }
        col.addView(openBtn, full(height = 50, top = 10))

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
        container.setBackgroundColor(Color.parseColor("#F70B0D12"))
        val col = column(container)

        col.addView(Ui.tv(ctx, "⛔", 56f, center = true))
        col.addView(Ui.tv(ctx, title, 28f, bold = true, center = true), wrap(top = 12))
        col.addView(
            Ui.tv(
                ctx,
                "$appName libera de novo às ${Ui.hhmm(until)}.\n\nVocê já decidiu isso antes, com a cabeça fria. Bora fazer outra coisa.",
                16f, color = Ui.MUTED, center = true
            ),
            wrap(top = 16)
        )
        val ok = Ui.btn(ctx, "Ok", Ui.ACCENT)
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
            gravity = Gravity.CENTER
            setPadding(dp(28), dp(48), dp(28), dp(32))
        }
        scroll.addView(col, FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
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
