package com.example.projectmobile

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.util.Patterns
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.projectmobile.data.CustomerEntity
import com.example.projectmobile.data.QuickBiteRepository
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.android.material.materialswitch.MaterialSwitch
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import kotlinx.coroutines.launch

class AdminCustomersFragment : Fragment() {

    private lateinit var repository: QuickBiteRepository
    private lateinit var adapter: AdminCustomerAdapter
    private lateinit var recyclerView: RecyclerView
    private lateinit var emptyLayout: View
    private var currentQuery: String = ""

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View = inflater.inflate(R.layout.fragment_admin_customers, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        repository = QuickBiteRepository(requireContext())

        recyclerView = view.findViewById(R.id.adminCustomersRecyclerView)
        emptyLayout = view.findViewById(R.id.adminCustomersEmptyLayout)
        val searchInput = view.findViewById<TextInputEditText>(R.id.adminCustomerSearchInput)

        recyclerView.layoutManager = LinearLayoutManager(requireContext())
        adapter = AdminCustomerAdapter(
            items = emptyList(),
            onEditClick = { customer -> showCustomerDialog(customer) },
            onDeleteClick = { customer -> confirmDelete(customer) }
        )
        recyclerView.adapter = adapter

        searchInput.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
            override fun afterTextChanged(s: Editable?) {
                currentQuery = s?.toString().orEmpty()
                loadCustomers()
            }
        })

        view.findViewById<FloatingActionButton>(R.id.adminAddCustomerFab).setOnClickListener {
            showCustomerDialog(null)
        }

        loadCustomers()
    }

    private fun loadCustomers() {
        viewLifecycleOwner.lifecycleScope.launch {
            val customers = repository.getCustomers(currentQuery)
            adapter.submitList(customers)
            recyclerView.visibility = if (customers.isEmpty()) View.GONE else View.VISIBLE
            emptyLayout.visibility = if (customers.isEmpty()) View.VISIBLE else View.GONE
        }
    }

    private fun showCustomerDialog(existing: CustomerEntity?) {
        val dialogView = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_customer, null)
        val usernameLayout = dialogView.findViewById<TextInputLayout>(R.id.custUsernameLayout)
        val emailLayout = dialogView.findViewById<TextInputLayout>(R.id.custEmailLayout)
        val usernameInput = dialogView.findViewById<TextInputEditText>(R.id.custUsernameInput)
        val emailInput = dialogView.findViewById<TextInputEditText>(R.id.custEmailInput)
        val phoneInput = dialogView.findViewById<TextInputEditText>(R.id.custPhoneInput)
        val activeSwitch = dialogView.findViewById<MaterialSwitch>(R.id.custActiveSwitch)

        usernameInput.setText(existing?.username.orEmpty())
        emailInput.setText(existing?.email.orEmpty())
        phoneInput.setText(existing?.phone.orEmpty())
        activeSwitch.isChecked = existing?.status != "Inactive"

        val dialog = MaterialAlertDialogBuilder(requireContext())
            .setTitle(if (existing == null) "Add customer" else "Edit customer")
            .setView(dialogView)
            .setPositiveButton(R.string.action_save_customer, null)
            .setNegativeButton(R.string.action_cancel, null)
            .create()

        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                usernameLayout.error = null
                emailLayout.error = null

                val username = usernameInput.text?.toString()?.trim().orEmpty()
                val email = emailInput.text?.toString()?.trim().orEmpty()
                val phone = phoneInput.text?.toString()?.trim().orEmpty()
                val status = if (activeSwitch.isChecked) "Active" else "Inactive"

                var hasError = false
                if (username.isEmpty()) {
                    usernameLayout.error = "Enter a username"
                    hasError = true
                }
                if (email.isEmpty() || !Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                    emailLayout.error = "Enter a valid email address"
                    hasError = true
                }
                if (hasError) return@setOnClickListener

                viewLifecycleOwner.lifecycleScope.launch {
                    try {
                        if (existing == null) {
                            repository.insertCustomer(
                                CustomerEntity(
                                    username = username,
                                    email = email,
                                    phone = phone,
                                    role = "Customer",
                                    status = status
                                )
                            )
                            QuickToast.show(requireContext(), "Added $username")
                        } else {
                            repository.updateCustomer(
                                existing.copy(
                                    username = username,
                                    email = email,
                                    phone = phone,
                                    status = status
                                )
                            )
                            QuickToast.show(requireContext(), "Updated $username")
                        }
                        loadCustomers()
                        dialog.dismiss()
                    } catch (_: Exception) {
                        emailLayout.error = "A customer with that email already exists"
                    }
                }
            }
        }
        dialog.show()
    }

    private fun confirmDelete(customer: CustomerEntity) {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Delete ${customer.username}?")
            .setMessage("This removes the customer record from the local database.")
            .setPositiveButton(R.string.action_delete) { _, _ ->
                viewLifecycleOwner.lifecycleScope.launch {
                    repository.deleteCustomer(customer)
                    QuickToast.show(
                        requireContext(),
                        "Deleted ${customer.username}"
                    )
                    loadCustomers()
                }
            }
            .setNegativeButton(R.string.action_cancel, null)
            .show()
    }
}
