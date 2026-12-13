package com.example.androidsubbotin2

import timber.log.Timber
import java.util.concurrent.Executor

class TodosService(
    private val storage: FileStorage,
    private val initialItems: List<TodoItem>,
    private val io: Executor,
    private val main: Executor
) {
    fun execute(effect: TodosEffect, dispatch: (TodosAction) -> Unit) {
        io.execute {
            val result = try {
                when (effect) {
                    is TodosEffect.Load -> {
                        val items = storage.readAll() ?: initialItems
                        TodosAction.Loaded(effect.requestId, items)
                    }
                    is TodosEffect.Store -> {
                        storage.writeAll(effect.items)
                        TodosAction.Stored(effect.items, effect.savedId)
                    }
                }
            } catch (error: Exception) {
                Timber.e(error, "Todo storage operation failed")
                when (effect) {
                    is TodosEffect.Load -> TodosAction.LoadFailed(effect.requestId)
                    is TodosEffect.Store -> TodosAction.StoreFailed
                }
            }
            main.execute { dispatch(result) }
        }
    }
}
