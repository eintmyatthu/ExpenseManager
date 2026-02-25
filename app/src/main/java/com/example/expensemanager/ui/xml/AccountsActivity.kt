package com.example.expensemanager.ui.xml

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.expensemanager.data.ExpenseRepository
import com.example.expensemanager.databinding.ActivityAccountsBinding

class AccountsActivity : AppCompatActivity() {
    private lateinit var binding: ActivityAccountsBinding
    private lateinit var repository: ExpenseRepository
    private val adapter = AccountsAdapter(onClick = { account ->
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
    })

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAccountsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        repository = ExpenseRepository.getInstance(applicationContext)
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
                    toast("Failed to load accounts")
                }
            }
        }
    }

    private fun toast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }
}
