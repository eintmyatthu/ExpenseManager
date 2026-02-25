package com.example.expensemanager.ui.xml

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.graphics.Color
import android.os.Bundle
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.expensemanager.data.ExpenseRepository
import com.example.expensemanager.databinding.ActivityTransactionEditorBinding
import com.example.expensemanager.databinding.BottomSheetSelectionBinding
import com.example.expensemanager.model.AccountDto
import com.example.expensemanager.model.CategoryDto
import com.example.expensemanager.model.CreateAccountRequest
import com.example.expensemanager.model.CreateCategoryRequest
import com.example.expensemanager.model.CreateTransactionRequest
import com.google.android.material.bottomsheet.BottomSheetDialog
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

class TransactionEditorActivity : AppCompatActivity() {
    private lateinit var binding: ActivityTransactionEditorBinding
    private lateinit var repository: ExpenseRepository

    private var editingId: Long? = null
    private var type: String = "EXPENSE"
    private var selectedDate: LocalDate = LocalDate.now()
    private var selectedTime: LocalTime = LocalTime.now().withSecond(0).withNano(0)

    private var categories: List<CategoryDto> = emptyList()
    private var accounts: List<AccountDto> = emptyList()

    private var selectedCategory: CategoryDto? = null
    private var selectedAccountId: Long? = null
    private var selectedFromAccountId: Long? = null
    private var selectedToAccountId: Long? = null

    private val serverDateFmt = DateTimeFormatter.ISO_DATE
    private val uiDateFmt = DateTimeFormatter.ofPattern("dd/MM/yyyy")
    private val timeFmt = DateTimeFormatter.ofPattern("HH:mm")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityTransactionEditorBinding.inflate(layoutInflater)
        setContentView(binding.root)
        repository = ExpenseRepository.getInstance(applicationContext)

