package com.example.projectmobile

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.fragment.app.Fragment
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
import com.example.projectmobile.network.CurrencyHelper
import com.example.projectmobile.network.ExchangeRateSnapshot
import com.example.projectmobile.network.UiState
import com.example.projectmobile.network.WeatherHelper
import com.example.projectmobile.network.WeatherSnapshot
import com.example.projectmobile.viewmodel.AppViewModelFactory
import com.example.projectmobile.viewmodel.CurrencyViewModel
import com.example.projectmobile.viewmodel.WeatherViewModel
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import kotlinx.coroutines.launch

class CustomerHomeFragment : Fragment() {

    private lateinit var repository: QuickBiteRepository
    private lateinit var weatherViewModel: WeatherViewModel
    private lateinit var currencyViewModel: CurrencyViewModel
    private lateinit var recommendedAdapter: CustomerMenuAdapter
    private lateinit var swipeRefresh: SwipeRefreshLayout
    private lateinit var greetingText: TextView
    private lateinit var pointsText: TextView
    private lateinit var weatherTitle: TextView
    private lateinit var weatherSubtitle: TextView
    private lateinit var weatherProgress: ProgressBar
    private lateinit var weatherRetryBtn: Button
    private lateinit var currencyRateText: TextView
    private lateinit var currencyChipGroup: ChipGroup
    private lateinit var activeOrderCard: View
    private lateinit var activeOrderTitle: TextView
    private lateinit var activeOrderStatus: TextView
    private lateinit var promoCard: View
    private lateinit var promoImage: ImageView
    private lateinit var promoTitle: TextView
    private lateinit var promoDesc: TextView
    private lateinit var promoPrice: TextView
    private lateinit var promoOrderBtn: Button
    private lateinit var voucherStrip: View
    private lateinit var voucherCodeText: TextView
    private lateinit var voucherDescText: TextView

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View = inflater.inflate(R.layout.fragment_customer_home, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        repository = QuickBiteRepository(requireContext())
        val factory = AppViewModelFactory(requireContext())
        weatherViewModel = ViewModelProvider(this, factory)[WeatherViewModel::class.java]
        currencyViewModel = ViewModelProvider(this, factory)[CurrencyViewModel::class.java]

        swipeRefresh = view.findViewById(R.id.homeSwipeRefresh)
        greetingText = view.findViewById(R.id.homeGreetingText)
        pointsText = view.findViewById(R.id.homePointsText)
        weatherTitle = view.findViewById(R.id.homeWeatherTitle)
        weatherSubtitle = view.findViewById(R.id.homeWeatherSubtitle)
        weatherProgress = view.findViewById(R.id.homeWeatherProgress)
        weatherRetryBtn = view.findViewById(R.id.homeWeatherRetryBtn)
        currencyRateText = view.findViewById(R.id.homeCurrencyRateText)
        currencyChipGroup = view.findViewById(R.id.homeCurrencyChipGroup)
        activeOrderCard = view.findViewById(R.id.homeActiveOrderCard)
        activeOrderTitle = view.findViewById(R.id.homeActiveOrderTitle)
        activeOrderStatus = view.findViewById(R.id.homeActiveOrderStatus)
        promoCard = view.findViewById(R.id.homePromoCard)
        promoImage = view.findViewById(R.id.homePromoImage)
        promoTitle = view.findViewById(R.id.homePromoTitle)
        promoDesc = view.findViewById(R.id.homePromoDesc)
        promoPrice = view.findViewById(R.id.homePromoPrice)
        promoOrderBtn = view.findViewById(R.id.homePromoOrderBtn)
        voucherStrip = view.findViewById(R.id.homeVoucherStrip)
        voucherCodeText = view.findViewById(R.id.homeVoucherCode)
        voucherDescText = view.findViewById(R.id.homeVoucherDesc)

        view.findViewById<View>(R.id.homePointsCard).setOnClickListener {
            (activity as? CustomerHubActivity)?.openRewardsTab()
        }
        view.findViewById<Button>(R.id.homeTrackOrderButton).setOnClickListener {
            startActivity(Intent(requireContext(), CustomerOrdersActivity::class.java))
        }
        view.findViewById<Button>(R.id.homeVoucherUseBtn).setOnClickListener {
            (activity as? CustomerHubActivity)?.openOrderNowTab()
        }
        weatherRetryBtn.setOnClickListener { weatherViewModel.refresh() }
        val openDiscover = View.OnClickListener {
            startActivity(MealDiscoveryActivity.createIntent(requireContext(), MealDiscoveryActivity.MODE_CUSTOMER))
        }
        view.findViewById<View>(R.id.homeDiscoverCard).setOnClickListener(openDiscover)
        view.findViewById<Button>(R.id.homeDiscoverBtn).setOnClickListener(openDiscover)

        swipeRefresh.setColorSchemeResources(R.color.qb_primary)
        swipeRefresh.setOnRefreshListener {
            weatherViewModel.refresh()
            currencyViewModel.refreshRates()
            loadHome()
        }

        setupCurrencyChips()
        observeApiState()

        val quickRow = view.findViewById<LinearLayout>(R.id.homeQuickCategoriesRow)
        listOf(
            CategoryVisuals.LIMITED_TIME,
            CategoryVisuals.JIMAT_PADU,
            CategoryVisuals.COMBOS,
            CategoryVisuals.FAMILY_BUCKET,
            CategoryVisuals.BOX_MEALS
        ).forEach { cat ->
            val chip = Chip(requireContext()).apply {
                text = cat
                isCheckable = false
                setChipIconResource(CategoryVisuals.iconRes(cat))
                val lp = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { marginEnd = (8 * resources.displayMetrics.density).toInt() }
                layoutParams = lp
                setOnClickListener {
                    (activity as? CustomerHubActivity)?.openMenuCategory(cat)
                }
            }
            quickRow.addView(chip)
        }

        val recycler = view.findViewById<RecyclerView>(R.id.homeRecommendedRecycler)
        recycler.layoutManager = LinearLayoutManager(requireContext())
        recommendedAdapter = CustomerMenuAdapter(
            items = emptyList(),
            onItemClick = { openItemDetail(it) },
            onAddToCartClick = { openItemDetail(it) },
            onFavoriteClick = { toggleFavorite(it) }
        )
        recycler.adapter = recommendedAdapter
    }

