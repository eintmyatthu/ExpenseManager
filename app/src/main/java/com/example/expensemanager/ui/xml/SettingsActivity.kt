package com.example.expensemanager.ui.xml

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatDelegate
import androidx.appcompat.app.AppCompatActivity
import com.example.expensemanager.LoginActivity
import com.example.expensemanager.data.ExpenseRepository
import com.example.expensemanager.databinding.ActivitySettingsBinding

class SettingsActivity : AppCompatActivity() {
    private lateinit var binding: ActivitySettingsBinding
    private lateinit var repository: ExpenseRepository
    private val themeLabels = arrayOf("Light", "Dark", "Set by battery saver", "System Default")
    private val themeModes = intArrayOf(
        AppCompatDelegate.MODE_NIGHT_NO,
        AppCompatDelegate.MODE_NIGHT_YES,
        AppCompatDelegate.MODE_NIGHT_AUTO_BATTERY,
        AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        repository = ExpenseRepository.getInstance(applicationContext)

        binding.settingsBack.setOnClickListener { finish() }
        updateThemeLabel()
        updateCurrencyLabel()

        binding.settingsProfile.setOnClickListener {
            startActivity(Intent(this, ProfileUpdateActivity::class.java))
        }
        binding.settingsCurrency.setOnClickListener {
            startActivity(Intent(this, CurrencySettingsActivity::class.java))
        }
        binding.settingsTheme.setOnClickListener { showThemeDialog() }
        binding.settingsAbout.setOnClickListener { toast("Expense Manager v1.0") }

        binding.settingsLogout.setOnClickListener {
            repository.session().clearSession()
            startActivity(Intent(this, LoginActivity::class.java))
            finishAffinity()
        }
    }

    override fun onResume() {
        super.onResume()
        updateCurrencyLabel()
        updateThemeLabel()
    }

    private fun showThemeDialog() {
        val currentMode = repository.session().getThemeMode()
        val checked = themeModes.indexOf(currentMode).takeIf { it >= 0 } ?: 3
        AlertDialog.Builder(this)
            .setTitle("Choose Theme")
            .setSingleChoiceItems(themeLabels, checked) { dialog, which ->
                val mode = themeModes[which]
                repository.session().saveThemeMode(mode)
                AppCompatDelegate.setDefaultNightMode(mode)
                updateThemeLabel()
                recreate()
                dialog.dismiss()
            }
            .show()
    }

    private fun updateThemeLabel() {
        val label = when (AppCompatDelegate.getDefaultNightMode()) {
            AppCompatDelegate.MODE_NIGHT_NO -> "Light"
            AppCompatDelegate.MODE_NIGHT_YES -> "Dark"
            AppCompatDelegate.MODE_NIGHT_AUTO_BATTERY -> "Set by battery saver"
            else -> "System Default"
        }
        binding.settingsThemeSub.text = label
    }

    private fun updateCurrencyLabel() {
        val current = repository.session().getPreferredCurrency()
        binding.settingsCurrencySub.text = "$current(${currencySymbol(current)})"
    }

    private fun currencySymbol(code: String): String {
        return when (code.uppercase()) {
            "USD" -> "$"
            "EUR" -> "€"
            "THB" -> "฿"
            "MMK" -> "Ks"
            "SGD" -> "S$"
            else -> code.uppercase()
        }
    }

    private fun toast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }
}
