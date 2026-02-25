package com.example.expensemanager.ui.xml

import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.expensemanager.data.ExpenseRepository
import com.example.expensemanager.databinding.BottomSheetHomeFiltersBinding
import com.example.expensemanager.databinding.FragmentTransactionsBinding
import com.example.expensemanager.model.AccountDto
import com.example.expensemanager.model.CategoryDto
import com.example.expensemanager.model.TransactionDto
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.chip.Chip
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

class TransactionsFragment : Fragment() {
    private var _binding: FragmentTransactionsBinding? = null
    private val binding get() = _binding!!

    private lateinit var repository: ExpenseRepository
    private lateinit var adapter: TransactionListAdapter

    private var selectedMonth: YearMonth = YearMonth.now()
    private var filterType: String? = null
    private var filterAccountId: Long? = null
    private var filterCategory: String? = null

    private var accounts: List<AccountDto> = emptyList()
    private var categories: List<CategoryDto> = emptyList()

    private val monthFormatter = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault())

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentTransactionsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        repository = ExpenseRepository.getInstance(requireContext())

        val currency = repository.session().getPreferredCurrency()
        adapter = TransactionListAdapter(
            currency = currency,
            onClick = { openEditor(it) },
            onDelete = { confirmDeleteTransaction(it) },
        )
        binding.transactionsList.layoutManager = LinearLayoutManager(requireContext())
        binding.transactionsList.adapter = adapter

        binding.transactionsPrevMonth.setOnClickListener {
            selectedMonth = selectedMonth.minusMonths(1)
            loadTransactions()
        }
        binding.transactionsNextMonth.setOnClickListener {
            selectedMonth = selectedMonth.plusMonths(1)
            loadTransactions()
        }
        binding.transactionsFilterButton.setOnClickListener { showFilters() }
        binding.addTransactionFab.setOnClickListener { openEditor(null) }

        preloadFilterData()
        loadTransactions()
    }

    override fun onResume() {
        super.onResume()
        loadTransactions()
    }

    private fun preloadFilterData() {
        repository.getAccounts { result ->
            activity?.runOnUiThread {
                result.onSuccess { accounts = it }
            }
        }
        repository.getCategories(null) { result ->
            activity?.runOnUiThread {
                result.onSuccess {
                    categories = it
                    adapter.updateCategoryVisuals(categories.associate { c -> c.name to (c.color to c.icon) })
                }
            }
        }
    }

    private fun loadTransactions() {
        val month = selectedMonth.toString()
        binding.transactionsMonth.text = selectedMonth.format(monthFormatter)

        repository.getTransactions(month = month, type = filterType, accountId = filterAccountId, category = null, query = null) { result ->
            activity?.runOnUiThread {
                val items = result.getOrDefault(emptyList())
                val filtered = if (filterCategory.isNullOrBlank()) items else items.filter { it.category == filterCategory }
                adapter.submit(filtered)

                val empty = filtered.isEmpty()
                binding.transactionsEmptyContainer.visibility = if (empty) View.VISIBLE else View.GONE
                binding.transactionsList.visibility = if (empty) View.GONE else View.VISIBLE
                renderSelectedFilters()
            }
        }
    }

    private fun openEditor(tx: TransactionDto?) {
        val intent = Intent(requireContext(), TransactionEditorActivity::class.java)
        if (tx != null) {
            intent.putExtra("id", tx.id)
            intent.putExtra("type", tx.type)
            intent.putExtra("amount", tx.amount)
            intent.putExtra("category", tx.category)
            intent.putExtra("date", tx.date)
            intent.putExtra("time", tx.time ?: "")
            intent.putExtra("note", tx.note ?: "")
            intent.putExtra("accountId", tx.accountId ?: -1L)
            intent.putExtra("toAccountId", tx.toAccountId ?: -1L)
        }
        startActivity(intent)
    }

    private fun confirmDeleteTransaction(tx: TransactionDto) {
        AlertDialog.Builder(requireContext())
            .setTitle("Delete transaction")
            .setMessage("Delete ${tx.category} ${money(tx.amount, repository.session().getPreferredCurrency())}?")
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Delete") { _, _ ->
                repository.deleteTransaction(tx.id) { result ->
                    activity?.runOnUiThread {
                        result.onSuccess {
                            Toast.makeText(requireContext(), "Transaction deleted", Toast.LENGTH_SHORT).show()
                            loadTransactions()
                        }.onFailure {
                            Toast.makeText(requireContext(), "Delete failed: ${it.message}", Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            }
            .show()
    }

    private fun renderSelectedFilters() {
        val chips = mutableListOf<Pair<String, () -> Unit>>()
        if (!filterType.isNullOrBlank()) chips += (filterType!!.replaceFirstChar { it.uppercase() } to {
            filterType = null
            loadTransactions()
        })

        if (filterAccountId != null) {
            val name = accounts.firstOrNull { it.id == filterAccountId }?.name ?: "Account"
            chips += (name to {
                filterAccountId = null
                loadTransactions()
            })
        }

        if (!filterCategory.isNullOrBlank()) {
            chips += (filterCategory!! to {
                filterCategory = null
                loadTransactions()
            })
        }

        binding.transactionsSelectedFilters.removeAllViews()
        chips.forEach { (label, onClear) ->
            val category = categories.firstOrNull { it.name == label }
            val chip = Chip(requireContext()).apply {
                text = label
                isCloseIconVisible = true
                category?.let {
                    chipIcon = resources.getDrawable(iconResForKey(it.icon), null)
                    isChipIconVisible = true
                }
                setOnCloseIconClickListener { onClear() }
            }
            binding.transactionsSelectedFilters.addView(chip)
        }

        binding.transactionsSelectedFilters.visibility = if (chips.isEmpty()) View.GONE else View.VISIBLE
        binding.transactionsFilterBadge.visibility = if (chips.isEmpty()) View.GONE else View.VISIBLE
        binding.transactionsFilterBadge.text = chips.size.toString()
    }

    private fun showFilters() {
        val dialog = BottomSheetDialog(requireContext())
        val sheetBinding = BottomSheetHomeFiltersBinding.inflate(layoutInflater)
        dialog.setContentView(sheetBinding.root)

        var tempType: String? = filterType
        var tempAccountId: Long? = filterAccountId
        var tempCategory: String? = filterCategory

        sheetBinding.filterTypeGroup.removeAllViews()
        listOf("Income" to "INCOME", "Expense" to "EXPENSE", "Transfer" to "TRANSFER").forEach { (label, value) ->
            val chip = Chip(requireContext()).apply {
                text = label
                isCheckable = true
                isChecked = tempType == value
                setOnClickListener { tempType = value }
            }
            sheetBinding.filterTypeGroup.addView(chip)
        }

        sheetBinding.filterAccountGroup.removeAllViews()
        accounts.forEach { account ->
            val chip = Chip(requireContext()).apply {
                text = account.name
                isCheckable = true
                isChecked = tempAccountId == account.id
                setOnClickListener { tempAccountId = account.id }
            }
            sheetBinding.filterAccountGroup.addView(chip)
        }

        sheetBinding.filterCategoryGroup.removeAllViews()
        sheetBinding.filterCategoryGroup.isSingleSelection = true
        categories.forEach { category ->
            val chip = Chip(requireContext()).apply {
                text = category.name
                chipIcon = resources.getDrawable(iconResForKey(category.icon), null)
                isChipIconVisible = true
                isCheckable = true
                isChecked = tempCategory == category.name
                setOnClickListener { tempCategory = category.name }
            }
            sheetBinding.filterCategoryGroup.addView(chip)
        }

        sheetBinding.filterClear.setOnClickListener {
            filterType = null
            filterAccountId = null
            filterCategory = null
            dialog.dismiss()
            loadTransactions()
        }

        sheetBinding.filterApply.setOnClickListener {
            filterType = tempType
            filterAccountId = tempAccountId
            filterCategory = tempCategory
            dialog.dismiss()
            loadTransactions()
        }

        dialog.show()
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }
}
