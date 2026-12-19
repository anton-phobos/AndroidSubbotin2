package com.example.androidsubbotin2

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** ViewModel consumes repository flows and handles actions in the main coroutine scope. */
class TodosStore(
    private val reducer: (TodosState, TodosAction) -> TodosTransition,
    private val service: TodosService
) : ViewModel() {
    private val mutableState = MutableStateFlow(TodosState())
    val state = mutableState.asStateFlow()
    val events = service.events

    init {
        viewModelScope.launch {
            service.observeTodos().collect { dispatch(TodosAction.CacheChanged(it)) }
        }
        dispatch(TodosAction.Refresh)
    }

    fun dispatch(action: TodosAction) {
        val transition = reducer(mutableState.value, action)
        mutableState.value = transition.state
        transition.effect?.let { effect ->
            viewModelScope.launch { service.execute(effect, ::dispatch) }
        }
    }
}
