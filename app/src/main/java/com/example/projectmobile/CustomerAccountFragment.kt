package com.example.projectmobile

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.projectmobile.data.QuickBiteRepository
import com.example.projectmobile.data.SavedPlaceEntity
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.launch

class CustomerAccountFragment : Fragment() {

    private lateinit var repository: QuickBiteRepository
    private lateinit var avatarText: TextView
    private lateinit var usernameText: TextView
    private lateinit var emailText: TextView
    private lateinit var phoneText: TextView
    private lateinit var paymentValueText: TextView
    private lateinit var savedPlacesRecycler: RecyclerView
    private lateinit var savedPlacesEmptyText: TextView
    private lateinit var placesAdapter: SavedPlacesAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View = inflater.inflate(R.layout.fragment_customer_account, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        repository = QuickBiteRepository(requireContext())

        avatarText = view.findViewById(R.id.accountInitialAvatar)
        usernameText = view.findViewById(R.id.accountUsernameText)
        emailText = view.findViewById(R.id.accountEmailText)
        phoneText = view.findViewById(R.id.accountPhoneText)
        paymentValueText = view.findViewById(R.id.accountPaymentValue)
        savedPlacesRecycler = view.findViewById(R.id.savedPlacesRecycler)
        savedPlacesEmptyText = view.findViewById(R.id.savedPlacesEmptyText)

        savedPlacesRecycler.layoutManager = LinearLayoutManager(requireContext())
        placesAdapter = SavedPlacesAdapter(emptyList()) { place ->
            confirmDeletePlace(place)
        }
        savedPlacesRecycler.adapter = placesAdapter

        view.findViewById<ImageButton>(R.id.accountEditProfileBtn).setOnClickListener {
            showEditProfileDialog()
        }
        view.findViewById<Button>(R.id.accountAddPlaceBtn).setOnClickListener {
            showAddPlaceDialog()
        }
        view.findViewById<View>(R.id.accountPaymentRow).setOnClickListener {
            showPaymentPicker()
        }
        view.findViewById<View>(R.id.accountOrderHistoryRow).setOnClickListener {
            startActivity(Intent(requireContext(), CustomerOrdersActivity::class.java))
        }
        view.findViewById<View>(R.id.accountThemeRow).setOnClickListener {
            ThemeManager.toggleTheme(requireActivity())
        }
        view.findViewById<Button>(R.id.accountSignOutBtn).setOnClickListener {
            confirmSignOut()
        }
    }

    override fun onResume() {
        super.onResume()
        loadAccount()
    }

    override fun onHiddenChanged(hidden: Boolean) {
        super.onHiddenChanged(hidden)
        if (!hidden && isAdded) loadAccount()
    }

    private fun loadAccount() {
        val prefs = requireContext().getSharedPreferences("LoginPrefs", Context.MODE_PRIVATE)
        val isGuest = prefs.getBoolean("isGuest", false)
        val username = if (isGuest) "Guest" else prefs.getString("Username", "Customer") ?: "Customer"
        val email = if (isGuest) "Not signed in" else prefs.getString("Email", "").orEmpty()
        val savedPayment = prefs.getString("DefaultPayment", "Cash at Counter") ?: "Cash at Counter"

        avatarText.text = username.firstOrNull()?.uppercase() ?: "C"
        usernameText.text = username
        emailText.text = email
        paymentValueText.text = savedPayment

        if (isGuest) {
            phoneText.text = "Sign in to edit profile & save places"
            placesAdapter.submitList(emptyList())
            savedPlacesRecycler.visibility = View.GONE
            savedPlacesEmptyText.visibility = View.VISIBLE
            return
        }

        viewLifecycleOwner.lifecycleScope.launch {
            val customer = repository.getCustomerByEmailOrName(username, email)
            phoneText.text = if (customer?.phone.isNullOrBlank()) "Tap edit to add phone number" else customer!!.phone

            val places = repository.getSavedPlaces(email)
            placesAdapter.submitList(places)
            savedPlacesRecycler.visibility = if (places.isEmpty()) View.GONE else View.VISIBLE
            savedPlacesEmptyText.visibility = if (places.isEmpty()) View.VISIBLE else View.GONE
        }
    }

