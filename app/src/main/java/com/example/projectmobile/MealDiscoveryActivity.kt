package com.example.projectmobile

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.widget.ArrayAdapter
import android.widget.AutoCompleteTextView
import android.widget.Button
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import coil.load
import com.example.projectmobile.data.MenuItemEntity
import com.example.projectmobile.data.QuickBiteRepository
import com.example.projectmobile.network.MealDto
import com.example.projectmobile.network.MealMapper
import com.example.projectmobile.network.UiState
import com.example.projectmobile.viewmodel.AppViewModelFactory
import com.example.projectmobile.viewmodel.MealDiscoveryViewModel
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import kotlinx.coroutines.launch

class MealDiscoveryActivity : AppCompatActivity() {

    private lateinit var viewModel: MealDiscoveryViewModel
    private lateinit var roomRepository: QuickBiteRepository
    private lateinit var adapter: MealDiscoveryAdapter
    private lateinit var swipeRefresh: SwipeRefreshLayout
    private lateinit var recyclerView: RecyclerView
    private lateinit var loadingLayout: View
    private lateinit var emptyLayout: View
    private lateinit var emptyMessage: TextView
    private lateinit var errorLayout: View
    private lateinit var errorMessage: TextView
    private lateinit var searchInput: TextInputEditText

    private var isAdminMode: Boolean = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_meal_discovery)

        isAdminMode = intent.getStringExtra(EXTRA_MODE) == MODE_ADMIN
        roomRepository = QuickBiteRepository(this)
        viewModel = ViewModelProvider(this, AppViewModelFactory(this))[MealDiscoveryViewModel::class.java]

        findViewById<ImageButton>(R.id.discoverBackButton).setOnClickListener { finish() }
        findViewById<TextView>(R.id.discoverTitleText).setText(
            if (isAdminMode) R.string.discover_title_admin else R.string.discover_title_customer
        )
        findViewById<TextView>(R.id.discoverSubtitleText).setText(
            if (isAdminMode) R.string.discover_subtitle_admin else R.string.discover_subtitle_customer
        )

        swipeRefresh = findViewById(R.id.discoverSwipeRefresh)
        recyclerView = findViewById(R.id.discoverRecyclerView)
        loadingLayout = findViewById(R.id.discoverLoadingLayout)
        emptyLayout = findViewById(R.id.discoverEmptyLayout)
        emptyMessage = findViewById(R.id.discoverEmptyMessage)
        errorLayout = findViewById(R.id.discoverErrorLayout)
        errorMessage = findViewById(R.id.discoverErrorMessage)
        searchInput = findViewById(R.id.discoverSearchInput)

        recyclerView.layoutManager = LinearLayoutManager(this)
        adapter = MealDiscoveryAdapter(
            items = emptyList(),
            isAdminMode = isAdminMode,
            onPrimaryAction = { meal ->
                if (isAdminMode) showImportDialog(meal) else showMealDetailSheet(meal)
            },
            onCardClick = { meal -> showMealDetailSheet(meal) }
        )
        recyclerView.adapter = adapter

        swipeRefresh.setColorSchemeResources(R.color.qb_primary)
        swipeRefresh.setOnRefreshListener { viewModel.retry() }

        findViewById<Button>(R.id.discoverRetryButton).setOnClickListener { viewModel.retry() }
        findViewById<Button>(R.id.discoverResetSearchButton).setOnClickListener {
            searchInput.setText("chicken")
            viewModel.search("chicken", immediate = true)
        }

        searchInput.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
            override fun afterTextChanged(s: Editable?) {
                viewModel.search(s?.toString().orEmpty(), immediate = false)
            }
        })

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.state.collect { state -> renderState(state) }
            }
        }
    }

    private fun renderState(state: UiState<List<MealDto>>) {
        swipeRefresh.isRefreshing = false
        when (state) {
            is UiState.Loading -> {
                loadingLayout.visibility = View.VISIBLE
                recyclerView.visibility = View.GONE
                emptyLayout.visibility = View.GONE
                errorLayout.visibility = View.GONE
            }
            is UiState.Success -> {
                loadingLayout.visibility = View.GONE
                recyclerView.visibility = View.VISIBLE
                emptyLayout.visibility = View.GONE
                errorLayout.visibility = View.GONE
                adapter.submitList(state.data)
            }
            is UiState.Empty -> {
                loadingLayout.visibility = View.GONE
                recyclerView.visibility = View.GONE
                emptyLayout.visibility = View.VISIBLE
                errorLayout.visibility = View.GONE
                emptyMessage.text = state.message
            }
            is UiState.Error -> {
                loadingLayout.visibility = View.GONE
                recyclerView.visibility = View.GONE
                emptyLayout.visibility = View.GONE
                errorLayout.visibility = View.VISIBLE
                errorMessage.text = state.message
            }
        }
    }

    private fun showMealDetailSheet(meal: MealDto) {
        val sheet = BottomSheetDialog(this)
        val view = LayoutInflater.from(this).inflate(R.layout.bottom_sheet_meal_detail, null)
        val image = view.findViewById<ImageView>(R.id.sheetMealImage)
        val fallbackRes = CategoryVisuals.photoRes(
            CategoryVisuals.keyForCategory(MealMapper.mapCategory(meal.strCategory))
        )
        image.load(meal.strMealThumb) {
            crossfade(true)
            placeholder(fallbackRes)
            error(fallbackRes)
        }
        view.findViewById<TextView>(R.id.sheetMealTitle).text = meal.strMeal
        val meta = listOfNotNull(
            meal.strCategory?.takeIf { it.isNotBlank() },
            meal.strArea?.takeIf { it.isNotBlank() }
        ).joinToString(" • ")
        view.findViewById<TextView>(R.id.sheetMealMeta).text = meta.ifBlank { "Global dish" }
        view.findViewById<TextView>(R.id.sheetMealInstructions).text =
            meal.strInstructions?.trim().orEmpty().ifBlank { "No instructions provided." }
        view.findViewById<Button>(R.id.sheetMealCloseBtn).setOnClickListener { sheet.dismiss() }
        sheet.setContentView(view)
        sheet.show()
    }

    private fun showImportDialog(meal: MealDto) {
        val view = LayoutInflater.from(this).inflate(R.layout.dialog_import_meal, null)
        val titleLayout = view.findViewById<TextInputLayout>(R.id.importTitleLayout)
        val categoryLayout = view.findViewById<TextInputLayout>(R.id.importCategoryLayout)
        val priceLayout = view.findViewById<TextInputLayout>(R.id.importPriceLayout)
        val titleInput = view.findViewById<TextInputEditText>(R.id.importTitleInput)
        val categoryDropdown = view.findViewById<AutoCompleteTextView>(R.id.importCategoryDropdown)
        val priceInput = view.findViewById<TextInputEditText>(R.id.importPriceInput)
        val descInput = view.findViewById<TextInputEditText>(R.id.importDescInput)

        val categoryAdapter = ArrayAdapter(
            this,
            android.R.layout.simple_list_item_1,
            CategoryVisuals.CATEGORIES
        )
        categoryDropdown.setAdapter(categoryAdapter)
        categoryDropdown.setText(MealMapper.mapCategory(meal.strCategory), false)
        titleInput.setText(meal.strMeal)
        descInput.setText(MealMapper.shortDescription(meal, maxLength = 120))
        priceInput.setText("14.90")

        val dialog = MaterialAlertDialogBuilder(this)
            .setTitle("Import to local menu")
            .setView(view)
            .setPositiveButton("Save to menu", null)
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
                if (category !in CategoryVisuals.CATEGORIES) {
                    categoryLayout.error = "Select a category"
                    hasError = true
                }
                if (price == null || price <= 0.0) {
                    priceLayout.error = "Enter a valid RM price greater than 0"
                    hasError = true
                }
                if (hasError) return@setOnClickListener

                lifecycleScope.launch {
                    roomRepository.insertMenuItem(
                        MenuItemEntity(
                            title = title,
                            description = desc,
                            category = category,
                            price = price!!,
                            isFeatured = false,
                            isAvailable = true,
                            imageKey = CategoryVisuals.keyForCategory(category),
                            imageUrl = meal.strMealThumb.orEmpty()
                        )
                    )
                    QuickToast.show(this@MealDiscoveryActivity, "Imported $title to menu")
                    setResult(RESULT_OK)
                    dialog.dismiss()
                }
            }
        }
        dialog.show()
    }

    companion object {
        const val EXTRA_MODE = "extra_mode"
        const val MODE_CUSTOMER = "customer"
        const val MODE_ADMIN = "admin"

        fun createIntent(context: Context, mode: String): Intent {
            return Intent(context, MealDiscoveryActivity::class.java).apply {
                putExtra(EXTRA_MODE, mode)
            }
        }
    }
}
