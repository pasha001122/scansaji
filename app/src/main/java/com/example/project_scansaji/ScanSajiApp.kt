package com.example.project_scansaji

import android.app.Application

/** Kelas Application: menerapkan tema tersimpan sebelum layar pertama tampil. */
class ScanSajiApp : Application() {
    override fun onCreate() {
        super.onCreate()
        ThemeManager.apply(this)
    }
}
