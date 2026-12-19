package com.example.androidsubbotin2

import android.net.Uri
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import androidx.navigation.NavType
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument

private const val ListRoute = "todos"
private const val EditRoute = "edit?todoId={todoId}"
private const val PaletteRoute = "colorPicker/{initialColor}"
private const val ColorResult = "selectedColor"

@Composable
fun TodoNavigation(store: TodosStore) {
    val nav = rememberNavController()
    val state by store.state.collectAsStateWithLifecycle()

    val snackbar = remember { SnackbarHostState() }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(store, lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            store.events.collect { snackbar.showSnackbar(it) }
        }
    }

    Box(Modifier.fillMaxSize()) {
        NavHost(navController = nav, startDestination = ListRoute) {
            composable(ListRoute) {
                TodoListScreen(
                    state = state,
                    onAdd = { nav.navigate("edit") { launchSingleTop = true } },
                    onEdit = { id ->
                        nav.navigate("edit?todoId=${Uri.encode(id)}") { launchSingleTop = true }
                    },
                    onAction = store::dispatch
                )
            }
            composable(
                EditRoute,
                arguments = listOf(navArgument("todoId") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                })
            ) { entry ->
                val todoId = entry.arguments?.getString("todoId")
                val item = state.items.firstOrNull { it.uid == todoId }
                val result by entry.savedStateHandle.getStateFlow<Int?>(ColorResult, null).collectAsStateWithLifecycle()
                var pendingSaveId by rememberSaveable { mutableStateOf<String?>(null) }
                LaunchedEffect(state.savedId, pendingSaveId) {
                    if (pendingSaveId != null && pendingSaveId == state.savedId &&
                        nav.currentBackStackEntry == entry
                    ) {
                        pendingSaveId = null
                        nav.popBackStack()
                    }
                }
                TodoEditor(
                    canSave = state.canEdit,
                    saveError = state.error.takeIf { pendingSaveId != null },
                    item = item,
                    paletteResult = result,
                    onPaletteResultHandled = { entry.savedStateHandle[ColorResult] = null as Int? },
                    onOpenPalette = { color ->
                        nav.navigate("colorPicker/$color") { launchSingleTop = true }
                    },
                    onBack = { nav.popBackStack() },
                    onSave = { updated ->
                        pendingSaveId = updated.uid
                        store.dispatch(TodosAction.Save(updated))
                    }
                )
            }
            composable(
                PaletteRoute,
                arguments = listOf(navArgument("initialColor") { type = NavType.IntType }),
                enterTransition = { slideInVertically(tween(420)) { it } + fadeIn(tween(300)) },
                popExitTransition = { slideOutVertically(tween(320)) { it } + fadeOut(tween(250)) }
            ) { entry ->
                val initial = checkNotNull(entry.arguments).getInt("initialColor")
                var selection by rememberSaveable { mutableIntStateOf(initial) }
                EditorPage("Свой цвет") {
                    ColorPicker(Color(selection)) { selection = it.toArgb() }
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedButton(onClick = { nav.popBackStack() }) { Text("Отмена") }
                        Button(onClick = {
                            nav.previousBackStackEntry?.savedStateHandle?.set(ColorResult, selection)
                            nav.popBackStack()
                        }) { Text("Готово") }
                    }
                }
            }
        }
        SnackbarHost(
            hostState = snackbar,
            modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 84.dp)
        )
    }
}
