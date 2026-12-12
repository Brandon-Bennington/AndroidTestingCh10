package com.example.androidtestingch10.doubles

import com.example.androidtestingch10.data.UserRepositoryInterface

class FakeUserRepository: UserRepositoryInterface {
    private val users = mapOf("fakeemail@fakedomain.edu" to "password123")

    override suspend fun passwordFor(email: String): String? {
        return users[email]
    }
}