package com.example.androidsubbotin2

import kotlinx.coroutines.delay
import timber.log.Timber
import java.io.IOException
import java.util.concurrent.atomic.AtomicInteger

interface TodoBackend {
    suspend fun loadTodos(): List<TodoItem>
    suspend fun save(item: TodoItem)
    suspend fun delete(uid: String)
}

class StubTodoBackend : TodoBackend {
    private val loads = AtomicInteger()

    override suspend fun loadTodos(): List<TodoItem> {
        val number = loads.incrementAndGet()
        Timber.i("Stub backend: loadTodos request %d", number)
        delay(700)
        if (number % 2 == 0) throw IOException("Simulated network failure")
        return emptyList()
    }

    override suspend fun save(item: TodoItem) {
        Timber.i("Stub backend: save uid=%s", item.uid)
        delay(350)
    }

    override suspend fun delete(uid: String) {
        Timber.i("Stub backend: delete uid=%s", uid)
        delay(350)
    }
}
