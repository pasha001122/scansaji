package com.example.project_scansaji

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.Button
import android.widget.ProgressBar
import android.widget.TextView
import androidx.appcompat.widget.SearchView
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration

/** Tab Menu: daftar menu, pencarian, filter kategori, dan tombol tambah. */
class MenuFragment : Fragment(R.layout.fragment_menu) {
    private var listener: ListenerRegistration? = null
    private var allItems: List<FoodItem> = emptyList()
    private var loaded = false
    private var errorText: String? = null
    private var query = ""
    private var category = "" // kosong = semua kategori

    companion object {
        private const val STATE_QUERY = "menu_state_query"
        private const val STATE_CATEGORY = "menu_state_category"
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putString(STATE_QUERY, query)
        outState.putString(STATE_CATEGORY, category)
        super.onSaveInstanceState(outState)
    }

    private lateinit var progress: ProgressBar
    private lateinit var state: TextView
    private val adapter = MenuAdminAdapter { item ->
        startActivity(
            Intent(requireContext(), MenuFormActivity::class.java)
                .putExtra(MenuFormActivity.EXTRA_ID, item.id)
        )
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        progress = view.findViewById(R.id.progressBar)
        state = view.findViewById(R.id.tvState)
        val list = view.findViewById<RecyclerView>(R.id.rvMenus)
        list.layoutManager = GridLayoutManager(requireContext(), 2)
        list.adapter = adapter

        view.findViewById<Button>(R.id.btnAddMenu).setOnClickListener {
            startActivity(Intent(requireContext(), MenuFormActivity::class.java))
        }

        val search = view.findViewById<SearchView>(R.id.searchView)
        query = savedInstanceState?.getString(STATE_QUERY).orEmpty()
        category = savedInstanceState?.getString(STATE_CATEGORY).orEmpty()
        search.setQuery(query, false)
        search.setOnQueryTextListener(object : SearchView.OnQueryTextListener {
            override fun onQueryTextSubmit(q: String?): Boolean {
                search.clearFocus()
                return true
            }

            override fun onQueryTextChange(newText: String?): Boolean {
                query = newText.orEmpty().trim()
                render()
                return true
            }
        })

        // Chip kategori: "Semua" + setiap kategori.
        val group = view.findViewById<ChipGroup>(R.id.chipGroup)
        val names = listOf("") + MenuCategories.ALL
        names.forEachIndexed { index, name ->
            val chip = LayoutInflater.from(requireContext())
                .inflate(R.layout.item_filter_chip, group, false) as Chip
            chip.id = View.generateViewId()
            chip.tag = name
            chip.text = if (name.isEmpty()) getString(R.string.category_all) else name
            chip.isChecked = name == category
            group.addView(chip)
        }
        // Pastikan selalu ada pilihan tercentang, termasuk jika kategori tersimpan sudah tidak tersedia.
        val restoredChip = (0 until group.childCount)
            .map { group.getChildAt(it) as Chip }
            .firstOrNull { (it.tag as? String).orEmpty() == category }
        if (restoredChip == null) {
            category = ""
            (0 until group.childCount).firstOrNull()?.let { group.check(group.getChildAt(it).id) }
        } else {
            group.check(restoredChip.id)
        }
        group.setOnCheckedStateChangeListener { g, ids ->
            val chip = ids.firstOrNull()?.let { g.findViewById<Chip>(it) }
            category = chip?.tag as? String ?: ""
            render()
        }
    }

    override fun onStart() {
        super.onStart()
        if (!loaded) progress.visibility = View.VISIBLE
        listener = FirebaseFirestore.getInstance().collection("menus")
            .addSnapshotListener { snap, err ->
                loaded = true
                if (err != null) {
                    errorText = getString(R.string.menu_load_failed) + "\n" + Errors.message(requireContext(), err)
                } else {
                    errorText = null
                    allItems = snap?.documents?.map { FoodItem.from(it) }.orEmpty()
                        .sortedWith(compareBy<FoodItem>({ it.category }, { it.name.lowercase() }))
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
        val q = query.lowercase()
        val shown = allItems.filter { item ->
            (category.isEmpty() || item.category == category) &&
                (q.isEmpty() ||
                    item.name.lowercase().contains(q) ||
                    item.description.lowercase().contains(q) ||
                    item.category.lowercase().contains(q))
        }
        adapter.submit(shown)
        val err = errorText
        when {
            err != null && allItems.isEmpty() -> {
                state.text = err
                state.visibility = View.VISIBLE
            }
            shown.isEmpty() -> {
                state.text = when {
                    allItems.isEmpty() -> getString(R.string.menu_empty)
                    q.isNotEmpty() -> getString(R.string.menu_not_found, query)
                    else -> getString(R.string.menu_empty_category)
                }
                state.visibility = View.VISIBLE
            }
            else -> state.visibility = View.GONE
        }
    }
}