    override fun onResume() {
        super.onResume()
        loadHome()
    }

    override fun onHiddenChanged(hidden: Boolean) {
        super.onHiddenChanged(hidden)
        if (!hidden && isAdded) loadHome()
    }

    private fun loadHome() {
        val prefs = requireContext().getSharedPreferences("LoginPrefs", Context.MODE_PRIVATE)
        val isGuest = prefs.getBoolean("isGuest", false)
        val username = if (isGuest) "Guest" else prefs.getString("Username", "Customer") ?: "Customer"
        val email = if (isGuest) "" else prefs.getString("Email", "").orEmpty()
        greetingText.text = "Hello, $username"

        viewLifecycleOwner.lifecycleScope.launch {
            val pts = if (isGuest) 0 else repository.getCustomerLoyaltyPoints(username, email)
            pointsText.text = "$pts pts"

            val activeOrder = if (isGuest) null else repository.getLatestActiveOrder(username, email)
            if (activeOrder == null) {
                activeOrderCard.visibility = View.GONE
            } else {
                activeOrderCard.visibility = View.VISIBLE
                activeOrderTitle.text = "Active order #${activeOrder.orderId}"
                activeOrderStatus.text = "Status: ${activeOrder.status} • ${FormatUtils.formatPrice(activeOrder.totalPrice)}"
            }

            val featured = repository.getFeaturedItems()
            val hero = featured.firstOrNull()
            if (hero == null) {
                promoCard.visibility = View.GONE
            } else {
                promoCard.visibility = View.VISIBLE
                val fallback = CategoryVisuals.photoRes(hero.imageKey)
                if (hero.imageUrl.isNotBlank()) {
                    promoImage.load(hero.imageUrl) {
                        crossfade(true)
                        placeholder(fallback)
                        error(fallback)
                    }
                } else {
                    promoImage.setImageResource(fallback)
                }
                promoTitle.text = hero.title
                promoDesc.text = hero.description
                promoPrice.text = FormatUtils.formatPrice(hero.price)
                promoCard.setOnClickListener { openItemDetail(hero) }
                promoOrderBtn.setOnClickListener { openItemDetail(hero) }
            }

            val activeVoucher = repository.getVouchers().firstOrNull { it.isActive }
            if (activeVoucher == null) {
                voucherStrip.visibility = View.GONE
            } else {
                voucherStrip.visibility = View.VISIBLE
                voucherCodeText.text = "Promo code: ${activeVoucher.code}"
                voucherDescText.text = activeVoucher.description
            }

            val allItems = repository.getMenuItems(CategoryVisuals.ALL, "")
            recommendedAdapter.submitList(allItems.take(4))
            swipeRefresh.isRefreshing = false
        }
    }

