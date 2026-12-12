package com.example.androidtestingch10.service

interface LoggingManagerInterface {
    fun log(message: String)
}
class LoggingManager: LoggingManagerInterface {
    override fun log(message: String) {
        println(message)
    }
}