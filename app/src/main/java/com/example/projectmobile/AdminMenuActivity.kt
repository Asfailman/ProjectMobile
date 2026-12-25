package com.example.projectmobile

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.text.InputType
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.floatingactionbutton.FloatingActionButton

class AdminMenuActivity : AppCompatActivity() {

    private lateinit var adapter: ItemAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_admin_menu)

        val sharedPreferences = getSharedPreferences("LoginPrefs", Context.MODE_PRIVATE)

        val recyclerView = findViewById<RecyclerView>(R.id.recyclerView)
        recyclerView.layoutManager = LinearLayoutManager(this)

        adapter = ItemAdapter(DataManager.menuList) { position, product ->
            showProductDialog(position, product)
        }
        recyclerView.adapter = adapter

        findViewById<FloatingActionButton>(R.id.addButton).setOnClickListener {
            showProductDialog(null, null)
        }

        findViewById<Button>(R.id.viewOrdersButton).setOnClickListener {
            startActivity(Intent(this, AdminOrdersActivity::class.java))
        }

        findViewById<ImageView>(R.id.logoutButton).setOnClickListener {
            val editor = sharedPreferences.edit()
            editor.putBoolean("isLoggedIn", false)
            editor.apply()

            val intent = Intent(this, MainActivity::class.java)
            startActivity(intent)
            finish()
        }
    }

    private fun showProductDialog(position: Int?, product: Product?) {
        val dialogView = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(50, 40, 50, 10)
        }

        val titleInput = EditText(this).apply {
            hint = "Food Name"
            setText(product?.title ?: "")
        }
        val descInput = EditText(this).apply {
            hint = "Description"
            setText(product?.description ?: "")
        }
        val priceInput = EditText(this).apply {
            hint = "Price (e.g. 5.99)"
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
            setText(product?.price?.toString() ?: "")
        }

        dialogView.addView(titleInput)
        dialogView.addView(descInput)
        dialogView.addView(priceInput)

        AlertDialog.Builder(this)
            .setTitle(if (product == null) "Add Menu Item" else "Edit Menu Item")
            .setView(dialogView)
            .setPositiveButton("Save") { _, _ ->
                val newTitle = titleInput.text.toString()
                val newDesc = descInput.text.toString()
                val newPriceStr = priceInput.text.toString()

                val newPrice = newPriceStr.toDoubleOrNull()

                if (newTitle.isNotEmpty() && newPrice != null) {
                    if (product == null) {
                        DataManager.menuList.add(Product(newTitle, newDesc, newPrice))
                        adapter.notifyItemInserted(DataManager.menuList.size - 1)
                    } else if (position != null) {
                        product.title = newTitle
                        product.description = newDesc
                        product.price = newPrice
                        adapter.notifyItemChanged(position)
                    }
                } else {
                    Toast.makeText(this, "Please enter valid food details", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
}