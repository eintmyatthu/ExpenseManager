package com.example.expensemanager.ui.compose

import android.app.DatePickerDialog
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.ArrowForwardIos
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Divider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.expensemanager.data.ExpenseRepository
import com.example.expensemanager.model.AccountDto
import com.example.expensemanager.model.BudgetDto
import com.example.expensemanager.model.CreateTransactionRequest
import com.example.expensemanager.model.ReportItemDto
import com.example.expensemanager.model.TransactionDto
import com.example.expensemanager.model.UpdateProfileRequest
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.io.ByteArrayOutputStream
import kotlin.math.abs

private data class NavItem(val route: String, val label: String, val icon: @Composable () -> Unit)

private val appNavItems = listOf(
    NavItem("home", "Home", { Icon(Icons.Filled.Home, contentDescription = "Home") }),
    NavItem("analysis", "Analysis", { Icon(Icons.Filled.Analytics, contentDescription = "Analysis") }),
    NavItem("transactions", "Transaction", { Icon(Icons.Filled.ReceiptLong, contentDescription = "Transaction") }),
    NavItem("categories", "Categories", { Icon(Icons.Filled.Category, contentDescription = "Categories") }),
)

private val supportedCurrencies = listOf("USD", "EUR", "THB", "MMK", "JPY", "SGD")

@Composable
fun ExpenseManagerApp(
    repository: ExpenseRepository,
    onLogout: () -> Unit,
) {
    val navController = rememberNavController()
    val vm: FinanceViewModel = viewModel(factory = FinanceViewModel.factory(repository))
    val backstack by navController.currentBackStackEntryAsState()
    val route = backstack?.destination?.route ?: "home"
    val isEditor = route.startsWith("editor")

    Scaffold(
        bottomBar = {
            if (!isEditor) {
                NavigationBar {
                    appNavItems.forEach { item ->
                        NavigationBarItem(
                            selected = route == item.route,
                            onClick = { navController.navigate(item.route) },
                            icon = item.icon,
                            label = { Text(item.label) },
                        )
                    }
                }
            }
        },
        floatingActionButton = {
            if (!isEditor && (route == "transactions" || route == "categories" || route == "home")) {
                FloatingActionButton(
                    onClick = { navController.navigate("editor/EXPENSE/-1") },
                    containerColor = Color(0xFFDDE8FF),
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "Add")
                }
            }
            if (!isEditor && route == "budgets") {
                FloatingActionButton(
                    onClick = { navController.navigate("create-budget") },
                    containerColor = Color(0xFFDDE8FF),
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "Add Budget")
                }
            }
        },
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = "home",
            modifier = Modifier.padding(padding),
        ) {
            composable("home") {
                HomeScreen(
                    vm = vm,
                    onOpenAllTransactions = { navController.navigate("transactions") },
                    onOpenBudgets = { navController.navigate("budgets") },
                ) {
                    navController.navigate("profile")
                }
            }
            composable("analysis") { AnalysisScreen(vm) }
            composable("transactions") { TransactionsScreen(vm = vm, navController = navController) }
            composable("categories") { CategoriesScreen(vm = vm) }
            composable("budgets") { BudgetsScreen(vm = vm, onBack = { navController.popBackStack() }, onCreate = { navController.navigate("create-budget") }) }
            composable("create-budget") { CreateBudgetScreen(vm = vm, onBack = { navController.popBackStack() }) }
            composable("profile") {
                ProfileScreen(
                    vm = vm,
                    onBack = { navController.popBackStack() },
                    onLogout = onLogout,
                )
            }
            composable("editor/{type}/{transactionId}") { backStack ->
                val type = backStack.arguments?.getString("type") ?: "EXPENSE"
                val transactionId = backStack.arguments?.getString("transactionId")?.toLongOrNull() ?: -1L
                TransactionEditorScreen(
                    vm = vm,
                    initialType = type,
                    transactionId = transactionId,
                    onBack = { navController.popBackStack() },
                )
            }
        }
    }
}

class FinanceViewModel(private val repository: ExpenseRepository) : ViewModel() {
    var selectedMonth by mutableStateOf(YearMonth.now())
    var summaryIncome by mutableStateOf(0.0)
    var summaryExpense by mutableStateOf(0.0)
    var transactions by mutableStateOf<List<TransactionDto>>(emptyList())
    var accounts by mutableStateOf<List<AccountDto>>(emptyList())
    var categories by mutableStateOf<List<String>>(emptyList())
    var expenseCategories by mutableStateOf<List<String>>(emptyList())
    var incomeCategories by mutableStateOf<List<String>>(listOf("Salary"))
    var budgets by mutableStateOf<List<BudgetDto>>(emptyList())
    var breakdown by mutableStateOf<List<ReportItemDto>>(emptyList())
    var query by mutableStateOf("")
    var selectedType by mutableStateOf("ALL")
    var selectedAccountId by mutableStateOf<Long?>(null)
    var selectedCategory by mutableStateOf<String?>(null)
    var isLoading by mutableStateOf(false)
    var userName by mutableStateOf("")
    var userEmail by mutableStateOf("")
    var profileError by mutableStateOf<String?>(null)
    var preferredCurrency by mutableStateOf(repository.session().getPreferredCurrency())
    var userPhotoBase64 by mutableStateOf<String?>(null)
    var userPhotoMimeType by mutableStateOf<String?>(null)

    init {
        refresh()
    }

