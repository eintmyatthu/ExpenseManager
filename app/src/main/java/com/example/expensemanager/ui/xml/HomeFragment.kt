package com.example.expensemanager.ui.xml

import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.PorterDuff
import android.graphics.drawable.GradientDrawable
import android.content.Intent
import android.app.DatePickerDialog
import android.os.Build
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.appcompat.content.res.AppCompatResources
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.expensemanager.R
import com.example.expensemanager.data.ExpenseRepository
import com.example.expensemanager.databinding.BottomSheetHomeFiltersBinding
import com.example.expensemanager.databinding.FragmentHomeBinding
import com.example.expensemanager.databinding.RowTransactionBinding
import com.example.expensemanager.model.AccountDto
import com.example.expensemanager.model.CategoryDto
import com.example.expensemanager.model.TransactionDto
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.chip.Chip
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

class HomeFragment : Fragment() {
    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!

    private lateinit var repository: ExpenseRepository
    private lateinit var accountsAdapter: HomeAccountAdapter
    private lateinit var categoriesAdapter: HomeCategoryAdapter
    private lateinit var budgetsAdapter: BudgetsAdapter

    private var selectedMonth: YearMonth = YearMonth.now()
    private var filterType: String? = null
    private var filterAccountId: Long? = null
    private val filterCategories = mutableSetOf<String>()
    private var latestAccounts: List<AccountDto> = emptyList()
    private var latestCategories: List<CategoryDto> = emptyList()

