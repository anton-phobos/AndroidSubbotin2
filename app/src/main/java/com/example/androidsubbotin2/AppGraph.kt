package com.example.androidsubbotin2

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import java.io.File
import java.util.UUID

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
    private val tokens = AuthTokenStore(File(context.noBackupFilesDir, "todo-token"))
    private val preferences = context.getSharedPreferences("todo_device", Context.MODE_PRIVATE)
    private val deviceId = preferences.getString("id", null) ?: UUID.randomUUID().toString().also {
        preferences.edit().putString("id", it).apply()
    }
    private val api = createTodoApi("https://hive.mrdekk.ru/todo/", tokens::read)
    private val backend = RetrofitTodoBackend(api, deviceId, tokens::save)
    private val repository = CachedTodoRepository(cache, backend)
    private val service = TodosService(repository)

    val todosFactory = object : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            require(modelClass == TodosStore::class.java)
            @Suppress("UNCHECKED_CAST")
            return TodosStore(::reduceTodos, service) as T
        }
    }
}
