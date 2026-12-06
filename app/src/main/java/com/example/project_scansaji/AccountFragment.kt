package com.example.project_scansaji

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.materialswitch.MaterialSwitch
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration

/** Tab Akun: profil, tombol keluar, dan (khusus admin) daftar staf yang menunggu persetujuan. */
class AccountFragment : Fragment(R.layout.fragment_account) {
    private var listener: ListenerRegistration? = null
    private val db by lazy { FirebaseFirestore.getInstance() }

    private lateinit var progress: ProgressBar
    private lateinit var approvalsTitle: TextView
    private lateinit var approvalsEmpty: TextView
    private lateinit var approvalsList: RecyclerView
    private val adapter = PendingAdapter(
        onApprove = { u -> approve(u) },
        onReject = { u -> confirmReject(u) }
    )

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        progress = view.findViewById(R.id.progressBar)
        approvalsTitle = view.findViewById(R.id.tvApprovalsTitle)
        approvalsEmpty = view.findViewById(R.id.tvApprovalsEmpty)
        approvalsList = view.findViewById(R.id.rvApprovals)
        approvalsList.layoutManager = LinearLayoutManager(requireContext())
        approvalsList.adapter = adapter

        // Tombol mode gelap/terang. Isi dulu sebelum listener dipasang agar tidak memicu perubahan sendiri.
        val darkSwitch = view.findViewById<MaterialSwitch>(R.id.switchDark)
        darkSwitch.isChecked = ThemeManager.isDark(requireContext())
        darkSwitch.setOnCheckedChangeListener { _, checked -> ThemeManager.setDark(requireContext(), checked) }

        view.findViewById<Button>(R.id.btnLogout).setOnClickListener {
            FirebaseAuth.getInstance().signOut()
            startActivity(
                Intent(requireContext(), MainActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
            )
        }

        progress.visibility = View.VISIBLE
        RoleRouter.fetchProfile(
            onSuccess = { profile ->
                if (view.parent == null || !isAdded) return@fetchProfile
                progress.visibility = View.GONE
                if (profile == null) return@fetchProfile
                view.findViewById<TextView>(R.id.tvName).text = profile.name.ifBlank { profile.email }
                view.findViewById<TextView>(R.id.tvEmail).text = profile.email
                view.findViewById<TextView>(R.id.tvRole).setText(
                    if (profile.isAdmin) R.string.role_admin else R.string.role_staff
                )
                if (profile.isAdmin) startApprovals()
            },
            onError = { e ->
                if (view.parent == null || !isAdded) return@fetchProfile
                progress.visibility = View.GONE
                Toast.makeText(
                    requireContext(),
                    getString(R.string.account_load_failed) + " " + Errors.message(requireContext(), e),
                    Toast.LENGTH_LONG
                ).show()
            }
        )
    }

    private fun startApprovals() {
        approvalsTitle.visibility = View.VISIBLE
        listener = db.collection("users")
            .whereEqualTo("role", RoleRouter.ROLE_STAFF)
            .whereEqualTo("approved", false)
            .addSnapshotListener { snap, err ->
                if (!isAdded) return@addSnapshotListener
                if (err != null) {
                    Toast.makeText(requireContext(), Errors.message(requireContext(), err), Toast.LENGTH_LONG).show()
                    return@addSnapshotListener
                }
                val users = snap?.documents?.map {
                    PendingUser(it.id, it.getString("name").orEmpty(), it.getString("email").orEmpty())
                }.orEmpty()
                adapter.submit(users)
                approvalsList.visibility = if (users.isEmpty()) View.GONE else View.VISIBLE
                approvalsEmpty.visibility = if (users.isEmpty()) View.VISIBLE else View.GONE
            }
    }

    private fun approve(u: PendingUser) {
        db.collection("users").document(u.id).update("approved", true)
            .addOnSuccessListener {
                if (isAdded) Toast.makeText(requireContext(), R.string.approved_toast, Toast.LENGTH_SHORT).show()
            }
            .addOnFailureListener { e -> failed(e) }
    }

    private fun confirmReject(u: PendingUser) {
        AlertDialog.Builder(requireContext())
            .setTitle(R.string.reject_title)
            .setMessage(getString(R.string.reject_message, u.name))
            .setNegativeButton(R.string.cancel, null)
            .setPositiveButton(R.string.reject) { _, _ ->
                db.collection("users").document(u.id).update("role", RoleRouter.ROLE_REJECTED)
                    .addOnSuccessListener {
                        if (isAdded) Toast.makeText(requireContext(), R.string.rejected_toast, Toast.LENGTH_SHORT).show()
                    }
                    .addOnFailureListener { e -> failed(e) }
            }
            .show()
    }

    private fun failed(e: Exception) {
        if (isAdded) {
            Toast.makeText(
                requireContext(),
                getString(R.string.approval_failed) + " " + Errors.message(requireContext(), e),
                Toast.LENGTH_LONG
            ).show()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        listener?.remove()
        listener = null
    }
}
