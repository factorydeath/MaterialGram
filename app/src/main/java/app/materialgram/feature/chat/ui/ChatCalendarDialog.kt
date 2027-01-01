package app.materialgram.feature.chat.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import app.materialgram.core.i18n.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.materialgram.core.i18n.tr
import app.materialgram.core.ui.component.AppDialog
import app.materialgram.core.ui.component.DialogActionButton
import app.materialgram.core.ui.component.LoadingIndicator
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Календарь сообщений за месяц (getChatMessageCalendar): дни с сообщениями подсвечены,
 * тап по дню листает историю к первому сообщению этого дня.
 */
@Composable
internal fun ChatCalendarDialog(
    viewModel: ChatViewModel,
    onDismiss: () -> Unit,
    onJump: (Long) -> Unit,
) {
    val calendar by viewModel.calendar.collectAsState()
    val monthState by viewModel.calendarMonth.collectAsState()
    LaunchedEffect(Unit) { viewModel.loadCalendar() }

    val month = monthState ?: YearMonth.now()
    val locale = androidx.compose.ui.platform.LocalConfiguration.current.locales[0]
    val zone = ZoneId.systemDefault()
    val daysByDate = remember(calendar) {
        calendar?.days?.associateBy {
            Instant.ofEpochSecond(it.dateSec.toLong()).atZone(zone).toLocalDate()
        } ?: emptyMap()
    }
    val monthTitle = remember(month, locale) {
        month.format(DateTimeFormatter.ofPattern("LLLL yyyy", locale))
    }
    val scheme = MaterialTheme.colorScheme

    AppDialog(
        onDismissRequest = onDismiss,
        title = { Text(tr("Перейти к дате")) },
        text = {
            Column {
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    IconButton(onClick = { viewModel.shiftCalendar(-1) }) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = tr("Предыдущий месяц"))
                    }
                    Text(
                        monthTitle.replaceFirstChar { it.titlecase(locale) },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center,
                    )
                    IconButton(onClick = { viewModel.shiftCalendar(1) }) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = tr("Следующий месяц"))
                    }
                }
                val cal = calendar
                if (cal == null) {
                    Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                        LoadingIndicator(Modifier.size(28.dp))
                    }
                } else if (cal.days.isEmpty()) {
                    Text(
                        tr("В этом месяце сообщений нет"),
                        style = MaterialTheme.typography.bodyMedium,
                        color = scheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 16.dp),
                    )
                } else {
                    val weekdayLabels = listOf(tr("Пн"), tr("Вт"), tr("Ср"), tr("Чт"), tr("Пт"), tr("Сб"), tr("Вс"))
                    Row(Modifier.fillMaxWidth()) {
                        weekdayLabels.forEach { label ->
                            Text(
                                label,
                                style = MaterialTheme.typography.labelSmall,
                                color = scheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                    val firstDay = month.atDay(1)
                    val offset = firstDay.dayOfWeek.value - 1
                    val cells: List<Int?> = List(offset) { null } + (1..month.lengthOfMonth()).toList()
                    cells.chunked(7).forEach { week ->
                        Row(Modifier.fillMaxWidth()) {
                            week.forEach { dayNum ->
                                if (dayNum == null) {
                                    Box(Modifier.weight(1f).aspectRatio(1f))
                                } else {
                                    val date = month.atDay(dayNum)
                                    val info = daysByDate[date]
                                    Box(
                                        Modifier
                                            .weight(1f)
                                            .aspectRatio(1f)
                                            .padding(2.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (info != null) scheme.primaryContainer else scheme.surfaceContainerHighest.copy(alpha = 0.35f),
                                            )
                                            .then(
                                                if (info != null) {
                                                    Modifier.clickable {
                                                        onJump(info.messageId)
                                                        onDismiss()
                                                    }
                                                } else {
                                                    Modifier
                                                },
                                            ),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text(
                                                dayNum.toString(),
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = if (info != null) FontWeight.Bold else FontWeight.Normal,
                                                color = if (info != null) scheme.onPrimaryContainer else scheme.onSurfaceVariant,
                                            )
                                            if (info != null && info.count > 1) {
                                                Text(
                                                    info.count.toString(),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontSize = 8.sp,
                                                    color = scheme.onPrimaryContainer.copy(alpha = 0.7f),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            repeat(7 - week.size) { Box(Modifier.weight(1f).aspectRatio(1f)) }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { DialogActionButton(text = tr("Отмена"), onClick = onDismiss, primary = false) },
    )
}
