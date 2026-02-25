package com.example.expensemanager.ui.xml

import android.graphics.Color
import android.graphics.PorterDuff
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.GridLayoutManager
import com.example.expensemanager.data.ExpenseRepository
import com.example.expensemanager.databinding.ActivityCreateCategoryBinding
import com.example.expensemanager.databinding.BottomSheetColorPickerBinding
import com.example.expensemanager.databinding.BottomSheetIconPickerBinding
import com.example.expensemanager.model.CreateCategoryRequest
import com.example.expensemanager.model.UpdateCategoryRequest
import com.google.android.material.bottomsheet.BottomSheetDialog

class CreateCategoryActivity : AppCompatActivity() {
    private lateinit var binding: ActivityCreateCategoryBinding
    private lateinit var repository: ExpenseRepository

    private var categoryId: Long? = null
    private var kind: String = "EXPENSE"
    private var selectedColor: String = "#4CAF50"
    private var selectedIcon: String = "wallet"

    private val iconKeys = availableIconKeys()

    private val colorPalette = listOf(
        "#F44336", "#E53935", "#D32F2F", "#C62828", "#E91E63",
        "#D81B60", "#C2185B", "#AD1457", "#9C27B0", "#8E24AA",
        "#7B1FA2", "#6A1B9A", "#673AB7", "#5E35B1", "#512DA8",
        "#3F51B5", "#3949AB", "#303F9F", "#1E88E5", "#1976D2",
        "#1565C0", "#0D47A1", "#009688", "#26A69A", "#2E7D32",
        "#388E3C", "#43A047", "#4CAF50", "#66BB6A", "#7CB342",
        "#9CCC65", "#689F38", "#558B2F", "#33691E", "#F9A825",
        "#F57C00", "#EF6C00", "#E65100", "#FF5722", "#F4511E",
        "#E64A19", "#D84315", "#795548", "#6D4C41", "#5D4037",
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityCreateCategoryBinding.inflate(layoutInflater)
        setContentView(binding.root)

        repository = ExpenseRepository.getInstance(applicationContext)
        categoryId = intent.getLongExtra("id", -1L).takeIf { it > 0L }
        kind = intent.getStringExtra("kind") ?: "EXPENSE"
        selectedColor = intent.getStringExtra("color") ?: selectedColor
        selectedIcon = intent.getStringExtra("icon") ?: selectedIcon

        binding.createCategoryBack.setOnClickListener { finish() }
        binding.createCategorySave.setOnClickListener { saveCategory() }

        if (categoryId != null) {
            binding.createCategoryTitle.text = "Edit Category"
            binding.createCategoryName.setText(intent.getStringExtra("name").orEmpty())
        }

        when (kind) {
            "INCOME" -> binding.categoryTypeIncome.isChecked = true
            else -> binding.categoryTypeExpense.isChecked = true
        }

        binding.categoryTypeToggle.addOnButtonCheckedListener { _, checkedId, isChecked ->
            if (!isChecked) return@addOnButtonCheckedListener
            kind = if (checkedId == binding.categoryTypeIncome.id) "INCOME" else "EXPENSE"
        }

        binding.pickColor.setOnClickListener { openColorPicker() }
        binding.pickIcon.setOnClickListener { openIconPicker() }
        renderAppearance()
    }

    private fun renderAppearance() {
        val c = runCatching { Color.parseColor(selectedColor) }.getOrDefault(Color.parseColor("#4CAF50"))
        val colorBg = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(c)
        }
        binding.pickedColorPreview.background = colorBg
        binding.pickedIconPreview.setImageResource(iconResForKey(selectedIcon))
        binding.pickedIconPreview.setColorFilter(c, PorterDuff.Mode.SRC_IN)
    }

    private fun openIconPicker() {
        val dialog = BottomSheetDialog(this)
        val sheet = BottomSheetIconPickerBinding.inflate(layoutInflater)
        dialog.setContentView(sheet.root)

        sheet.iconGrid.layoutManager = GridLayoutManager(this, 5)
        sheet.iconGrid.adapter = IconChoiceAdapter(iconKeys) {
            selectedIcon = it
            renderAppearance()
            dialog.dismiss()
        }
        dialog.show()
    }

    private fun openColorPicker() {
        val dialog = BottomSheetDialog(this)
        val sheet = BottomSheetColorPickerBinding.inflate(layoutInflater)
        dialog.setContentView(sheet.root)

        sheet.colorGrid.layoutManager = GridLayoutManager(this, 5)
        sheet.colorGrid.adapter = ColorChoiceAdapter(colorPalette) {
            selectedColor = it
            renderAppearance()
            dialog.dismiss()
        }
        dialog.show()
    }

    private fun saveCategory() {
        val name = binding.createCategoryName.text?.toString()?.trim().orEmpty()
        if (name.isBlank()) {
            toast("Category name is required")
            return
        }

        val editingId = categoryId
        if (editingId != null) {
            repository.updateCategory(
                editingId,
                UpdateCategoryRequest(
                    name = name,
                    kind = kind,
                    color = selectedColor,
                    icon = selectedIcon,
                ),
            ) { result ->
                runOnUiThread {
                    result.onSuccess {
                        toast("Category updated")
                        setResult(RESULT_OK)
                        finish()
                    }.onFailure {
                        toast("Update category failed: ${it.message}")
                    }
                }
            }
        } else {
            repository.createCategory(
                CreateCategoryRequest(
                    name = name,
                    kind = kind,
                    color = selectedColor,
                    icon = selectedIcon,
                ),
            ) { result ->
                runOnUiThread {
                    result.onSuccess {
                        toast("Category created")
                        setResult(RESULT_OK)
                        finish()
                    }.onFailure {
                        toast("Create category failed: ${it.message}")
                    }
                }
            }
        }
    }

    private fun toast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }
}