    private fun setupCurrencyChips() {
        currencyChipGroup.removeAllViews()
        val current = currencyViewModel.selectedCurrency.value
        CurrencyHelper.SUPPORTED_CODES.forEach { code ->
            val chip = Chip(requireContext()).apply {
                id = View.generateViewId()
                text = code
                isCheckable = true
                isChecked = code == current
                minimumHeight = (44 * resources.displayMetrics.density).toInt()
            }
            currencyChipGroup.addView(chip)
        }
        currencyChipGroup.setOnCheckedStateChangeListener { group, checkedIds ->
            val checkedId = checkedIds.firstOrNull() ?: return@setOnCheckedStateChangeListener
            val chip = group.findViewById<Chip>(checkedId) ?: return@setOnCheckedStateChangeListener
            currencyViewModel.selectCurrency(chip.text.toString())
            loadHome()
        }
    }

    private fun observeApiState() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    weatherViewModel.state.collect { renderWeather(it) }
                }
                launch {
                    currencyViewModel.ratesState.collect { renderRates(it) }
                }
                launch {
                    currencyViewModel.selectedCurrency.collect {
                        renderRates(currencyViewModel.ratesState.value)
                    }
                }
            }
        }
    }

    private fun renderWeather(state: UiState<WeatherSnapshot>) {
        when (state) {
            is UiState.Loading -> {
                weatherProgress.visibility = View.VISIBLE
                weatherRetryBtn.visibility = View.GONE
                weatherTitle.setText(R.string.weather_loading)
                weatherSubtitle.text = ""
            }
            is UiState.Success -> {
                val w = state.data
                weatherProgress.visibility = View.GONE
                weatherRetryBtn.visibility = View.GONE
                weatherTitle.text = "${w.locationName}: ${WeatherHelper.formatTemperature(w.temperatureC)}, ${WeatherHelper.conditionLabel(w.weatherCode)}"
                val cacheTag = if (state.isFromCache) " (cached ${FormatUtils.formatDateTime(w.fetchedAtMillis)})" else ""
                weatherSubtitle.text = "${WeatherHelper.customerAdvisory(w.weatherCode)}$cacheTag"
            }
            is UiState.Error -> {
                weatherProgress.visibility = View.GONE
                weatherRetryBtn.visibility = View.VISIBLE
                weatherTitle.text = "Weather unavailable"
                weatherSubtitle.text = state.message
            }
            is UiState.Empty -> {
                weatherProgress.visibility = View.GONE
                weatherRetryBtn.visibility = View.VISIBLE
                weatherTitle.text = "No weather data"
                weatherSubtitle.text = state.message
            }
        }
    }

    private fun renderRates(state: UiState<ExchangeRateSnapshot>) {
        val selected = currencyViewModel.selectedCurrency.value
        when (state) {
            is UiState.Success -> {
                val baseText = CurrencyHelper.formatRateSummary(selected, state.data)
                currencyRateText.text = if (state.isFromCache && selected != CurrencyHelper.DEFAULT_CODE) {
                    "$baseText · Offline cache"
                } else {
                    baseText
                }
            }
            is UiState.Loading -> {
                currencyRateText.text = if (selected == CurrencyHelper.DEFAULT_CODE) {
                    "Prices shown in Malaysian Ringgit (RM)"
                } else {
                    "Refreshing exchange rate for $selected..."
                }
            }
            is UiState.Error -> {
                currencyRateText.text = state.message
            }
            is UiState.Empty -> {
                currencyRateText.text = state.message
            }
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
            loadHome()
        }
    }
}
