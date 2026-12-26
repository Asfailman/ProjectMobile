package com.example.projectmobile

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import com.example.projectmobile.data.MenuItemEntity
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import com.google.android.material.textfield.TextInputEditText

class ItemDetailBottomSheet(
    private val product: MenuItemEntity,
    private val onConfirmAdd: (
        quantity: Int,
        mealType: String,
        drinkChoice: String,
        spiceLevel: String,
        notes: String,
        unitPrice: Double
    ) -> Unit
) : BottomSheetDialogFragment() {

    private var quantity = 1
    private var selectedMealType = "Ala Carte"
    private var selectedDrink = CategoryVisuals.DRINK_CHOICES.first()
    private var selectedSpice = CategoryVisuals.SPICE_LEVELS.first()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View = inflater.inflate(R.layout.bottom_sheet_item_detail, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val foodImage = view.findViewById<ImageView>(R.id.sheetFoodImage)
        val categoryText = view.findViewById<TextView>(R.id.sheetCategoryText)
        val titleText = view.findViewById<TextView>(R.id.sheetTitleText)
        val descText = view.findViewById<TextView>(R.id.sheetDescText)
        val mealTypeSection = view.findViewById<View>(R.id.mealTypeSection)
        val mealTypeChips = view.findViewById<ChipGroup>(R.id.mealTypeChips)
        val drinkSection = view.findViewById<View>(R.id.drinkChoiceSection)
        val drinkChips = view.findViewById<ChipGroup>(R.id.drinkChoiceChips)
        val spiceSection = view.findViewById<View>(R.id.spiceSection)
        val spiceChips = view.findViewById<ChipGroup>(R.id.spiceChips)
        val notesInput = view.findViewById<TextInputEditText>(R.id.sheetNotesInput)
        val qtyText = view.findViewById<TextView>(R.id.sheetQtyText)
        val decreaseBtn = view.findViewById<ImageButton>(R.id.sheetDecreaseBtn)
        val increaseBtn = view.findViewById<ImageButton>(R.id.sheetIncreaseBtn)
        val addBtn = view.findViewById<Button>(R.id.sheetAddToCartBtn)

        foodImage.setImageResource(CategoryVisuals.photoRes(product.imageKey))
        categoryText.text = product.category
        titleText.text = product.title
        descText.text = product.description

        val supportsComboUpgrade =
            product.category == CategoryVisuals.BURGERS || product.category == CategoryVisuals.CHICKEN
        val isAlreadyCombo = product.category == CategoryVisuals.COMBOS
        val supportsSpice =
            product.category == CategoryVisuals.BURGERS ||
                product.category == CategoryVisuals.CHICKEN ||
                product.category == CategoryVisuals.COMBOS

        mealTypeSection.visibility = if (supportsComboUpgrade) View.VISIBLE else View.GONE
        drinkSection.visibility = if (isAlreadyCombo) View.VISIBLE else View.GONE
        spiceSection.visibility = if (supportsSpice) View.VISIBLE else View.GONE

        fun currentUnitPrice(): Double {
            return if (supportsComboUpgrade && selectedMealType == "Combo Meal") {
                product.price + CategoryVisuals.COMBO_UPCHARGE_RM
            } else {
                product.price
            }
        }

        fun refreshPriceButton() {
            qtyText.text = quantity.toString()
            val total = currentUnitPrice() * quantity
            addBtn.text = "Add • ${FormatUtils.formatPrice(total)}"
        }

        // Populate drinks
        CategoryVisuals.DRINK_CHOICES.forEachIndexed { idx, drink ->
            val chip = Chip(requireContext()).apply {
                id = View.generateViewId()
                text = drink
                isCheckable = true
                isChecked = idx == 0
            }
            drinkChips.addView(chip)
        }
        drinkChips.setOnCheckedStateChangeListener { group, checkedIds ->
            val id = checkedIds.firstOrNull() ?: return@setOnCheckedStateChangeListener
            selectedDrink = group.findViewById<Chip>(id)?.text?.toString() ?: selectedDrink
        }

        // Populate spice
        CategoryVisuals.SPICE_LEVELS.forEachIndexed { idx, spice ->
            val chip = Chip(requireContext()).apply {
                id = View.generateViewId()
                text = spice
                isCheckable = true
                isChecked = idx == 0
            }
            spiceChips.addView(chip)
        }
        spiceChips.setOnCheckedStateChangeListener { group, checkedIds ->
            val id = checkedIds.firstOrNull() ?: return@setOnCheckedStateChangeListener
            selectedSpice = group.findViewById<Chip>(id)?.text?.toString() ?: selectedSpice
        }

        mealTypeChips.setOnCheckedStateChangeListener { _, checkedIds ->
            val isCombo = checkedIds.contains(R.id.chipComboMeal)
            selectedMealType = if (isCombo) "Combo Meal" else "Ala Carte"
            drinkSection.visibility = if (isCombo || isAlreadyCombo) View.VISIBLE else View.GONE
            refreshPriceButton()
        }

        decreaseBtn.setOnClickListener {
            if (quantity > 1) {
                quantity--
                refreshPriceButton()
            }
        }
        increaseBtn.setOnClickListener {
            quantity++
            refreshPriceButton()
        }

        addBtn.setOnClickListener {
            val finalDrink = if (isAlreadyCombo || selectedMealType == "Combo Meal") selectedDrink else ""
            val finalSpice = if (supportsSpice) selectedSpice else "Original"
            val notes = notesInput.text?.toString()?.trim().orEmpty()
            onConfirmAdd(quantity, selectedMealType, finalDrink, finalSpice, notes, currentUnitPrice())
            dismiss()
        }

        refreshPriceButton()
    }
}
