package com.example.androidsubbotin2

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TodosReducerTest {
    private val first = TodoItem("Первое дело", Importance.NORMAL, uid = "first", color = -1)
    private val second = TodoItem("Второе дело", Importance.HIGH, uid = "second", color = -1)

    @Test
    fun newerLoadWinsWhenEarlierResponseArrivesLast() {
        val firstRequest = reduceTodos(TodosState(), TodosAction.Refresh)
        val secondRequest = reduceTodos(firstRequest.state, TodosAction.Refresh)
        assertEquals(TodosEffect.Load(1), firstRequest.effect)
        assertEquals(TodosEffect.Load(2), secondRequest.effect)

        val fresh = reduceTodos(secondRequest.state, TodosAction.Loaded(2, listOf(second))).state
        val late = reduceTodos(fresh, TodosAction.Loaded(1, listOf(first)))
        val staleError = reduceTodos(late.state, TodosAction.LoadFailed(1))

        assertEquals(listOf(second), staleError.state.items)
        assertFalse(staleError.state.isLoading)
        assertNull(staleError.state.error)
        assertEquals(fresh, staleError.state)
    }

    @Test
    fun completedEditIsPublishedOnlyAfterStorageConfirms() {
        val initial = TodosState(items = listOf(first), isLoading = false, hasLoaded = true)
        val completed = first.copy(isDone = true)
        val pending = reduceTodos(initial, TodosAction.Save(completed))

        assertTrue(pending.state.isSaving)
        assertEquals(listOf(first), pending.state.items)
        assertEquals(TodosEffect.Store(listOf(completed), first.uid), pending.effect)
        val saved = reduceTodos(pending.state, TodosAction.Stored(listOf(completed), first.uid)).state
        assertEquals(listOf(completed), saved.items)
        assertEquals(first.uid, saved.savedId)
        assertFalse(saved.isSaving)
    }

    @Test
    fun failedDeletionLeavesOriginalItemsAndOffersAnotherAttempt() {
        val initial = TodosState(items = listOf(first, second), isLoading = false, hasLoaded = true)
        val pending = reduceTodos(initial, TodosAction.Delete(first.uid))
        assertEquals(TodosEffect.Store(listOf(second), null, first.uid), pending.effect)

        val failure = reduceTodos(pending.state, TodosAction.StoreFailed).state
        assertEquals(listOf(first, second), failure.items)
        assertEquals("Не удалось сохранить изменения", failure.error)
        assertTrue(failure.canEdit)
    }
}
