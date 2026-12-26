package com.example.projectmobile

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import coil.load
import com.example.projectmobile.network.MealDto
import com.example.projectmobile.network.MealMapper
import com.google.android.material.button.MaterialButton

class MealDiscoveryAdapter(
    private var items: List<MealDto>,
    private val isAdminMode: Boolean,
    private val onPrimaryAction: (MealDto) -> Unit,
    private val onCardClick: (MealDto) -> Unit
) : RecyclerView.Adapter<MealDiscoveryAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val thumb: ImageView = view.findViewById(R.id.mealThumbImage)
        val title: TextView = view.findViewById(R.id.mealTitleText)
        val meta: TextView = view.findViewById(R.id.mealMetaText)
        val desc: TextView = view.findViewById(R.id.mealDescText)
        val actionBtn: MaterialButton = view.findViewById(R.id.mealActionButton)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_meal_discovery, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val meal = items[position]
        holder.title.text = meal.strMeal
        val metaParts = listOfNotNull(
            meal.strCategory?.takeIf { it.isNotBlank() },
            meal.strArea?.takeIf { it.isNotBlank() }
        )
        holder.meta.text = if (metaParts.isEmpty()) "Global dish" else metaParts.joinToString(" • ")
        holder.desc.text = MealMapper.shortDescription(meal, maxLength = 95)

        val fallbackRes = CategoryVisuals.photoRes(
            CategoryVisuals.keyForCategory(MealMapper.mapCategory(meal.strCategory))
        )
        holder.thumb.load(meal.strMealThumb) {
            crossfade(true)
            placeholder(fallbackRes)
            error(fallbackRes)
        }

        holder.actionBtn.setText(
            if (isAdminMode) R.string.action_import_to_menu else R.string.action_view_recipe
        )
        holder.actionBtn.setOnClickListener { onPrimaryAction(meal) }
        holder.itemView.setOnClickListener { onCardClick(meal) }
    }

    override fun getItemCount(): Int = items.size

    fun submitList(newItems: List<MealDto>) {
        items = newItems
        notifyDataSetChanged()
    }
}
