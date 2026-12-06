package com.example.project_scansaji

import android.content.Context
import android.content.res.Configuration
import androidx.appcompat.app.AppCompatDelegate

/** Menyimpan dan menerapkan pilihan tema. Selama pengguna belum memilih, tema mengikuti pengaturan HP. */
object ThemeManager {
    private const val PREFS = "settings"
    private const val KEY = "theme_mode"

    private fun prefs(ctx: Context) =
        ctx.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    /** Dipanggil sekali saat aplikasi dibuka (lihat ScanSajiApp). */
    fun apply(ctx: Context) {
        AppCompatDelegate.setDefaultNightMode(
            prefs(ctx).getInt(KEY, AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM)
        )
    }

    /** True jika layar sedang tampil gelap, baik karena pilihan pengguna maupun pengaturan HP. */
    fun isDark(ctx: Context): Boolean =
        (ctx.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES

    /** Mengganti tema dan menyimpannya. Activity yang terbuka otomatis dibuat ulang dengan tema baru. */
    fun setDark(ctx: Context, dark: Boolean) {
        if (dark == isDark(ctx)) return
        val mode = if (dark) AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO
        prefs(ctx).edit().putInt(KEY, mode).apply()
        AppCompatDelegate.setDefaultNightMode(mode)
    }
}
