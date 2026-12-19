package com.example.androidsubbotin2

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import java.io.File

class AppGraph(context: Context) {
    private val storage = FileStorage(File(context.filesDir, "todos.json"))
    private val cache = FileTodoCache(
        storage,
        listOf(
            TodoItem("Купить молоко", Importance.NORMAL),
            TodoItem("Подготовить проект к сдаче", Importance.HIGH),
            TodoItem("Собрать приложение", Importance.LOW, isDone = true)
        )
    )
    private val repository = CachedTodoRepository(cache, StubTodoBackend())
    private val service = TodosService(repository)

    val todosFactory = object : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            require(modelClass == TodosStore::class.java)
            @Suppress("UNCHECKED_CAST")
            return TodosStore(::reduceTodos, service) as T
        }
    }
}
