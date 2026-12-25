package com.example.projectmobile

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.text.InputType
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.floatingactionbutton.FloatingActionButton

class ListActivity : AppCompatActivity() {

    private lateinit var adapter: ItemAdapter
    private val productList = mutableListOf<Product>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_list)

        val sharedPreferences = getSharedPreferences("LoginPrefs", Context.MODE_PRIVATE)
        val savedUsername = sharedPreferences.getString("Username", "User")
        
        val welcomeText = findViewById<TextView>(R.id.welcomeText)
        welcomeText.text = "Welcome, $savedUsername!"

        // Initialize mock food menu
        productList.add(Product("Classic Cheeseburger", "Beef patty, cheddar, lettuce, tomato", 8.99))
        productList.add(Product("Pepperoni Pizza", "Large 14-inch, mozzarella, pepperoni", 14.50))
        productList.add(Product("Spicy Chicken Wings", "6 pieces with blue cheese dip", 7.25))
        productList.add(Product("Caesar Salad", "Romaine, croutons, parmesan", 6.50))

        val recyclerView = findViewById<RecyclerView>(R.id.recyclerView)
        recyclerView.layoutManager = LinearLayoutManager(this)

        adapter = ItemAdapter(productList) { position, product ->
            showProductDialog(position, product)
        }
        recyclerView.adapter = adapter

        findViewById<FloatingActionButton>(R.id.addButton).setOnClickListener {
            showProductDialog(null, null)
        }

        findViewById<ImageView>(R.id.logoutButton).setOnClickListener {
            val editor = sharedPreferences.edit()
            // Here, we only clear isLoggedIn if Remember Me wasn't selected,
            // but the logout button should explicitly log the user out.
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
                        // Add new product
                        productList.add(Product(newTitle, newDesc, newPrice))
                        adapter.notifyItemInserted(productList.size - 1)
                    } else if (position != null) {
                        // Edit existing product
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