package com.example.expensemanager.ui.xml

import android.net.Uri
import android.os.Bundle
import android.util.Base64
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.example.expensemanager.data.ExpenseRepository
import com.example.expensemanager.databinding.ActivityProfileUpdateBinding
import com.example.expensemanager.model.UpdateProfileRequest

class ProfileUpdateActivity : AppCompatActivity() {
    private lateinit var binding: ActivityProfileUpdateBinding
    private lateinit var repository: ExpenseRepository

    private var selectedPhotoBase64: String? = null
    private var selectedPhotoMime: String? = null
    private var removePhoto: Boolean = false

    private val pickPhoto = registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri == null) return@registerForActivityResult
        val mime = contentResolver.getType(uri) ?: "image/jpeg"
        runCatching {
            contentResolver.openInputStream(uri)?.use { input ->
                val bytes = input.readBytes()
                selectedPhotoBase64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
                selectedPhotoMime = mime
                removePhoto = false
                binding.profileAvatar.setImageURI(uri)
            }
        }.onFailure {
            Toast.makeText(this, "Failed to load photo", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityProfileUpdateBinding.inflate(layoutInflater)
        setContentView(binding.root)

        repository = ExpenseRepository.getInstance(applicationContext)
        binding.profileBack.setOnClickListener { finish() }
        binding.profilePickPhoto.setOnClickListener { pickPhoto.launch("image/*") }
        binding.profileRemovePhoto.setOnClickListener {
            selectedPhotoBase64 = null
            selectedPhotoMime = null
            removePhoto = true
            binding.profileAvatar.setImageResource(android.R.drawable.ic_menu_myplaces)
        }
        binding.profileSave.setOnClickListener { saveProfile() }

        loadProfile()
    }

    private fun loadProfile() {
        repository.getProfile { result ->
            runOnUiThread {
                result.onSuccess { user ->
                    binding.profileName.setText(user.name)
                    binding.profileEmail.setText(user.email)
                }.onFailure {
                    Toast.makeText(this, "Failed to load profile", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun saveProfile() {
        val name = binding.profileName.text?.toString()?.trim().orEmpty()
        val email = binding.profileEmail.text?.toString()?.trim().orEmpty()
        val password = binding.profilePassword.text?.toString()?.trim().orEmpty()
        if (name.isBlank() || email.isBlank()) {
            Toast.makeText(this, "Name and email are required", Toast.LENGTH_SHORT).show()
            return
        }
        repository.updateProfile(
            UpdateProfileRequest(
                name = name,
                email = email,
                password = password.ifBlank { null },
                photoBase64 = selectedPhotoBase64,
                photoMimeType = selectedPhotoMime,
                removePhoto = if (removePhoto) true else null,
            )
        ) { result ->
            runOnUiThread {
                result.onSuccess { user ->
                    val token = repository.session().getToken().orEmpty()
                    repository.session().saveSession(token, user.name, user.email, user.preferredCurrency ?: repository.session().getPreferredCurrency())
                    Toast.makeText(this, "Profile updated", Toast.LENGTH_SHORT).show()
                    setResult(RESULT_OK)
                    finish()
                }.onFailure {
                    Toast.makeText(this, "Update failed: ${it.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
}
