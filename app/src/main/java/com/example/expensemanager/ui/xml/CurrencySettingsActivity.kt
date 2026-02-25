package com.example.expensemanager.ui.xml

import android.graphics.Color
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.expensemanager.data.ExpenseRepository
import com.example.expensemanager.databinding.ActivityCurrencySettingsBinding
import com.example.expensemanager.databinding.BottomSheetCurrencyPickerBinding
import com.example.expensemanager.model.UpdateProfileRequest
import com.google.android.material.bottomsheet.BottomSheetDialog
import java.util.Currency
import java.util.Locale

class CurrencySettingsActivity : AppCompatActivity() {
    private lateinit var binding: ActivityCurrencySettingsBinding
    private lateinit var repository: ExpenseRepository

    private var selectedCurrency: String = "USD"
    private var selectedPosition: String = "SUFFIX"
    private var selectedNumberStyle: String = "COMMA"

    private val currencyOptions by lazy { buildCurrencyOptions() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityCurrencySettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        repository = ExpenseRepository.getInstance(applicationContext)
        selectedCurrency = repository.session().getPreferredCurrency()
        selectedPosition = repository.session().getCurrencyPosition()
        selectedNumberStyle = repository.session().getNumberFormatStyle()

        binding.currencyBack.setOnClickListener { finish() }
        binding.currencyPickCard.setOnClickListener { openCurrencyPicker() }
        binding.currencyPrefixCard.setOnClickListener { setPosition("PREFIX") }
        binding.currencySuffixCard.setOnClickListener { setPosition("SUFFIX") }
        binding.currencyPlainCard.setOnClickListener { setNumberStyle("PLAIN") }
        binding.currencyCommaCard.setOnClickListener { setNumberStyle("COMMA") }

        renderUi()
    }

    private fun openCurrencyPicker() {
        val dialog = BottomSheetDialog(this)
        val sheet = BottomSheetCurrencyPickerBinding.inflate(layoutInflater)
        dialog.setContentView(sheet.root)

        val adapter = CurrencyPickerAdapter { selected ->
            selectedCurrency = selected.code
            saveCurrencyToBackend()
            dialog.dismiss()
        }
        sheet.currencyList.layoutManager = LinearLayoutManager(this)
        sheet.currencyList.adapter = adapter
        adapter.submit(currencyOptions)

        sheet.currencySearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
            override fun afterTextChanged(s: Editable?) {
                val query = s?.toString()?.trim().orEmpty().lowercase()
                val filtered = if (query.isBlank()) currencyOptions else currencyOptions.filter {
                    it.country.lowercase().contains(query) ||
                        it.code.lowercase().contains(query) ||
                        it.name.lowercase().contains(query) ||
                        it.symbol.lowercase().contains(query)
                }
                adapter.submit(filtered)
            }
        })
        dialog.show()
    }

    private fun saveCurrencyToBackend() {
        repository.updateProfile(UpdateProfileRequest(preferredCurrency = selectedCurrency)) { result ->
            runOnUiThread {
                result.onSuccess { user ->
                    val token = repository.session().getToken().orEmpty()
                    repository.session().saveSession(token, user.name, user.email, user.preferredCurrency ?: selectedCurrency)
                    renderUi()
                    setResult(RESULT_OK)
                }.onFailure {
                    Toast.makeText(this, "Failed to update currency: ${it.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun setPosition(position: String) {
        selectedPosition = position
        repository.session().saveCurrencyPosition(position)
        MoneyFormatSettings.currencyPosition = position
        renderUi()
    }

    private fun setNumberStyle(style: String) {
        selectedNumberStyle = style
        repository.session().saveNumberFormatStyle(style)
        MoneyFormatSettings.numberFormatStyle = if (style == "PLAIN") "PLAIN" else "COMMA"
        renderUi()
    }

    private fun renderUi() {
        binding.currencyValue.text = "${selectedCurrency}(${currencySymbolFor(selectedCurrency)})"

        updateCardSelection(binding.currencyPrefixCard, binding.currencyPrefixCheck, selectedPosition == "PREFIX")
        updateCardSelection(binding.currencySuffixCard, binding.currencySuffixCheck, selectedPosition == "SUFFIX")
        updateCardSelection(binding.currencyPlainCard, binding.currencyPlainCheck, selectedNumberStyle == "PLAIN")
        updateCardSelection(binding.currencyCommaCard, binding.currencyCommaCheck, selectedNumberStyle == "COMMA")
    }

    private fun buildCurrencyOptions(): List<CurrencyOption> {
        val displayLocale = Locale.getDefault()
        val countryByCurrencyCode = mutableMapOf<String, String>()

        Locale.getAvailableLocales().forEach { locale ->
            if (locale.country.isBlank()) return@forEach
            val currency = runCatching { Currency.getInstance(locale) }.getOrNull() ?: return@forEach
            countryByCurrencyCode.putIfAbsent(
                currency.currencyCode,
                Locale("", locale.country).getDisplayCountry(displayLocale).ifBlank { locale.country },
            )
        }

        return Currency.getAvailableCurrencies()
            .map { currency ->
                val code = currency.currencyCode
                CurrencyOption(
                    country = countryByCurrencyCode[code] ?: "International",
                    code = code,
                    symbol = runCatching { currency.getSymbol(displayLocale) }.getOrDefault(code),
                    name = runCatching { currency.getDisplayName(displayLocale) }.getOrDefault(code),
                )
            }
            .sortedBy { it.code }
    }

    private fun updateCardSelection(
        card: com.google.android.material.card.MaterialCardView,
        check: android.widget.ImageView,
        selected: Boolean,
    ) {
        if (selected) {
            card.strokeWidth = 2
            card.strokeColor = Color.parseColor("#2F6DF6")
            card.setCardBackgroundColor(Color.parseColor("#E7EEFF"))
            check.visibility = android.view.View.VISIBLE
        } else {
            card.strokeWidth = 1
            card.strokeColor = Color.parseColor("#EDEFF3")
            card.setCardBackgroundColor(Color.parseColor("#EDEFF3"))
            check.visibility = android.view.View.GONE
        }
    }
}
