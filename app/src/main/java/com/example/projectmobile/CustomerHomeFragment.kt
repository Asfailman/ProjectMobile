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
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.projectmobile.data.MenuItemEntity
import com.example.projectmobile.data.QuickBiteRepository
import com.google.android.material.chip.Chip
import kotlinx.coroutines.launch

class CustomerHomeFragment : Fragment() {

    private lateinit var repository: QuickBiteRepository
    private lateinit var recommendedAdapter: CustomerMenuAdapter
    private lateinit var greetingText: TextView
    private lateinit var pointsText: TextView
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

        greetingText = view.findViewById(R.id.homeGreetingText)
        pointsText = view.findViewById(R.id.homePointsText)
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
                promoImage.setImageResource(CategoryVisuals.photoRes(hero.imageKey))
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
