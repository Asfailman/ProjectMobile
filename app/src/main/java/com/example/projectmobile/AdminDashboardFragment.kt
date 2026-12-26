package com.example.projectmobile

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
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
import com.example.projectmobile.data.DashboardStats
import com.example.projectmobile.data.QuickBiteRepository
import com.example.projectmobile.network.UiState
import com.example.projectmobile.network.WeatherHelper
import com.example.projectmobile.network.WeatherSnapshot
import com.example.projectmobile.viewmodel.AppViewModelFactory
import com.example.projectmobile.viewmodel.WeatherViewModel
import kotlinx.coroutines.launch

class AdminDashboardFragment : Fragment() {

    private lateinit var repository: QuickBiteRepository
    private lateinit var weatherViewModel: WeatherViewModel
    private lateinit var swipeRefresh: SwipeRefreshLayout
    private lateinit var weatherTitle: TextView
    private lateinit var weatherSubtitle: TextView
    private lateinit var weatherProgress: ProgressBar
    private lateinit var weatherRetryBtn: Button
    private lateinit var totalRevenueText: TextView
    private lateinit var totalOrdersText: TextView
    private lateinit var activeQueueText: TextView
    private lateinit var barPending: View
    private lateinit var barPreparing: View
    private lateinit var barReady: View
    private lateinit var barCompleted: View
    private lateinit var barCancelled: View
    private lateinit var statusLine1: TextView
    private lateinit var statusLine2: TextView
    private lateinit var menuCountText: TextView
    private lateinit var customerCountText: TextView
    private lateinit var topSellingRecyclerView: RecyclerView
    private lateinit var topSellingEmptyText: TextView
    private lateinit var topSellingAdapter: TopSellingAdapter
    private var latestStats: DashboardStats? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View = inflater.inflate(R.layout.fragment_admin_dashboard, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        repository = QuickBiteRepository(requireContext())
        weatherViewModel = ViewModelProvider(this, AppViewModelFactory(requireContext()))[WeatherViewModel::class.java]

        swipeRefresh = view.findViewById(R.id.adminDashboardSwipeRefresh)
        weatherTitle = view.findViewById(R.id.adminWeatherTitle)
        weatherSubtitle = view.findViewById(R.id.adminWeatherSubtitle)
        weatherProgress = view.findViewById(R.id.adminWeatherProgress)
        weatherRetryBtn = view.findViewById(R.id.adminWeatherRetryBtn)
        totalRevenueText = view.findViewById(R.id.totalRevenueText)
        totalOrdersText = view.findViewById(R.id.totalOrdersText)
        activeQueueText = view.findViewById(R.id.activeQueueText)
        barPending = view.findViewById(R.id.barPending)
        barPreparing = view.findViewById(R.id.barPreparing)
        barReady = view.findViewById(R.id.barReady)
        barCompleted = view.findViewById(R.id.barCompleted)
        barCancelled = view.findViewById(R.id.barCancelled)
        statusLine1 = view.findViewById(R.id.statusBreakdownLine1)
        statusLine2 = view.findViewById(R.id.statusBreakdownLine2)
        menuCountText = view.findViewById(R.id.menuCountText)
        customerCountText = view.findViewById(R.id.customerCountText)
        topSellingRecyclerView = view.findViewById(R.id.topSellingRecyclerView)
        topSellingEmptyText = view.findViewById(R.id.topSellingEmptyText)

        topSellingRecyclerView.layoutManager = LinearLayoutManager(requireContext())
        topSellingAdapter = TopSellingAdapter(emptyList())
        topSellingRecyclerView.adapter = topSellingAdapter

        view.findViewById<Button>(R.id.quickAddMenuButton).setOnClickListener {
            (activity as? AdminHubActivity)?.openMenuAndAdd()
        }
        view.findViewById<Button>(R.id.quickReviewPendingButton).setOnClickListener {
            (activity as? AdminHubActivity)?.openPendingOrders()
        }
        view.findViewById<Button>(R.id.exportReportButton).setOnClickListener {
            shareSalesReport()
        }
        weatherRetryBtn.setOnClickListener { weatherViewModel.refresh() }
        swipeRefresh.setColorSchemeResources(R.color.qb_primary)
        swipeRefresh.setOnRefreshListener {
            weatherViewModel.refresh()
            loadStats()
        }
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                weatherViewModel.state.collect { renderWeather(it) }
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
                weatherTitle.text = "Kitchen advisory (${w.locationName}): ${WeatherHelper.formatTemperature(w.temperatureC)}, ${WeatherHelper.conditionLabel(w.weatherCode)}"
                val cacheTag = if (state.isFromCache) " (cached ${FormatUtils.formatDateTime(w.fetchedAtMillis)})" else ""
                weatherSubtitle.text = "${WeatherHelper.adminAdvisory(w.weatherCode)}$cacheTag"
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

    private fun shareSalesReport() {
        val stats = latestStats ?: return
        val report = buildString {
            appendLine("QuickBite Sales Summary")
            appendLine("Generated: ${FormatUtils.formatDateTime(System.currentTimeMillis())}")
            appendLine("--------------------------------")
            appendLine("Total Revenue: ${FormatUtils.formatPrice(stats.totalRevenue)}")
            appendLine("Total Orders: ${stats.totalOrders}")
            appendLine("Pending: ${stats.pendingCount} | Preparing: ${stats.preparingCount} | Ready: ${stats.readyCount}")
            appendLine("Completed: ${stats.completedCount} | Cancelled: ${stats.cancelledCount}")
            appendLine("Menu Items: ${stats.availableMenuCount}/${stats.menuCount} available")
            appendLine("Customers: ${stats.customerCount} registered")
            appendLine("Active Vouchers: ${stats.voucherCount}")
            if (stats.topSellingItems.isNotEmpty()) {
                appendLine()
                appendLine("Top-Selling Items:")
                stats.topSellingItems.forEachIndexed { idx, item ->
                    appendLine("${idx + 1}. ${item.title} (${item.totalQty} sold, ${FormatUtils.formatPrice(item.totalRevenue)})")
                }
            }
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "QuickBite Sales Summary")
            putExtra(Intent.EXTRA_TEXT, report)
        }
        startActivity(Intent.createChooser(intent, "Share sales report"))
    }

