package com.task.module_4_1.data.repository

import android.content.Context
import androidx.work.*
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.task.module_4_1.data.local.UserDao
import com.task.module_4_1.data.local.UserEntity
import com.task.module_4_1.data.sync.SyncWorker
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.tasks.await

class UserRepository(
    private val userDao: UserDao,
    private val auth: FirebaseAuth,
    private val firestore: FirebaseFirestore,
    private val context: Context
) {
    suspend fun signUp(name: String, email: String, pass: String): Result<Unit> {
        return try {
            val authResult = auth.createUserWithEmailAndPassword(email, pass).await()
            val uid = authResult.user?.uid ?: throw Exception("Auth failed")

            val user = UserEntity(uid, name, email, isSynced = false)
            userDao.insertUser(user)

            // Attempt to sync immediately
            try {
                val userMap = hashMapOf("uid" to uid, "name" to name, "email" to email)
                firestore.collection("users").document(uid).set(userMap).await()
                userDao.updateUser(user.copy(isSynced = true))
            } catch (e: Exception) {
                // Stay in Room with isSynced = false, WorkManager will pick it up
                scheduleSync()
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun login(email: String, pass: String): Result<Unit> {
        return try {
            val authResult = auth.signInWithEmailAndPassword(email, pass).await()
            val uid = authResult.user?.uid ?: throw Exception("Login failed")

            // Fetch latest user data from Firestore to update local cache
            val document = firestore.collection("users").document(uid).get().await()
            if (document.exists()) {
                val name = document.getString("name") ?: ""
                val mail = document.getString("email") ?: ""
                val user = UserEntity(uid, name, mail, isSynced = true)
                userDao.insertUser(user)
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun logout() {
        auth.signOut()
        userDao.clearAllUsers()
    }

    fun getCurrentUserUid(): String? = auth.currentUser?.uid

    fun observeUser(uid: String): Flow<UserEntity?> = userDao.observeUserById(uid)

    private fun scheduleSync() {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val syncRequest = OneTimeWorkRequestBuilder<SyncWorker>()
            .setConstraints(constraints)
            .build()

        WorkManager.getInstance(context).enqueueUniqueWork(
            "SyncWork",
            ExistingWorkPolicy.REPLACE,
            syncRequest
        )
    }
}
