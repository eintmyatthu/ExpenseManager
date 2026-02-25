package com.example.expensemanager.ui.xml

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import com.example.expensemanager.databinding.BottomSheetHomeFiltersBinding
import com.example.expensemanager.databinding.FragmentAnalysisBinding
import com.example.expensemanager.model.AccountDto
import com.example.expensemanager.model.CategoryDto
import com.example.expensemanager.model.TransactionDto
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.chip.Chip
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

class AnalysisFragment : Fragment() {
    private var _binding: FragmentAnalysisBinding? = null
    private val binding get() = _binding!!

    private lateinit var repository: com.example.expensemanager.data.ExpenseRepository

    private var selectedMonth: YearMonth = YearMonth.now()
    private var filterType: String? = null
    private var filterAccountId: Long? = null
    private var filterCategory: String? = null

    private var accounts: List<AccountDto> = emptyList()
    private var categories: List<CategoryDto> = emptyList()

    private val monthFormatter = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault())

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentAnalysisBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        repository = com.example.expensemanager.data.ExpenseRepository.getInstance(requireContext())

        binding.analysisPrevMonth.setOnClickListener {
            selectedMonth = selectedMonth.minusMonths(1)
            loadAnalysis()
        }
        binding.analysisNextMonth.setOnClickListener {
            selectedMonth = selectedMonth.plusMonths(1)
            loadAnalysis()
        }
        binding.analysisFilterButton.setOnClickListener { showFilters() }

        preloadFilterData()
        loadAnalysis()
    }

    private fun preloadFilterData() {
        repository.getAccounts { result ->
            activity?.runOnUiThread {
                result.onSuccess { accounts = it }
            }
        }
        repository.getCategories(null) { result ->
            activity?.runOnUiThread {
                result.onSuccess { categories = it }
            }
        }
    }

    private fun loadAnalysis() {
        val month = selectedMonth.toString()
        val currency = repository.session().getPreferredCurrency()
        binding.analysisMonth.text = selectedMonth.format(monthFormatter)

        repository.getTransactions(
            month = month,
            type = filterType,
            accountId = filterAccountId,
            category = null,
            query = null,
        ) { result ->
            activity?.runOnUiThread {
                val tx = result.getOrDefault(emptyList())
                val filtered = if (filterCategory.isNullOrBlank()) tx else tx.filter { it.category == filterCategory }
                bindMetrics(filtered, currency)
                renderSelectedFilters()
            }
        }
    }

    private fun bindMetrics(transactions: List<TransactionDto>, currency: String) {
        val income = transactions.filter { it.type == "INCOME" }.sumOf { it.amount }
        val expense = transactions.filter { it.type == "EXPENSE" }.sumOf { it.amount }
        val total = income - expense

        binding.analysisIncome.text = money(income, currency)
        binding.analysisExpense.text = money(expense, currency)
        binding.analysisTotal.text = money(total, currency)

        val txByDate = transactions.mapNotNull { tx ->
            runCatching { LocalDate.parse(tx.date) }.getOrNull()?.let { date -> date to tx }
        }

        val latestDate = txByDate.maxByOrNull { it.first }?.first
        val dayRows = if (latestDate == null) {
            emptyList()
        } else {
            txByDate.filter { (date, _) -> date == latestDate }.map { it.second }
        }

        val dayIncomeValue = dayRows.filter { it.type == "INCOME" }.sumOf { it.amount }
        val dayExpenseValue = dayRows.filter { it.type == "EXPENSE" }.sumOf { it.amount }

        val weekRows = if (latestDate == null) {
            emptyList()
        } else {
            val weekStart = latestDate.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            val weekEnd = weekStart.plusDays(6)
            txByDate
                .filter { (date, _) -> !date.isBefore(weekStart) && !date.isAfter(weekEnd) }
                .map { it.second }
        }

        val weekIncomeValue = weekRows.filter { it.type == "INCOME" }.sumOf { it.amount }
        val weekExpenseValue = weekRows.filter { it.type == "EXPENSE" }.sumOf { it.amount }

        binding.dayIncome.text = money(dayIncomeValue, currency)
        binding.dayExpense.text = money(dayExpenseValue, currency)
        binding.weekIncome.text = money(weekIncomeValue, currency)
        binding.weekExpense.text = money(weekExpenseValue, currency)
        binding.monthIncome.text = money(income, currency)
        binding.monthExpense.text = money(expense, currency)
        binding.analysisBarChart.setGroups(
            listOf(
                AnalysisBarChartView.Group("Day", dayIncomeValue, dayExpenseValue),
                AnalysisBarChartView.Group("Week", weekIncomeValue, weekExpenseValue),
                AnalysisBarChartView.Group("Month", income, expense),
            ),
        )

        val showEmpty = transactions.isEmpty() || (income == 0.0 && expense == 0.0)
        binding.analysisEmptyImage.visibility = if (showEmpty) View.VISIBLE else View.GONE
        binding.analysisEmptyText.visibility = if (showEmpty) View.VISIBLE else View.GONE
    }

    private fun renderSelectedFilters() {
        val chips = mutableListOf<Pair<String, () -> Unit>>()
        if (!filterType.isNullOrBlank()) chips += (filterType!!.replaceFirstChar { it.uppercase() } to {
            filterType = null
            loadAnalysis()
        })

        if (filterAccountId != null) {
            val name = accounts.firstOrNull { it.id == filterAccountId }?.name ?: "Account"
            chips += (name to {
                filterAccountId = null
                loadAnalysis()
            })
        }

        if (!filterCategory.isNullOrBlank()) {
            chips += (filterCategory!! to {
                filterCategory = null
                loadAnalysis()
            })
        }

        binding.analysisSelectedFilters.removeAllViews()
        chips.forEach { (label, onClear) ->
            val chip = Chip(requireContext()).apply {
                text = label
                isCloseIconVisible = true
                setOnCloseIconClickListener { onClear() }
            }
            binding.analysisSelectedFilters.addView(chip)
        }

        binding.analysisSelectedFilters.visibility = if (chips.isEmpty()) View.GONE else View.VISIBLE
        binding.analysisFilterBadge.visibility = if (chips.isEmpty()) View.GONE else View.VISIBLE
        binding.analysisFilterBadge.text = chips.size.toString()
    }

    private fun showFilters() {
        val dialog = BottomSheetDialog(requireContext())
        val sheetBinding = BottomSheetHomeFiltersBinding.inflate(layoutInflater)
        dialog.setContentView(sheetBinding.root)

        sheetBinding.filterTypeGroup.removeAllViews()
        listOf("Income" to "INCOME", "Expense" to "EXPENSE", "Transfer" to "TRANSFER").forEach { (label, value) ->
            val chip = Chip(requireContext()).apply {
                text = label
                isCheckable = true
                isChecked = filterType == value
                setOnClickListener { filterType = value }
            }
            sheetBinding.filterTypeGroup.addView(chip)
        }

        sheetBinding.filterAccountGroup.removeAllViews()
        accounts.forEach { account ->
            val chip = Chip(requireContext()).apply {
                text = account.name
                isCheckable = true
                isChecked = filterAccountId == account.id
                setOnClickListener { filterAccountId = account.id }
            }
            sheetBinding.filterAccountGroup.addView(chip)
        }

        sheetBinding.filterCategoryGroup.removeAllViews()
        sheetBinding.filterCategoryGroup.isSingleSelection = true
        categories.forEach { category ->
            val chip = Chip(requireContext()).apply {
                text = category.name
                isCheckable = true
                isChecked = filterCategory == category.name
                setOnClickListener { filterCategory = category.name }
            }
            sheetBinding.filterCategoryGroup.addView(chip)
        }

        sheetBinding.filterClear.setOnClickListener {
            filterType = null
            filterAccountId = null
            filterCategory = null
            dialog.dismiss()
            loadAnalysis()
        }

        sheetBinding.filterApply.setOnClickListener {
            dialog.dismiss()
            loadAnalysis()
        }

        dialog.show()
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }
}
