package com.example.expensemanager.ui.xml

import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.expensemanager.data.ExpenseRepository
import com.example.expensemanager.databinding.ActivityCategoryManageBinding

class CategoryManageActivity : AppCompatActivity() {
    private lateinit var binding: ActivityCategoryManageBinding
    private lateinit var repository: ExpenseRepository
    private val adapter = CategoryManageAdapter(
        onClick = { openEditor(it.id, it.name, it.kind, it.color, it.icon) },
        onDelete = { confirmDeleteCategory(it.id, it.name) },
    )

    private var currentKind = "EXPENSE"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityCategoryManageBinding.inflate(layoutInflater)
        setContentView(binding.root)

        repository = ExpenseRepository.getInstance(applicationContext)
        binding.categoryManageList.layoutManager = LinearLayoutManager(this)
        binding.categoryManageList.adapter = adapter

        binding.categoryManageBack.setOnClickListener { finish() }
        binding.addCategoryFab.setOnClickListener {
            startActivity(Intent(this, CreateCategoryActivity::class.java).putExtra("kind", currentKind))
        }

        binding.categoryTabs.addOnTabSelectedListener(object : com.google.android.material.tabs.TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: com.google.android.material.tabs.TabLayout.Tab?) {
                currentKind = if (tab?.position == 1) "INCOME" else "EXPENSE"
                loadCategories()
            }
            override fun onTabUnselected(tab: com.google.android.material.tabs.TabLayout.Tab?) = Unit
            override fun onTabReselected(tab: com.google.android.material.tabs.TabLayout.Tab?) = Unit
        })

        loadCategories()
    }

    override fun onResume() {
        super.onResume()
        loadCategories()
    }

    private fun loadCategories() {
        repository.getCategories(currentKind) { result ->
            runOnUiThread {
                val rows = result.getOrDefault(emptyList())
                if (rows.isNotEmpty()) {
                    adapter.submit(rows)
                    binding.categoryCount.text = "${rows.size} categories"
                } else {
                    // Fallback for backends that ignore/handle kind query inconsistently.
                    repository.getCategories(null) { allResult ->
                        runOnUiThread {
                            val filtered = allResult.getOrDefault(emptyList())
                                .filter { it.kind.equals(currentKind, ignoreCase = true) }
                            adapter.submit(filtered)
                            binding.categoryCount.text = "${filtered.size} categories"
                        }
                    }
                }
            }
        }
    }

    private fun openEditor(id: Long, name: String, kind: String, color: String?, icon: String?) {
        startActivity(
            Intent(this, CreateCategoryActivity::class.java)
                .putExtra("id", id)
                .putExtra("name", name)
                .putExtra("kind", kind)
                .putExtra("color", color)
                .putExtra("icon", icon),
        )
    }

    private fun confirmDeleteCategory(id: Long, name: String) {
        AlertDialog.Builder(this)
            .setTitle("Delete category")
            .setMessage("Delete category \"$name\"?")
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Delete") { _, _ ->
                repository.deleteCategory(id) { result ->
                    runOnUiThread {
                        result.onSuccess {
                            Toast.makeText(this, "Category deleted", Toast.LENGTH_SHORT).show()
                            loadCategories()
                        }.onFailure {
                            Toast.makeText(this, "Delete failed: ${it.message}", Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            }
            .show()
    }
}