    fun previousMonth() {
        selectedMonth = selectedMonth.minusMonths(1)
        refresh()
    }

    fun nextMonth() {
        selectedMonth = selectedMonth.plusMonths(1)
        refresh()
    }

    fun refresh() {
        isLoading = true
        val month = selectedMonth.toString()
        repository.getSummary(month) { result ->
            result.onSuccess {
                summaryIncome = it.incomeTotal
                summaryExpense = it.expenseTotal
            }
        }
        repository.getMonthlyReport(month) { result ->
            result.onSuccess { report -> breakdown = report.breakdown }
        }
        repository.getAccounts { result ->
            result.onSuccess { accounts = it }
        }
        repository.getCategories(kind = "EXPENSE") { result ->
            result.onSuccess {
                expenseCategories = it.map { category -> category.name }
                categories = (expenseCategories + incomeCategories).distinct()
            }
        }
        repository.getCategories(kind = "INCOME") { result ->
            result.onSuccess {
                incomeCategories = (it.map { category -> category.name } + "Salary").distinct()
                categories = (expenseCategories + incomeCategories).distinct()
            }.onFailure {
                incomeCategories = listOf("Salary")
                categories = (expenseCategories + incomeCategories).distinct()
            }
        }
        repository.getBudgets(month) { result ->
            result.onSuccess { budgets = it }
        }
        loadProfile()
        loadTransactions()
    }

    fun loadProfile() {
        repository.getProfile { result ->
            result.onSuccess {
                userName = it.name
                userEmail = it.email
                preferredCurrency = it.preferredCurrency ?: preferredCurrency
                userPhotoBase64 = it.photoBase64
                userPhotoMimeType = it.photoMimeType
                repository.session().saveSession(
                    token = repository.session().getToken().orEmpty(),
                    userName = it.name,
                    email = it.email,
                    preferredCurrency = preferredCurrency,
                )
            }.onFailure { profileError = it.message }
        }
    }

    fun updateProfile(
        name: String,
        email: String,
        password: String,
        currency: String,
        photoBase64: String?,
        photoMimeType: String?,
        removePhoto: Boolean,
        onSuccess: () -> Unit,
    ) {
        repository.updateProfile(
            UpdateProfileRequest(
                name = name.trim().takeIf { it.isNotBlank() },
                email = email.trim().takeIf { it.isNotBlank() },
                password = password.takeIf { it.isNotBlank() },
                preferredCurrency = currency,
                photoBase64 = photoBase64,
                photoMimeType = photoMimeType,
                removePhoto = removePhoto,
            ),
        ) { result ->
            result.onSuccess {
                userName = it.name
                userEmail = it.email
                preferredCurrency = it.preferredCurrency ?: currency
                userPhotoBase64 = it.photoBase64
                userPhotoMimeType = it.photoMimeType
                repository.session().saveSession(
                    token = repository.session().getToken().orEmpty(),
                    userName = it.name,
                    email = it.email,
                    preferredCurrency = preferredCurrency,
                )
                onSuccess()
            }.onFailure {
                profileError = it.message
            }
        }
    }

    fun loadTransactions() {
        val month = selectedMonth.toString()
        val typeFilter = selectedType.takeIf { it != "ALL" }
        repository.getTransactions(
            month = month,
            type = typeFilter,
            accountId = selectedAccountId,
            category = selectedCategory,
            query = query.takeIf { it.isNotBlank() },
        ) { result ->
            isLoading = false
            result.onSuccess { transactions = it }
        }
    }

    fun saveTransaction(
        transactionId: Long,
        amount: Double,
        type: String,
        date: String,
        time: String?,
        note: String?,
        category: String?,
        currency: String,
        accountId: Long?,
        fromAccountId: Long?,
        toAccountId: Long?,
        onSaved: () -> Unit,
    ) {
        val request = CreateTransactionRequest(
            amount = amount,
            type = type,
            category = category,
            date = date,
            note = note,
            time = time,
            currency = currency,
            accountId = accountId,
            fromAccountId = fromAccountId,
            toAccountId = toAccountId,
        )
        val callback: (Result<TransactionDto>) -> Unit = { result ->
            result.onSuccess {
                refresh()
                onSaved()
            }
        }
        if (transactionId > 0) {
            repository.updateTransaction(transactionId, request, callback)
        } else {
            repository.createTransaction(request, callback)
        }
    }

    fun deleteTransaction(id: Long, onDone: () -> Unit) {
        repository.deleteTransaction(id) { result ->
            result.onSuccess {
                loadTransactions()
                onDone()
            }.onFailure {
                profileError = it.message
            }
        }
    }

    fun saveBudget(
        month: String,
        category: String?,
        accountId: Long?,
        amountLimit: Double,
        onDone: () -> Unit,
    ) {
        repository.upsertBudget(
            com.example.expensemanager.model.UpsertBudgetRequest(
                month = month,
                category = category,
                accountId = accountId,
                amountLimit = amountLimit,
            ),
        ) { result ->
            result.onSuccess {
                refresh()
                onDone()
            }.onFailure {
                profileError = it.message
            }
        }
    }

    companion object {
        fun factory(repository: ExpenseRepository): ViewModelProvider.Factory {
            return object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return FinanceViewModel(repository) as T
                }
            }
        }
    }
}

