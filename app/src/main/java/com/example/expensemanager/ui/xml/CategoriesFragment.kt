package com.example.expensemanager.ui.xml

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.expensemanager.data.ExpenseRepository
import com.example.expensemanager.databinding.FragmentCategoriesBinding

class CategoriesFragment : Fragment() {
    private var _binding: FragmentCategoriesBinding? = null
    private val binding get() = _binding!!

    private lateinit var repository: ExpenseRepository
    private lateinit var categoriesAdapter: HomeCategoryAdapter
    private var categoryVisuals: Map<String, Pair<String?, String?>> = emptyMap()
    private var summaryExpense: Double = 0.0
    private var hasSummaryData: Boolean = false
    private var transactionsExpense: Double = 0.0
    private var hasTransactions: Boolean = false

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentCategoriesBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        repository = ExpenseRepository.getInstance(requireContext())
        categoriesAdapter = HomeCategoryAdapter(repository.session().getPreferredCurrency())
        binding.categoriesList.layoutManager = LinearLayoutManager(requireContext())
        binding.categoriesList.adapter = categoriesAdapter

        binding.categoriesEdit.setOnClickListener { openManage() }
        binding.categoriesAddFab.setOnClickListener {
            startActivity(Intent(requireContext(), CreateCategoryActivity::class.java).putExtra("kind", "EXPENSE"))
        }
        binding.categoriesAddFab.bringToFront()

        loadSummary()
    }

    override fun onResume() {
        super.onResume()
        loadSummary()
    }

    private fun loadSummary() {
        val month = currentMonthKey()
        val currency = repository.session().getPreferredCurrency()

        summaryExpense = 0.0
        hasSummaryData = false
        transactionsExpense = 0.0
        hasTransactions = false

        repository.getSummary(month) { result ->
            activity?.runOnUiThread {
                val summary = result.getOrNull()
                summaryExpense = summary?.expenseTotal ?: 0.0
                val income = summary?.incomeTotal ?: 0.0
                hasSummaryData = (income + summaryExpense) > 0.0
                renderCategorySummary(currency)
            }
        }

        repository.getCategories(null) { categoriesResult ->
            repository.getTransactions(month = month) { result ->
                activity?.runOnUiThread {
                    categoryVisuals = categoriesResult.getOrDefault(emptyList())
                        .associate { it.name to (it.color to it.icon) }
                    categoriesAdapter.updateVisuals(categoryVisuals)

                    val rows = result.getOrDefault(emptyList())
                    hasTransactions = rows.isNotEmpty()
                    val expenseRows = rows.filter { it.type == "EXPENSE" }
                    transactionsExpense = expenseRows.sumOf { it.amount }

                    if (hasTransactions) {
                        renderCategorySummary(currency)
                        renderCategoryRows(expenseRows)
                    } else {
                        // Fallback: show DB data even if current month has no rows.
                        repository.getTransactions(month = null) { allResult ->
                            activity?.runOnUiThread {
                                val allRows = allResult.getOrDefault(emptyList())
                                hasTransactions = allRows.isNotEmpty()
                                val allExpenseRows = allRows.filter { it.type == "EXPENSE" }
                                transactionsExpense = allExpenseRows.sumOf { it.amount }
                                renderCategorySummary(currency)
                                renderCategoryRows(allExpenseRows)
                            }
                        }
                    }
                }
            }
        }
    }

    private fun renderCategorySummary(currency: String) {
        val expenseOnly = if (hasTransactions) transactionsExpense else summaryExpense
        binding.categoriesDonutText.text = "Expense\n${money(expenseOnly, currency)}"
        val hasAnyData = hasTransactions || hasSummaryData
        binding.categoriesEmptyState.visibility = if (hasAnyData) View.GONE else View.VISIBLE
    }

    private fun renderCategoryRows(expenseRows: List<com.example.expensemanager.model.TransactionDto>) {
        val rows = expenseRows
            .groupBy { it.category }
            .mapValues { (_, values) -> values.sumOf { it.amount } }
            .toList()
            .sortedByDescending { it.second }
            .map { it.first to it.second }

        categoriesAdapter.submit(rows)
        binding.categoriesDonutView.setSegments(
            rows.map { (name, amount) ->
                CategoryDonutView.Segment(
                    value = amount,
                    colorHex = categoryVisuals[name]?.first,
                )
            },
        )
        binding.categoriesList.visibility = if (rows.isEmpty()) View.GONE else View.VISIBLE
    }

    private fun openManage() {
        startActivity(Intent(requireContext(), CategoryManageActivity::class.java))
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }
}
