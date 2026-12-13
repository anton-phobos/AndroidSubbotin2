package com.example.androidsubbotin2

import android.net.Uri
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import org.json.JSONArray

private const val ListRoute = "todos"
private const val EditRoute = "edit?todoId={todoId}"
private const val PaletteRoute = "colorPicker/{initialColor}"
private const val ColorResult = "selectedColor"

private val TodosSaver = Saver<List<TodoItem>, String>(
    save = { items -> JSONArray().apply { items.forEach { put(it.json) } }.toString() },
    restore = { json ->
        val array = JSONArray(json)
        List(array.length()) { index -> TodoItem.parse(array.getJSONObject(index)) }.filterNotNull()
    }
)

@Composable
fun TodoNavigation() {
    val nav = rememberNavController()
    var items by rememberSaveable(stateSaver = TodosSaver) {
        mutableStateOf(
            listOf(
                TodoItem("Купить молоко", Importance.NORMAL),
                TodoItem(
                    "Подготовить проект к сдаче\nПроверить список дел\nДобавить новое дело\nПроверить свайп\nСделать скриншоты",
                    Importance.HIGH
                ),
                TodoItem("Собрать приложение", Importance.LOW, isDone = true)
            )
        )
    }

    NavHost(navController = nav, startDestination = ListRoute) {
        composable(ListRoute) {
            TodoListScreen(
                items = items,
                onAdd = { nav.navigate("edit") { launchSingleTop = true } },
                onEdit = { id ->
                    nav.navigate("edit?todoId=${Uri.encode(id)}") { launchSingleTop = true }
                },
                onDelete = { id -> items = items.filterNot { it.uid == id } }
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
            val item = items.firstOrNull { it.uid == todoId }
            val result by entry.savedStateHandle.getStateFlow<Int?>(ColorResult, null).collectAsState()
            TodoEditor(
                item = item,
                paletteResult = result,
                onPaletteResultHandled = { entry.savedStateHandle[ColorResult] = null as Int? },
                onOpenPalette = { color ->
                    nav.navigate("colorPicker/$color") { launchSingleTop = true }
                },
                onBack = { nav.popBackStack() },
                onSave = { updated ->
                    items = if (item == null) items + updated
                    else items.map { if (it.uid == updated.uid) updated else it }
                    nav.popBackStack()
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
}
