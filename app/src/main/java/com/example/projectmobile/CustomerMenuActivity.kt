package com.example.projectmobile

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.Button
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.projectmobile.data.MenuItemEntity
import com.example.projectmobile.data.QuickBiteRepository
import com.google.android.material.card.MaterialCardView
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton
import com.google.android.material.textfield.TextInputEditText
import kotlinx.coroutines.launch

class CustomerMenuActivity : AppCompatActivity() {

    private lateinit var repository: QuickBiteRepository
    private lateinit var adapter: CustomerMenuAdapter
    private lateinit var cartFab: ExtendedFloatingActionButton
    private lateinit var recyclerView: RecyclerView
    private lateinit var emptyStateLayout: View
    private lateinit var emptyTitleText: TextView
    private lateinit var emptySubtitleText: TextView
    private lateinit var clearFiltersButton: Button
    private lateinit var featuredCard: MaterialCardView
    private lateinit var featuredIcon: ImageView
    private lateinit var featuredTitle: TextView
    private lateinit var featuredDesc: TextView
    private lateinit var featuredPrice: TextView
    private lateinit var featuredAddButton: Button
    private lateinit var menuSectionTitle: TextView
    private lateinit var searchInput: TextInputEditText
    private lateinit var categoryChipGroup: ChipGroup

