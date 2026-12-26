package com.example.projectmobile

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.projectmobile.data.MenuItemEntity
import com.example.projectmobile.data.QuickBiteRepository
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import com.google.android.material.textfield.TextInputEditText
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class CustomerMenuFragment : Fragment() {

    private lateinit var repository: QuickBiteRepository
    private lateinit var adapter: CustomerMenuAdapter
    private lateinit var recyclerView: RecyclerView
    private lateinit var emptyLayout: View
    private lateinit var sectionTitle: TextView
    private lateinit var chipGroup: ChipGroup
    private lateinit var searchInput: TextInputEditText

    private var selectedCategory: String = CategoryVisuals.ALL
    private var currentQuery: String = ""
    private var searchJob: Job? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View = inflater.inflate(R.layout.fragment_customer_menu, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        repository = QuickBiteRepository(requireContext())

        selectedCategory = arguments?.getString(ARG_CATEGORY) ?: CategoryVisuals.ALL

        recyclerView = view.findViewById(R.id.menuFragRecyclerView)
        emptyLayout = view.findViewById(R.id.menuFragEmptyLayout)
        sectionTitle = view.findViewById(R.id.menuFragSectionTitle)
        chipGroup = view.findViewById(R.id.menuFragCategoryChips)
        searchInput = view.findViewById(R.id.menuFragSearchInput)

        recyclerView.layoutManager = LinearLayoutManager(requireContext())
        adapter = CustomerMenuAdapter(
            items = emptyList(),
            onItemClick = { openItemDetail(it) },
            onAddToCartClick = { openItemDetail(it) },
            onFavoriteClick = { toggleFavorite(it) }
        )
        recyclerView.adapter = adapter

        setupChips()

        searchInput.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
            override fun afterTextChanged(s: Editable?) {
                currentQuery = s?.toString().orEmpty()
                searchJob?.cancel()
                searchJob = viewLifecycleOwner.lifecycleScope.launch {
                    delay(120L)
                    loadMenu()
                }
            }
        })

        view.findViewById<Button>(R.id.menuFragClearBtn).setOnClickListener {
            searchInput.setText("")
            currentQuery = ""
            selectedCategory = CategoryVisuals.ALL
            (chipGroup.getChildAt(0) as? Chip)?.isChecked = true
            loadMenu()
        }
    }

    override fun onResume() {
        super.onResume()
        loadMenu()
    }

    private fun setupChips() {
        chipGroup.removeAllViews()
        CategoryVisuals.FILTER_CATEGORIES.forEach { cat ->
            val chip = Chip(requireContext()).apply {
                id = View.generateViewId()
                text = cat
                isCheckable = true
                isChecked = cat == selectedCategory
                minimumHeight = (44 * resources.displayMetrics.density).toInt()
            }
            chipGroup.addView(chip)
        }
        chipGroup.setOnCheckedStateChangeListener { group, checkedIds ->
            val id = checkedIds.firstOrNull() ?: return@setOnCheckedStateChangeListener
            selectedCategory = group.findViewById<Chip>(id)?.text?.toString() ?: CategoryVisuals.ALL
            loadMenu()
        }
    }

    fun applyCategoryFilter(category: String) {
        selectedCategory = category
        if (!::chipGroup.isInitialized) return
        for (i in 0 until chipGroup.childCount) {
            val chip = chipGroup.getChildAt(i) as? Chip
            if (chip?.text?.toString() == category) {
                chip.isChecked = true
                break
            }
        }
        loadMenu()
    }

    private fun loadMenu() {
        viewLifecycleOwner.lifecycleScope.launch {
            val items = repository.getMenuItems(selectedCategory, currentQuery)
            adapter.submitList(items)
            sectionTitle.text = "$selectedCategory (${items.size})"
            recyclerView.visibility = if (items.isEmpty()) View.GONE else View.VISIBLE
            emptyLayout.visibility = if (items.isEmpty()) View.VISIBLE else View.GONE
        }
    }

    private fun openItemDetail(product: MenuItemEntity) {
        ItemDetailBottomSheet(product) { qty, mealType, drink, spice, notes, unitPrice ->
            viewLifecycleOwner.lifecycleScope.launch {
                repository.addToCart(product, qty, mealType, drink, spice, notes, unitPrice)
                (activity as? CustomerHubActivity)?.refreshBagBadge()
                QuickToast.show(requireContext(), "Added ${product.title}")
            }
        }.show(parentFragmentManager, "item_detail")
    }

    private fun toggleFavorite(product: MenuItemEntity) {
        viewLifecycleOwner.lifecycleScope.launch {
            val isFav = repository.toggleFavorite(product)
            QuickToast.show(
                requireContext(),
                if (isFav) "Saved to Favorites" else "Removed from Favorites"
            )
            loadMenu()
        }
    }

    companion object {
        private const val ARG_CATEGORY = "category"

        fun newInstance(category: String): CustomerMenuFragment {
            return CustomerMenuFragment().apply {
                arguments = Bundle().apply {
                    putString(ARG_CATEGORY, category)
                }
            }
        }
    }
}
