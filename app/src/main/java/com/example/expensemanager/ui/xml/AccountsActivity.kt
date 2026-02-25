package com.example.expensemanager.ui.xml

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.expensemanager.data.ExpenseRepository
import com.example.expensemanager.databinding.ActivityAccountsBinding
import com.example.expensemanager.model.AccountDto

class AccountsActivity : AppCompatActivity() {
    private lateinit var binding: ActivityAccountsBinding
    private lateinit var repository: ExpenseRepository
    private lateinit var adapter: AccountsAdapter

    private val onAccountClick: (AccountDto) -> Unit = { account ->
        startActivity(
            Intent(this, CreateAccountActivity::class.java)
                .putExtra("id", account.id)
                .putExtra("name", account.name)
                .putExtra("type", account.type)
                .putExtra("currency", account.currency)
                .putExtra("openingBalance", account.openingBalance)
                .putExtra("currentBalance", account.currentBalance ?: account.openingBalance)
                .putExtra("color", account.color)
                .putExtra("icon", account.icon),
        )
    }

    private val onAccountDelete: (AccountDto) -> Unit = { account ->
        AlertDialog.Builder(this)
            .setTitle("Delete account")
            .setMessage("Delete ${account.name}?")
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Delete") { _, _ ->
                repository.deleteAccount(account.id) { result ->
                    runOnUiThread {
                        result.onSuccess {
                            toast("Account deleted")
                            loadAccounts()
                        }.onFailure {
                            toast("Delete failed: ${it.message ?: "unknown error"}")
                        }
                    }
                }
            }
            .show()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAccountsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        repository = ExpenseRepository.getInstance(applicationContext)
        adapter = AccountsAdapter(
            displayCurrency = repository.session().getPreferredCurrency(),
            onClick = onAccountClick,
            onDelete = onAccountDelete,
        )
        binding.accountsList.layoutManager = LinearLayoutManager(this)
        binding.accountsList.adapter = adapter

        binding.accountBack.setOnClickListener { finish() }
        binding.addAccountFab.setOnClickListener {
            startActivity(Intent(this, CreateAccountActivity::class.java))
        }

        loadAccounts()
    }

    override fun onResume() {
        super.onResume()
        loadAccounts()
    }

    private fun loadAccounts() {
        repository.getAccounts { result ->
            runOnUiThread {
                result.onSuccess { accounts ->
                    binding.accountCount.text = "${accounts.size} account(s)"
                    adapter.submit(accounts)
                }.onFailure {
                    binding.accountCount.text = "0 account(s)"
                    adapter.submit(emptyList())
                    toast("Failed to load accounts: ${it.message ?: "unknown error"}")
                }
            }
        }
    }

    private fun toast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }
}