    private val monthFormatter = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault())

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentHomeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        repository = ExpenseRepository.getInstance(requireContext())

        val currency = repository.session().getPreferredCurrency()
        accountsAdapter = HomeAccountAdapter(displayCurrency = currency, onClick = {
            startActivity(Intent(requireContext(), AccountsActivity::class.java))
        })
        categoriesAdapter = HomeCategoryAdapter(currency)
        budgetsAdapter = BudgetsAdapter(currency)

        binding.homeAccountsList.layoutManager = LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false)
        binding.homeAccountsList.adapter = accountsAdapter

        binding.homeCategoriesList.layoutManager = LinearLayoutManager(requireContext())
        binding.homeCategoriesList.adapter = categoriesAdapter
        binding.homeBudgetsList.layoutManager = LinearLayoutManager(requireContext())
        binding.homeBudgetsList.adapter = budgetsAdapter

        binding.homePrevMonth.setOnClickListener {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                selectedMonth = selectedMonth.minusMonths(1)
            }
            loadHome()
        }
        binding.homeNextMonth.setOnClickListener {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                selectedMonth = selectedMonth.plusMonths(1)
            }
            loadHome()
        }
        binding.homeMonthSelector.setOnClickListener { showMonthPicker() }
        binding.homeCalendarIcon.setOnClickListener { showMonthPicker() }
        binding.homeMonth.setOnClickListener { showMonthPicker() }
        binding.homeFilterButton.setOnClickListener { showFilters() }
        binding.homeSettingsButton.setOnClickListener {
            startActivity(Intent(requireContext(), SettingsActivity::class.java))
        }
        binding.homeViewAllAccounts.setOnClickListener {
            startActivity(Intent(requireContext(), AccountsActivity::class.java))
        }
        binding.homeViewAllBudgets.setOnClickListener {
            startActivity(Intent(requireContext(), BudgetsActivity::class.java).putExtra("month", selectedMonth.toString()))
        }
        binding.homeViewAllTransactions.setOnClickListener {
            requireActivity().findViewById<BottomNavigationView>(R.id.bottomNav).selectedItemId = R.id.nav_transaction
        }
        binding.homeAddFab.setOnClickListener {
            requireActivity().findViewById<BottomNavigationView>(R.id.bottomNav).selectedItemId = R.id.nav_transaction
        }

        loadHome()
    }

    override fun onResume() {
        super.onResume()
        loadHome()
    }

    private fun loadHome() {
        val monthKey = selectedMonth.toString()
        val currency = repository.session().getPreferredCurrency()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            binding.homeMonth.text = selectedMonth.format(monthFormatter)
        }

        repository.getSummary(monthKey) { result ->
            activity?.runOnUiThread {
                result.onSuccess {
                    binding.incomeValue.text = money(it.incomeTotal, currency)
                    binding.expenseValue.text = money(it.expenseTotal, currency)
                }.onFailure {
                    binding.incomeValue.text = money(0.0, currency)
                    binding.expenseValue.text = money(0.0, currency)
                }
            }
        }

        repository.getAccounts { result ->
            activity?.runOnUiThread {
                result.onSuccess {
                    latestAccounts = it
                    accountsAdapter.submit(it)
                    renderSelectedFilters()
                }.onFailure {
                    accountsAdapter.submit(emptyList())
                    Toast.makeText(requireContext(), "Failed to load accounts: ${it.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }

        repository.getCategories(null) { categoriesResult ->
            repository.getTransactions(
                month = monthKey,
                type = filterType,
                accountId = filterAccountId,
                category = null,
                query = null,
            ) { txResult ->
                activity?.runOnUiThread {
                    latestCategories = categoriesResult.getOrDefault(emptyList())
                    val visuals = latestCategories.associate { it.name to (it.color to it.icon) }
                    categoriesAdapter.updateVisuals(visuals)
                    budgetsAdapter.updateVisuals(visuals)
                    val txs = txResult.getOrDefault(emptyList())
                    val filtered = if (filterCategories.isEmpty()) txs else txs.filter { filterCategories.contains(it.category) }
                    val expenseOnly = filtered.filter { it.type == "EXPENSE" }
                    val grouped = expenseOnly
                        .groupBy { it.category }
                        .mapValues { (_, values) -> values.sumOf { it.amount } }

                    val rows = grouped
                        .map { (name, total) -> name to total }
                        .sortedByDescending { it.second }
                        .take(4)

                    categoriesAdapter.submit(rows)
                    binding.homeCategoryTotal.text = money(rows.sumOf { it.second }, currency)
                    binding.homeCategoryDonut.setSegments(
                        rows.map { (name, amount) ->
                            CategoryDonutView.Segment(
                                value = amount,
                                colorHex = visuals[name]?.first,
                            )
                        },
                    )
                    if (filtered.isEmpty()) {
                        binding.homeTransactionsContainer.removeAllViews()
                        binding.homeTransactionsContainer.visibility = View.GONE
                        binding.homeTransactionsImage.visibility = View.VISIBLE
                        binding.homeTransactionsHint.visibility = View.VISIBLE
                        binding.homeTransactionsHint.text = "No transactions available for the selected period.\nTap + button to note your transactions"
                    } else {
                        val allTransactions = filtered
                            .sortedWith(compareByDescending<TransactionDto> { it.date }.thenByDescending { it.time ?: "" })
                        renderHomeTransactions(allTransactions, currency)
                        binding.homeTransactionsContainer.visibility = View.VISIBLE
                        binding.homeTransactionsImage.visibility = View.GONE
                        binding.homeTransactionsHint.visibility = View.GONE
                    }
                    renderSelectedFilters()
                }
            }
        }

        loadBudgetsWithFallback(monthKey) { budgets, ok ->
            activity?.runOnUiThread {
                if (ok) {
                    if (budgets.isEmpty()) {
                        budgetsAdapter.submit(emptyList())
                        binding.homeBudgetsList.visibility = View.GONE
                        binding.homeBudgetsHint.visibility = View.VISIBLE
                        binding.homeBudgetImage.visibility = View.VISIBLE
                        binding.homeBudgetsHint.text = "No budgets available\nTap + button to create new budget"
                    } else {
                        budgetsAdapter.submit(budgets)
                        binding.homeBudgetsList.visibility = View.VISIBLE
                        binding.homeBudgetsHint.visibility = View.VISIBLE
                        binding.homeBudgetsHint.text = "${budgets.size} budget(s) configured"
                        binding.homeBudgetImage.visibility = View.GONE
                    }
                } else {
                    budgetsAdapter.submit(emptyList())
                    binding.homeBudgetsList.visibility = View.GONE
                    binding.homeBudgetsHint.text = "Unable to load budgets"
                    binding.homeBudgetsHint.visibility = View.VISIBLE
                    binding.homeBudgetImage.visibility = View.VISIBLE
                }
            }
        }
    }

    private fun showFilters() {
        val dialog = BottomSheetDialog(requireContext())
        val sheetBinding = BottomSheetHomeFiltersBinding.inflate(layoutInflater)
        dialog.setContentView(sheetBinding.root)

        var tempType: String? = filterType
        var tempAccountId: Long? = filterAccountId
        val tempCategories = filterCategories.toMutableSet()

        fun addTypeChip(label: String, value: String?) {
            val chip = Chip(requireContext()).apply {
                text = label
                isCheckable = true
                isChecked = tempType == value
                isCheckedIconVisible = true
                checkedIcon = AppCompatResources.getDrawable(requireContext(), R.drawable.baseline_check_24)
                chipStrokeWidth = 1f
                chipStrokeColor = ColorStateList.valueOf(Color.parseColor("#CBD5E1"))
                setChipBackgroundColorResource(android.R.color.transparent)
            }
            chip.setOnCheckedChangeListener { c, isChecked ->
                tempType = if (isChecked) value else if (tempType == value) null else tempType
                styleFilterChip(c as Chip)
                updateSheetCounters(sheetBinding, tempType, tempAccountId, tempCategories.size)
            }
            styleFilterChip(chip)
            sheetBinding.filterTypeGroup.addView(chip)
        }

        addTypeChip("Income", "INCOME")
        addTypeChip("Expense", "EXPENSE")
        addTypeChip("Transfer", "TRANSFER")

        repository.getAccounts { accountsResult ->
            activity?.runOnUiThread {
                accountsResult.onSuccess { accounts ->
                    sheetBinding.filterAccountGroup.removeAllViews()
                    latestAccounts = accounts
                    accounts.forEach { account ->
                        val chip = Chip(requireContext()).apply {
                            text = account.name
                            isCheckable = true
                            isChecked = tempAccountId == account.id
                            chipIcon = resources.getDrawable(accountTypeIconRes(account.type), null)
                            chipIconTint = ColorStateList.valueOf(Color.parseColor("#2563EB"))
                            chipStrokeWidth = 1f
                            chipStrokeColor = ColorStateList.valueOf(Color.parseColor("#CBD5E1"))
                            setChipBackgroundColorResource(android.R.color.transparent)
                            setOnClickListener { tempAccountId = account.id }
                        }
                        chip.setOnCheckedChangeListener { c, isChecked ->
                            if (!isChecked && tempAccountId == account.id) tempAccountId = null
                            styleFilterChip(c as Chip)
                            updateSheetCounters(sheetBinding, tempType, tempAccountId, tempCategories.size)
                        }
                        styleFilterChip(chip)
                        sheetBinding.filterAccountGroup.addView(chip)
                    }
                    updateSheetCounters(sheetBinding, tempType, tempAccountId, tempCategories.size)
                }
            }
        }

        repository.getCategories(null) { categoriesResult ->
            activity?.runOnUiThread {
                categoriesResult.onSuccess { categories ->
                    latestCategories = categories
                    sheetBinding.filterCategoryGroup.removeAllViews()
                    categories.forEach { category ->
                        val chip = Chip(requireContext()).apply {
                            text = category.name
                            isCheckable = true
                            isChecked = tempCategories.contains(category.name)
                            chipIcon = resources.getDrawable(iconResForKey(category.icon), null)
                            chipIconTint = ColorStateList.valueOf(Color.parseColor("#2563EB"))
                            chipStrokeWidth = 1f
                            chipStrokeColor = ColorStateList.valueOf(Color.parseColor("#CBD5E1"))
                            setChipBackgroundColorResource(android.R.color.transparent)
                        }
                        styleFilterChip(chip)
                        chip.setOnCheckedChangeListener { c, isChecked ->
                            if (isChecked) tempCategories.add(category.name) else tempCategories.remove(category.name)
                            styleFilterChip(c as Chip)
                            updateSheetCounters(sheetBinding, tempType, tempAccountId, tempCategories.size)
                        }
                        sheetBinding.filterCategoryGroup.addView(chip)
                    }
                    updateSheetCounters(sheetBinding, tempType, tempAccountId, tempCategories.size)
                }
            }
        }

        sheetBinding.filterClear.setOnClickListener {
            filterType = null
            filterAccountId = null
            filterCategories.clear()
            dialog.dismiss()
            loadHome()
        }

        sheetBinding.filterApply.setOnClickListener {
            filterType = tempType
            filterAccountId = tempAccountId
            filterCategories.clear()
            filterCategories.addAll(tempCategories)
            dialog.dismiss()
            loadHome()
        }

        updateSheetCounters(sheetBinding, tempType, tempAccountId, tempCategories.size)
        dialog.show()
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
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

    private fun showMonthPicker() {
        val initialYear = selectedMonth.year
        val initialMonth = selectedMonth.monthValue - 1
        val dialog = DatePickerDialog(
            requireContext(),
            { _, year, month, _ ->
                selectedMonth = YearMonth.of(year, month + 1)
                loadHome()
            },
            initialYear,
            initialMonth,
            1
        )
        dialog.show()
    }

    private fun renderSelectedFilters() {
        val chips = mutableListOf<Pair<String, Int?>>()
        if (!filterType.isNullOrBlank()) chips += (filterType!!.replaceFirstChar { it.uppercase() } to null)
        if (filterAccountId != null) {
            val name = latestAccounts.firstOrNull { it.id == filterAccountId }?.name ?: "Account"
            chips += (name to accountTypeIconRes(latestAccounts.firstOrNull { it.id == filterAccountId }?.type ?: "CASH"))
        }
        filterCategories.forEach { categoryName ->
            val icon = iconResForKey(latestCategories.firstOrNull { it.name == categoryName }?.icon)
            chips += (categoryName to icon)
        }

        binding.homeSelectedFilters.removeAllViews()
        chips.forEach { (label, iconRes) ->
            val chip = Chip(requireContext()).apply {
                text = label
                isCloseIconVisible = true
                closeIconTint = ColorStateList.valueOf(Color.parseColor("#1F2937"))
                chipBackgroundColor = ColorStateList.valueOf(Color.parseColor("#DFE8F7"))
                setTextColor(Color.parseColor("#1F2937"))
                iconRes?.let {
                    chipIcon = resources.getDrawable(it, null)
                    chipIconTint = ColorStateList.valueOf(Color.parseColor("#1F2937"))
                }
            }
            chip.setOnCloseIconClickListener {
                when (label.lowercase()) {
                    "income", "expense", "transfer" -> filterType = null
                    else -> {
                        val acc = latestAccounts.firstOrNull { it.name == label }
                        if (acc != null && acc.id == filterAccountId) {
                            filterAccountId = null
                        } else {
                            filterCategories.remove(label)
                        }
                    }
                }
                loadHome()
            }
            binding.homeSelectedFilters.addView(chip)
        }
        binding.homeSelectedFilters.visibility = if (chips.isEmpty()) View.GONE else View.VISIBLE
        val count = chips.size
        binding.homeFilterBadge.visibility = if (count == 0) View.GONE else View.VISIBLE
        binding.homeFilterBadge.text = count.toString()
    }

    private fun updateSheetCounters(
        sheet: BottomSheetHomeFiltersBinding,
        type: String?,
        accountId: Long?,
        categoriesCount: Int,
    ) {
        val typeCount = if (type == null) 0 else 1
        val accountCount = if (accountId == null) 0 else 1
        val total = typeCount + accountCount + categoriesCount

        applyCountBadge(sheet.filterTypeCount, typeCount)
        applyCountBadge(sheet.filterAccountCount, accountCount)
        applyCountBadge(sheet.filterCategoryCount, categoriesCount)
        sheet.filterSelectedCount.text = "$total filters selected"
    }

    private fun applyCountBadge(view: android.widget.TextView, count: Int) {
        view.visibility = if (count > 0) View.VISIBLE else View.GONE
        view.text = count.toString()
    }

    private fun styleFilterChip(chip: Chip) {
        if (chip.isChecked) {
            chip.chipBackgroundColor = ColorStateList.valueOf(Color.parseColor("#DFE8F7"))
            chip.chipStrokeColor = ColorStateList.valueOf(Color.parseColor("#C7D8F5"))
            chip.setTextColor(Color.parseColor("#1F2937"))
            chip.checkedIconTint = ColorStateList.valueOf(Color.parseColor("#1F2937"))
        } else {
            chip.chipBackgroundColor = ColorStateList.valueOf(Color.TRANSPARENT)
            chip.chipStrokeColor = ColorStateList.valueOf(Color.parseColor("#CBD5E1"))
            chip.setTextColor(Color.parseColor("#374151"))
        }
    }

    private fun accountTypeIconRes(type: String): Int {
        return when (type.uppercase()) {
            "CREDIT_CARD", "CARD", "CARD-XXX" -> R.drawable.outline_book_2_24
            "BANK_ACCOUNT", "CHECKING", "SAVINGS" -> R.drawable.business
            else -> R.drawable.outline_account_balance_wallet_24
        }
    }

    private fun openTransactionEditor(tx: TransactionDto?) {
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

    private fun renderHomeTransactions(items: List<TransactionDto>, currency: String) {
        binding.homeTransactionsContainer.removeAllViews()
        items.forEach { item ->
            val rowBinding = RowTransactionBinding.inflate(layoutInflater, binding.homeTransactionsContainer, false)
            rowBinding.txCategory.text = item.category
            rowBinding.txSubtitle.text = "${item.date}${if (!item.note.isNullOrBlank()) "  •  ${item.note}" else ""}"
            val sign = if (item.type == "INCOME") "+" else "-"
            rowBinding.txAmount.text = "$sign${money(item.amount, currency)}"
            rowBinding.txAmount.setTextColor(
                if (item.type == "INCOME") Color.parseColor("#16A34A") else Color.parseColor("#EF4444")
            )

            val categoryVisual = latestCategories.firstOrNull { it.name == item.category }
            val fallbackColor = when (item.type) {
                "INCOME" -> "#16A34A"
                "TRANSFER" -> "#14B8A6"
                else -> "#EF4444"
            }
            rowBinding.txCategoryIcon.background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(runCatching { Color.parseColor(categoryVisual?.color ?: fallbackColor) }.getOrDefault(Color.parseColor(fallbackColor)))
            }
            val iconKey = if (item.type == "TRANSFER") "transfer" else categoryVisual?.icon
            rowBinding.txCategoryIcon.setImageResource(iconResForKey(iconKey))
            rowBinding.txCategoryIcon.setColorFilter(Color.WHITE, PorterDuff.Mode.SRC_IN)

            rowBinding.root.setOnClickListener { openTransactionEditor(item) }
            binding.homeTransactionsContainer.addView(rowBinding.root)
        }
    }
}
