package com.example.androidtestingch10.data

// This is using in memory storage for the sake of simplicity. In a real app, you would use a database or other persistent storage.
class UserRepository: UserRepositoryInterface {
    private val users = mapOf("daniel@sdku.edu" to "password123")

    // This would call an API from a remote server in a real app.
    override suspend fun passwordFor(email: String): String? {
        return users[email]
    }
}

interface UserRepositoryInterface {
    suspend fun passwordFor(email: String): String?
}