@Composable
private fun MonthSelector(vm: FinanceViewModel) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        IconButton(onClick = vm::previousMonth) { Icon(Icons.Filled.ArrowBack, contentDescription = "Previous") }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.CalendarMonth, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text(vm.selectedMonth.format(DateTimeFormatter.ofPattern("MMMM yyyy")), fontWeight = FontWeight.SemiBold)
        }
        IconButton(onClick = vm::nextMonth) { Icon(Icons.Filled.ArrowForwardIos, contentDescription = "Next") }
    }
}

@Composable
private fun HomeScreen(vm: FinanceViewModel, onOpenAllTransactions: () -> Unit, onOpenBudgets: () -> Unit, onOpenProfile: () -> Unit) {
    LaunchedEffect(vm.selectedMonth) {
        vm.refresh()
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 90.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Home", style = MaterialTheme.typography.headlineLarge)
                IconButton(onClick = onOpenProfile) { Icon(Icons.Filled.Person, contentDescription = "Profile") }
            }
            MonthSelector(vm)
            Spacer(modifier = Modifier.height(16.dp))
            Row(modifier = Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SummaryCard(
                    title = "INCOME",
                    amount = vm.summaryIncome,
                    currency = vm.preferredCurrency,
                    gradient = Brush.horizontalGradient(listOf(Color(0xFFDFF5E6), Color(0xFFCBEED7))),
                    modifier = Modifier.weight(1f),
                    amountColor = Color(0xFF1E7E34),
                )
                SummaryCard(
                    title = "EXPENSE",
                    amount = vm.summaryExpense,
                    currency = vm.preferredCurrency,
                    gradient = Brush.horizontalGradient(listOf(Color(0xFFFFE1E1), Color(0xFFFFD1D1))),
                    modifier = Modifier.weight(1f),
                    amountColor = Color(0xFFC62828),
                )
            }
        }
        item {
            SectionTitle("Account", action = "View all", onClick = onOpenAllTransactions)
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(vm.accounts) { account ->
                    Card(
                        modifier = Modifier.width(220.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                    ) {
                        Column(Modifier.padding(16.dp)) {
                            Text(account.name, fontWeight = FontWeight.Medium)
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(formatCurrency(account.currentBalance ?: 0.0, vm.preferredCurrency), color = Color(0xFF2F9E44), fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
        item {
            SectionTitle("Categories")
            Row(modifier = Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                DonutChart(
                    breakdown = vm.breakdown,
                    currency = vm.preferredCurrency,
                    modifier = Modifier.size(140.dp),
                )
                Spacer(modifier = Modifier.width(16.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    vm.breakdown.take(4).forEach {
                        Text("${it.category}: ${formatCurrency(it.total, vm.preferredCurrency)}")
                    }
                    if (vm.breakdown.isEmpty()) {
                        Text("No category data")
                    }
                }
            }
        }
        item {
            SectionTitle("Budgets", action = "View all", onClick = onOpenBudgets)
            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (vm.budgets.isEmpty()) {
                    Text("No budget configured for this month.")
                } else {
                    vm.budgets.take(3).forEach { budget ->
                        Card(colors = CardDefaults.cardColors(containerColor = Color.White)) {
                            Column(Modifier.padding(16.dp)) {
                                Text(budget.category ?: "Overall")
                                Text("${formatCurrency(budget.spent ?: 0.0, vm.preferredCurrency)} / ${formatCurrency(budget.amountLimit, vm.preferredCurrency)}")
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BudgetsScreen(vm: FinanceViewModel, onBack: () -> Unit, onCreate: () -> Unit) {
    LaunchedEffect(vm.selectedMonth) { vm.refresh() }
    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 90.dp)) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, contentDescription = "Back") }
                Text("Budgets", style = MaterialTheme.typography.headlineLarge)
            }
            MonthSelector(vm)
        }
        if (vm.budgets.isEmpty()) {
            item {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(top = 160.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text("No budgets available", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
                    Text("Tap + button to create new budget")
                    TextButton(onClick = onCreate) { Text("Create Budget") }
                }
            }
        } else {
            items(vm.budgets) { budget ->
                Card(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(budget.category ?: "Overall Budget", fontWeight = FontWeight.SemiBold)
                        Text(
                            "${formatCurrency(budget.spent ?: 0.0, vm.preferredCurrency)} / ${formatCurrency(budget.amountLimit, vm.preferredCurrency)}",
                        )
                        val percent = if (budget.amountLimit > 0) ((budget.spent ?: 0.0) / budget.amountLimit * 100).coerceAtLeast(0.0) else 0.0
                        Text(String.format("%.0f%% used", percent), color = if (percent >= 100) Color(0xFFD32F2F) else Color(0xFF2E7D32))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CreateBudgetScreen(vm: FinanceViewModel, onBack: () -> Unit) {
    var selectedMonth by remember { mutableStateOf(vm.selectedMonth) }
    var budgetName by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var selectedAccountId by remember { mutableStateOf<Long?>(null) }
    var selectedCategory by remember { mutableStateOf<String?>(null) }
    var pickMonth by remember { mutableStateOf(false) }
    var showAccountSheet by remember { mutableStateOf(false) }
    var showCategorySheet by remember { mutableStateOf(false) }
    val context = LocalContext.current

    if (pickMonth) {
        DatePickerDialog(
            context,
            { _, year, month, _ ->
                selectedMonth = YearMonth.of(year, month + 1)
                pickMonth = false
            },
            selectedMonth.year,
            selectedMonth.monthValue - 1,
            1,
        ).apply { setOnDismissListener { pickMonth = false } }.show()
    }

    if (showAccountSheet) {
        ModalBottomSheet(onDismissRequest = { showAccountSheet = false }, sheetState = rememberModalBottomSheetState()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Select Account", style = MaterialTheme.typography.headlineSmall)
                Text(if (selectedAccountId == null) "All" else "1 selected", color = Color(0xFF2F6DF6))
            }
            vm.accounts.forEach { account ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .border(2.dp, if (selectedAccountId == account.id) Color(0xFF2F6DF6) else Color(0xFFD0D7E6), RoundedCornerShape(16.dp))
                        .clickable { selectedAccountId = account.id; showAccountSheet = false },
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(account.name, fontWeight = FontWeight.Medium)
                        Text(formatCurrency(account.currentBalance ?: 0.0, vm.preferredCurrency), color = Color(0xFF2E9E44))
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                TextButton(onClick = { selectedAccountId = null }) { Text("Clear All") }
                TextButton(onClick = { showAccountSheet = false }) { Text("Apply") }
            }
        }
    }

    if (showCategorySheet) {
        ModalBottomSheet(onDismissRequest = { showCategorySheet = false }, sheetState = rememberModalBottomSheetState()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Select Category", style = MaterialTheme.typography.headlineSmall)
                Text(if (selectedCategory == null) "All" else "1 selected", color = Color(0xFF2F6DF6))
            }
            vm.expenseCategories.forEach { category ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .border(2.dp, if (selectedCategory == category) Color(0xFF2F6DF6) else Color(0xFFD0D7E6), RoundedCornerShape(16.dp))
                        .clickable { selectedCategory = category; showCategorySheet = false },
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                ) {
                    Text(category, modifier = Modifier.padding(16.dp), fontWeight = FontWeight.Medium)
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                TextButton(onClick = { selectedCategory = null }) { Text("Clear All") }
                TextButton(onClick = { showCategorySheet = false }) { Text("Apply") }
            }
        }
    }

    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 32.dp)) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, contentDescription = "Back") }
                Text("Create Budget", style = MaterialTheme.typography.headlineLarge)
            }

            Text("PERIOD", modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp), fontWeight = FontWeight.SemiBold, color = Color(0xFF4B5563))
            Card(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
            ) {
                OutlinedTextField(
                    value = selectedMonth.format(DateTimeFormatter.ofPattern("MMMM yyyy")),
                    onValueChange = {},
                    readOnly = true,
                    modifier = Modifier.fillMaxWidth().padding(16.dp).clickable { pickMonth = true },
                    label = { Text("Select Month") },
                )
            }

            Text("DETAILS", modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp), fontWeight = FontWeight.SemiBold, color = Color(0xFF4B5563))
            Card(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = budgetName, onValueChange = { budgetName = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Budget Name") })
                    OutlinedTextField(value = amount, onValueChange = { amount = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Budget Amount") })
                }
            }

            Text("BUDGET SCOPE", modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp), fontWeight = FontWeight.SemiBold, color = Color(0xFF4B5563))
            Card(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
            ) {
                Column {
                    BudgetScopeRow(
                        title = "Select Account",
                        value = vm.accounts.firstOrNull { it.id == selectedAccountId }?.name ?: "All",
                        onClick = { showAccountSheet = true },
                    )
                    BudgetScopeRow(
                        title = "Select Category",
                        value = selectedCategory ?: "All",
                        onClick = { showCategorySheet = true },
                    )
                }
            }

            Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 24.dp), horizontalArrangement = Arrangement.End) {
                FloatingActionButton(
                    onClick = {
                        val parsedAmount = amount.toDoubleOrNull() ?: 0.0
                        vm.saveBudget(
                            month = selectedMonth.toString(),
                            category = selectedCategory ?: budgetName.ifBlank { null },
                            accountId = selectedAccountId,
                            amountLimit = parsedAmount,
                            onDone = onBack,
                        )
                    },
                    containerColor = Color(0xFFDDE8FF),
                ) {
                    Row(modifier = Modifier.padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Check, contentDescription = "Save")
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Save")
                    }
                }
            }
        }
    }
}