    private fun showEditProfileDialog() {
        val prefs = requireContext().getSharedPreferences("LoginPrefs", Context.MODE_PRIVATE)
        if (prefs.getBoolean("isGuest", false)) {
            QuickToast.show(requireContext(), "Sign in to edit your profile")
            return
        }
        val username = prefs.getString("Username", "Customer") ?: "Customer"
        val email = prefs.getString("Email", "").orEmpty()

        val container = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(56, 24, 56, 8)
        }
        val nameInput = EditText(requireContext()).apply {
            hint = "Display name"
            setText(username)
        }
        val phoneInput = EditText(requireContext()).apply {
            hint = "Phone number"
            setText(phoneText.text.toString().takeUnless { it.startsWith("Tap edit") }.orEmpty())
        }
        container.addView(nameInput)
        container.addView(phoneInput)

        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Edit profile")
            .setView(container)
            .setPositiveButton("Save") { _, _ ->
                val newName = nameInput.text.toString().trim().ifEmpty { username }
                val newPhone = phoneInput.text.toString().trim()
                prefs.edit().putString("Username", newName).apply()
                viewLifecycleOwner.lifecycleScope.launch {
                    val existing = repository.getCustomerByEmailOrName(username, email)
                    if (existing != null) {
                        repository.updateCustomer(existing.copy(username = newName, phone = newPhone))
                    }
                    loadAccount()
                    QuickToast.show(requireContext(), "Profile updated")
                }
            }
            .setNegativeButton(R.string.action_cancel, null)
            .show()
    }

    private fun showAddPlaceDialog() {
        val prefs = requireContext().getSharedPreferences("LoginPrefs", Context.MODE_PRIVATE)
        if (prefs.getBoolean("isGuest", false)) {
            QuickToast.show(requireContext(), "Sign in to save places")
            return
        }
        val email = prefs.getString("Email", "").orEmpty()

        val container = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(56, 24, 56, 8)
        }
        val labelInput = EditText(requireContext()).apply {
            hint = "Label (e.g. Home, Campus, Office)"
        }
        val addressInput = EditText(requireContext()).apply {
            hint = "Full delivery address"
        }
        container.addView(labelInput)
        container.addView(addressInput)

        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Add saved place")
            .setView(container)
            .setPositiveButton("Save") { _, _ ->
                val label = labelInput.text.toString().trim().ifEmpty { "Home" }
                val address = addressInput.text.toString().trim()
                if (address.isEmpty()) {
                    QuickToast.show(requireContext(), "Enter an address")
                    return@setPositiveButton
                }
                viewLifecycleOwner.lifecycleScope.launch {
                    repository.insertSavedPlace(
                        SavedPlaceEntity(
                            customerEmail = email,
                            label = label,
                            address = address,
                            isDefault = false
                        )
                    )
                    loadAccount()
                    QuickToast.show(requireContext(), "Saved $label")
                }
            }
            .setNegativeButton(R.string.action_cancel, null)
            .show()
    }

    private fun confirmDeletePlace(place: SavedPlaceEntity) {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Delete ${place.label}?")
            .setMessage(place.address)
            .setPositiveButton(R.string.action_delete) { _, _ ->
                viewLifecycleOwner.lifecycleScope.launch {
                    repository.deleteSavedPlace(place)
                    loadAccount()
                }
            }
            .setNegativeButton(R.string.action_cancel, null)
            .show()
    }

    private fun showPaymentPicker() {
        val prefs = requireContext().getSharedPreferences("LoginPrefs", Context.MODE_PRIVATE)
        val methods = CategoryVisuals.PAYMENT_METHODS.toTypedArray()
        val current = prefs.getString("DefaultPayment", methods[0])
        val checked = methods.indexOf(current).takeIf { it >= 0 } ?: 0
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Default payment method")
            .setSingleChoiceItems(methods, checked) { dialog, which ->
                prefs.edit().putString("DefaultPayment", methods[which]).apply()
                paymentValueText.text = methods[which]
                dialog.dismiss()
            }
            .setNegativeButton(R.string.action_cancel, null)
            .show()
    }

    private fun confirmSignOut() {
        val prefs = requireContext().getSharedPreferences("LoginPrefs", Context.MODE_PRIVATE)
        val isGuest = prefs.getBoolean("isGuest", false)
        if (isGuest) {
            prefs.edit().putBoolean("isGuest", false).putBoolean("isLoggedIn", false).apply()
            startActivity(Intent(requireContext(), MainActivity::class.java))
            activity?.finish()
            return
        }
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Sign out?")
            .setMessage("You will return to the sign-in screen.")
            .setPositiveButton("Sign out") { _, _ ->
                AuthRepository.signOut()
                prefs.edit().putBoolean("isGuest", false).putBoolean("isLoggedIn", false).apply()
                startActivity(Intent(requireContext(), MainActivity::class.java))
                activity?.finish()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private class SavedPlacesAdapter(
        private var items: List<SavedPlaceEntity>,
        private val onDelete: (SavedPlaceEntity) -> Unit
    ) : RecyclerView.Adapter<SavedPlacesAdapter.VH>() {

        class VH(v: View) : RecyclerView.ViewHolder(v) {
            val label: TextView = v.findViewById(R.id.placeLabelText)
            val address: TextView = v.findViewById(R.id.placeAddressText)
            val deleteBtn: ImageButton = v.findViewById(R.id.deletePlaceBtn)
        }

        fun submitList(newItems: List<SavedPlaceEntity>) {
            items = newItems
            notifyDataSetChanged()
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
            val v = LayoutInflater.from(parent.context).inflate(R.layout.item_saved_place, parent, false)
            return VH(v)
        }

        override fun onBindViewHolder(holder: VH, position: Int) {
            val place = items[position]
            holder.label.text = place.label
            holder.address.text = place.address
            holder.deleteBtn.setOnClickListener { onDelete(place) }
        }

        override fun getItemCount() = items.size
    }
}
