package com.example.androidsubbotin2

import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import timber.log.Timber
import java.io.IOException

interface TodoRepository {
    fun observeTodos(): Flow<List<TodoItem>>
    val events: Flow<String>
    suspend fun loadCache(): List<TodoItem>
    suspend fun getTodo(uid: String): TodoItem?
    suspend fun save(item: TodoItem): List<TodoItem>
    suspend fun delete(uid: String): List<TodoItem>
    suspend fun refreshFromBackend()
}

class CachedTodoRepository(
    private val cache: FileTodoCache,
    private val backend: TodoBackend
) : TodoRepository {
    private val items = MutableStateFlow<List<TodoItem>?>(null)
    private val mutex = Mutex()
    private val eventChannel = Channel<String>(Channel.BUFFERED)

    override val events = eventChannel.receiveAsFlow()

    override fun observeTodos(): Flow<List<TodoItem>> = items.filterNotNull()

    override suspend fun loadCache(): List<TodoItem> = mutex.withLock {
        cache.loadTodos().also { items.value = it }
    }

    override suspend fun getTodo(uid: String): TodoItem? = cache.getTodo(uid)

    override suspend fun save(item: TodoItem): List<TodoItem> {
        val updated = mutex.withLock { cache.save(item).also { items.value = it } }
        network { backend.save(item) }
        return updated
    }

    override suspend fun delete(uid: String): List<TodoItem> {
        val updated = mutex.withLock { cache.delete(uid).also { items.value = it } }
        network { backend.delete(uid) }
        return updated
    }

    override suspend fun refreshFromBackend() {
        // Until the real backend is connected, the cache is the source of truth.
        network { backend.loadTodos() }
    }

    private suspend fun network(operation: suspend () -> Unit) {
        try {
            operation()
        } catch (error: IOException) {
            Timber.w(error, "Backend unavailable")
            eventChannel.send("Сеть недоступна. Дела сохранены на телефоне")
        }
    }
}
