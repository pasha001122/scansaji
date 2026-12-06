package com.example.project_scansaji

import android.content.Intent
import android.os.Bundle
import androidx.core.view.WindowCompat
import android.util.Patterns
import android.view.View
import android.widget.Button
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import com.google.firebase.auth.FirebaseAuth

/** Layar login staf. Pelanggan tidak memakai aplikasi ini (mereka memesan lewat web). */
class MainActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var progress: ProgressBar
    private lateinit var btnLogin: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        auth = FirebaseAuth.getInstance()
        setContentView(R.layout.activity_main)
        findViewById<View>(R.id.root).applySystemBarsPadding()
        // Ikon status bar gelap di mode terang, putih di mode gelap.
        val insetsController = WindowCompat.getInsetsController(window, window.decorView)
        insetsController.isAppearanceLightStatusBars = !ThemeManager.isDark(this)
        insetsController.isAppearanceLightNavigationBars = !ThemeManager.isDark(this)

        val tilEmail = findViewById<TextInputLayout>(R.id.tilEmail)
        val tilPassword = findViewById<TextInputLayout>(R.id.tilPassword)
        val email = findViewById<TextInputEditText>(R.id.etEmail)
        val password = findViewById<TextInputEditText>(R.id.etPassword)
        progress = findViewById(R.id.progressBar)
        btnLogin = findViewById(R.id.btnLogin)

        // Sesi staf yang masih tersimpan: periksa akses hanya jika internet tersedia.
        val current = auth.currentUser
        if (current != null && !current.isAnonymous) {
            if (NetworkUtils.isInternetAvailable(this)) {
                checkAccessAndOpen()
            } else {
                toast(getString(R.string.offline_use_app))
            }
        }

        btnLogin.setOnClickListener {
            tilEmail.error = null
            tilPassword.error = null

            // Blokir proses login ketika tidak ada internet.
            if (!NetworkUtils.isInternetAvailable(this)) {
                toast(getString(R.string.offline_login))
                return@setOnClickListener
            }

            val e = email.text.toString().trim()
            val p = password.text.toString()

            if (!Patterns.EMAIL_ADDRESS.matcher(e).matches()) {
                tilEmail.error = getString(R.string.error_email)
                return@setOnClickListener
            }

            if (p.isBlank()) {
                tilPassword.error = getString(R.string.error_password)
                return@setOnClickListener
            }

            setLoading(true)
            auth.signInWithEmailAndPassword(e, p).addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    checkAccessAndOpen()
                } else {
                    setLoading(false)
                    toast(Errors.message(this, task.exception))
                }
            }
        }

        findViewById<TextView>(R.id.tvRegister).setOnClickListener {
            if (!NetworkUtils.isInternetAvailable(this)) {
                toast(getString(R.string.offline_register))
                return@setOnClickListener
            }
            startActivity(Intent(this, RegisterActivity::class.java))
        }
    }

    private fun setLoading(loading: Boolean) {
        progress.visibility = if (loading) View.VISIBLE else View.GONE
        btnLogin.isEnabled = !loading
    }

    private fun toast(msg: String) =
        Toast.makeText(this, msg, Toast.LENGTH_LONG).show()

    private fun checkAccessAndOpen() {
        // Jangan memeriksa profil atau membuka HostActivity jika offline.
        if (!NetworkUtils.isInternetAvailable(this)) {
            setLoading(false)
            toast(getString(R.string.offline_access))
            return
        }

        setLoading(true)
        RoleRouter.fetchProfile(
            onSuccess = { profile ->
                if (isFinishing || isDestroyed) return@fetchProfile
                setLoading(false)
                when {
                    profile == null -> deny(R.string.login_no_profile)
                    profile.canAccess -> {
                        // Pemeriksaan ulang sebelum berpindah ke halaman utama.
                        if (NetworkUtils.isInternetAvailable(this)) {
                            startActivity(Intent(this, HostActivity::class.java))
                            finish()
                        } else {
                            toast(getString(R.string.offline_dropped))
                        }
                    }
                    profile.isPending -> deny(R.string.login_pending)
                    else -> deny(R.string.login_rejected)
                }
            },
            onError = { e ->
                if (isFinishing || isDestroyed) return@fetchProfile
                setLoading(false)
                if (!NetworkUtils.isInternetAvailable(this)) {
                    toast(getString(R.string.offline_dropped))
                } else {
                    toast(Errors.message(this, e))
                }
            }
        )
    }

    private fun deny(msgRes: Int) {
        auth.signOut()
        toast(getString(msgRes))
    }
}
