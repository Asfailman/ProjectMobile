package com.example.projectmobile

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.ImageButton
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.GravityCompat
import androidx.drawerlayout.widget.DrawerLayout
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.example.projectmobile.data.QuickBiteRepository
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.navigation.NavigationView
import kotlinx.coroutines.launch

class CustomerHubActivity : AppCompatActivity() {

    private lateinit var drawerLayout: DrawerLayout
    private lateinit var headerTitle: TextView
    private lateinit var headerSubtitle: TextView
    private lateinit var bottomNav: BottomNavigationView
    private lateinit var glassActivePill: View
    private lateinit var topBagBadge: TextView
    private lateinit var repository: QuickBiteRepository
    private var activeTag: String? = null
    private val navTabOrder = listOf(
        R.id.cust_nav_home,
        R.id.cust_nav_menu,
        R.id.cust_nav_order,
        R.id.cust_nav_rewards,
        R.id.cust_nav_account
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        ThemeManager.applySavedTheme(this)
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_customer_hub)

        repository = QuickBiteRepository(this)
        drawerLayout = findViewById(R.id.customerDrawerLayout)
        headerTitle = findViewById(R.id.customerHeaderTitle)
        headerSubtitle = findViewById(R.id.customerHeaderSubtitle)
        bottomNav = findViewById(R.id.customerBottomNav)
        glassActivePill = findViewById(R.id.glassActivePill)
        topBagBadge = findViewById(R.id.topBagBadge)

        val fragmentContainer = findViewById<View>(R.id.customerFragmentContainer)
        findViewById<FrostedGlassContainer>(R.id.glassBottomBarContainer).setBlurSource(fragmentContainer)

        bottomNav.post { moveGlassPillTo(bottomNav.selectedItemId, animate = false) }

        val prefs = getSharedPreferences("LoginPrefs", Context.MODE_PRIVATE)
        val isGuest = prefs.getBoolean("isGuest", false)
        val username = if (isGuest) "Guest" else prefs.getString("Username", "Customer") ?: "Customer"
        val email = if (isGuest) "Sign in to earn points & save places" else prefs.getString("Email", "").orEmpty()

        val navView = findViewById<NavigationView>(R.id.customerNavigationView)
        val headerView = navView.getHeaderView(0)
        headerView.findViewById<TextView>(R.id.drawerUserName).text = username
        headerView.findViewById<TextView>(R.id.drawerUserEmail).text = email

        findViewById<ImageButton>(R.id.burgerMenuButton).setOnClickListener {
            drawerLayout.openDrawer(GravityCompat.START)
        }

        findViewById<ImageButton>(R.id.themeToggleButton).setOnClickListener {
            ThemeManager.toggleTheme(this)
        }

        findViewById<View>(R.id.topBagButton).setOnClickListener {
            openOrderNowTab()
        }

        navView.setNavigationItemSelectedListener { menuItem ->
            drawerLayout.closeDrawer(GravityCompat.START)
            when (menuItem.itemId) {
                R.id.drawer_track_order -> {
                    startActivity(Intent(this, CustomerOrdersActivity::class.java))
                    true
                }
                R.id.drawer_services -> {
                    showInfoDialog(
                        title = "Our Services",
                        message = "Choose how you want to enjoy QuickBite:\n\n" +
                            "• Takeaway — Order ahead and skip the counter queue.\n" +
                            "• Dine-In — Sit comfortably with optional table number.\n" +
                            "• Delivery — Hot meals delivered to your saved place (+RM 3.00)."
                    )
                    true
                }
                R.id.drawer_our_food -> {
                    showInfoDialog(
                        title = "Our Food",
                        message = "Every QuickBite burger, glazed chicken bite, family bucket, and Jimat Padu combo is freshly prepared to order.\n\n" +
                            "Customize any meal from Ala Carte to Combo Meal, pick Original or Spicy, and add special instructions right inside the app."
                    )
                    true
                }
                R.id.drawer_about_us -> {
                    showInfoDialog(
                        title = "About QuickBite",
                        message = "QuickBite is a Malaysian-inspired fast-food ordering app built with Kotlin, Material 3, and local Room Database storage.\n\n" +
                            "Prices are displayed in RM with live order tracking, loyalty points, promo vouchers, and a unified Admin Hub."
                    )
                    true
                }
                R.id.drawer_help_support -> {
                    showInfoDialog(
                        title = "Help & Support",
                        message = "Need help with an order?\n\n" +
                            "• Order Tracking: Open Track My Order in the menu.\n" +
                            "• Promo Codes: Try SAVE5, COMBO10, or WELCOME3 at checkout.\n" +
                            "• Rewards: Earn 1 pt per RM 1 on completed orders.\n" +
                            "• Support Email: support@quickbite.local"
                    )
                    true
                }
                else -> false
            }
        }

