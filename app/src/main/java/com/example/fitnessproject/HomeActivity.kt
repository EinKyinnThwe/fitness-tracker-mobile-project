package com.example.fitnessproject

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import com.example.fitnessproject.databinding.ActivityHomeBinding

class HomeActivity : AppCompatActivity() {
    lateinit var binding: ActivityHomeBinding
    private lateinit var sessionManager: SessionManager
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityHomeBinding.inflate(layoutInflater)
        setContentView(binding.root)

        sessionManager = SessionManager(applicationContext)
        sessionManager.checkLogin() // Ensure use is logged in

        // Set Default fragment to Home Fragment
        if (savedInstanceState == null) {
            loadFragment(createHomeFragment())
        }

        // Set up the bottom navigation listener
        binding.bottomNavigation.setOnItemSelectedListener {
            item ->
            val fragment: Fragment = when (item.itemId) {
                R.id.nav_home -> createHomeFragment()
                R.id.nav_records -> RecordsFragment()
                R.id.nav_goals -> GoalsFragment()
                R.id.nav_profile -> ProfileFragment()
                else -> createHomeFragment()
            }
            loadFragment(fragment)
            true
        }
    }

    // Helper function to load a fragment into the container
    private fun loadFragment(fragment: Fragment) {
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragment_container, fragment)
            .commit()
    }

    // Helper function to create HomeFragment and pass username
    private fun createHomeFragment() : HomeFragment {
        val fragment = HomeFragment()
        val user = sessionManager.getUserDetails()
        val username = user[SessionManager.KEY_USERNAME]
        val args = Bundle()
        args.putString("USERNAME_KEY", username)
        fragment.arguments = args
        return fragment
    }

    fun logoutUser() {
        sessionManager.logoutUser()
        finish()
    }
}