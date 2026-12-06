package com.example.project_scansaji

import android.content.DialogInterface
import android.content.Intent
import android.os.Bundle
import android.text.InputType
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration

/** Tab Meja & QR: daftar meja, tambah meja (satuan atau rentang), dan cetak semua QR. */
class TablesFragment : Fragment(R.layout.fragment_tables) {
    private val db by lazy { FirebaseFirestore.getInstance() }
    private var listener: ListenerRegistration? = null
    private var tables: List<TableItem> = emptyList()
    private var loaded = false
    private var errorText: String? = null

    private lateinit var progress: ProgressBar
    private lateinit var state: TextView
    private lateinit var printAll: Button
    private val adapter = TablesAdapter { table ->
        startActivity(
            Intent(requireContext(), TableQrActivity::class.java)
                .putExtra(TableQrActivity.EXTRA_LABEL, table.label)
        )
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        progress = view.findViewById(R.id.progressBar)
        state = view.findViewById(R.id.tvState)
        printAll = view.findViewById(R.id.btnPrintAll)
        val list = view.findViewById<RecyclerView>(R.id.rvTables)
        list.layoutManager = LinearLayoutManager(requireContext())
        list.adapter = adapter

        view.findViewById<Button>(R.id.btnAddTable).setOnClickListener { showAddDialog() }
        printAll.setOnClickListener {
            if (tables.isEmpty()) {
                Toast.makeText(requireContext(), R.string.tables_empty, Toast.LENGTH_SHORT).show()
            } else {
                QrPrint.print(requireActivity(), tables.map { it.label })
            }
        }
    }

    override fun onStart() {
        super.onStart()
        if (!loaded) progress.visibility = View.VISIBLE
        listener = db.collection("tables").addSnapshotListener { snap, err ->
            loaded = true
            if (err != null) {
                errorText = getString(R.string.tables_load_failed) + "\n" + Errors.message(requireContext(), err)
            } else {
                errorText = null
                tables = snap?.documents?.map { TableItem.from(it) }.orEmpty().sortedWith(TableLabels.ORDER)
            }
            render()
        }
    }

    override fun onStop() {
        super.onStop()
        listener?.remove()
        listener = null
    }

    private fun render() {
        progress.visibility = View.GONE
        adapter.submit(tables)
        printAll.isEnabled = tables.isNotEmpty()
        val err = errorText
        when {
            err != null && tables.isEmpty() -> {
                state.text = err
                state.visibility = View.VISIBLE
            }
            tables.isEmpty() -> {
                state.setText(R.string.tables_empty)
                state.visibility = View.VISIBLE
            }
            else -> state.visibility = View.GONE
        }
    }

    private fun showAddDialog() {
        val ctx = requireContext()
        val input = EditText(ctx).apply {
            hint = getString(R.string.tables_add_hint)
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS
            setSingleLine()
        }
        val pad = (20 * resources.displayMetrics.density).toInt()
        val holder = FrameLayout(ctx).apply {
            setPadding(pad, pad / 2, pad, 0)
            addView(input)
        }
        val dialog = AlertDialog.Builder(ctx)
            .setTitle(R.string.tables_add_title)
            .setMessage(R.string.tables_add_message)
            .setView(holder)
            .setNegativeButton(R.string.cancel, null)
            .setPositiveButton(R.string.tables_add, null)
            .create()
        dialog.show()
        // Listener dipasang setelah show() supaya dialog tidak tertutup saat isian salah.
        dialog.getButton(DialogInterface.BUTTON_POSITIVE).setOnClickListener {
            val labels = TableLabels.parse(input.text.toString())
            if (labels == null) {
                input.error = getString(R.string.tables_add_invalid, TableLabels.MAX_BATCH)
                return@setOnClickListener
            }
            val existing = tables.map { it.label }.toSet()
            val fresh = labels.filter { it !in existing }
            if (fresh.isEmpty()) {
                input.error = getString(R.string.tables_add_exists)
                return@setOnClickListener
            }
            addTables(fresh)
            dialog.dismiss()
        }
    }

    private fun addTables(labels: List<String>) {
        val batch = db.batch()
        val now = System.currentTimeMillis()
        labels.forEach { label ->
            batch.set(
                db.collection("tables").document(label),
                hashMapOf<String, Any>("label" to label, "createdAt" to now)
            )
        }
        batch.commit()
            .addOnSuccessListener {
                if (!isAdded) return@addOnSuccessListener
                Toast.makeText(requireContext(), getString(R.string.tables_added, labels.size), Toast.LENGTH_SHORT).show()
            }
            .addOnFailureListener { e ->
                if (!isAdded) return@addOnFailureListener
                Toast.makeText(requireContext(), Errors.message(requireContext(), e), Toast.LENGTH_LONG).show()
            }
    }
}
