package com.example.expensemanager.ui.xml

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.expensemanager.databinding.ActivityBudgetsBinding
import com.example.expensemanager.data.ExpenseRepository
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

class BudgetsActivity : AppCompatActivity() {
    private lateinit var binding: ActivityBudgetsBinding
    private lateinit var repository: ExpenseRepository
    private lateinit var adapter: BudgetsAdapter
    private var month: String = currentMonthKey()
    private val monthFormatter = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityBudgetsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        repository = ExpenseRepository.getInstance(applicationContext)
        month = intent.getStringExtra("month") ?: currentMonthKey()

        adapter = BudgetsAdapter(repository.session().getPreferredCurrency())
        binding.budgetsList.layoutManager = LinearLayoutManager(this)
        binding.budgetsList.adapter = adapter

        binding.budgetsMonth.text = runCatching { YearMonth.parse(month).format(monthFormatter) }.getOrElse { month }
        binding.budgetsBack.setOnClickListener { finish() }
        binding.addBudgetFab.setOnClickListener {
            startActivity(Intent(this, CreateBudgetActivity::class.java).putExtra("month", month))
        }

        repository.getCategories(null) { result ->
            runOnUiThread {
                result.onSuccess { cats ->
                    adapter.updateVisuals(cats.associate { it.name to (it.color to it.icon) })
                }
            }
        }

        loadBudgets()
    }

    override fun onResume() {
        super.onResume()
        loadBudgets()
    }

    private fun loadBudgets() {
        loadBudgetsWithFallback(month) { budgets, ok ->
            runOnUiThread {
                if (ok) {
                    adapter.submit(budgets)
                    binding.budgetsEmpty.visibility = if (budgets.isEmpty()) android.view.View.VISIBLE else android.view.View.GONE
                } else {
                    adapter.submit(emptyList())
                    binding.budgetsEmpty.visibility = android.view.View.VISIBLE
                    binding.budgetsEmpty.text = "Failed to load budgets"
                }
            }
        }
    }

    private fun loadBudgetsWithFallback(targetMonth: String, done: (List<com.example.expensemanager.model.BudgetDto>, Boolean) -> Unit) {
        repository.getBudgets(targetMonth) { first ->
            val firstRows = first.getOrDefault(emptyList())
            if (firstRows.isNotEmpty()) {
                done(firstRows, true)
                return@getBudgets
            }

            val alt = if (targetMonth.length == 7) "$targetMonth-01" else targetMonth.take(7)
            repository.getBudgets(alt) { second ->
                val secondRows = second.getOrDefault(emptyList())
                if (secondRows.isNotEmpty()) {
                    done(secondRows, true)
                    return@getBudgets
                }
                done(emptyList(), first.isSuccess || second.isSuccess)
            }
        }
    }
}
