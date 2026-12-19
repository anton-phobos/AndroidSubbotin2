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
    suspend fun configureToken(token: String)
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
    private val pending = mutableSetOf<String>()

    override val events = eventChannel.receiveAsFlow()
    override fun observeTodos(): Flow<List<TodoItem>> = items.filterNotNull()

    override suspend fun configureToken(token: String) = mutex.withLock {
        backend.configureToken(token)
    }

    override suspend fun loadCache(): List<TodoItem> = mutex.withLock {
        cache.loadTodos().also { items.value = it }
    }

    override suspend fun getTodo(uid: String): TodoItem? = cache.getTodo(uid)

    override suspend fun save(item: TodoItem): List<TodoItem> = mutex.withLock {
        val updated = cache.save(item).also { items.value = it }
        pending.add(item.uid)
        if (network { backend.save(item) } != null) pending.remove(item.uid)
        updated
    }

    override suspend fun delete(uid: String): List<TodoItem> = mutex.withLock {
        val updated = cache.delete(uid).also { items.value = it }
        pending.add(uid)
        if (network { backend.delete(uid) } != null) pending.remove(uid)
        updated
    }

    override suspend fun refreshFromBackend() {
        mutex.withLock {
            val remote = network { backend.loadTodos() } ?: return
            val local = items.value ?: cache.loadTodos()
            // Keep existing local-only tasks and any changes whose request failed.
            val remoteById = remote.associateBy { it.uid }
            val localIds = local.mapTo(mutableSetOf()) { it.uid }
            val merged = local.map { item ->
                if (item.uid in pending) item else remoteById[item.uid] ?: item
            } + remote.filter { it.uid !in localIds && it.uid !in pending }
            cache.saveTodos(merged)
            items.value = merged
        }
    }

    private suspend fun <T : Any> network(operation: suspend () -> T): T? {
        return try {
            operation()
        } catch (error: IOException) {
            Timber.w(error, "Backend unavailable")
            val message = if (error is BackendException && error.status == 401) {
                "Сервер отклонил запрос (401). Введите токен"
            } else {
                "Сервер недоступен. Дела сохранены на телефоне"
            }
            eventChannel.send(message)
            null
        }
    }
}
