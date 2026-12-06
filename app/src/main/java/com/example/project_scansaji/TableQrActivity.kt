package com.example.project_scansaji

import android.content.ClipData
import android.content.Intent
import android.graphics.Bitmap
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.FileProvider
import com.google.firebase.firestore.FirebaseFirestore
import java.io.File
import java.io.FileOutputStream

/** Detail satu meja: pratinjau lembar QR, bagikan/simpan gambar, cetak, dan hapus meja. */
class TableQrActivity : AppCompatActivity() {
    companion object {
        const val EXTRA_LABEL = "table_label"
    }

    private var poster: Bitmap? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_table_qr)
        findViewById<View>(R.id.root).applySystemBarsPadding()

        val label = intent.getStringExtra(EXTRA_LABEL)
        if (label.isNullOrEmpty()) {
            finish()
            return
        }

        findViewById<TextView>(R.id.tvQrTitle).text = getString(R.string.table_name, label)
        findViewById<TextView>(R.id.tvQrUrl).text = TableLabels.urlFor(label)

        val bitmap = QrImages.poster(this, label)
        poster = bitmap
        findViewById<ImageView>(R.id.ivQr).setImageBitmap(bitmap)

        findViewById<Button>(R.id.btnShareQr).setOnClickListener { share(label, bitmap) }
        findViewById<Button>(R.id.btnPrintQr).setOnClickListener { QrPrint.print(this, listOf(label)) }
        findViewById<Button>(R.id.btnBackQr).setOnClickListener { finish() }
        findViewById<Button>(R.id.btnDeleteTable).setOnClickListener { confirmDelete(label) }
    }

    override fun onDestroy() {
        super.onDestroy()
        findViewById<ImageView>(R.id.ivQr)?.setImageDrawable(null)
        poster?.recycle()
        poster = null
    }

    private fun share(label: String, bitmap: Bitmap) {
        try {
            val dir = File(cacheDir, "qr").apply { mkdirs() }
            val file = File(dir, "meja-$label.png")
            FileOutputStream(file).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
            val uri = FileProvider.getUriForFile(this, "$packageName.fileprovider", file)
            val send = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                clipData = ClipData.newRawUri(null, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            startActivity(Intent.createChooser(send, getString(R.string.table_share)))
        } catch (e: Exception) {
            Toast.makeText(this, R.string.table_share_failed, Toast.LENGTH_LONG).show()
        }
    }

    private fun confirmDelete(label: String) {
        AlertDialog.Builder(this)
            .setTitle(getString(R.string.table_delete_title, label))
            .setMessage(R.string.table_delete_message)
            .setNegativeButton(R.string.cancel, null)
            .setPositiveButton(R.string.delete) { _, _ ->
                FirebaseFirestore.getInstance().collection("tables").document(label).delete()
                    .addOnSuccessListener {
                        Toast.makeText(this, R.string.table_deleted, Toast.LENGTH_SHORT).show()
                        finish()
                    }
                    .addOnFailureListener { e ->
                        Toast.makeText(this, Errors.message(this, e), Toast.LENGTH_LONG).show()
                    }
            }
            .show()
    }
}
