package com.eduardo.freio

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.widget.Button
import android.widget.TextView
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object Ui {
    const val BG = "#0B0D12"
    const val CARD = "#151821"
    const val MUTED = "#9AA0AE"
    const val ACCENT = "#5B8CFF"
    const val GOOD = "#1F8F5F"
    const val BAD = "#B3413B"
    const val WARN = "#8C6D12"

    fun dp(ctx: Context, v: Int) = (v * ctx.resources.displayMetrics.density).toInt()

    fun rounded(ctx: Context, color: String, radiusDp: Int = 14) = GradientDrawable().apply {
        setColor(Color.parseColor(color))
        cornerRadius = dp(ctx, radiusDp).toFloat()
    }

    fun tv(
        ctx: Context,
        s: String,
        size: Float = 15f,
        bold: Boolean = false,
        color: String = "#FFFFFF",
        center: Boolean = false,
    ) = TextView(ctx).apply {
        text = s
        textSize = size
        setTextColor(Color.parseColor(color))
        if (bold) typeface = Typeface.DEFAULT_BOLD
        if (center) gravity = Gravity.CENTER
    }

    fun btn(ctx: Context, s: String, bg: String = ACCENT, fg: String = "#FFFFFF") = Button(ctx).apply {
        text = s
        isAllCaps = false
        textSize = 15f
        setTextColor(Color.parseColor(fg))
        stateListAnimator = null
        background = rounded(ctx, bg)
    }

    fun hhmm(ts: Long): String = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(ts))

    fun dayLabel(ts: Long): String = SimpleDateFormat("EEE dd/MM", Locale("pt", "BR")).format(Date(ts))

    fun duration(ms: Long): String {
        val min = ms / 60_000
        return when {
            min < 1 -> "<1 min"
            min < 60 -> "$min min"
            else -> "${min / 60}h ${min % 60}min"
        }
    }

    fun startOfDay(daysAgo: Int = 0): Long = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
        add(Calendar.DAY_OF_YEAR, -daysAgo)
    }.timeInMillis
}
