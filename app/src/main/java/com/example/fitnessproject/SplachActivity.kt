package com.example.fitnessproject

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.example.fitnessproject.databinding.ActivitySplachBinding

class SplachActivity : AppCompatActivity() {
    lateinit var binding: ActivitySplachBinding
    private lateinit var sessionManager: SessionManager
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySplachBinding.inflate(layoutInflater)
        setContentView(binding.root)

        sessionManager = SessionManager(applicationContext)

        if (sessionManager.isFirstTimeLaunch()) {
            binding.getStartedBtn.setOnClickListener {
                sessionManager.setFirstTimeLaunch(false)
                startActivity(Intent(this, LoginActivity::class.java))
                finish()
            }
        } else {
            if (sessionManager.isLoggedIn()) {
                startActivity(Intent(this, HomeActivity::class.java))
                finish()
            } else {
                startActivity(Intent(this, LoginActivity::class.java))
            }
        }
    }
}