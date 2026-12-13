package com.example.androidsubbotin2

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.androidsubbotin2.ui.theme.AndroidSubbotin2Theme

@Composable
fun ColorPicker(color: Color, onColorChange: (Color) -> Unit) {
    val initial = remember { FloatArray(3).also { android.graphics.Color.colorToHSV(color.toArgb(), it) } }
    var hue by rememberSaveable { mutableFloatStateOf(initial[0]) }
    var saturation by rememberSaveable { mutableFloatStateOf(initial[1]) }
    var brightness by rememberSaveable { mutableFloatStateOf(initial[2]) }
    val publish by rememberUpdatedState(onColorChange)

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            val shape = RoundedCornerShape(12.dp)
            Box(
                Modifier.size(56.dp).background(color, shape)
                    .border(1.dp, MaterialTheme.colorScheme.outline, shape)
                    .semantics { contentDescription = "Текущий цвет" }
            )
            Column(Modifier.weight(1f)) {
                Text("Яркость")
                Slider(
                    value = brightness,
                    onValueChange = {
                        brightness = it
                        publish(Color.hsv(hue, saturation, brightness))
                    }
                )
            }
        }
        Canvas(
            Modifier.fillMaxWidth().height(220.dp)
                .semantics { contentDescription = "Палитра цвета" }
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        fun update(position: Offset) {
                            hue = (position.x / size.width).coerceIn(0f, 1f) * 359.999f
                            saturation = 1f - (position.y / size.height).coerceIn(0f, 1f)
                            publish(Color.hsv(hue, saturation, brightness))
                        }
                        down.consume()
                        update(down.position)
                        do {
                            val pointer = awaitPointerEvent().changes.firstOrNull { it.id == down.id }
                            if (pointer != null && pointer.pressed) {
                                update(pointer.position)
                                pointer.consume()
                            }
                        } while (pointer?.pressed == true)
                    }
                }
        ) {
            val spectrum = (0..6).map { Color.hsv(it * 60f, 1f, brightness) }
            val neutral = Color(brightness, brightness, brightness)
            drawRect(Brush.horizontalGradient(spectrum))
            drawRect(Brush.verticalGradient(listOf(neutral.copy(alpha = 0f), neutral)))
            val radius = 9.dp.toPx()
            val cursor = Offset(
                (size.width * hue / 360f).coerceIn(radius, size.width - radius),
                (size.height * (1f - saturation)).coerceIn(radius, size.height - radius)
            )
            drawCircle(Color.Black, radius, cursor)
            drawCircle(Color.White, radius - 1.dp.toPx(), cursor)
            drawCircle(color, radius - 3.dp.toPx(), cursor)
        }
    }
}

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun ColorPickerPreview() {
    var color by remember { mutableStateOf(Color(0xFFCC80FF)) }
    AndroidSubbotin2Theme { ColorPicker(color) { color = it } }
}
