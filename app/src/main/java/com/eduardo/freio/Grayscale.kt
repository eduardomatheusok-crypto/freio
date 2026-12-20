package com.eduardo.freio

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.provider.Settings

/**
 * Liga/desliga a tela em preto e branco (filtro de monocromia do Android).
 * Precisa de WRITE_SECURE_SETTINGS, liberada uma vez via ADB:
 * adb shell pm grant com.eduardo.freio android.permission.WRITE_SECURE_SETTINGS
 */
object Grayscale {
    fun hasPermission(ctx: Context) =
        ctx.checkSelfPermission(Manifest.permission.WRITE_SECURE_SETTINGS) == PackageManager.PERMISSION_GRANTED

    fun set(ctx: Context, on: Boolean): Boolean {
        if (!hasPermission(ctx)) return false
        return try {
            val cr = ctx.contentResolver
            if (on) Settings.Secure.putInt(cr, "accessibility_display_daltonizer", 0) // 0 = monocromia
            Settings.Secure.putInt(cr, "accessibility_display_daltonizer_enabled", if (on) 1 else 0)
            true
        } catch (e: SecurityException) {
            false
        }
    }
}
