package com.example.expensemanager.ui.xml

import android.app.DatePickerDialog
import android.graphics.Color
import android.graphics.PorterDuff
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.expensemanager.data.ExpenseRepository
import com.example.expensemanager.databinding.BottomSheetBudgetScopeBinding
import com.example.expensemanager.databinding.BottomSheetColorPickerBinding
import com.example.expensemanager.databinding.BottomSheetIconPickerBinding
import com.example.expensemanager.databinding.ActivityCreateBudgetBinding
import com.example.expensemanager.model.AccountDto
import com.example.expensemanager.model.CategoryDto
import com.example.expensemanager.model.UpdateCategoryRequest
import com.example.expensemanager.model.UpsertBudgetRequest
import com.google.android.material.bottomsheet.BottomSheetDialog
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

class CreateBudgetActivity : AppCompatActivity() {
    private lateinit var binding: ActivityCreateBudgetBinding
    private lateinit var repository: ExpenseRepository

    private var month: String = currentMonthKey()
    private var accounts: List<AccountDto> = emptyList()
    private var categories: List<CategoryDto> = emptyList()
    private var selectedAccountId: Long? = null
    private var selectedCategory: String? = null
    private var selectedColor: String = "#4CAF50"
    private var selectedIcon: String = "wallet"
    private val monthFormatter = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault())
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
        binding = ActivityCreateBudgetBinding.inflate(layoutInflater)
        setContentView(binding.root)

        repository = ExpenseRepository.getInstance(applicationContext)
        month = intent.getStringExtra("month") ?: currentMonthKey()

        renderScopeLabels()
        renderMonth()
        binding.createBudgetBack.setOnClickListener { finish() }

        binding.createBudgetPeriodCard.setOnClickListener { chooseMonth() }
        binding.createBudgetMonth.setOnClickListener { chooseMonth() }
        binding.createBudgetAccountRow.setOnClickListener { chooseAccount() }
        binding.createBudgetCategoryRow.setOnClickListener { chooseCategory() }
        binding.createBudgetColorButton.setOnClickListener { openColorPicker() }
        binding.createBudgetIconButton.setOnClickListener { openIconPicker() }
        binding.createBudgetSave.setOnClickListener { saveBudget() }

        loadScopeData()
        renderAppearance()
    }

    private fun loadScopeData() {
        repository.getAccounts { result ->
            runOnUiThread {
                result.onSuccess {
                    accounts = it
                    renderScopeLabels()
                }
            }
        }

        repository.getCategories(null) { result ->
            runOnUiThread {
                result.onSuccess {
                    categories = it
                    renderScopeLabels()
                }
            }
        }
    }

    private fun renderMonth() {
        try {
            val parsed = YearMonth.parse(month)
            binding.createBudgetMonth.text = parsed.format(monthFormatter)
        } catch (_: Exception) {
            binding.createBudgetMonth.text = month
        }
    }

    private fun chooseMonth() {
        val initial = try {
            YearMonth.parse(month)
        } catch (_: Exception) {
            YearMonth.now()
        }
        DatePickerDialog(
            this,
            { _, year, month0, _ ->
                month = YearMonth.of(year, month0 + 1).toString()
                renderMonth()
            },
            initial.year,
            initial.monthValue - 1,
            1
        ).show()
    }

    private fun renderScopeLabels() {
        val selectedAccount = accounts.firstOrNull { it.id == selectedAccountId }
        val selectedCategoryItem = categories.firstOrNull { it.name == selectedCategory }

        binding.createBudgetAccount.text = selectedAccount?.name ?: "Select Account"
        binding.createBudgetAccountCount.text = if (selectedAccount != null) "1" else "All"
        binding.createBudgetCategory.text = selectedCategoryItem?.name ?: "Select Category"
        binding.createBudgetCategoryCount.text = if (selectedCategoryItem != null) "1" else "All"
        if (selectedCategoryItem != null) {
            selectedColor = selectedCategoryItem.color ?: selectedColor
            selectedIcon = selectedCategoryItem.icon ?: selectedIcon
        }
        renderAppearance()
    }

    private fun chooseAccount() {
        if (accounts.isEmpty()) {
            toast("No account available")
            return
        }
        val dialog = BottomSheetDialog(this)
        val sheet = BottomSheetBudgetScopeBinding.inflate(layoutInflater)
        dialog.setContentView(sheet.root)
        sheet.scopeTitle.text = "Select Account"
        sheet.scopeList.layoutManager = LinearLayoutManager(this)

        var tempSelected = selectedAccountId?.toString()
        val currency = repository.session().getPreferredCurrency()
        val adapter = BudgetScopeAdapter(
            onClick = { tempSelected = it.key }
        )
        sheet.scopeList.adapter = adapter
        adapter.submit(
            accounts.map {
                BudgetScopeItem(
                    key = it.id.toString(),
                    name = it.name,
                    amount = money(it.currentBalance ?: it.openingBalance, currency),
                    iconRes = accountTypeIconRes(it.type),
                    iconColor = "#4CAF50",
                )
            },
            tempSelected,
        )

        fun refreshCount() {
            sheet.scopeSelectedCount.text = if (tempSelected == null) "All" else "1 selected"
        }
        refreshCount()

        sheet.scopeClear.setOnClickListener {
            tempSelected = null
            adapter.setSelected(null)
            refreshCount()
        }
        sheet.scopeApply.setOnClickListener {
            selectedAccountId = tempSelected?.toLongOrNull()
            renderScopeLabels()
            dialog.dismiss()
        }
        dialog.show()
    }

    private fun chooseCategory() {
        if (categories.isEmpty()) {
            toast("No category available")
            return
        }
        val dialog = BottomSheetDialog(this)
        val sheet = BottomSheetBudgetScopeBinding.inflate(layoutInflater)
        dialog.setContentView(sheet.root)
        sheet.scopeTitle.text = "Select Category"
        sheet.scopeList.layoutManager = LinearLayoutManager(this)

        var tempSelected = selectedCategory
        val adapter = BudgetScopeAdapter(
            onClick = { tempSelected = it.key }
        )
        sheet.scopeList.adapter = adapter
        adapter.submit(
            categories.mapIndexed { index, category ->
                BudgetScopeItem(
                    key = category.name,
                    name = category.name,
                    iconRes = iconResForKey(category.icon),
                    iconColor = category.color ?: defaultCategoryColor(index),
                )
            },
            tempSelected,
        )

        fun refreshCount() {
            sheet.scopeSelectedCount.text = if (tempSelected.isNullOrBlank()) "All" else "1 selected"
        }
        refreshCount()

        sheet.scopeClear.setOnClickListener {
            tempSelected = null
            adapter.setSelected(null)
            refreshCount()
        }
        sheet.scopeApply.setOnClickListener {
            selectedCategory = tempSelected
            val cat = categories.firstOrNull { it.name == tempSelected }
            if (cat != null) {
                selectedColor = cat.color ?: selectedColor
                selectedIcon = cat.icon ?: selectedIcon
            }
            renderScopeLabels()
            dialog.dismiss()
        }
        dialog.show()
    }

    private fun renderAppearance() {
        val c = runCatching { Color.parseColor(selectedColor) }.getOrDefault(Color.parseColor("#4CAF50"))
        val colorBg = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(c)
        }
        binding.createBudgetColorPreview.background = colorBg
        binding.createBudgetIconPreview.setImageResource(iconResForKey(selectedIcon))
        binding.createBudgetIconPreview.setColorFilter(c, PorterDuff.Mode.SRC_IN)
    }

    private fun openIconPicker() {
        val category = categories.firstOrNull { it.name == selectedCategory }
        if (category == null) {
            toast("Please select category first")
            return
        }
        val dialog = BottomSheetDialog(this)
        val sheet = BottomSheetIconPickerBinding.inflate(layoutInflater)
        dialog.setContentView(sheet.root)
        sheet.iconGrid.layoutManager = androidx.recyclerview.widget.GridLayoutManager(this, 5)
        sheet.iconGrid.adapter = IconChoiceAdapter(iconKeys) { icon ->
            selectedIcon = icon
            renderAppearance()
            repository.updateCategory(category.id, UpdateCategoryRequest(icon = icon)) { result ->
                runOnUiThread {
                    result.onSuccess { updated ->
                        categories = categories.map { if (it.id == updated.id) updated else it }
                        toast("Category icon updated")
                        renderScopeLabels()
                    }.onFailure {
                        toast("Update icon failed: ${it.message}")
                    }
                }
            }
            dialog.dismiss()
        }
        dialog.show()
    }

    private fun openColorPicker() {
        val category = categories.firstOrNull { it.name == selectedCategory }
        if (category == null) {
            toast("Please select category first")
            return
        }
        val dialog = BottomSheetDialog(this)
        val sheet = BottomSheetColorPickerBinding.inflate(layoutInflater)
        dialog.setContentView(sheet.root)
        sheet.colorGrid.layoutManager = androidx.recyclerview.widget.GridLayoutManager(this, 5)
        sheet.colorGrid.adapter = ColorChoiceAdapter(colorPalette) { color ->
            selectedColor = color
            renderAppearance()
            repository.updateCategory(category.id, UpdateCategoryRequest(color = color)) { result ->
                runOnUiThread {
                    result.onSuccess { updated ->
                        categories = categories.map { if (it.id == updated.id) updated else it }
                        toast("Category color updated")
                        renderScopeLabels()
                    }.onFailure {
                        toast("Update color failed: ${it.message}")
                    }
                }
            }
            dialog.dismiss()
        }
        dialog.show()
    }

    private fun saveBudget() {
        val amount = binding.createBudgetAmount.text.toString().toDoubleOrNull()
        if (amount == null || amount <= 0.0) {
            toast("Please enter valid budget amount")
            return
        }

        val fallbackName = binding.createBudgetName.text?.toString()?.trim().orEmpty()
        val categoryToSave = selectedCategory ?: fallbackName.ifBlank { null }

        repository.upsertBudget(
            UpsertBudgetRequest(
                month = month,
                category = categoryToSave,
                accountId = selectedAccountId,
                amountLimit = amount,
            ),
        ) { result ->
            runOnUiThread {
                result.onSuccess {
                    toast("Budget saved")
                    setResult(RESULT_OK)
                    finish()
                }.onFailure {
                    toast("Failed to save budget: ${it.message}")
                }
            }
        }
    }

    private fun accountTypeIconRes(type: String): Int {
        return when (type.uppercase()) {
            "CREDIT_CARD", "CARD", "CARD-XXX" -> com.example.expensemanager.R.drawable.outline_book_2_24
            "BANK_ACCOUNT", "CHECKING", "SAVINGS" -> com.example.expensemanager.R.drawable.business
            else -> com.example.expensemanager.R.drawable.outline_account_balance_wallet_24
        }
    }

    private fun toast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }
}
