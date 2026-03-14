package com.task.module_4_1

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.task.module_4_1.data.local.AppDatabase
import com.task.module_4_1.data.repository.UserRepository
import com.task.module_4_1.databinding.ActivitySignupBinding
import kotlinx.coroutines.launch

class SignUpActivity : AppCompatActivity() {
    private lateinit var binding: ActivitySignupBinding
    private lateinit var userRepository: UserRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySignupBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val userDao = AppDatabase.getDatabase(this).userDao()
        userRepository = UserRepository(userDao, FirebaseAuth.getInstance(), FirebaseFirestore.getInstance(), this)

        binding.btnSignUp.setOnClickListener {
            val name = binding.etName.text.toString()
            val email = binding.etEmail.text.toString()
            val pass = binding.etPassword.text.toString()

            if (name.isNotEmpty() && email.isNotEmpty() && pass.isNotEmpty()) {
                lifecycleScope.launch {
                    val result = userRepository.signUp(name, email, pass)
                    if (result.isSuccess) {
                        Toast.makeText(this@SignUpActivity, "Sign Up Successful", Toast.LENGTH_SHORT).show()
                        startActivity(Intent(this@SignUpActivity, DashboardActivity::class.java))
                        finish()
                    } else {
                        Toast.makeText(this@SignUpActivity, "Error: ${result.exceptionOrNull()?.message}", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }

        binding.tvGoToLogin.setOnClickListener {
            finish()
        }
    }
}