@Composable
private fun BudgetScopeRow(title: String, value: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, fontWeight = FontWeight.Medium)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(value, color = Color(0xFF2F6DF6))
            Spacer(modifier = Modifier.width(6.dp))
            Icon(Icons.Filled.ArrowForwardIos, contentDescription = null, modifier = Modifier.size(14.dp), tint = Color(0xFF6B7280))
        }
    }
}

@Composable
private fun ProfileScreen(
    vm: FinanceViewModel,
    onBack: () -> Unit,
    onLogout: () -> Unit,
) {
    val context = LocalContext.current
    var name by remember(vm.userName) { mutableStateOf(vm.userName) }
    var email by remember(vm.userEmail) { mutableStateOf(vm.userEmail) }
    var password by remember { mutableStateOf("") }
    var selectedCurrency by remember(vm.preferredCurrency) { mutableStateOf(vm.preferredCurrency) }
    var selectedPhotoBase64 by remember(vm.userPhotoBase64) { mutableStateOf(vm.userPhotoBase64) }
    var selectedPhotoMime by remember(vm.userPhotoMimeType) { mutableStateOf(vm.userPhotoMimeType) }
    var removePhoto by remember { mutableStateOf(false) }
    var localError by remember { mutableStateOf<String?>(null) }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        val mapped = uriToBase64(context, uri)
        if (!mapped.ok || mapped.base64 == null || mapped.mime == null) {
            localError = mapped.error ?: "Unable to read photo"
        } else {
            selectedPhotoBase64 = mapped.base64
            selectedPhotoMime = mapped.mime
            removePhoto = false
            localError = null
        }
    }
    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        val mapped = uriToBase64(context, uri)
        if (!mapped.ok || mapped.base64 == null || mapped.mime == null) {
            localError = mapped.error ?: "Unable to read photo"
        } else {
            selectedPhotoBase64 = mapped.base64
            selectedPhotoMime = mapped.mime
            removePhoto = false
            localError = null
        }
    }

    LaunchedEffect(Unit) {
        vm.loadProfile()
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 32.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, contentDescription = "Back") }
                Text("Profile", style = MaterialTheme.typography.headlineLarge)
            }
            Card(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        val preview = selectedPhotoBase64 ?: vm.userPhotoBase64
                        if (!preview.isNullOrBlank()) {
                            val bitmap = base64ToImageBitmap(preview)
                            if (bitmap != null) {
                                androidx.compose.foundation.Image(
                                    bitmap = bitmap,
                                    contentDescription = "Profile photo",
                                    modifier = Modifier.size(96.dp).clip(CircleShape),
                                    contentScale = ContentScale.Crop,
                                )
                            }
                        } else {
                            Box(
                                modifier = Modifier.size(96.dp).clip(CircleShape).background(Color(0xFFE5E7EB)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Filled.Person, contentDescription = null, tint = Color(0xFF6B7280))
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = {
                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        }) { Text("Choose Photo") }
                        TextButton(onClick = { filePicker.launch(arrayOf("image/*")) }) {
                            Text("Choose from Files")
                        }
                        TextButton(onClick = {
                            selectedPhotoBase64 = null
                            selectedPhotoMime = null
                            removePhoto = true
                        }) { Text("Remove Photo") }
                    }
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Full name") },
                    )
                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Email") },
                    )
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("New password (optional)") },
                    )
                    PickerRow(
                        label = "Preferred currency: $selectedCurrency",
                        values = supportedCurrencies,
                        onSelect = { selectedCurrency = it },
                    )
                    localError?.let { Text(it, color = Color(0xFFD32F2F)) }
                    vm.profileError?.let { Text(it, color = Color(0xFFD32F2F)) }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = {
                            vm.updateProfile(
                                name = name,
                                email = email,
                                password = password,
                                currency = selectedCurrency,
                                photoBase64 = selectedPhotoBase64,
                                photoMimeType = selectedPhotoMime,
                                removePhoto = removePhoto,
                            ) {
                                password = ""
                                removePhoto = false
                            }
                        }) {
                            Text("Save Changes")
                        }
                        TextButton(onClick = onLogout) {
                            Text("Logout", color = Color(0xFFD32F2F))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AnalysisScreen(vm: FinanceViewModel) {
    val balance = vm.summaryIncome - vm.summaryExpense
    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 88.dp)) {
        item {
            Text("Analysis", style = MaterialTheme.typography.headlineLarge, modifier = Modifier.padding(24.dp))
            MonthSelector(vm)
            Card(
                modifier = Modifier.padding(16.dp).fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFF7F9FF)),
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Summary -", style = MaterialTheme.typography.titleLarge)
                    Text("Expense ${formatCurrency(vm.summaryExpense, vm.preferredCurrency)}", color = Color(0xFFD32F2F))
                    Text("Income ${formatCurrency(vm.summaryIncome, vm.preferredCurrency)}", color = Color(0xFF2E7D32))
                    Divider()
                    Text("Total ${formatCurrency(balance, vm.preferredCurrency)}", fontWeight = FontWeight.SemiBold)
                }
            }
            Card(
                modifier = Modifier.padding(horizontal = 16.dp).fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFF7F9FF)),
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Average & Projected", style = MaterialTheme.typography.titleLarge)
                    AverageRow("Day", vm.summaryIncome / 30.0, vm.summaryExpense / 30.0, vm.preferredCurrency)
                    AverageRow("Week", vm.summaryIncome / 4.3, vm.summaryExpense / 4.3, vm.preferredCurrency)
                    AverageRow("Month", vm.summaryIncome, vm.summaryExpense, vm.preferredCurrency)
                }
            }
        }
    }
}

