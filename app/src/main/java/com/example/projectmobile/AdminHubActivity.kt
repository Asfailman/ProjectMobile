package com.example.projectmobile

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.ImageButton
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.dialog.MaterialAlertDialogBuilder

class AdminHubActivity : AppCompatActivity() {

    private lateinit var headerTitle: TextView
    private lateinit var headerSubtitle: TextView
    private lateinit var bottomNav: BottomNavigationView

    override fun onCreate(savedInstanceState: Bundle?) {
        ThemeManager.applySavedTheme(this)
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_admin_hub)

        headerTitle = findViewById(R.id.adminHeaderTitle)
        headerSubtitle = findViewById(R.id.adminHeaderSubtitle)
        bottomNav = findViewById(R.id.adminBottomNav)

        findViewById<ImageButton>(R.id.themeToggleButton).setOnClickListener {
            ThemeManager.toggleTheme(this)
        }

        val sharedPreferences = getSharedPreferences("LoginPrefs", Context.MODE_PRIVATE)
        findViewById<ImageButton>(R.id.logoutButton).setOnClickListener {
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

        bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_dashboard -> {
                    showSection(
                        title = getString(R.string.admin_hub_title),
                        subtitle = getString(R.string.admin_dashboard_subtitle),
                        fragment = AdminDashboardFragment()
                    )
                    true
                }
                R.id.nav_menu -> {
                    showSection(
                        title = getString(R.string.admin_menu_title),
                        subtitle = getString(R.string.admin_menu_subtitle),
                        fragment = AdminMenuFragment()
                    )
                    true
                }
                R.id.nav_orders -> {
                    showSection(
                        title = getString(R.string.admin_orders_title),
                        subtitle = getString(R.string.admin_orders_subtitle),
                        fragment = AdminOrdersFragment()
                    )
                    true
                }
                R.id.nav_vouchers -> {
                    showSection(
                        title = "Promo vouchers",
                        subtitle = "Create, update, or disable RM discount codes",
                        fragment = AdminVouchersFragment()
                    )
                    true
                }
                R.id.nav_customers -> {
                    showSection(
                        title = getString(R.string.nav_customers),
                        subtitle = getString(R.string.admin_customers_subtitle),
                        fragment = AdminCustomersFragment()
                    )
                    true
                }
                else -> false
            }
        }

        if (savedInstanceState == null) {
            bottomNav.selectedItemId = R.id.nav_dashboard
        }
    }

    fun openMenuAndAdd() {
        val fragment = AdminMenuFragment.newInstance(openAddDialog = true)
        headerTitle.setText(R.string.admin_menu_title)
        headerSubtitle.setText(R.string.admin_menu_subtitle)
        supportFragmentManager.beginTransaction()
            .replace(R.id.adminFragmentContainer, fragment)
            .commit()
        bottomNav.menu.findItem(R.id.nav_menu).isChecked = true
    }

    fun openPendingOrders() {
        val fragment = AdminOrdersFragment.newInstance(initialStatus = "Pending")
        headerTitle.setText(R.string.admin_orders_title)
        headerSubtitle.setText(R.string.admin_orders_subtitle)
        supportFragmentManager.beginTransaction()
            .replace(R.id.adminFragmentContainer, fragment)
            .commit()
        bottomNav.menu.findItem(R.id.nav_orders).isChecked = true
    }

    private fun showSection(title: String, subtitle: String, fragment: Fragment) {
        headerTitle.text = title
        headerSubtitle.text = subtitle
        supportFragmentManager.beginTransaction()
            .replace(R.id.adminFragmentContainer, fragment)
            .commit()
    }
}
