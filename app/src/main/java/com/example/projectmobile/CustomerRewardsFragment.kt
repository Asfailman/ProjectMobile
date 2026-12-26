package com.example.projectmobile

import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.projectmobile.data.PointTransactionEntity
import com.example.projectmobile.data.QuickBiteRepository
import com.example.projectmobile.data.RewardItemEntity
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import android.graphics.Bitmap

class CustomerRewardsFragment : Fragment() {

    private lateinit var repository: QuickBiteRepository
    private lateinit var memberNameText: TextView
    private lateinit var pointsBalanceText: TextView
    private lateinit var memberCodeText: TextView
    private lateinit var qrImage: ImageView
    private lateinit var rewardsRecycler: RecyclerView
    private lateinit var historyRecycler: RecyclerView
    private lateinit var historyEmptyText: TextView

    private lateinit var rewardAdapter: RewardCatalogAdapter
    private lateinit var historyAdapter: PointHistoryAdapter
    private var currentPoints = 0
    private var cachedQrKey: String? = null
    private var cachedQrBitmap: Bitmap? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View = inflater.inflate(R.layout.fragment_customer_rewards, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        repository = QuickBiteRepository(requireContext())

        memberNameText = view.findViewById(R.id.rewardMemberName)
        pointsBalanceText = view.findViewById(R.id.rewardPointsBalance)
        memberCodeText = view.findViewById(R.id.rewardMemberCode)
        qrImage = view.findViewById(R.id.rewardQrImage)
        rewardsRecycler = view.findViewById(R.id.rewardsCatalogRecycler)
        historyRecycler = view.findViewById(R.id.pointHistoryRecycler)
        historyEmptyText = view.findViewById(R.id.pointHistoryEmptyText)

        rewardsRecycler.layoutManager = LinearLayoutManager(requireContext())
        rewardAdapter = RewardCatalogAdapter(emptyList(), 0) { reward ->
            confirmRedeem(reward)
        }
        rewardsRecycler.adapter = rewardAdapter

        historyRecycler.layoutManager = LinearLayoutManager(requireContext())
        historyAdapter = PointHistoryAdapter(emptyList())
        historyRecycler.adapter = historyAdapter
    }

    override fun onResume() {
        super.onResume()
        loadRewardsData()
    }

    override fun onHiddenChanged(hidden: Boolean) {
        super.onHiddenChanged(hidden)
        if (!hidden && isAdded) loadRewardsData()
    }

    private fun loadRewardsData() {
        val prefs = requireContext().getSharedPreferences("LoginPrefs", Context.MODE_PRIVATE)
        val isGuest = prefs.getBoolean("isGuest", false)
        val username = if (isGuest) "Guest" else prefs.getString("Username", "Customer") ?: "Customer"
        val email = if (isGuest) "" else prefs.getString("Email", "").orEmpty()
        val memberId = if (isGuest) "QB-GUEST" else "QB-" + (email.ifBlank { username }).hashCode().let {
            kotlin.math.abs(it).toString().take(6)
        }

        memberNameText.text = username
        memberCodeText.text = "ID: $memberId"
        val qrKey = "QUICKBITE|$memberId|$email"
        if (cachedQrKey == qrKey && cachedQrBitmap != null) {
            qrImage.setImageBitmap(cachedQrBitmap)
        }

        viewLifecycleOwner.lifecycleScope.launch {
            if (cachedQrKey != qrKey || cachedQrBitmap == null) {
                val bitmap = withContext(Dispatchers.Default) {
                    QrCodeGenerator.generate(qrKey)
                }
                cachedQrKey = qrKey
                cachedQrBitmap = bitmap
                qrImage.setImageBitmap(bitmap)
            }
            currentPoints = if (isGuest) 0 else repository.getCustomerLoyaltyPoints(username, email)
            pointsBalanceText.text = "$currentPoints pts"

            val catalog = repository.getRewardItems()
            rewardAdapter.submitList(catalog, currentPoints)

            val history = if (isGuest) emptyList() else repository.getPointTransactions(email)
            historyAdapter.submitList(history)
            historyRecycler.visibility = if (history.isEmpty()) View.GONE else View.VISIBLE
            historyEmptyText.visibility = if (history.isEmpty()) View.VISIBLE else View.GONE
        }
    }

