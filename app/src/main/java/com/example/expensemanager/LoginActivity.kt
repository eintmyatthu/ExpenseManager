package com.example.expensemanager

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.expensemanager.data.ExpenseRepository
import com.example.expensemanager.databinding.ActivityLoginBinding

class LoginActivity : AppCompatActivity() {
    private lateinit var binding: ActivityLoginBinding
    private lateinit var repository: ExpenseRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        repository = ExpenseRepository.getInstance(applicationContext)

        binding.loginButton.setOnClickListener {
            val email = binding.loginEmail.text?.toString()?.trim().orEmpty()
            val password = binding.loginPassword.text?.toString().orEmpty()

            if (email.isBlank() || password.isBlank()) {
                Toast.makeText(this, "Please enter email and password", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            binding.loginButton.isEnabled = false
            repository.login(email, password) { result ->
                runOnUiThread {
                    binding.loginButton.isEnabled = true
                    result.onSuccess { auth ->
                        repository.session().saveSession(
                            auth.token,
                            auth.user.name,
                            auth.user.email,
                            auth.user.preferredCurrency ?: "USD",
                        )
                        startActivity(Intent(this, MainActivity::class.java))
                        finish()
                    }.onFailure {
                        Toast.makeText(this, "Login failed: ${it.message}", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }

        binding.loginSignupLink.setOnClickListener {
            startActivity(Intent(this, SignupActivity::class.java))
        }
    }
}