@Composable
private fun AverageRow(label: String, income: Double, expense: Double, currency: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label)
        Text(formatCurrency(income, currency), color = Color(0xFF2E7D32))
        Text(formatCurrency(expense, currency), color = Color(0xFFD32F2F))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TransactionsScreen(vm: FinanceViewModel, navController: NavHostController) {
    var showFilters by remember { mutableStateOf(false) }
    var searchExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(vm.selectedMonth, vm.selectedType, vm.selectedAccountId, vm.selectedCategory, vm.query) {
        vm.loadTransactions()
    }

    if (showFilters) {
        ModalBottomSheet(onDismissRequest = { showFilters = false }, sheetState = rememberModalBottomSheetState()) {
            Text("Filters", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.padding(16.dp))
            Text("Transaction Type", modifier = Modifier.padding(horizontal = 16.dp))
            LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(listOf("ALL", "INCOME", "EXPENSE", "TRANSFER")) { type ->
                    FilterChip(selected = vm.selectedType == type, onClick = { vm.selectedType = type }, label = { Text(type) })
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text("Account", modifier = Modifier.padding(horizontal = 16.dp))
            LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(vm.accounts) { account ->
                    FilterChip(
                        selected = vm.selectedAccountId == account.id,
                        onClick = { vm.selectedAccountId = if (vm.selectedAccountId == account.id) null else account.id },
                        label = { Text(account.name) },
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text("Categories", modifier = Modifier.padding(horizontal = 16.dp))
            LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(vm.categories) { category ->
                    FilterChip(
                        selected = vm.selectedCategory == category,
                        onClick = { vm.selectedCategory = if (vm.selectedCategory == category) null else category },
                        label = { Text(category) },
                    )
                }
            }
            TextButton(
                onClick = { showFilters = false; vm.loadTransactions() },
                modifier = Modifier.align(Alignment.End).padding(16.dp),
            ) { Text("Apply") }
        }
    }

    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 90.dp)) {
        item {
            Text("Transaction", style = MaterialTheme.typography.headlineLarge, modifier = Modifier.padding(24.dp))
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MonthSelector(vm)
                IconButton(onClick = { showFilters = true }) { Icon(Icons.Filled.Menu, contentDescription = "Filters") }
            }
            Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.End) {
                IconButton(onClick = { searchExpanded = !searchExpanded }) {
                    Icon(Icons.Filled.Search, contentDescription = "Search")
                }
            }
            AnimatedVisibility(searchExpanded) {
                OutlinedTextField(
                    value = vm.query,
                    onValueChange = { vm.query = it },
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    label = { Text("Search note/category") },
                    trailingIcon = {
                        IconButton(onClick = { vm.query = "" }) { Icon(Icons.Filled.ArrowDropDown, contentDescription = "Clear") }
                    },
                )
            }
        }
        if (vm.transactions.isEmpty()) {
            item {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(top = 80.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text("No transactions available for the selected period.", style = MaterialTheme.typography.titleLarge)
                    Text("Tap + button to note your transactions")
                }
            }
        } else {
            val grouped = vm.transactions.groupBy { it.date }
            grouped.forEach { (date, items) ->
                item {
                    val net = items.sumOf { if (it.type == "EXPENSE") -it.amount else it.amount }
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(date, fontWeight = FontWeight.SemiBold)
                        Text(formatCurrency(net, vm.preferredCurrency), color = if (net >= 0) Color(0xFF2E7D32) else Color(0xFFD32F2F))
                    }
                }
                items(items) { tx ->
                    TransactionItem(
                        tx = tx,
                        defaultCurrency = vm.preferredCurrency,
                        onEdit = { navController.navigate("editor/${tx.type}/${tx.id}") },
                        onDelete = { vm.deleteTransaction(tx.id) {} },
                    )
                }
            }
        }
    }
}

