package com.example.projectmobile

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.AutoCompleteTextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.projectmobile.data.MenuItemEntity
import com.example.projectmobile.data.QuickBiteRepository
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.android.material.materialswitch.MaterialSwitch
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import kotlinx.coroutines.launch

class AdminMenuFragment : Fragment() {

    private lateinit var repository: QuickBiteRepository
    private lateinit var adapter: AdminMenuAdapter
    private lateinit var recyclerView: RecyclerView
    private lateinit var emptyLayout: View
    private lateinit var categoryChips: ChipGroup

    private var selectedCategory: String = CategoryVisuals.ALL
    private var currentQuery: String = ""

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View = inflater.inflate(R.layout.fragment_admin_menu, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        repository = QuickBiteRepository(requireContext())

        recyclerView = view.findViewById(R.id.adminMenuRecyclerView)
        emptyLayout = view.findViewById(R.id.adminMenuEmptyLayout)
        categoryChips = view.findViewById(R.id.adminMenuCategoryChips)
        val searchInput = view.findViewById<TextInputEditText>(R.id.adminMenuSearchInput)

        recyclerView.layoutManager = LinearLayoutManager(requireContext())
        adapter = AdminMenuAdapter(
            items = emptyList(),
            onEditClick = { item -> showProductDialog(item) },
            onDeleteClick = { item -> confirmDelete(item) }
        )
        recyclerView.adapter = adapter

        setupCategoryChips()

        searchInput.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
            override fun afterTextChanged(s: Editable?) {
                currentQuery = s?.toString().orEmpty()
                loadMenu()
            }
        })

        view.findViewById<FloatingActionButton>(R.id.adminAddMenuFab).setOnClickListener {
            showProductDialog(null)
        }
        view.findViewById<View>(R.id.adminImportApiButton).setOnClickListener {
            startActivity(MealDiscoveryActivity.createIntent(requireContext(), MealDiscoveryActivity.MODE_ADMIN))
        }

        loadMenu()

        if (arguments?.getBoolean(ARG_OPEN_ADD, false) == true) {
            arguments?.putBoolean(ARG_OPEN_ADD, false)
            showProductDialog(null)
        }
    }

    override fun onResume() {
        super.onResume()
        loadMenu()
    }

    private fun setupCategoryChips() {
        categoryChips.removeAllViews()
        CategoryVisuals.FILTER_CATEGORIES.forEachIndexed { index, category ->
            val chip = Chip(requireContext()).apply {
                id = View.generateViewId()
                text = category
                isCheckable = true
                isChecked = index == 0
                minimumHeight = (44 * resources.displayMetrics.density).toInt()
            }
            categoryChips.addView(chip)
        }
        categoryChips.setOnCheckedStateChangeListener { group, checkedIds ->
            val checkedId = checkedIds.firstOrNull() ?: return@setOnCheckedStateChangeListener
            val chip = group.findViewById<Chip>(checkedId) ?: return@setOnCheckedStateChangeListener
            selectedCategory = chip.text.toString()
            loadMenu()
        }
    }

    private fun loadMenu() {
        viewLifecycleOwner.lifecycleScope.launch {
            val items = repository.getMenuItems(selectedCategory, currentQuery)
            adapter.submitList(items)
            recyclerView.visibility = if (items.isEmpty()) View.GONE else View.VISIBLE
            emptyLayout.visibility = if (items.isEmpty()) View.VISIBLE else View.GONE
        }
    }

    private fun showProductDialog(existing: MenuItemEntity?) {
        val dialogView = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_product, null)
        val titleLayout = dialogView.findViewById<TextInputLayout>(R.id.titleLayout)
        val categoryLayout = dialogView.findViewById<TextInputLayout>(R.id.categoryLayout)
        val priceLayout = dialogView.findViewById<TextInputLayout>(R.id.priceLayout)
        val titleInput = dialogView.findViewById<TextInputEditText>(R.id.titleInput)
        val categoryDropdown = dialogView.findViewById<AutoCompleteTextView>(R.id.categoryDropdown)
        val descInput = dialogView.findViewById<TextInputEditText>(R.id.descInput)
        val priceInput = dialogView.findViewById<TextInputEditText>(R.id.priceInput)
        val featuredSwitch = dialogView.findViewById<MaterialSwitch>(R.id.featuredSwitch)
        val availableSwitch = dialogView.findViewById<MaterialSwitch>(R.id.availableSwitch)

        val categoryAdapter = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_list_item_1,
            CategoryVisuals.CATEGORIES
        )
        categoryDropdown.setAdapter(categoryAdapter)
        categoryDropdown.setText(existing?.category ?: CategoryVisuals.BURGERS, false)

        titleInput.setText(existing?.title.orEmpty())
        descInput.setText(existing?.description.orEmpty())
        priceInput.setText(existing?.price?.let { String.format("%.2f", it) }.orEmpty())
        featuredSwitch.isChecked = existing?.isFeatured ?: false
        availableSwitch.isChecked = existing?.isAvailable ?: true

        val dialog = MaterialAlertDialogBuilder(requireContext())
            .setTitle(if (existing == null) "Add menu item" else "Edit menu item")
            .setView(dialogView)
            .setPositiveButton(R.string.action_save, null)
            .setNegativeButton(R.string.action_cancel, null)
            .create()

        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                titleLayout.error = null
                categoryLayout.error = null
                priceLayout.error = null

                val title = titleInput.text?.toString()?.trim().orEmpty()
                val category = categoryDropdown.text?.toString()?.trim().orEmpty()
                val desc = descInput.text?.toString()?.trim().orEmpty()
                val price = priceInput.text?.toString()?.trim()?.toDoubleOrNull()

                var hasError = false
                if (title.isEmpty()) {
                    titleLayout.error = "Enter a dish name"
                    hasError = true
                }
                if (category.isEmpty() || category !in CategoryVisuals.CATEGORIES) {
                    categoryLayout.error = "Select a category"
                    hasError = true
                }
                if (price == null || price <= 0.0) {
                    priceLayout.error = "Enter a valid RM price greater than 0"
                    hasError = true
                }
                if (hasError) return@setOnClickListener

                val imageKey = CategoryVisuals.keyForCategory(category)
                val safePrice = price!!
                viewLifecycleOwner.lifecycleScope.launch {
                    if (existing == null) {
                        repository.insertMenuItem(
                            MenuItemEntity(
                                title = title,
                                description = desc,
                                category = category,
                                price = safePrice,
                                isFeatured = featuredSwitch.isChecked,
                                isAvailable = availableSwitch.isChecked,
                                imageKey = imageKey
                            )
                        )
                        QuickToast.show(requireContext(), "Added $title")
                    } else {
                        repository.updateMenuItem(
                            existing.copy(
                                title = title,
                                description = desc,
                                category = category,
                                price = safePrice,
                                isFeatured = featuredSwitch.isChecked,
                                isAvailable = availableSwitch.isChecked,
                                imageKey = imageKey
                            )
                        )
                        QuickToast.show(requireContext(), "Updated $title")
                    }
                    loadMenu()
                    dialog.dismiss()
                }
            }
        }
        dialog.show()
    }

    private fun confirmDelete(item: MenuItemEntity) {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Delete ${item.title}?")
            .setMessage("This removes the dish from the local database and any active cart.")
            .setPositiveButton(R.string.action_delete) { _, _ ->
                viewLifecycleOwner.lifecycleScope.launch {
                    repository.deleteMenuItem(item)
                    QuickToast.show(requireContext(), "Deleted ${item.title}")
                    loadMenu()
                }
            }
            .setNegativeButton(R.string.action_cancel, null)
            .show()
    }

    companion object {
        private const val ARG_OPEN_ADD = "open_add"

        fun newInstance(openAddDialog: Boolean = false): AdminMenuFragment {
            return AdminMenuFragment().apply {
                arguments = Bundle().apply {
                    putBoolean(ARG_OPEN_ADD, openAddDialog)
                }
            }
        }
    }
}