    private var selectedCategory: String = CategoryVisuals.ALL
    private var currentQuery: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        ThemeManager.applySavedTheme(this)
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_customer_menu)

        repository = QuickBiteRepository(this)

        val sharedPreferences = getSharedPreferences("LoginPrefs", Context.MODE_PRIVATE)
        val isGuest = sharedPreferences.getBoolean("isGuest", false)
        val savedUsername = if (isGuest) {
            "Guest"
        } else {
            sharedPreferences.getString("Username", "Customer") ?: "Customer"
        }

        findViewById<TextView>(R.id.welcomeText).text = "Hello, $savedUsername"

        recyclerView = findViewById(R.id.recyclerView)
        emptyStateLayout = findViewById(R.id.emptyStateLayout)
        emptyTitleText = findViewById(R.id.emptyTitleText)
        emptySubtitleText = findViewById(R.id.emptySubtitleText)
        clearFiltersButton = findViewById(R.id.clearFiltersButton)
        featuredCard = findViewById(R.id.featuredCard)
        featuredIcon = findViewById(R.id.featuredIcon)
        featuredTitle = findViewById(R.id.featuredTitle)
        featuredDesc = findViewById(R.id.featuredDesc)
        featuredPrice = findViewById(R.id.featuredPrice)
        featuredAddButton = findViewById(R.id.featuredAddButton)
        menuSectionTitle = findViewById(R.id.menuSectionTitle)
        searchInput = findViewById(R.id.searchInput)
        categoryChipGroup = findViewById(R.id.categoryChipGroup)
        cartFab = findViewById(R.id.cartFab)

        recyclerView.layoutManager = LinearLayoutManager(this)
        adapter = CustomerMenuAdapter(
            items = emptyList(),
            onItemClick = { product -> openItemDetail(product) },
            onAddToCartClick = { product -> openItemDetail(product) },
            onFavoriteClick = { product -> toggleFavorite(product) }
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

        clearFiltersButton.setOnClickListener {
            searchInput.setText("")
            currentQuery = ""
            selectedCategory = CategoryVisuals.ALL
            val firstChip = categoryChipGroup.getChildAt(0) as? Chip
            firstChip?.isChecked = true
            loadMenu()
        }

        cartFab.setOnClickListener {
            startActivity(Intent(this, CartActivity::class.java))
        }

        findViewById<Button>(R.id.myOrdersButton).setOnClickListener {
            if (isGuest) {
                MaterialAlertDialogBuilder(this)
                    .setTitle(R.string.guest_orders_title)
                    .setMessage(R.string.guest_orders_message)
                    .setPositiveButton(R.string.action_login) { _, _ ->
                        sharedPreferences.edit()
                            .putBoolean("isGuest", false)
                            .putBoolean("isLoggedIn", false)
                            .apply()
                        startActivity(Intent(this, MainActivity::class.java))
                        finish()
                    }
                    .setNegativeButton(R.string.action_cancel, null)
                    .show()
            } else {
                startActivity(Intent(this, CustomerOrdersActivity::class.java))
            }
        }

        findViewById<ImageButton>(R.id.themeToggleButton).setOnClickListener {
            ThemeManager.toggleTheme(this)
        }

        findViewById<ImageButton>(R.id.logoutButton).setOnClickListener {
            if (isGuest) {
                sharedPreferences.edit()
                    .putBoolean("isGuest", false)
                    .putBoolean("isLoggedIn", false)
                    .apply()
                startActivity(Intent(this, MainActivity::class.java))
                finish()
                return@setOnClickListener
            }

            MaterialAlertDialogBuilder(this)
                .setTitle("Sign out?")
                .setMessage("You will return to the sign-in screen.")
                .setPositiveButton("Sign out") { _, _ ->
                    AuthRepository.signOut()
                    sharedPreferences.edit()
                        .putBoolean("isGuest", false)
                        .putBoolean("isLoggedIn", false)
                        .apply()
                    startActivity(Intent(this, MainActivity::class.java))
                    finish()
                }
                .setNegativeButton("Cancel", null)
                .show()
        }
    }

    override fun onResume() {
        super.onResume()
        loadFeatured()
        loadMenu()
        refreshCartFab()
    }

    private fun setupCategoryChips() {
        categoryChipGroup.removeAllViews()
        CategoryVisuals.FILTER_CATEGORIES.forEachIndexed { index, category ->
            val chip = Chip(this).apply {
                id = View.generateViewId()
                text = category
                isCheckable = true
                isChecked = index == 0
                minimumHeight = (44 * resources.displayMetrics.density).toInt()
            }
            categoryChipGroup.addView(chip)
        }

        categoryChipGroup.setOnCheckedStateChangeListener { group, checkedIds ->
            val checkedId = checkedIds.firstOrNull() ?: return@setOnCheckedStateChangeListener
            val chip = group.findViewById<Chip>(checkedId) ?: return@setOnCheckedStateChangeListener
            selectedCategory = chip.text.toString()
            loadMenu()
        }
    }

    private fun openItemDetail(product: MenuItemEntity) {
        ItemDetailBottomSheet(product) { qty, mealType, drink, spice, notes, unitPrice ->
            lifecycleScope.launch {
                repository.addToCart(
                    product = product,
                    quantity = qty,
                    mealType = mealType,
                    drinkChoice = drink,
                    spiceLevel = spice,
                    notes = notes,
                    unitPriceOverride = unitPrice
                )
                refreshCartFab()
                val label = if (qty == 1) product.title else "${qty}x ${product.title}"
                QuickToast.show(
                    this@CustomerMenuActivity,
                    "Added $label"
                )
            }
        }.show(supportFragmentManager, "item_detail")
    }

    private fun toggleFavorite(product: MenuItemEntity) {
        lifecycleScope.launch {
            val isFav = repository.toggleFavorite(product)
            QuickToast.show(
                this@CustomerMenuActivity,
                if (isFav) "Saved to Favorites" else "Removed from Favorites"
            )
            loadMenu()
        }
    }

    private fun loadFeatured() {
        lifecycleScope.launch {
            val featured = repository.getFeaturedItems().firstOrNull()
            if (featured == null) {
                featuredCard.visibility = View.GONE
            } else {
                featuredCard.visibility = View.VISIBLE
                featuredIcon.setImageResource(CategoryVisuals.photoRes(featured.imageKey))
                featuredTitle.text = featured.title
                featuredDesc.text = featured.description
                featuredPrice.text = FormatUtils.formatPrice(featured.price)
                featuredCard.setOnClickListener { openItemDetail(featured) }
                featuredAddButton.setOnClickListener { openItemDetail(featured) }
            }
        }
    }

    private fun loadMenu() {
        lifecycleScope.launch {
            val items = repository.getMenuItems(selectedCategory, currentQuery)
            adapter.submitList(items)

            val isFiltered = selectedCategory != CategoryVisuals.ALL || currentQuery.isNotBlank()
            menuSectionTitle.text = if (selectedCategory == CategoryVisuals.ALL) {
                "Menu (${items.size})"
            } else {
                "$selectedCategory (${items.size})"
            }

            if (items.isEmpty()) {
                recyclerView.visibility = View.GONE
                emptyStateLayout.visibility = View.VISIBLE
                if (isFiltered) {
                    emptyTitleText.setText(R.string.menu_filtered_empty_title)
                    emptySubtitleText.setText(R.string.menu_filtered_empty_subtitle)
                    clearFiltersButton.visibility = View.VISIBLE
                } else {
                    emptyTitleText.setText(R.string.admin_menu_empty_title)
                    emptySubtitleText.setText(R.string.menu_subtitle)
                    clearFiltersButton.visibility = View.GONE
                }
            } else {
                recyclerView.visibility = View.VISIBLE
                emptyStateLayout.visibility = View.GONE
            }
        }
    }

    private fun refreshCartFab() {
        lifecycleScope.launch {
            val (totalItems, totalAmount) = repository.getCartSummary()
            cartFab.text = if (totalItems > 0) {
                "Cart ($totalItems)  ${FormatUtils.formatPrice(totalAmount)}"
            } else {
                "Cart (0)"
            }
        }
    }
}