@Composable
private fun CategoriesScreen(vm: FinanceViewModel) {
    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 88.dp)) {
        item {
            Text("Categories", style = MaterialTheme.typography.headlineLarge, modifier = Modifier.padding(24.dp))
            Card(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
            ) {
                Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    DonutChart(
                        breakdown = vm.breakdown,
                        currency = vm.preferredCurrency,
                        modifier = Modifier.size(240.dp),
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    if (vm.transactions.isEmpty()) {
                        Text("No transactions available for the selected period.")
                        Text("Tap + button to note your transactions")
                    }
                }
            }
        }
    }
}

@Composable
private fun TransactionItem(tx: TransactionDto, defaultCurrency: String, onEdit: () -> Unit, onDelete: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .clickable(onClick = onEdit),
        colors = CardDefaults.cardColors(containerColor = Color.White),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFFE8F0FF)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(tx.category.take(1))
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(tx.category, fontWeight = FontWeight.Medium)
                    val subtitle = if (tx.type == "TRANSFER") "${tx.accountId ?: "-"} \u2192 ${tx.toAccountId ?: "-"}" else tx.time ?: tx.date
                    Text(subtitle, color = Color(0xFF6B7280))
                    tx.note?.takeIf { it.isNotBlank() }?.let { Text(it, color = Color(0xFF9CA3AF), maxLines = 1) }
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                val prefix = if (tx.type == "EXPENSE") "-" else "+"
                val amountColor = if (tx.type == "EXPENSE") Color(0xFFD32F2F) else Color(0xFF2E7D32)
                Text("$prefix${formatCurrency(abs(tx.amount), tx.currency ?: defaultCurrency)}", color = amountColor, fontWeight = FontWeight.SemiBold)
                Row {
                    TextButton(onClick = onEdit, contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)) { Text("Edit") }
                    TextButton(onClick = onDelete, contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)) { Text("Delete") }
                }
            }
        }
    }
}

