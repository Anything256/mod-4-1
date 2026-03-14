package com.task.module_4_1.data.sync

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.google.firebase.firestore.FirebaseFirestore
import com.task.module_4_1.data.local.AppDatabase
import kotlinx.coroutines.tasks.await

class SyncWorker(appContext: Context, workerParams: WorkerParameters) :
    CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val database = AppDatabase.getDatabase(applicationContext)
        val userDao = database.userDao()
        val firestore = FirebaseFirestore.getInstance()

        val unsyncedUsers = userDao.getUnsyncedUsers()

        return try {
            for (user in unsyncedUsers) {
                val userMap = hashMapOf(
                    "uid" to user.uid,
                    "name" to user.name,
                    "email" to user.email
                )
                firestore.collection("users").document(user.uid).set(userMap).await()
                userDao.updateUser(user.copy(isSynced = true))
            }
            Result.success()
        } catch (e: Exception) {
            Result.retry()
        }
    }
}
