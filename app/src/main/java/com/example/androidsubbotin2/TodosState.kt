package com.example.androidsubbotin2

data class TodosState(
    val items: List<TodoItem> = emptyList(),
    val requestId: Long = 0,
    val isLoading: Boolean = true,
    val isSaving: Boolean = false,
    val hasLoaded: Boolean = false,
    val savedId: String? = null,
    val error: String? = null
) {
    val canEdit: Boolean get() = hasLoaded && !isLoading && !isSaving
}

sealed interface TodosAction {
    data object Refresh : TodosAction
    class ConfigureToken(val token: String) : TodosAction
    data class Save(val item: TodoItem) : TodosAction
    data class Delete(val uid: String) : TodosAction
    data class CacheChanged(val items: List<TodoItem>) : TodosAction
    data class Loaded(val requestId: Long, val items: List<TodoItem>) : TodosAction
    data class LoadFailed(val requestId: Long) : TodosAction
    data class Stored(val items: List<TodoItem>, val savedId: String?) : TodosAction
    data object StoreFailed : TodosAction
}

sealed interface TodosEffect {
    data class Load(val requestId: Long) : TodosEffect
    class ConfigureToken(val requestId: Long, val token: String) : TodosEffect
    data class Store(val items: List<TodoItem>, val savedId: String?, val deletedId: String? = null) : TodosEffect
}

data class TodosTransition(val state: TodosState, val effect: TodosEffect? = null)

fun reduceTodos(state: TodosState, action: TodosAction): TodosTransition = when (action) {
    TodosAction.Refresh -> if (state.isSaving) {
        TodosTransition(state)
    } else {
        val requestId = state.requestId + 1
        TodosTransition(
            state.copy(requestId = requestId, isLoading = true, error = null),
            TodosEffect.Load(requestId)
        )
    }

    is TodosAction.ConfigureToken -> if (state.isSaving) {
        TodosTransition(state)
    } else {
        val requestId = state.requestId + 1
        TodosTransition(
            state.copy(requestId = requestId, isLoading = true, error = null),
            TodosEffect.ConfigureToken(requestId, action.token)
        )
    }

    is TodosAction.Save -> if (!state.canEdit) {
        TodosTransition(state)
    } else {
        val item = action.item
        val updated = if (state.items.any { it.uid == item.uid }) {
            state.items.map { if (it.uid == item.uid) item else it }
        } else {
            state.items + item
        }
        TodosTransition(
            state.copy(isSaving = true, savedId = null, error = null),
            TodosEffect.Store(updated, item.uid)
        )
    }

    is TodosAction.Delete -> if (!state.canEdit || state.items.none { it.uid == action.uid }) {
        TodosTransition(state)
    } else {
        TodosTransition(
            state.copy(isSaving = true, savedId = null, error = null),
            TodosEffect.Store(state.items.filterNot { it.uid == action.uid }, null, action.uid)
        )
    }

    is TodosAction.CacheChanged -> TodosTransition(state.copy(items = action.items))

    is TodosAction.Loaded -> if (state.isLoading && action.requestId == state.requestId) {
        TodosTransition(state.copy(items = action.items, isLoading = false, hasLoaded = true))
    } else {
        TodosTransition(state)
    }

    is TodosAction.LoadFailed -> if (state.isLoading && action.requestId == state.requestId) {
        TodosTransition(state.copy(isLoading = false, error = "Не удалось загрузить дела"))
    } else {
        TodosTransition(state)
    }

    is TodosAction.Stored -> TodosTransition(
        state.copy(items = action.items, isSaving = false, savedId = action.savedId)
    )

    TodosAction.StoreFailed -> TodosTransition(
        state.copy(isSaving = false, error = "Не удалось сохранить изменения")
    )
}