@Composable
private fun SummaryCard(
    title: String,
    amount: Double,
    currency: String,
    gradient: Brush,
    modifier: Modifier = Modifier,
    amountColor: Color,
) {
    Card(
        modifier = modifier.height(120.dp),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(gradient)
                .padding(16.dp),
        ) {
            Column(verticalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxSize()) {
                Text(title, color = amountColor.copy(alpha = 0.75f), fontWeight = FontWeight.SemiBold)
                Text(formatCurrency(amount, currency), color = amountColor, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun SectionTitle(title: String, action: String? = null, onClick: (() -> Unit)? = null) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
        if (action != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.clickable(enabled = onClick != null) { onClick?.invoke() },
            ) {
                Text(action, color = Color(0xFF2F6DF6))
                Icon(Icons.Filled.ArrowForwardIos, contentDescription = null, tint = Color(0xFF2F6DF6), modifier = Modifier.size(14.dp))
            }
        }
    }
}

@Composable
private fun DonutChart(breakdown: List<ReportItemDto>, currency: String, modifier: Modifier = Modifier) {
    val fallback = listOf(Color(0xFFC7CBD3), Color(0xFFB7BEC9), Color(0xFFAAB4C1), Color(0xFF98A5B6))
    val slices = if (breakdown.isEmpty()) listOf(25f, 25f, 25f, 25f) else breakdown.take(6).map { it.percentage.toFloat().coerceAtLeast(0f) }
    val colors = if (breakdown.isEmpty()) fallback else listOf(
        Color(0xFFF44336),
        Color(0xFFE91E63),
        Color(0xFF9C27B0),
        Color(0xFF673AB7),
        Color(0xFF3F51B5),
        Color(0xFF2196F3),
    )
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            var startAngle = -90f
            slices.forEachIndexed { index, value ->
                val sweep = if (breakdown.isEmpty()) 90f else 360f * (value / 100f)
                drawArc(
                    color = colors[index % colors.size],
                    startAngle = startAngle,
                    sweepAngle = sweep,
                    useCenter = false,
                    style = Stroke(width = 36f, cap = StrokeCap.Butt),
                    size = Size(size.width, size.height),
                )
                startAngle += sweep
            }
        }
        Text(formatCurrency(breakdown.sumOf { it.total }, currency), fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun TransactionEditorScreen(
    vm: FinanceViewModel,
    initialType: String,
    transactionId: Long,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    var type by remember { mutableStateOf(initialType) }
    var amount by remember { mutableStateOf("") }
    var date by remember { mutableStateOf(LocalDate.now().toString()) }
    var time by remember { mutableStateOf(LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"))) }
    var note by remember { mutableStateOf("") }
    val categoryOptions = when (type) {
        "INCOME" -> if (vm.incomeCategories.isEmpty()) listOf("Salary") else vm.incomeCategories
        "EXPENSE" -> vm.expenseCategories
        else -> emptyList()
    }
    var category by remember { mutableStateOf(categoryOptions.firstOrNull().orEmpty()) }
    var currency by remember { mutableStateOf(vm.preferredCurrency) }
    var accountId by remember { mutableStateOf(vm.accounts.firstOrNull()?.id) }
    var fromAccountId by remember { mutableStateOf(vm.accounts.firstOrNull()?.id) }
    var toAccountId by remember { mutableStateOf(vm.accounts.getOrNull(1)?.id ?: vm.accounts.firstOrNull()?.id) }
    var showDatePicker by remember { mutableStateOf(false) }
    val editingTx = remember(transactionId, vm.transactions) { vm.transactions.firstOrNull { it.id == transactionId } }

    LaunchedEffect(editingTx?.id) {
        if (editingTx != null) {
            type = editingTx.type
            amount = editingTx.amount.toString()
            date = editingTx.date
            time = editingTx.time ?: time
            note = editingTx.note ?: ""
            category = editingTx.category
            currency = editingTx.currency ?: vm.preferredCurrency
            accountId = editingTx.accountId
            fromAccountId = editingTx.accountId
            toAccountId = editingTx.toAccountId
        }
    }

    LaunchedEffect(type, vm.incomeCategories, vm.expenseCategories) {
        if (type != "TRANSFER" && categoryOptions.isNotEmpty() && category !in categoryOptions) {
            category = categoryOptions.first()
        }
    }

    if (showDatePicker) {
        val current = runCatching { LocalDate.parse(date) }.getOrElse { LocalDate.now() }
        DatePickerDialog(
            context,
            { _, year, month, dayOfMonth ->
                date = LocalDate.of(year, month + 1, dayOfMonth).toString()
                showDatePicker = false
            },
            current.year,
            current.monthValue - 1,
            current.dayOfMonth,
        ).apply {
            setOnDismissListener { showDatePicker = false }
        }.show()
    }

    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 32.dp)) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, contentDescription = "Back") }
                Text("New Transaction", style = MaterialTheme.typography.headlineLarge)
            }
            Text("TRANSACTION TYPE", modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp), fontWeight = FontWeight.SemiBold, color = Color(0xFF4B5563))
            Card(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                    listOf("INCOME", "EXPENSE", "TRANSFER").forEachIndexed { index, option ->
                        SegmentedButton(
                            selected = type == option,
                            onClick = { type = option },
                            shape = androidx.compose.material3.SegmentedButtonDefaults.itemShape(index = index, count = 3),
                            label = { Text(option.lowercase().replaceFirstChar { it.uppercaseChar() }) },
                            icon = { if (type == option) Icon(Icons.Filled.Check, contentDescription = null) },
                        )
                    }
                }
            }
            Text("DETAILS", modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp), fontWeight = FontWeight.SemiBold, color = Color(0xFF4B5563))
            Card(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = amount, onValueChange = { amount = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Amount") })
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = date,
                            onValueChange = {},
                            readOnly = true,
                            modifier = Modifier
                                .weight(1f)
                                .clickable { showDatePicker = true },
                            label = { Text("Select Date") },
                        )
                        OutlinedTextField(value = time, onValueChange = { time = it }, modifier = Modifier.weight(1f), label = { Text("Select Time") })
                    }
                    OutlinedTextField(value = note, onValueChange = { note = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Notes") })
                    PickerRow(
                        label = "Currency: $currency",
                        values = supportedCurrencies,
                        onSelect = { currency = it },
                    )
                }
            }
            if (type != "TRANSFER") {
                Text("SELECT CATEGORY", modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp), fontWeight = FontWeight.SemiBold, color = Color(0xFF4B5563))
                PickerRow(label = category.ifBlank { "Choose category" }, values = categoryOptions, onSelect = { category = it })
                Text("SELECT ACCOUNT", modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp), fontWeight = FontWeight.SemiBold, color = Color(0xFF4B5563))
                PickerRow(
                    label = vm.accounts.firstOrNull { it.id == accountId }?.name ?: "Choose account",
                    values = vm.accounts.map { it.name },
                    onSelect = { selected -> accountId = vm.accounts.firstOrNull { it.name == selected }?.id },
                )
            } else {
                Text("FROM ACCOUNT", modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp), fontWeight = FontWeight.SemiBold, color = Color(0xFF4B5563))
                PickerRow(
                    label = vm.accounts.firstOrNull { it.id == fromAccountId }?.name ?: "Choose account",
                    values = vm.accounts.map { it.name },
                    onSelect = { selected -> fromAccountId = vm.accounts.firstOrNull { it.name == selected }?.id },
                )
                Text("TO ACCOUNT", modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp), fontWeight = FontWeight.SemiBold, color = Color(0xFF4B5563))
                PickerRow(
                    label = vm.accounts.firstOrNull { it.id == toAccountId }?.name ?: "Choose account",
                    values = vm.accounts.map { it.name },
                    onSelect = { selected -> toAccountId = vm.accounts.firstOrNull { it.name == selected }?.id },
                )
            }
            Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 24.dp), horizontalArrangement = Arrangement.End) {
                FloatingActionButton(
                    onClick = {
                        vm.saveTransaction(
                            transactionId = transactionId,
                            amount = amount.toDoubleOrNull() ?: 0.0,
                            type = type,
                            date = date,
                            time = time,
                            note = note.ifBlank { null },
                            category = if (type == "TRANSFER") null else category,
                            currency = currency,
                            accountId = if (type == "TRANSFER") null else accountId,
                            fromAccountId = if (type == "TRANSFER") fromAccountId else null,
                            toAccountId = if (type == "TRANSFER") toAccountId else null,
                            onSaved = onBack,
                        )
                    },
                    containerColor = Color(0xFFDDE8FF),
                ) {
                    Row(modifier = Modifier.padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Check, contentDescription = "Save")
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(if (transactionId > 0) "Update" else "Save")
                    }
                }
            }
        }
    }
}

