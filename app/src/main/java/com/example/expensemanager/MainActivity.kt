package com.example.expensemanager

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.example.expensemanager.data.ExpenseRepository
import com.example.expensemanager.databinding.ActivityMainBinding
import com.example.expensemanager.ui.xml.AnalysisFragment
import com.example.expensemanager.ui.xml.CategoriesFragment
import com.example.expensemanager.ui.xml.HomeFragment
import com.example.expensemanager.ui.xml.TransactionsFragment

class MainActivity : AppCompatActivity() {
    private lateinit var repository: ExpenseRepository
    private lateinit var binding: ActivityMainBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        repository = ExpenseRepository.getInstance(applicationContext)

        if (!repository.session().isLoggedIn()) {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
            return
        }

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        if (savedInstanceState == null) {
            supportFragmentManager.beginTransaction()
                .replace(binding.mainFragmentContainer.id, HomeFragment())
                .commit()
        }

        binding.bottomNav.setOnItemSelectedListener { item ->
            val fragment = when (item.itemId) {
                R.id.nav_home -> HomeFragment()
                R.id.nav_analysis -> AnalysisFragment()
                R.id.nav_transaction -> TransactionsFragment()
                R.id.nav_categories -> CategoriesFragment()
                else -> HomeFragment()
            }
            supportFragmentManager.beginTransaction()
                .replace(binding.mainFragmentContainer.id, fragment)
                .commit()
            true
        }
    }
}