    override fun onResume() {
        super.onResume()
        loadStats()
    }

    private fun loadStats() {
        viewLifecycleOwner.lifecycleScope.launch {
            val stats = repository.getDashboardStats()
            latestStats = stats
            totalRevenueText.text = FormatUtils.formatPrice(stats.totalRevenue)
            totalOrdersText.text = stats.totalOrders.toString()
            activeQueueText.text = "${stats.activeQueueCount} active in queue"

            setSegmentWeight(barPending, stats.pendingCount)
            setSegmentWeight(barPreparing, stats.preparingCount)
            setSegmentWeight(barReady, stats.readyCount)
            setSegmentWeight(barCompleted, stats.completedCount)
            setSegmentWeight(barCancelled, stats.cancelledCount)

            statusLine1.text =
                "Pending: ${stats.pendingCount}  |  Preparing: ${stats.preparingCount}  |  Ready: ${stats.readyCount}"
            statusLine2.text =
                "Completed: ${stats.completedCount}  |  Cancelled: ${stats.cancelledCount}"

            menuCountText.text = "${stats.availableMenuCount} available / ${stats.menuCount} total"
            customerCountText.text = "${stats.customerCount} registered • ${stats.voucherCount} vouchers"

            topSellingAdapter.submitList(stats.topSellingItems)
            if (stats.topSellingItems.isEmpty()) {
                topSellingRecyclerView.visibility = View.GONE
                topSellingEmptyText.visibility = View.VISIBLE
            } else {
                topSellingRecyclerView.visibility = View.VISIBLE
                topSellingEmptyText.visibility = View.GONE
            }
            swipeRefresh.isRefreshing = false
        }
    }

    private fun setSegmentWeight(view: View, count: Int) {
        val params = view.layoutParams as LinearLayout.LayoutParams
        params.weight = count.toFloat()
        view.layoutParams = params
    }
}
