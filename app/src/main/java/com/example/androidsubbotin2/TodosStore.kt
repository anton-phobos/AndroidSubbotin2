package com.example.androidsubbotin2

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Экран получает TodosState и передаёт TodosAction. Он зависит только от этих типов и навигации.
 * Исполнитель получает состояние и действие, возвращает переход и не зависит от Android или I/O.
 * Store публикует переходы и передаёт эффекты сервису, который отвечает новыми действиями.
 * Сервис зависит от FileStorage и двух исполнителей потоков. AppGraph связывает компоненты.
 */
class TodosStore(
    private val reducer: (TodosState, TodosAction) -> TodosTransition,
    private val service: TodosService
) {
    private val mutableState = MutableStateFlow(TodosState())
    val state = mutableState.asStateFlow()

    // Вызовы с экрана и ответы сервиса приходят в главный поток.
    fun dispatch(action: TodosAction) {
        val transition = reducer(mutableState.value, action)
        mutableState.value = transition.state
        transition.effect?.let { service.execute(it, ::dispatch) }
    }
}
