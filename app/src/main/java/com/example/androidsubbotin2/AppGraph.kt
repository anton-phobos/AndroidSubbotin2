package com.example.androidsubbotin2

import android.content.Context
import androidx.core.content.ContextCompat
import java.io.File
import java.util.concurrent.Executors

class AppGraph(context: Context) {
    private val storage = FileStorage(File(context.filesDir, "todos.json"))
    private val service = TodosService(
        storage = storage,
        initialItems = listOf(
            TodoItem("Купить молоко", Importance.NORMAL),
            TodoItem("Подготовить проект к сдаче\nПроверить список дел\nДобавить новое дело\nПроверить свайп\nСделать скриншоты", Importance.HIGH),
            TodoItem("Собрать приложение", Importance.LOW, isDone = true)
        ),
        io = Executors.newSingleThreadExecutor(),
        main = ContextCompat.getMainExecutor(context)
    )
    val todos = TodosStore(::reduceTodos, service).apply { dispatch(TodosAction.Refresh) }
}