        bindInitialFromIntent()
        setupActions()
        loadSources()
        applyTypeUi()
        refreshUiValues()
    }

    private fun bindInitialFromIntent() {
        val id = intent.getLongExtra("id", -1L)
        editingId = if (id > 0) id else null
        type = intent.getStringExtra("type") ?: "EXPENSE"
        binding.inputAmount.setText(intent.getDoubleExtra("amount", 0.0).toString())
        binding.inputNote.setText(intent.getStringExtra("note").orEmpty())

        intent.getStringExtra("date")?.let {
            runCatching { selectedDate = LocalDate.parse(it, serverDateFmt) }
        }
        intent.getStringExtra("time")?.takeIf { it.isNotBlank() }?.let {
            runCatching { selectedTime = LocalTime.parse(it, timeFmt) }
        }

        selectedAccountId = intent.getLongExtra("accountId", -1L).takeIf { it > 0 }
        selectedFromAccountId = selectedAccountId
        selectedToAccountId = intent.getLongExtra("toAccountId", -1L).takeIf { it > 0 }
    }

    private fun setupActions() {
        binding.editorBack.setOnClickListener { finish() }

        binding.typeToggle.addOnButtonCheckedListener { _, checkedId, isChecked ->
            if (!isChecked) return@addOnButtonCheckedListener
            type = when (checkedId) {
                binding.typeIncome.id -> "INCOME"
                binding.typeTransfer.id -> "TRANSFER"
                else -> "EXPENSE"
            }
            applyTypeUi()
        }

        when (type) {
            "INCOME" -> binding.typeIncome.isChecked = true
            "TRANSFER" -> binding.typeTransfer.isChecked = true
            else -> binding.typeExpense.isChecked = true
        }

        binding.inputDate.setOnClickListener { openDatePicker() }
        binding.inputTime.setOnClickListener { openTimePicker() }

        binding.selectCategory.setOnClickListener { openCategorySheet() }
        binding.selectAccount.setOnClickListener { openAccountSheet(forTransferFrom = false, forTransferTo = false) }
        binding.selectFromAccount.setOnClickListener { openAccountSheet(forTransferFrom = true, forTransferTo = false) }
        binding.selectToAccount.setOnClickListener { openAccountSheet(forTransferFrom = false, forTransferTo = true) }

        binding.saveFab.setOnClickListener { saveTransaction() }
    }

    private fun loadSources() {
        repository.getAccounts { result ->
            runOnUiThread {
                result.onSuccess { list ->
                    accounts = list
                    if (selectedAccountId == null) selectedAccountId = accounts.firstOrNull()?.id
                    if (selectedFromAccountId == null) selectedFromAccountId = accounts.firstOrNull()?.id
                    if (selectedToAccountId == null) selectedToAccountId = accounts.firstOrNull()?.id
                    refreshUiValues()
                }
            }
        }
        loadCategoriesByType()
    }

    private fun loadCategoriesByType() {
        val kind = if (type == "INCOME") "INCOME" else "EXPENSE"
        repository.getCategories(kind) { result ->
            runOnUiThread {
                categories = result.getOrDefault(emptyList()).ifEmpty {
                    if (kind == "INCOME") listOf(CategoryDto(-1, "Salary", "INCOME")) else emptyList()
                }

                val fromIntentCategory = intent.getStringExtra("category")
                if (selectedCategory == null && !fromIntentCategory.isNullOrBlank()) {
                    selectedCategory = categories.firstOrNull { it.name == fromIntentCategory }
                }
                if (selectedCategory == null) selectedCategory = categories.firstOrNull()
                refreshUiValues()
            }
        }
    }

    private fun applyTypeUi() {
        val color = when (type) {
            "INCOME" -> "#2563EB"
            "TRANSFER" -> "#14B8A6"
            else -> "#DC2626"
        }
        val parsed = Color.parseColor(color)
        binding.typeIncome.setTextColor(parsed)
        binding.typeExpense.setTextColor(parsed)
        binding.typeTransfer.setTextColor(parsed)

        val isTransfer = type == "TRANSFER"
        binding.categorySection.isVisible = !isTransfer
        binding.accountSection.isVisible = !isTransfer
        binding.transferSection.isVisible = isTransfer
        loadCategoriesByType()
    }

    private fun refreshUiValues() {
        binding.inputDate.text = selectedDate.format(uiDateFmt)
        binding.inputTime.text = selectedTime.format(timeFmt)

        binding.selectCategory.text = selectedCategory?.name ?: "Select Category"

        val selectedAcc = accounts.firstOrNull { it.id == selectedAccountId }
        binding.selectAccount.text = if (selectedAcc != null) "${selectedAcc.name}    ${money(selectedAcc.currentBalance ?: selectedAcc.openingBalance, selectedAcc.currency)}" else "Select Account"

        val fromAcc = accounts.firstOrNull { it.id == selectedFromAccountId }
        binding.selectFromAccount.text = if (fromAcc != null) "${fromAcc.name}    ${money(fromAcc.currentBalance ?: fromAcc.openingBalance, fromAcc.currency)}" else "From Account"

        val toAcc = accounts.firstOrNull { it.id == selectedToAccountId }
        binding.selectToAccount.text = if (toAcc != null) "${toAcc.name}    ${money(toAcc.currentBalance ?: toAcc.openingBalance, toAcc.currency)}" else "To Account"
    }

    private fun openDatePicker() {
        DatePickerDialog(this, { _, y, m, d ->
            selectedDate = LocalDate.of(y, m + 1, d)
            refreshUiValues()
        }, selectedDate.year, selectedDate.monthValue - 1, selectedDate.dayOfMonth).show()
    }

    private fun openTimePicker() {
        TimePickerDialog(this, { _, hour, minute ->
            selectedTime = LocalTime.of(hour, minute)
            refreshUiValues()
        }, selectedTime.hour, selectedTime.minute, true).show()
    }

    private fun openCategorySheet() {
        val dialog = BottomSheetDialog(this)
        val sheet = BottomSheetSelectionBinding.inflate(layoutInflater)
        dialog.setContentView(sheet.root)
        sheet.selectionTitle.text = "Select Category"
        sheet.selectionList.layoutManager = LinearLayoutManager(this)

        val adapter = SelectionAdapter(
            selectedId = selectedCategory?.id,
            onClick = {
                selectedCategory = categories.firstOrNull { c -> c.id == it.id }
                refreshUiValues()
                dialog.dismiss()
            },
        )
        sheet.selectionList.adapter = adapter
        adapter.submit(
            categories.map {
                SelectionItem(
                    id = it.id,
                    name = it.name,
                    colorHex = it.color,
                    iconKey = it.icon,
                )
            },
            selectedCategory?.id,
        )

        sheet.selectionAddNew.setOnClickListener {
            val input = EditText(this)
            AlertDialog.Builder(this)
                .setTitle("New Category")
                .setView(input)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Save") { _, _ ->
                    val name = input.text.toString().trim()
                    if (name.isBlank()) return@setPositiveButton
                    repository.createCategory(CreateCategoryRequest(name = name, kind = if (type == "INCOME") "INCOME" else "EXPENSE")) { r ->
                        runOnUiThread {
                            r.onSuccess {
                                loadCategoriesByType()
                                dialog.dismiss()
                            }.onFailure { toast("Create category failed") }
                        }
                    }
                }
                .show()
        }

        dialog.show()
    }

    private fun openAccountSheet(forTransferFrom: Boolean, forTransferTo: Boolean) {
        val dialog = BottomSheetDialog(this)
        val sheet = BottomSheetSelectionBinding.inflate(layoutInflater)
        dialog.setContentView(sheet.root)
        sheet.selectionTitle.text = if (forTransferFrom) "Select From Account" else if (forTransferTo) "Select To Account" else "Select Account"
        sheet.selectionList.layoutManager = LinearLayoutManager(this)

        val selectedId = when {
            forTransferFrom -> selectedFromAccountId
            forTransferTo -> selectedToAccountId
            else -> selectedAccountId
        }

        val adapter = SelectionAdapter(
            selectedId = selectedId,
            onClick = {
                when {
                    forTransferFrom -> selectedFromAccountId = it.id
                    forTransferTo -> selectedToAccountId = it.id
                    else -> selectedAccountId = it.id
                }
                refreshUiValues()
                dialog.dismiss()
            },
        )
        sheet.selectionList.adapter = adapter
        adapter.submit(
            accounts.map {
                SelectionItem(
                    id = it.id,
                    name = it.name,
                    subtitle = money(it.currentBalance ?: it.openingBalance, it.currency),
                    colorHex = it.color,
                    iconKey = it.icon,
                )
            },
            selectedId,
        )

        sheet.selectionAddNew.setOnClickListener {
            val input = EditText(this)
            AlertDialog.Builder(this)
                .setTitle("New Account")
                .setView(input)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Save") { _, _ ->
                    val name = input.text.toString().trim()
                    if (name.isBlank()) return@setPositiveButton
                    repository.createAccount(CreateAccountRequest(name = name, type = "CASH", currency = repository.session().getPreferredCurrency(), openingBalance = 0.0)) { r ->
                        runOnUiThread {
                            r.onSuccess {
                                loadSources()
                                dialog.dismiss()
                            }.onFailure { toast("Create account failed") }
                        }
                    }
                }
                .show()
        }

        dialog.show()
    }

    private fun saveTransaction() {
        val amount = binding.inputAmount.text?.toString()?.toDoubleOrNull()
        if (amount == null || amount <= 0.0) {
            toast("Please enter valid amount")
            return
        }

        val request = when (type) {
            "TRANSFER" -> {
                if (selectedFromAccountId == null || selectedToAccountId == null) {
                    toast("Please select from/to accounts")
                    return
                }
                CreateTransactionRequest(
                    amount = amount,
                    type = "TRANSFER",
                    category = null,
                    date = selectedDate.format(serverDateFmt),
                    time = selectedTime.format(timeFmt),
                    note = binding.inputNote.text?.toString().orEmpty(),
                    currency = repository.session().getPreferredCurrency(),
                    fromAccountId = selectedFromAccountId,
                    toAccountId = selectedToAccountId,
                )
            }
            else -> {
                if (selectedCategory == null || selectedAccountId == null) {
                    toast("Please select category and account")
                    return
                }
                CreateTransactionRequest(
                    amount = amount,
                    type = type,
                    category = selectedCategory?.name,
                    date = selectedDate.format(serverDateFmt),
                    time = selectedTime.format(timeFmt),
                    note = binding.inputNote.text?.toString().orEmpty(),
                    currency = repository.session().getPreferredCurrency(),
                    accountId = selectedAccountId,
                )
            }
        }

        val callback: (Result<com.example.expensemanager.model.TransactionDto>) -> Unit = { result ->
            runOnUiThread {
                result.onSuccess {
                    toast("Saved")
                    setResult(RESULT_OK)
                    finish()
                }.onFailure {
                    toast("Save failed: ${it.message}")
                }
            }
        }

        val id = editingId
        if (id != null) repository.updateTransaction(id, request, callback) else repository.createTransaction(request, callback)
    }

    private fun toast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }
}
