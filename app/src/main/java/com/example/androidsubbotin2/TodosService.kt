package com.example.androidsubbotin2

import kotlinx.coroutines.CancellationException
import timber.log.Timber

class TodosService(private val repository: TodoRepository) {
    val events = repository.events
    fun observeTodos() = repository.observeTodos()

    suspend fun execute(effect: TodosEffect, dispatch: (TodosAction) -> Unit) {
        try {
            when (effect) {
                is TodosEffect.Load -> {
                    val items = repository.loadCache()
                    dispatch(TodosAction.Loaded(effect.requestId, items))
                    repository.refreshFromBackend()
                }
                is TodosEffect.ConfigureToken -> {
                    repository.configureToken(effect.token)
                    val items = repository.loadCache()
                    dispatch(TodosAction.Loaded(effect.requestId, items))
                    repository.refreshFromBackend()
                }
                is TodosEffect.Store -> {
                    val items = if (effect.savedId != null) {
                        repository.save(effect.items.first { it.uid == effect.savedId })
                    } else {
                        repository.delete(requireNotNull(effect.deletedId))
                    }
                    dispatch(TodosAction.Stored(items, effect.savedId))
                }
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            Timber.e(error, "Todo storage operation failed")
            dispatch(
                when (effect) {
                    is TodosEffect.Load -> TodosAction.LoadFailed(effect.requestId)
                    is TodosEffect.ConfigureToken -> TodosAction.LoadFailed(effect.requestId)
                    is TodosEffect.Store -> TodosAction.StoreFailed
                }
            )
        }
    }
}
