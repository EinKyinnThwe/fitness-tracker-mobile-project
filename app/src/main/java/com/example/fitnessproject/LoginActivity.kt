package com.example.fitnessproject

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.util.Patterns
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.fitnessproject.api.ApiClient
import com.example.fitnessproject.databinding.ActivityLoginBinding
import com.example.fitnessproject.network.LoginRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException

class LoginActivity : AppCompatActivity() {
    lateinit var binding: ActivityLoginBinding
    private lateinit var sessionManager: SessionManager
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        sessionManager = SessionManager(applicationContext)

        // If user is already logged in, redirect to HomeActivity
        if (sessionManager.isLoggedIn()) {
            startActivity(Intent(this, HomeActivity::class.java))
            finish()
        }

        // Login Btn
        binding.loginBtn.setOnClickListener {
            handleLogin()
        }

        // Register Btn
        binding.registerLinkBtn.setOnClickListener {
            startActivity(Intent(this, RegisterActivity::class.java))
        }
    }

    // Handle Login
    private fun handleLogin() {
        val identifier = binding.loginEmail.text.toString().trim()
        val password = binding.loginPassword.text.toString().trim()

        if (!validateInputs(identifier, password)) {
            return
        }

        // Use coroutines to make the network call on a background thread
        lifecycleScope.launch(Dispatchers.IO) {
            try {
                val request = LoginRequest(identifier, password)
                val response = ApiClient.instance.loginUser(request)

                if (response.isSuccessful && response.body() != null) {
                    val loginResponse = response.body()!!
                    if (loginResponse.status) {
                        // Login Successful
                        val user = loginResponse.user
                        if (user != null) {
                            val username = user.username ?: ""
                            val email = user.email ?: ""
                            sessionManager.createdLoginSession(user.id, email, username)
                            val intent = Intent(this@LoginActivity, HomeActivity::class.java)
                            startActivity(intent)
                            finish()
                        }
                    } else {
                        // Login Failed
                        withContext(Dispatchers.Main) {
                            Toast.makeText(this@LoginActivity, loginResponse.message, Toast.LENGTH_LONG).show()
                        }
                    }
                } else {
                    // Handle API Errors
                    withContext(Dispatchers.Main) {
                        Toast.makeText(this@LoginActivity, "API Error: ${response.message()}",
                            Toast.LENGTH_LONG).show()
                    }
                }
            } catch (e: IOException) {
                // Handle Network Errors eg. no internet connection
                Log.e("error", "error", e)
                withContext(Dispatchers.Main) {
                    Toast.makeText(this@LoginActivity, "Network Error: Please check your internet connection",
                        Toast.LENGTH_LONG).show()
                }
            } catch (e: Exception) {
                // Handle Unexpected Error
                Log.e("error", "error", e)
                withContext(Dispatchers.Main) {
                    Toast.makeText(this@LoginActivity, "${e.message}", //An unexpected error occurred:
                        Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    // Input Validations
    private fun validateInputs(email: String, password: String): Boolean {

        if (email.isEmpty()) {
            binding.loginEmail.error = "Email is required"
            binding.loginEmail.requestFocus()
            return false
        }

        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            binding.loginEmail.error = "Please enter a valid email"
            binding.loginEmail.requestFocus()
            return false
        }
        if (password.isEmpty()) {
            binding.loginPassword.error = "Password is required"
            binding.loginPassword.requestFocus()
            return false
        }
        return true
    }
}