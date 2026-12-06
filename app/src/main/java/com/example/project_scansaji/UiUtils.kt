package com.example.project_scansaji

import android.content.Context
import android.view.View
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.firestore.FirebaseFirestoreException

/** Memberi padding setara status bar, navigation bar, dan keyboard (aplikasi tampil edge-to-edge). */
fun View.applySystemBarsPadding() {
    ViewCompat.setOnApplyWindowInsetsListener(this) { v, insets ->
        val bars = insets.getInsets(
            WindowInsetsCompat.Type.systemBars() or
                WindowInsetsCompat.Type.displayCutout() or
                WindowInsetsCompat.Type.ime()
        )
        v.setPadding(bars.left, bars.top, bars.right, bars.bottom)
        insets
    }
}

/** Mengubah exception Firebase menjadi pesan bahasa Indonesia yang jelas. */
object Errors {
    fun message(ctx: Context, e: Exception?): String = when {
        e is FirebaseNetworkException -> ctx.getString(R.string.error_network)
        e is FirebaseFirestoreException && e.code == FirebaseFirestoreException.Code.UNAVAILABLE ->
            ctx.getString(R.string.error_network)
        e is FirebaseFirestoreException && e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED ->
            ctx.getString(R.string.error_permission)
        e is FirebaseAuthInvalidUserException || e is FirebaseAuthInvalidCredentialsException ->
            ctx.getString(R.string.login_failed)
        e is FirebaseAuthUserCollisionException -> ctx.getString(R.string.email_in_use)
        else -> ctx.getString(R.string.error_generic)
    }
}
