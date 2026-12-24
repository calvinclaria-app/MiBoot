package com.example.core.logging

import com.example.core.model.CheckStatus
import com.example.core.model.LogEntry
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class SessionLogger(private val maxEntries: Int = 250) {
    private val _logs = MutableStateFlow<List<LogEntry>>(emptyList())
    val logs: StateFlow<List<LogEntry>> = _logs.asStateFlow()

    private val _lastOperation = MutableStateFlow("Henüz işlem yürütülmedi")
    val lastOperation: StateFlow<String> = _lastOperation.asStateFlow()

    fun info(tag: String, message: String) {
        append(tag, message, CheckStatus.PASS)
    }

    fun warn(tag: String, message: String) {
        append(tag, message, CheckStatus.WARNING)
    }

    fun error(tag: String, message: String) {
        append(tag, message, CheckStatus.FAIL)
    }

    fun clear() {
        _logs.value = emptyList()
        _lastOperation.value = "İşlem günlüğü temizlendi"
    }

    private fun append(tag: String, message: String, status: CheckStatus) {
        val entry = LogEntry(tag = tag, message = message, status = status)
        _lastOperation.value = "[$tag] $message"
        _logs.update { current ->
            val next = listOf(entry) + current
            if (next.size > maxEntries) next.take(maxEntries) else next
        }
    }
}
