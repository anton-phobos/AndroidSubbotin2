package com.example.androidsubbotin2

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

@Composable
fun TodoListScreen(
    state: TodosState,
    onAdd: () -> Unit,
    onEdit: (String) -> Unit,
    onAction: (TodosAction) -> Unit
) {
    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = { if (state.canEdit) onAdd() },
                modifier = Modifier.semantics { contentDescription = "Добавить дело" }
            ) { Text("+", style = MaterialTheme.typography.headlineSmall) }
        }
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.TopCenter) {
            Column(
                Modifier.widthIn(max = 600.dp).fillMaxWidth().padding(horizontal = 20.dp)
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Мои дела", style = MaterialTheme.typography.headlineSmall)
                    TextButton(
                        onClick = { onAction(TodosAction.Refresh) },
                        enabled = !state.isSaving
                    ) { Text("Обновить") }
                }
                if (state.isLoading || state.isSaving) {
                    LinearProgressIndicator(Modifier.fillMaxWidth().padding(bottom = 10.dp))
                }
                state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                if (state.hasLoaded && state.items.isEmpty()) Text("Пока нет дел")
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 88.dp)
                ) {
                    items(state.items, key = { it.uid }) { item ->
                        TodoRow(
                            item = item,
                            canEdit = state.canEdit,
                            onEdit = { onEdit(item.uid) },
                            onDelete = { onAction(TodosAction.Delete(item.uid)) }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TodoRow(
    item: TodoItem,
    canEdit: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val swipe = rememberSwipeToDismissBoxState()
    val scope = rememberCoroutineScope()
    LaunchedEffect(canEdit) { if (canEdit) swipe.reset() }
    SwipeToDismissBox(
        state = swipe,
        enableDismissFromStartToEnd = false,
        gesturesEnabled = canEdit,
        backgroundContent = {
            if (swipe.dismissDirection == SwipeToDismissBoxValue.EndToStart) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.errorContainer
                ) {
                    Row(
                        Modifier.padding(horizontal = 12.dp),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(onClick = { scope.launch { swipe.reset() } }) { Text("Отмена") }
                        TextButton(onClick = onDelete, enabled = canEdit) { Text("Delete") }
                    }
                }
            }
        }
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth().clickable(enabled = canEdit, onClick = onEdit),
            shape = MaterialTheme.shapes.medium,
            color = if (item.isDone) MaterialTheme.colorScheme.surfaceVariant
            else MaterialTheme.colorScheme.surfaceContainerHigh
        ) {
            Row(
                Modifier.padding(14.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top
            ) {
                Surface(
                    modifier = Modifier.padding(top = 4.dp).size(12.dp),
                    shape = MaterialTheme.shapes.small,
                    color = if (item.isDone) MaterialTheme.colorScheme.outline else Color(item.color),
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    content = {}
                )
                Text(
                    text = item.text,
                    modifier = Modifier.weight(1f),
                    color = if (item.isDone) MaterialTheme.colorScheme.onSurfaceVariant
                    else MaterialTheme.colorScheme.onSurface,
                    textDecoration = if (item.isDone) TextDecoration.LineThrough else null
                )
            }
        }
    }
}
