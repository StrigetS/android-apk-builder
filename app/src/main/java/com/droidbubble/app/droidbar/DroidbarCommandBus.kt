package com.droidbubble.app.droidbar

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.atomic.AtomicLong

data class DroidbarCommand(val id: Long, val action: String)

object DroidbarCommandBus {
    private val counter = AtomicLong(0)
    private val _commands = MutableStateFlow<DroidbarCommand?>(null)
    val commands = _commands.asStateFlow()
    fun send(action: String) { _commands.value = DroidbarCommand(counter.incrementAndGet(), action) }
}