    private fun confirmRedeem(reward: RewardItemEntity) {
        val prefs = requireContext().getSharedPreferences("LoginPrefs", Context.MODE_PRIVATE)
        if (prefs.getBoolean("isGuest", false)) {
            QuickToast.show(requireContext(), "Sign in to redeem rewards")
            return
        }
        val username = prefs.getString("Username", "Customer") ?: "Customer"
        val email = prefs.getString("Email", "").orEmpty()

        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Redeem ${reward.title}?")
            .setMessage("Use ${reward.pointsCost} pts to unlock a personal promo code you can apply at checkout.")
            .setPositiveButton("Redeem") { _, _ ->
                viewLifecycleOwner.lifecycleScope.launch {
                    val result = repository.redeemReward(username, email, reward)
                    result.onSuccess { voucher ->
                        MaterialAlertDialogBuilder(requireContext())
                            .setTitle("Voucher unlocked")
                            .setMessage("Your new promo code is:\n\n${voucher.code}\n\nApply it in Order Now checkout.")
                            .setPositiveButton("Done", null)
                            .show()
                        loadRewardsData()
                    }.onFailure { err ->
                        QuickToast.show(requireContext(), err.message ?: "Cannot redeem")
                    }
                }
            }
            .setNegativeButton(R.string.action_cancel, null)
            .show()
    }

    private class RewardCatalogAdapter(
        private var items: List<RewardItemEntity>,
        private var userPoints: Int,
        private val onRedeem: (RewardItemEntity) -> Unit
    ) : RecyclerView.Adapter<RewardCatalogAdapter.VH>() {

        class VH(v: View) : RecyclerView.ViewHolder(v) {
            val photo: ImageView = v.findViewById(R.id.rewardItemPhoto)
            val title: TextView = v.findViewById(R.id.rewardItemTitle)
            val desc: TextView = v.findViewById(R.id.rewardItemDesc)
            val cost: TextView = v.findViewById(R.id.rewardItemCost)
            val button: Button = v.findViewById(R.id.redeemRewardBtn)
        }

        fun submitList(newItems: List<RewardItemEntity>, points: Int) {
            items = newItems
            userPoints = points
            notifyDataSetChanged()
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
            val v = LayoutInflater.from(parent.context).inflate(R.layout.item_reward, parent, false)
            return VH(v)
        }

        override fun onBindViewHolder(holder: VH, position: Int) {
            val item = items[position]
            holder.photo.setImageResource(CategoryVisuals.photoRes(item.imageKey))
            holder.title.text = item.title
            holder.desc.text = item.description
            holder.cost.text = "${item.pointsCost} pts"
            val canAfford = userPoints >= item.pointsCost
            holder.button.isEnabled = canAfford
            holder.button.alpha = if (canAfford) 1f else 0.5f
            holder.button.setOnClickListener { onRedeem(item) }
        }

        override fun getItemCount() = items.size
    }

    private class PointHistoryAdapter(
        private var items: List<PointTransactionEntity>
    ) : RecyclerView.Adapter<PointHistoryAdapter.VH>() {

        class VH(v: View) : RecyclerView.ViewHolder(v) {
            val title: TextView = v.findViewById(R.id.ptTxTitle)
            val date: TextView = v.findViewById(R.id.ptTxDate)
            val delta: TextView = v.findViewById(R.id.ptTxDelta)
        }

        fun submitList(newItems: List<PointTransactionEntity>) {
            items = newItems
            notifyDataSetChanged()
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
            val v = LayoutInflater.from(parent.context).inflate(R.layout.item_point_tx, parent, false)
            return VH(v)
        }

        override fun onBindViewHolder(holder: VH, position: Int) {
            val tx = items[position]
            val ctx = holder.itemView.context
            holder.title.text = tx.title
            holder.date.text = FormatUtils.formatDateTime(tx.createdAt)
            if (tx.pointsDelta >= 0) {
                holder.delta.text = "+${tx.pointsDelta} pts"
                holder.delta.setTextColor(ContextCompat.getColor(ctx, R.color.qb_status_completed_text))
            } else {
                holder.delta.text = "${tx.pointsDelta} pts"
                holder.delta.setTextColor(ContextCompat.getColor(ctx, R.color.qb_error))
            }
        }

        override fun getItemCount() = items.size
    }
}
