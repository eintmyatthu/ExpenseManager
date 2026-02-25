package com.example.expensemanager.ui.xml

import android.graphics.Color
import android.graphics.PorterDuff
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.doAfterTextChanged
import androidx.recyclerview.widget.GridLayoutManager
import com.example.expensemanager.data.ExpenseRepository
import com.example.expensemanager.databinding.ActivityCreateAccountBinding
import com.example.expensemanager.databinding.BottomSheetColorPickerBinding
import com.example.expensemanager.databinding.BottomSheetIconPickerBinding
import com.example.expensemanager.model.CreateAccountRequest
import com.example.expensemanager.model.UpdateAccountRequest
import com.google.android.material.bottomsheet.BottomSheetDialog

class CreateAccountActivity : AppCompatActivity() {
    private lateinit var binding: ActivityCreateAccountBinding
    private lateinit var repository: ExpenseRepository

    private var accountId: Long? = null
    private var selectedType: String = "BANK_ACCOUNT"
    private var nonCreditType: String = "BANK_ACCOUNT"
    private var selectedColor: String = "#4CAF50"
    private var selectedIcon: String = "bank"
    private var selectedCurrency: String = "USD"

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
        binding = ActivityCreateAccountBinding.inflate(layoutInflater)
        setContentView(binding.root)

        repository = ExpenseRepository.getInstance(applicationContext)
        accountId = intent.getLongExtra("id", -1L).takeIf { it > 0 }
        selectedType = (intent.getStringExtra("type") ?: "BANK_ACCOUNT").uppercase()
        selectedColor = intent.getStringExtra("color") ?: "#4CAF50"
        selectedIcon = intent.getStringExtra("icon")
            ?: if (selectedType == "CREDIT_CARD") "card" else "bank"
        selectedCurrency = intent.getStringExtra("currency") ?: repository.session().getPreferredCurrency()

        val openingBalance = intent.getDoubleExtra("openingBalance", 0.0)
        val currentBalance = intent.getDoubleExtra("currentBalance", openingBalance)

        if (accountId != null) {
            binding.createAccountTitle.text = "Edit Account"
            binding.accountNameInput.setText(intent.getStringExtra("name").orEmpty())
        }

        binding.currentBalanceInput.setText("%.2f".format(currentBalance))
        binding.creditLimitInput.setText("%.2f".format(openingBalance))

        if (selectedType == "CREDIT_CARD") {
            binding.accountTypeCredit.isChecked = true
        } else {
            nonCreditType = when (selectedType) {
                "CHECKING", "SAVINGS", "CASH", "BANK_ACCOUNT", "CUSTOM" -> selectedType
                else -> "BANK_ACCOUNT"
            }
            selectedType = nonCreditType
            binding.accountTypeBank.isChecked = true
        }

        binding.createAccountBack.setOnClickListener { finish() }
        binding.pickColor.setOnClickListener { openColorPicker() }
        binding.pickIcon.setOnClickListener { openIconPicker() }
        binding.createAccountSave.setOnClickListener { saveAccount() }

        binding.accountTypeToggle.addOnButtonCheckedListener { _, checkedId, isChecked ->
            if (!isChecked) return@addOnButtonCheckedListener
            selectedType = if (checkedId == binding.accountTypeCredit.id) {
                "CREDIT_CARD"
            } else {
                nonCreditType
            }
            if (selectedIcon.isBlank() || selectedIcon == "bank" || selectedIcon == "card") {
                selectedIcon = if (selectedType == "CREDIT_CARD") "card" else "bank"
            }
            renderTypeState()
            renderAppearance()
            renderAvailableBalance()
        }

        binding.currentBalanceInput.doAfterTextChanged { renderAvailableBalance() }
        binding.creditLimitInput.doAfterTextChanged { renderAvailableBalance() }

        renderTypeState()
        renderAppearance()
        renderAvailableBalance()
    }

    private fun renderTypeState() {
        val isCredit = selectedType == "CREDIT_CARD"
        binding.creditLimitLayout.visibility = if (isCredit) android.view.View.VISIBLE else android.view.View.GONE
    }

    private fun renderAppearance() {
        val c = runCatching { Color.parseColor(selectedColor) }.getOrDefault(Color.parseColor("#4CAF50"))
        val bg = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(c)
        }
        val softBg = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(Color.argb(28, Color.red(c), Color.green(c), Color.blue(c)))
        }
        binding.pickedColorPreview.background = bg
        binding.pickedIconPreviewWrap.background = softBg
        binding.pickedIconPreview.setImageResource(iconResForKey(selectedIcon))
        binding.pickedIconPreview.setColorFilter(c, PorterDuff.Mode.SRC_IN)
    }

    private fun renderAvailableBalance() {
        val current = binding.currentBalanceInput.text?.toString()?.toDoubleOrNull() ?: 0.0
        val limit = binding.creditLimitInput.text?.toString()?.toDoubleOrNull() ?: current
        val available = if (selectedType == "CREDIT_CARD") limit - current else current
        binding.availableBalanceValue.text = money(available, selectedCurrency)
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

    private fun saveAccount() {
        val name = binding.accountNameInput.text?.toString()?.trim().orEmpty()
        if (name.isBlank()) {
            toast("Account name is required")
            return
        }

        val currentBalance = binding.currentBalanceInput.text?.toString()?.toDoubleOrNull() ?: 0.0
        val creditLimit = binding.creditLimitInput.text?.toString()?.toDoubleOrNull()
        val openingBalance = if (selectedType == "CREDIT_CARD") (creditLimit ?: currentBalance) else currentBalance

        val editingId = accountId
        if (editingId != null) {
            repository.updateAccount(
                editingId,
                UpdateAccountRequest(
                    name = name,
                    type = selectedType,
                    currency = selectedCurrency,
                    openingBalance = openingBalance,
                    color = selectedColor,
                    icon = selectedIcon,
                ),
            ) { result ->
                runOnUiThread {
                    result.onSuccess {
                        setResult(RESULT_OK)
                        finish()
                    }.onFailure {
                        toast("Update account failed: ${it.message}")
                    }
                }
            }
        } else {
            repository.createAccount(
                CreateAccountRequest(
                    name = name,
                    type = selectedType,
                    currency = selectedCurrency,
                    openingBalance = openingBalance,
                    color = selectedColor,
                    icon = selectedIcon,
                ),
            ) { result ->
                runOnUiThread {
                    result.onSuccess {
                        setResult(RESULT_OK)
                        finish()
                    }.onFailure {
                        toast("Create account failed: ${it.message}")
                    }
                }
            }
        }
    }

    private fun toast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }
}