        bottomNav.setOnItemSelectedListener { item ->
            moveGlassPillTo(item.itemId, animate = true)
            when (item.itemId) {
                R.id.cust_nav_home -> {
                    showTab("tab_home", getString(R.string.brand_wordmark), "Promotions, rewards & quick reorder") {
                        CustomerHomeFragment()
                    }
                    true
                }
                R.id.cust_nav_menu -> {
                    showTab("tab_menu", "Menu", "Jimat Padu, Buckets, Box Meals & more") {
                        CustomerMenuFragment()
                    }
                    true
                }
                R.id.cust_nav_order -> {
                    showTab("tab_order", "Order Now", "Summary, location, payment & checkout") {
                        CustomerOrderNowFragment()
                    }
                    true
                }
                R.id.cust_nav_rewards -> {
                    showTab("tab_rewards", "Rewards", "QR membership, redeem & point history") {
                        CustomerRewardsFragment()
                    }
                    true
                }
                R.id.cust_nav_account -> {
                    showTab("tab_account", "My Account", "Profile, saved places & order history") {
                        CustomerAccountFragment()
                    }
                    true
                }
                else -> false
            }
        }

        if (savedInstanceState == null) {
            bottomNav.selectedItemId = R.id.cust_nav_home
        }
    }

    override fun onResume() {
        super.onResume()
        refreshBagBadge()
    }

    fun refreshBagBadge() {
        lifecycleScope.launch {
            val (qty, _) = repository.getCartSummary()
            if (qty > 0) {
                topBagBadge.visibility = View.VISIBLE
                topBagBadge.text = if (qty > 99) "99" else qty.toString()
            } else {
                topBagBadge.visibility = View.GONE
            }
        }
    }

    fun openMenuCategory(category: String) {
        headerTitle.text = "Menu"
        headerSubtitle.text = "Jimat Padu, Buckets, Box Meals & more"
        val existing = supportFragmentManager.findFragmentByTag("tab_menu") as? CustomerMenuFragment
        if (existing != null) {
            showTab("tab_menu", "Menu", "Jimat Padu, Buckets, Box Meals & more") { existing }
            existing.applyCategoryFilter(category)
        } else {
            showTab("tab_menu", "Menu", "Jimat Padu, Buckets, Box Meals & more") {
                CustomerMenuFragment.newInstance(category)
            }
        }
        bottomNav.menu.findItem(R.id.cust_nav_menu).isChecked = true
        moveGlassPillTo(R.id.cust_nav_menu, animate = true)
    }

    private fun moveGlassPillTo(itemId: Int, animate: Boolean) {
        val index = navTabOrder.indexOf(itemId).takeIf { it >= 0 } ?: 0
        val menuView = bottomNav.getChildAt(0) as? android.view.ViewGroup ?: return
        val itemView = menuView.getChildAt(index) ?: return
        if (itemView.width <= 0 || itemView.height <= 0) {
            bottomNav.post { moveGlassPillTo(itemId, animate = false) }
            return
        }

        val density = resources.displayMetrics.density
        val hInset = 4f * density
        val vInset = 4f * density

        val pillLoc = IntArray(2)
        val itemLoc = IntArray(2)
        val container = glassActivePill.parent as View
        container.getLocationInWindow(pillLoc)
        itemView.getLocationInWindow(itemLoc)

        val targetX = (itemLoc[0] - pillLoc[0]) + hInset
        val targetY = (itemLoc[1] - pillLoc[1]) + vInset
        val pillWidth = (itemView.width - hInset * 2f).toInt().coerceAtLeast(1)
        val pillHeight = (itemView.height - vInset * 2f).toInt().coerceAtLeast(1)

        val lp = glassActivePill.layoutParams as android.widget.FrameLayout.LayoutParams
        if (lp.width != pillWidth || lp.height != pillHeight) {
            lp.width = pillWidth
            lp.height = pillHeight
            glassActivePill.layoutParams = lp
        }

        glassActivePill.translationY = targetY
        if (animate) {
            glassActivePill.animate()
                .translationX(targetX)
                .setDuration(240L)
                .setInterpolator(android.view.animation.DecelerateInterpolator(1.6f))
                .start()
        } else {
            glassActivePill.translationX = targetX
        }
    }

    fun openOrderNowTab() {
        bottomNav.selectedItemId = R.id.cust_nav_order
    }

    fun openRewardsTab() {
        bottomNav.selectedItemId = R.id.cust_nav_rewards
    }

    fun openMenuTab() {
        bottomNav.selectedItemId = R.id.cust_nav_menu
    }

    private fun showTab(tag: String, title: String, subtitle: String, factory: () -> Fragment) {
        headerTitle.text = title
        headerSubtitle.text = subtitle
        val tx = supportFragmentManager.beginTransaction()
        val current = activeTag?.let { supportFragmentManager.findFragmentByTag(it) }
        if (current != null && activeTag != tag) {
            tx.hide(current)
        }
        val target = supportFragmentManager.findFragmentByTag(tag)
        if (target == null) {
            tx.add(R.id.customerFragmentContainer, factory(), tag)
        } else {
            tx.show(target)
        }
        activeTag = tag
        tx.commit()
    }

    private fun showInfoDialog(title: String, message: String) {
        MaterialAlertDialogBuilder(this)
            .setTitle(title)
            .setMessage(message)
            .setPositiveButton("Close", null)
            .show()
    }
}
