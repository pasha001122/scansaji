package com.example.project_scansaji

import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.materialswitch.MaterialSwitch
import com.google.firebase.firestore.FirebaseFirestore

class MenuFormActivity : AppCompatActivity() {
    companion object {
        const val EXTRA_ID = "menu_id"
        private const val STATE_IMAGE = "state_image"
    }

    private val db by lazy { FirebaseFirestore.getInstance() }
    private var menuId: String? = null

    /** Foto menu: kosong, link lama (http...), atau foto baru dari galeri (data:image/jpeg;base64,...). */
    private var imageValue: String = ""
    private var imageView: ImageView? = null
    private var imageEmpty: TextView? = null
    private var pickButton: Button? = null
    private var removeButton: Button? = null

    // Photo Picker bawaan Android: tidak butuh izin penyimpanan dan jalan di Android 7+.
    private val pickImage = registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) loadPickedImage(uri)
    }

    private fun showImage() {
        val v = imageView ?: return
        ImageLoader.load(v, imageValue, 900)
        val has = imageValue.isNotBlank()
        imageEmpty?.visibility = if (has) View.GONE else View.VISIBLE
        removeButton?.visibility = if (has) View.VISIBLE else View.GONE
        pickButton?.setText(if (has) R.string.menu_photo_change else R.string.menu_photo_pick)
    }

    private fun loadPickedImage(uri: Uri) {
        pickButton?.isEnabled = false
        Thread {
            val encoded = ImageEncoder.encode(this, uri)
            runOnUiThread {
                if (isFinishing || isDestroyed) return@runOnUiThread
                pickButton?.isEnabled = true
                if (encoded == null) {
                    Toast.makeText(this, getString(R.string.menu_photo_failed), Toast.LENGTH_LONG).show()
                } else {
                    imageValue = encoded
                    showImage()
                }
            }
        }.start()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(STATE_IMAGE, imageValue)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_menu_form)
        findViewById<android.view.View>(R.id.root).applySystemBarsPadding()
        menuId = intent.getStringExtra(EXTRA_ID)

        val title = findViewById<TextView>(R.id.tvFormTitle)
        val name = findViewById<EditText>(R.id.etMenuName)
        val desc = findViewById<EditText>(R.id.etMenuDesc)
        val price = findViewById<EditText>(R.id.etMenuPrice)
        imageView = findViewById(R.id.ivMenuImage)
        imageEmpty = findViewById(R.id.tvImageEmpty)
        pickButton = findViewById(R.id.btnPickImage)
        removeButton = findViewById(R.id.btnRemoveImage)
        pickButton?.setOnClickListener {
            pickImage.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        }
        removeButton?.setOnClickListener {
            imageValue = ""
            showImage()
        }
        val category = findViewById<Spinner>(R.id.spCategory)
        val available = findViewById<MaterialSwitch>(R.id.swAvailable)
        val recommended = findViewById<MaterialSwitch>(R.id.swRecommended)
        val signature = findViewById<MaterialSwitch>(R.id.swSignature)
        val save = findViewById<Button>(R.id.btnSaveMenu)
        val delete = findViewById<Button>(R.id.btnDeleteMenu)

        category.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, MenuCategories.ALL)
        available.isChecked = true

        val id = menuId
        if (savedInstanceState != null) {
            imageValue = savedInstanceState.getString(STATE_IMAGE) ?: ""
            // Android juga menyimpan state View (EditText, Spinner, Switch) berdasarkan ID.
            // Jangan memuat ulang dokumen dan menimpa input yang sedang diedit setelah rotasi.
            title.setText(if (id == null) R.string.menu_form_add else R.string.menu_form_edit)
            if (id != null) delete.visibility = View.VISIBLE
        } else if (id == null) {
            title.setText(R.string.menu_form_add)
        } else {
            title.setText(R.string.menu_form_edit)
            delete.visibility = View.VISIBLE
            db.collection("menus").document(id).get()
                .addOnSuccessListener { doc ->
                    if (isFinishing || isDestroyed) return@addOnSuccessListener
                    if (!doc.exists()) {
                        finish()
                        return@addOnSuccessListener
                    }
                    val item = FoodItem.from(doc)
                    name.setText(item.name)
                    desc.setText(item.description)
                    price.setText(item.price.toString())
                    imageValue = item.imageUrl
                    showImage()
                    category.setSelection(MenuCategories.ALL.indexOf(item.category).coerceAtLeast(0))
                    available.isChecked = item.available
                    recommended.isChecked = item.recommended
                    signature.isChecked = item.signature
                }
                .addOnFailureListener {
                    Toast.makeText(this, getString(R.string.menu_load_failed), Toast.LENGTH_LONG).show()
                }
        }

        showImage()

        save.setOnClickListener {
            val n = name.text.toString().trim()
            val p = price.text.toString().trim().toLongOrNull()
            if (n.isEmpty()) {
                name.error = getString(R.string.error_menu_name)
                return@setOnClickListener
            }
            if (p == null || p <= 0L) {
                price.error = getString(R.string.error_menu_price)
                return@setOnClickListener
            }
            val data = hashMapOf<String, Any>(
                "name" to n,
                "description" to desc.text.toString().trim(),
                "price" to p,
                "category" to category.selectedItem.toString(),
                "imageUrl" to imageValue,
                "available" to available.isChecked,
                "recommended" to recommended.isChecked,
                "signature" to signature.isChecked
            )
            save.isEnabled = false
            val task = if (id == null) {
                data["createdAt"] = System.currentTimeMillis()
                db.collection("menus").add(data)
            } else {
                db.collection("menus").document(id).update(data as Map<String, Any>)
            }
            task.addOnSuccessListener {
                Toast.makeText(this, getString(R.string.menu_saved), Toast.LENGTH_SHORT).show()
                finish()
            }.addOnFailureListener {
                save.isEnabled = true
                Toast.makeText(this, getString(R.string.menu_save_failed), Toast.LENGTH_LONG).show()
            }
        }

        delete.setOnClickListener {
            if (id == null) return@setOnClickListener
            AlertDialog.Builder(this)
                .setTitle(R.string.menu_delete_title)
                .setMessage(R.string.menu_delete_message)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.delete) { _, _ ->
                    db.collection("menus").document(id).delete()
                        .addOnSuccessListener {
                            Toast.makeText(this, getString(R.string.menu_deleted), Toast.LENGTH_SHORT).show()
                            finish()
                        }
                        .addOnFailureListener {
                            Toast.makeText(this, getString(R.string.menu_save_failed), Toast.LENGTH_LONG).show()
                        }
                }
                .show()
        }

        findViewById<Button>(R.id.btnCancelMenu).setOnClickListener { finish() }
    }
}
