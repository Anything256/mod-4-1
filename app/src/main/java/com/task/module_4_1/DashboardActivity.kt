package com.task.module_4_1

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.task.module_4_1.data.local.AppDatabase
import com.task.module_4_1.data.repository.UserRepository
import com.task.module_4_1.databinding.ActivityDashboardBinding
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class DashboardActivity : AppCompatActivity() {
    private lateinit var binding: ActivityDashboardBinding
    private lateinit var userRepository: UserRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDashboardBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val userDao = AppDatabase.getDatabase(this).userDao()
        userRepository = UserRepository(userDao, FirebaseAuth.getInstance(), FirebaseFirestore.getInstance(), this)

        val uid = userRepository.getCurrentUserUid()
        if (uid == null) {
            goToLogin()
            return
        }

        // Observe user from Room database for "Offline-First"
        lifecycleScope.launch {
            userRepository.observeUser(uid).collectLatest { user ->
                binding.tvGreeting.text = "Hello, ${user?.name ?: "User"}"
            }
        }

        binding.btnLogout.setOnClickListener {
            lifecycleScope.launch {
                userRepository.logout()
                goToLogin()
            }
        }
    }

    private fun goToLogin() {
        startActivity(Intent(this, LoginActivity::class.java))
        finish()
    }
}
