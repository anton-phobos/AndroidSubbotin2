package com.example.androidsubbotin2

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

class FileTodoCache(
    private val storage: FileStorage,
    private val initialItems: List<TodoItem>
) {
    private val mutex = Mutex()

    suspend fun loadTodos(): List<TodoItem> = withContext(Dispatchers.IO) {
        mutex.withLock { storage.readAll() ?: initialItems }
    }

    suspend fun saveTodos(items: List<TodoItem>) = withContext(Dispatchers.IO) {
        mutex.withLock { storage.writeAll(items) }
    }

    suspend fun getTodo(uid: String): TodoItem? =
        loadTodos().firstOrNull { it.uid == uid }

    suspend fun save(item: TodoItem): List<TodoItem> = update { items ->
        if (items.any { it.uid == item.uid }) {
            items.map { if (it.uid == item.uid) item else it }
        } else {
            items + item
        }
    }

    suspend fun delete(uid: String): List<TodoItem> = update { items ->
        items.filterNot { it.uid == uid }
    }

    private suspend fun update(transform: (List<TodoItem>) -> List<TodoItem>): List<TodoItem> =
        withContext(Dispatchers.IO) {
            mutex.withLock {
                val updated = transform(storage.readAll() ?: initialItems)
                storage.writeAll(updated)
                updated
            }
        }
}
