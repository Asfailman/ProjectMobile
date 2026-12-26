package com.example.projectmobile.network

import com.example.projectmobile.CategoryVisuals

object MealMapper {

    fun mapCategory(apiCategory: String?): String {
        val raw = apiCategory?.trim()?.lowercase().orEmpty()
        return when {
            raw.contains("chicken") -> CategoryVisuals.CHICKEN
            raw.contains("burger") || raw.contains("beef") || raw.contains("lamb") -> CategoryVisuals.BURGERS
            raw.contains("side") || raw.contains("starter") || raw.contains("vegetarian") -> CategoryVisuals.SIDES
            raw.contains("drink") || raw.contains("beverage") -> CategoryVisuals.DRINKS
            else -> CategoryVisuals.COMBOS
        }
    }

    fun shortDescription(meal: MealDto, maxLength: Int = 110): String {
        val meta = listOfNotNull(
            meal.strArea?.takeIf { it.isNotBlank() },
            meal.strCategory?.takeIf { it.isNotBlank() }
        ).joinToString(" • ")

        val rawInstructions = meal.strInstructions
            ?.replace(Regex("\\s+"), " ")
            ?.trim()
            .orEmpty()

        val base = when {
            meta.isNotEmpty() && rawInstructions.isNotEmpty() -> "$meta. $rawInstructions"
            meta.isNotEmpty() -> meta
            rawInstructions.isNotEmpty() -> rawInstructions
            else -> "Imported from TheMealDB"
        }

        return if (base.length <= maxLength) base else base.take(maxLength - 3).trimEnd() + "..."
    }

    fun sanitizeQuery(raw: String): String {
        val cleaned = raw.trim()
        return if (cleaned.isEmpty()) "chicken" else cleaned
    }
}
