package com.example.androidsubbotin2

import android.app.DatePickerDialog
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.androidsubbotin2.ui.theme.AndroidSubbotin2Theme
import java.text.DateFormat
import java.util.Calendar
import java.util.Date

private val colors = listOf(
    "Белый" to Color.White,
    "Розовый" to Color(0xFFFFC5D2),
    "Жёлтый" to Color(0xFFFFE598),
    "Зелёный" to Color(0xFFC7ECCF),
    "Голубой" to Color(0xFFBDDDFF)
)

@Composable
fun TodoEditor(
    initialText: String = "",
    initialDone: Boolean = false
) {
    var text by rememberSaveable { mutableStateOf(initialText) }
    var done by rememberSaveable { mutableStateOf(initialDone) }
    var deadline by rememberSaveable { mutableStateOf<Long?>(null) }
    var importance by rememberSaveable { mutableStateOf(Importance.NORMAL.name) }
    var selectedColor by rememberSaveable { mutableIntStateOf(0) }
    var customColor by rememberSaveable { mutableStateOf<Int?>(null) }
    var pickerOpen by rememberSaveable { mutableStateOf(false) }
    var pendingColor by rememberSaveable { mutableIntStateOf(Color(0xFFCC80FF).toArgb()) }
    val shape = RoundedCornerShape(24.dp)
    val color = if (selectedColor == colors.size) {
        Color(customColor ?: pendingColor)
    } else {
        colors[selectedColor].second
    }

    fun openPicker() {
        pendingColor = customColor ?: Color(0xFFCC80FF).toArgb()
        pickerOpen = true
    }

    BackHandler(pickerOpen) { pickerOpen = false }
    if (pickerOpen) {
        EditorPage("Свой цвет") {
            ColorPicker(Color(pendingColor)) { pendingColor = it.toArgb() }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(onClick = { pickerOpen = false }) { Text("Отмена") }
                Button(onClick = {
                    customColor = pendingColor
                    selectedColor = colors.size
                    pickerOpen = false
                }) { Text("Готово") }
            }
        }
    } else {
        EditorPage("Редактирование дела") {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = if (done) Color(0xFFE2E2E2) else color,
                contentColor = Color(0xFF1E2025),
                shape = shape
            ) {
                Column(
                    Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    OutlinedTextField(
                        value = text,
                        onValueChange = { text = it },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 112.dp),
                        label = { Text("Текст дела") },
                        minLines = 3,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color(0xFF1E2025),
                            unfocusedTextColor = Color(0xFF1E2025),
                            focusedLabelColor = Color(0xFF343651),
                            unfocusedLabelColor = Color(0xFF343651),
                            cursorColor = Color(0xFF343651),
                            focusedBorderColor = Color(0xFF343651),
                            unfocusedBorderColor = Color(0xFF666879)
                        )
                    )
                    DeadlineField(deadline) { deadline = it }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = done, onCheckedChange = { done = it })
                        Text("Дело сделано")
                    }
                }
            }
            ColorOptions(selectedColor, customColor, { selectedColor = it }, ::openPicker)
            ImportanceOptions(Importance.valueOf(importance)) { importance = it.name }
        }
    }
}

@Composable
private fun EditorPage(title: String, content: @Composable ColumnScope.() -> Unit) {
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
        Box(
            Modifier.fillMaxSize().safeDrawingPadding().imePadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                Modifier.widthIn(max = 600.dp).fillMaxWidth()
                    .verticalScroll(rememberScrollState()).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                Text(title, style = MaterialTheme.typography.headlineSmall)
                content()
            }
        }
    }
}

@Composable
private fun DeadlineField(deadline: Long?, onChange: (Long?) -> Unit) {
    val context = LocalContext.current
    Column {
        OutlinedButton(onClick = {
            val current = Calendar.getInstance().apply {
                if (deadline != null) timeInMillis = deadline
            }
            DatePickerDialog(
                context,
                { _, year, month, day ->
                    val date = Calendar.getInstance().apply {
                        clear()
                        set(year, month, day)
                    }
                    onChange(date.timeInMillis)
                },
                current.get(Calendar.YEAR),
                current.get(Calendar.MONTH),
                current.get(Calendar.DAY_OF_MONTH)
            ).show()
        }) { Text("Выбрать дату", color = Color(0xFF343651)) }
        if (deadline == null) {
            Text("Дедлайн не выбран")
        } else {
            Text("Дедлайн: " + DateFormat.getDateInstance(DateFormat.LONG).format(Date(deadline)))
            TextButton(onClick = { onChange(null) }) {
                Text("Сбросить дату", color = Color(0xFF343651))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ColorOptions(
    selectedIndex: Int,
    customColor: Int?,
    onSelect: (Int) -> Unit,
    onOpenPicker: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Цвет", style = MaterialTheme.typography.titleMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            colors.forEachIndexed { index, (label, color) ->
                Swatch(label, color, index == selectedIndex, onClick = { onSelect(index) })
            }
            Swatch(
                "Свой цвет",
                customColor?.let { Color(it) },
                selectedIndex == colors.size,
                onClick = {
                    if (customColor == null) onOpenPicker() else onSelect(colors.size)
                },
                onLongClick = onOpenPicker
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Swatch(
    label: String,
    color: Color?,
    checked: Boolean,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null
) {
    val shape = RoundedCornerShape(4.dp)
    val fill = color?.let { Brush.linearGradient(listOf(it, it)) } ?: Brush.linearGradient(
        listOf(Color(0xFFFF8FA3), Color(0xFFF9E27F), Color(0xFF9EE7C6), Color(0xFF9DB9FF))
    )
    Box(
        Modifier.size(48.dp)
            .background(fill, shape)
            .border(1.dp, Color.Black, shape)
            .semantics { contentDescription = label; selected = checked }
            .combinedClickable(role = Role.Button, onClick = onClick, onLongClick = onLongClick),
        contentAlignment = Alignment.Center
    ) {
        if (checked) {
            Text("✓", color = Color.Black, modifier = Modifier.background(Color.White, shape).padding(horizontal = 4.dp))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ImportanceOptions(importance: Importance, onSelect: (Importance) -> Unit) {
    Column {
        Text("Важность", style = MaterialTheme.typography.titleMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(
                Importance.LOW to "Неважно",
                Importance.NORMAL to "Обычно",
                Importance.HIGH to "Срочно"
            ).forEach { (value, label) ->
                FilterChip(
                    selected = importance == value,
                    onClick = { onSelect(value) },
                    label = { Text(label) }
                )
            }
        }
    }
}

@Preview(name = "Телефон", widthDp = 360, heightDp = 780)
@Composable
private fun PhonePreview() {
    AndroidSubbotin2Theme { TodoEditor() }
}

@Preview(name = "Альбомная ориентация", widthDp = 780, heightDp = 420)
@Composable
private fun LandscapePreview() {
    AndroidSubbotin2Theme { TodoEditor("Купить продукты и забрать заказ") }
}

@Preview(name = "Планшет, готовое дело", widthDp = 840, heightDp = 900)
@Composable
private fun TabletPreview() {
    AndroidSubbotin2Theme {
        TodoEditor(
            "Подготовить проект к сдаче: проверить длинный текст, календарь и палитру. " +
                "Сделать снимки портретного и альбомного режима.",
            initialDone = true
        )
    }
}
