package com.example.expensemanager

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.expensemanager.data.ExpenseRepository
import com.example.expensemanager.databinding.ActivitySignupBinding

class SignupActivity : AppCompatActivity() {
    private lateinit var binding: ActivitySignupBinding
    private lateinit var repository: ExpenseRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySignupBinding.inflate(layoutInflater)
        setContentView(binding.root)

        repository = ExpenseRepository.getInstance(applicationContext)

        binding.signupButton.setOnClickListener {
            val name = binding.signupName.text?.toString()?.trim().orEmpty()
            val email = binding.signupEmail.text?.toString()?.trim().orEmpty()
            val password = binding.signupPassword.text?.toString().orEmpty()
            val confirmPassword = binding.signupConfirmPassword.text?.toString().orEmpty()

            binding.signupNameLayout.error = null
            binding.signupEmailLayout.error = null
            binding.signupPasswordLayout.error = null
            binding.signupConfirmPasswordLayout.error = null

            if (name.isBlank()) {
                binding.signupNameLayout.error = "Name is required"
                return@setOnClickListener
            }

            if (email.isBlank()) {
                binding.signupEmailLayout.error = "Email is required"
                return@setOnClickListener
            }

            if (password.length < 6) {
                binding.signupPasswordLayout.error = "Password must be at least 6 characters"
                return@setOnClickListener
            }

            if (confirmPassword.isBlank()) {
                binding.signupConfirmPasswordLayout.error = "Please confirm your password"
                return@setOnClickListener
            }

            if (password != confirmPassword) {
                binding.signupConfirmPasswordLayout.error = "Passwords do not match"
                return@setOnClickListener
            }

            binding.signupButton.isEnabled = false
            repository.signup(name, email, password) { result ->
                runOnUiThread {
                    binding.signupButton.isEnabled = true
                    result.onSuccess { auth ->
                        repository.session().saveSession(
                            auth.token,
                            auth.user.name,
                            auth.user.email,
                            auth.user.preferredCurrency ?: "USD",
                        )
                        startActivity(Intent(this, MainActivity::class.java))
                        finishAffinity()
                    }.onFailure {
                        Toast.makeText(this, "Signup failed: ${it.message}", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }

        binding.signupLoginLink.setOnClickListener {
            finish()
        }
    }
}