@Composable
private fun PickerRow(label: String, values: List<String>, onSelect: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).clickable { expanded = !expanded },
        colors = CardDefaults.cardColors(containerColor = Color.White),
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(label)
                Icon(Icons.Filled.ArrowForwardIos, contentDescription = null, modifier = Modifier.size(14.dp))
            }
            AnimatedVisibility(expanded) {
                Column(modifier = Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    values.forEach {
                        Text(it, modifier = Modifier.clickable { onSelect(it); expanded = false })
                    }
                }
            }
        }
    }
}

private fun formatCurrency(value: Double, currency: String): String {
    val symbol = when (currency.uppercase()) {
        "USD" -> "$"
        "EUR" -> "EUR "
        "THB" -> "THB "
        "MMK" -> "MMK "
        "JPY" -> "JPY "
        "SGD" -> "SGD "
        else -> "${currency.uppercase()} "
    }
    return if (symbol == "$") {
        String.format("$%.1f", value)
    } else {
        String.format("%s%.1f", symbol, value)
    }
}

private fun base64ToImageBitmap(base64: String) = try {
    val bytes = Base64.decode(base64, Base64.DEFAULT)
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
} catch (_: Exception) {
    null
}

private data class PhotoEncodingResult(
    val ok: Boolean,
    val base64: String? = null,
    val mime: String? = null,
    val error: String? = null,
)

private fun uriToBase64(context: android.content.Context, uri: Uri): PhotoEncodingResult {
    return try {
        val mime = context.contentResolver.getType(uri)?.takeIf { it.startsWith("image/") } ?: "image/jpeg"
        val source = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: return PhotoEncodingResult(ok = false, error = "Unable to open selected image")

        val maxBytes = 2 * 1024 * 1024
        val finalBytes = if (source.size <= maxBytes) {
            source
        } else {
            val bitmap = BitmapFactory.decodeByteArray(source, 0, source.size)
                ?: return PhotoEncodingResult(ok = false, error = "Selected image is not valid")

            compressBitmapUnderLimit(bitmap, maxBytes)
                ?: return PhotoEncodingResult(ok = false, error = "Image is too large. Please choose a smaller one.")
        }

        PhotoEncodingResult(
            ok = true,
            base64 = Base64.encodeToString(finalBytes, Base64.NO_WRAP),
            mime = if (mime.startsWith("image/")) mime else "image/jpeg",
        )
    } catch (e: Exception) {
        PhotoEncodingResult(ok = false, error = e.message ?: "Failed to read image")
    }
}

private fun compressBitmapUnderLimit(bitmap: Bitmap, maxBytes: Int): ByteArray? {
    var quality = 90
    while (quality >= 40) {
        val out = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)
        val data = out.toByteArray()
        if (data.size <= maxBytes) return data
        quality -= 10
    }
    return null
}
