package app.materialgram.feature.chat.ui

import app.materialgram.core.ui.component.DialogActionButton
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import app.materialgram.core.ui.component.AppDialog
import app.materialgram.core.ui.component.InlineErrorCard
import app.materialgram.core.ui.error.toUserError
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import app.materialgram.core.i18n.Text
import app.materialgram.core.i18n.tr
import dev.g000sha256.tdl.dto.StatisticalGraph
import dev.g000sha256.tdl.dto.StatisticalGraphData
import java.util.Locale
import kotlin.math.roundToLong
import org.json.JSONObject

/**
 * Разбирает JSON-график TDLib: `columns` содержит столбец `x` (метки времени в мс) и столбцы
 * значений, `names` — локализованные подписи. Асинхронные и ошибочные графики пропускаются.
 */
internal fun parseStatisticalGraph(graph: StatisticalGraph?): List<GraphSeries> {
    val data = graph as? StatisticalGraphData ?: return emptyList()
    val json = runCatching { JSONObject(data.jsonData) }.getOrNull() ?: return emptyList()
    val columns = json.optJSONArray("columns") ?: return emptyList()
    val names = json.optJSONObject("names")
    var xValues: List<Long> = emptyList()
    val raw = ArrayList<Pair<String, List<Double>>>(columns.length())
    for (i in 0 until columns.length()) {
        val col = columns.optJSONArray(i) ?: continue
        if (col.length() < 2) continue
        val label = col.optString(0, "")
        if (label == "x") {
            xValues = (1 until col.length()).map { col.optLong(it, 0L) }
        } else {
            raw.add(label to (1 until col.length()).map { col.optDouble(it, 0.0) })
        }
    }
    return raw.map { (label, values) ->
        GraphSeries(
            label = names?.optString(label, label)?.takeIf { it.isNotBlank() } ?: label,
            values = values,
            x = if (xValues.size == values.size) xValues else values.indices.map { it.toLong() },
        )
    }
}

private fun formatStatValue(v: Double): String = when {
    v >= 1_000_000 -> String.format(Locale.getDefault(), "%.1fM", v / 1_000_000)
    v >= 10_000 -> String.format(Locale.getDefault(), "%.1fK", v / 1_000)
    else -> v.roundToLong().toString()
}

/** Статистика поста канала: графики взаимодействий и реакций. */
@Composable
fun MessageStatsDialog(
    state: MessageStatsUi,
    onDismiss: () -> Unit,
    onRetry: (() -> Unit)? = null,
) {
    AppDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Filled.BarChart, contentDescription = null) },
        title = { Text("Статистика") },
        text = {
            when {
                state.loading -> Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(10.dp))
                    Text("Загружаем статистику…")
                }
                state.error != null -> InlineErrorCard(
                    error = state.error.orEmpty().toUserError(tr("Не удалось загрузить статистику")),
                    onRetry = onRetry,
                )
                state.interaction.isEmpty() && state.reactions.isEmpty() ->
                    Text("Статистика пока недоступна", color = MaterialTheme.colorScheme.onSurfaceVariant)
                else -> Column(
                    Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (state.interaction.isNotEmpty()) {
                        Text("Взаимодействия", style = MaterialTheme.typography.titleSmall)
                        state.interaction.forEachIndexed { i, series ->
                            GraphChart(series, if (i == 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary)
                        }
                    }
                    if (state.reactions.isNotEmpty()) {
                        Text("Реакции", style = MaterialTheme.typography.titleSmall)
                        state.reactions.forEachIndexed { i, series ->
                            GraphChart(series, if (i == 0) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        },
        confirmButton = { DialogActionButton(text = "Закрыть", onClick = onDismiss) },
    )
}

@Composable
private fun GraphChart(series: GraphSeries, color: Color) {
    val max = series.values.maxOrNull()?.takeIf { it > 0.0 } ?: 1.0
    Column(Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(series.label, style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
            Spacer(Modifier.width(8.dp))
            Text(
                formatStatValue(series.values.lastOrNull() ?: 0.0),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Canvas(Modifier.fillMaxWidth().height(88.dp).padding(top = 6.dp)) {
            val n = series.values.size
            if (n == 0) return@Canvas
            val gap = 2.dp.toPx()
            val barW = ((size.width - gap * (n - 1)) / n).coerceAtLeast(1f)
            series.values.forEachIndexed { i, v ->
                val h = (v / max).toFloat().coerceIn(0f, 1f) * size.height
                drawRoundRect(
                    color = color,
                    topLeft = Offset(i * (barW + gap), size.height - h),
                    size = Size(barW, h),
                    cornerRadius = CornerRadius(2.dp.toPx()),
                )
            }
        }
    }
}
