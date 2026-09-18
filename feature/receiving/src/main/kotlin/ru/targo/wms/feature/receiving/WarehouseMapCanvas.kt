package ru.targo.wms.feature.receiving

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.targo.wms.core.domain.model.DocumentLine

/**
 * Позиция ячейки в топологии зоны склада — ряд/стеллаж, а не гео-координаты. Реальный источник
 * этой раскладки (WMS-справочник зон) появится позже; пока схема статична и живёт прямо здесь,
 * рядом с демо-кодами ячеек из DevDataSeeder (см. соответствие в WAREHOUSE_ZONE_A_LAYOUT).
 */
data class WarehouseCellLayout(
    val code: String,
    val row: Int,
    val column: Int
)

/**
 * Демо-топология "Зоны А" — 2 ряда по 3 стеллажа. Коды ячеек здесь должны совпадать с cellCode,
 * который DevDataSeeder проставляет строкам демо-накладной, иначе подсветка целевой ячейки
 * просто не найдёт совпадение и молча ничего не подсветит (не крашится — это конфигурационные
 * данные, а не гарантированный инвариант).
 */
val WAREHOUSE_ZONE_A_LAYOUT = listOf(
    WarehouseCellLayout("A1-01", row = 0, column = 0),
    WarehouseCellLayout("A1-02", row = 0, column = 1),
    WarehouseCellLayout("A1-03", row = 0, column = 2),
    WarehouseCellLayout("A2-01", row = 1, column = 0),
    WarehouseCellLayout("A2-02", row = 1, column = 1),
    WarehouseCellLayout("A2-03", row = 1, column = 2)
)

private const val MIN_SCALE = 0.6f
private const val MAX_SCALE = 3f

/**
 * Схема склада на чистом Canvas — без MapView и его жизненного цикла (см. TECHNICAL_SPEC.md,
 * §2.2): ячейки как прямоугольники в сетке ряд/стеллаж, целевая ячейка подсвечена цветом темы.
 * Масштаб и панорама — через detectTransformGestures, применяются как трансформация самого
 * DrawScope перед отрисовкой сетки, а не через graphicsLayer поверх готового layout.
 */
@Composable
fun WarehouseMapCanvas(
    cells: List<WarehouseCellLayout>,
    highlightedCellCode: String?,
    modifier: Modifier = Modifier
) {
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    val textMeasurer = rememberTextMeasurer()

    val cellColor = MaterialTheme.colorScheme.surfaceVariant
    val cellBorderColor = MaterialTheme.colorScheme.outline
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val highlightColor = MaterialTheme.colorScheme.primary
    val highlightLabelColor = MaterialTheme.colorScheme.onPrimary

    Canvas(
        modifier = modifier
            // Canvas сам по себе не обрезает отрисовку по границам — без clipToBounds() ячейки
            // при панораме/зуме выходят за пределы отведённой области и наезжают на соседние
            // composable выше/ниже по Column.
            .clipToBounds()
            .pointerInput(Unit) {
                detectTransformGestures { _, pan, zoom, _ ->
                    scale = (scale * zoom).coerceIn(MIN_SCALE, MAX_SCALE)
                    offset += pan
                }
            }
    ) {
        val cellSize = 88.dp.toPx()
        val spacing = 16.dp.toPx()
        val cornerRadius = CornerRadius(10.dp.toPx())

        translate(left = offset.x, top = offset.y) {
            scale(scale = scale, pivot = Offset.Zero) {
                cells.forEach { cell ->
                    val topLeft = Offset(
                        x = cell.column * (cellSize + spacing),
                        y = cell.row * (cellSize + spacing)
                    )
                    val isHighlighted = cell.code == highlightedCellCode

                    drawRoundRect(
                        color = if (isHighlighted) highlightColor else cellColor,
                        topLeft = topLeft,
                        size = Size(cellSize, cellSize),
                        cornerRadius = cornerRadius
                    )
                    drawRoundRect(
                        color = cellBorderColor,
                        topLeft = topLeft,
                        size = Size(cellSize, cellSize),
                        cornerRadius = cornerRadius,
                        style = Stroke(width = 1.5.dp.toPx())
                    )

                    val label = textMeasurer.measure(
                        text = cell.code,
                        style = TextStyle(
                            fontSize = 13.sp,
                            color = if (isHighlighted) highlightLabelColor else labelColor
                        )
                    )
                    drawText(
                        textLayoutResult = label,
                        topLeft = Offset(
                            x = topLeft.x + (cellSize - label.size.width) / 2f,
                            y = topLeft.y + (cellSize - label.size.height) / 2f
                        )
                    )
                }
            }
        }
    }
}

/**
 * Плановая целевая ячейка — первая незавершённая строка документа (факт ещё не дотянул до
 * плана). Как только план выполнен по всем строкам, подсвечивать нечего — null это осознанный
 * результат, а не ошибка поиска.
 */
fun targetCellCode(lines: List<DocumentLine>): String? =
    lines.firstOrNull { (it.planQty ?: 0) > it.factQty }?.cellCode
