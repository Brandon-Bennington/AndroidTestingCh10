package com.example.androidtestingch10.doubles

import com.example.androidtestingch10.service.LoggingManagerInterface

class DummyLoggingManager: LoggingManagerInterface {
    override fun log(message: String) {
        // Do nothing
    }
}