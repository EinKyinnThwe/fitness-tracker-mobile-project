package com.example.fitnessproject

import android.content.Intent
import android.os.Bundle
import android.util.Patterns
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.fitnessproject.api.ApiClient
import com.example.fitnessproject.databinding.ActivityRegisterBinding
import com.example.fitnessproject.network.RegisterRequest
import kotlinx.coroutines.launch

class RegisterActivity : AppCompatActivity() {
    lateinit var binding: ActivityRegisterBinding
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityRegisterBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.registerBtn.setOnClickListener {
            handleRegistration()
        }

        binding.registerLoginBtn.setOnClickListener {
            startActivity(Intent(this, LoginActivity::class.java))
        }
    }

    // Handle Registration
    private fun handleRegistration() {
        val username = binding.registerUsername.text.toString().trim()
        val email = binding.registerEmail.text.toString().trim()
        val password = binding.registerPassword.text.toString().trim()
        val confirmPassword = binding.registerConfirmPassword.text.toString().trim()

        if (!validateInputs(username, email, password, confirmPassword)) {
            return
        }

        // Use coroutines to make the network call on a background thread
        lifecycleScope.launch {
            try {
                val request = RegisterRequest(username, email, password)
                val response = ApiClient.instance.registerUser(request)

                if (response.isSuccessful && response.body() != null) {
                    val registerResponse = response.body()!!
                    if (registerResponse.status) {
                        // Registration Successful
                        Toast.makeText(this@RegisterActivity, registerResponse.message, Toast.LENGTH_LONG).show()
                        val intent = Intent(this@RegisterActivity, LoginActivity::class.java)
                        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                        startActivity(intent)
                        finish()
                    } else {
                        // Registration Failed
                        Toast.makeText(this@RegisterActivity, registerResponse.message, Toast.LENGTH_LONG).show()
                    }
                } else {
                    // Handle Server Error
                    Toast.makeText(this@RegisterActivity, "An error occurred: ${response.message()}",
                        Toast.LENGTH_LONG).show()
                }
            } catch (e: Exception) {
                // Handle Network Error
                Toast.makeText(this@RegisterActivity, "Network error: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    // Validation Inputs
    private fun validateInputs(username: String, email: String, password: String, confirmPassword: String) : Boolean {
        if (username.isEmpty()) {
            binding.registerUsername.error = "Username is required"
            binding.registerUsername.requestFocus()
            return false
        }

        if (email.isEmpty()) {
            binding.registerEmail.error = "Email is required"
            binding.registerEmail.requestFocus()
            return false
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            binding.registerEmail.error = "Enter a valid email"
            binding.registerEmail.requestFocus()
            return false
        }
        if (password.isEmpty()) {
            binding.registerPassword.error = "Password is required"
            binding.registerPassword.requestFocus()
            return false
        }
        if (password.length < 6) {
            binding.registerPassword.error = "Password must be at least 6 characters"
            binding.registerPassword.requestFocus()
            return false
        }
        if (confirmPassword.isEmpty()) {
            binding.registerConfirmPassword.error = "Confirm password is required"
            binding.registerConfirmPassword.requestFocus()
            return false
        }
        if (password != confirmPassword) {
            binding.registerConfirmPassword.error = "Passwords do not match"
            binding.registerConfirmPassword.requestFocus()
            return false
        }
        return true
    }
}