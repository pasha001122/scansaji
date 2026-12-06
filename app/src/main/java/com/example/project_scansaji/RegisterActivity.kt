package com.example.project_scansaji

import android.os.Bundle
import androidx.core.view.WindowCompat
import android.util.Patterns
import android.view.View
import android.widget.Button
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore

/** Registrasi staf. Akun baru berstatus belum disetujui (approved = false) sampai admin mengaktifkannya. */
class RegisterActivity : AppCompatActivity() {
    private lateinit var progress: ProgressBar
    private lateinit var btnRegister: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_register)
        findViewById<View>(R.id.root).applySystemBarsPadding()
        // Ikon status bar gelap di mode terang, putih di mode gelap.
        val insetsController = WindowCompat.getInsetsController(window, window.decorView)
        insetsController.isAppearanceLightStatusBars = !ThemeManager.isDark(this)
        insetsController.isAppearanceLightNavigationBars = !ThemeManager.isDark(this)

        val tilName = findViewById<TextInputLayout>(R.id.tilName)
        val tilEmail = findViewById<TextInputLayout>(R.id.tilEmail)
        val tilPassword = findViewById<TextInputLayout>(R.id.tilPassword)
        val tilConfirm = findViewById<TextInputLayout>(R.id.tilConfirm)
        val etName = findViewById<TextInputEditText>(R.id.etName)
        val etEmail = findViewById<TextInputEditText>(R.id.etEmail)
        val etPassword = findViewById<TextInputEditText>(R.id.etPassword)
        val etConfirm = findViewById<TextInputEditText>(R.id.etConfirm)
        progress = findViewById(R.id.progressBar)
        btnRegister = findViewById(R.id.btnRegister)

        findViewById<TextView>(R.id.tvBackToLogin).setOnClickListener { finish() }

        btnRegister.setOnClickListener {
            listOf(tilName, tilEmail, tilPassword, tilConfirm).forEach { it.error = null }
            val name = etName.text.toString().trim()
            val email = etEmail.text.toString().trim()
            val pass = etPassword.text.toString()
            val confirm = etConfirm.text.toString()

            var valid = true
            if (name.isEmpty()) { tilName.error = getString(R.string.error_name); valid = false }
            if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) { tilEmail.error = getString(R.string.error_email); valid = false }
            if (pass.length < 6) { tilPassword.error = getString(R.string.error_password_length); valid = false }
            if (confirm != pass) { tilConfirm.error = getString(R.string.error_password_match); valid = false }
            if (!valid) return@setOnClickListener

            register(name, email, pass)
        }
    }

    private fun setLoading(loading: Boolean) {
        progress.visibility = if (loading) View.VISIBLE else View.GONE
        btnRegister.isEnabled = !loading
    }

    private fun register(name: String, email: String, pass: String) {
        setLoading(true)
        val auth = FirebaseAuth.getInstance()
        auth.createUserWithEmailAndPassword(email, pass).addOnCompleteListener { task ->
            if (!task.isSuccessful) {
                setLoading(false)
                Toast.makeText(this, Errors.message(this, task.exception), Toast.LENGTH_LONG).show()
                return@addOnCompleteListener
            }
            val user = task.result?.user
            if (user == null) {
                setLoading(false)
                Toast.makeText(this, getString(R.string.register_failed), Toast.LENGTH_LONG).show()
                return@addOnCompleteListener
            }
            val profile = hashMapOf<String, Any>(
                "uid" to user.uid,
                "name" to name,
                "email" to email,
                "role" to RoleRouter.ROLE_STAFF,
                "approved" to false,
                "createdAt" to FieldValue.serverTimestamp()
            )
            FirebaseFirestore.getInstance().collection("users").document(user.uid).set(profile)
                .addOnSuccessListener {
                    auth.signOut()
                    setLoading(false)
                    AlertDialog.Builder(this)
                        .setTitle(R.string.register_done_title)
                        .setMessage(R.string.register_done_message)
                        .setCancelable(false)
                        .setPositiveButton(R.string.ok) { _, _ -> finish() }
                        .show()
                }
                .addOnFailureListener {
                    // Batalkan akun Auth agar tidak ada akun tanpa profil.
                    user.delete().addOnCompleteListener {
                        auth.signOut()
                        setLoading(false)
                        Toast.makeText(this, getString(R.string.profile_save_failed), Toast.LENGTH_LONG).show()
                    }
                }
        }
    }
}
