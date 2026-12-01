package com.khangtm.pokepoke.debugtool.network

import java.util.concurrent.atomic.AtomicLong
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** In-memory ring buffer of the latest [capacity] calls, oldest first. */
@Singleton
internal class NetworkLogStore(private val capacity: Int) {

    @Inject
    constructor() : this(DEFAULT_CAPACITY)

    private val nextId = AtomicLong(1)
    private val _entries = MutableStateFlow<List<NetworkLogEntry>>(emptyList())
    val entries: StateFlow<List<NetworkLogEntry>> = _entries.asStateFlow()

    fun newId(): Long = nextId.getAndIncrement()

    fun add(entry: NetworkLogEntry) {
        _entries.update { (it + entry).takeLast(capacity) }
    }

    fun clear() {
        _entries.value = emptyList()
    }

    companion object {
        const val DEFAULT_CAPACITY = 500
    }
}
