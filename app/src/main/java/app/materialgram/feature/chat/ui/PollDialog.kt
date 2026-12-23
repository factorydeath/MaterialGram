package app.materialgram.feature.chat.ui

import app.materialgram.core.i18n.tr
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import app.materialgram.core.ui.component.dialogFadeIn
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import app.materialgram.core.i18n.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.foundation.layout.fillMaxSize
import app.materialgram.core.ui.component.TextButton
import app.materialgram.feature.settings.component.SectionLabel
import app.materialgram.feature.settings.component.SettingGroup
import app.materialgram.feature.settings.component.SettingRow
import app.materialgram.feature.settings.component.SwitchRow

private const val MaxPollOptions = 10
private const val MaxQuestion = 255
private const val MaxOption = 100

/** Поле внутри сегмента-плашки: без собственного фона и рамки, как строки в настройках. */
@Composable
private fun PlateField(value: String, onChange: (String) -> Unit, placeholder: String, modifier: Modifier = Modifier) {
    TextField(
        value = value,
        onValueChange = onChange,
        placeholder = { Text(placeholder) },
        singleLine = true,
        colors = TextFieldDefaults.colors(
            focusedContainerColor = Color.Transparent,
            unfocusedContainerColor = Color.Transparent,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
        ),
        modifier = modifier,
    )
}

/**
 * Создание опроса в стиле настроек: разделы с заголовками, сегменты-плашки с крупными внешними
 * и малыми внутренними углами, строки-переключатели. Вопрос до 255, вариантов 2–10 по 100 символов.
 */
@Composable
fun PollDialog(
    onDismiss: () -> Unit,
    onSend: (question: String, options: List<String>, anonymous: Boolean, multiple: Boolean) -> Unit,
) {
    var question by remember { mutableStateOf("") }
    val options = remember { mutableStateListOf("", "") }
    var anonymous by remember { mutableStateOf(true) }
    var multiple by remember { mutableStateOf(false) }
    val filled = options.map { it.trim() }.filter { it.isNotEmpty() }
    val valid = question.isNotBlank() && filled.size >= 2

    // Полноэкранный диалог: шапка с «назад» и кнопкой отправки, форма скроллится.
    androidx.compose.ui.window.Dialog(
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        Surface(Modifier.fillMaxSize().dialogFadeIn(), color = MaterialTheme.colorScheme.surface) {
            Column(
                Modifier
                    .fillMaxSize()
                    .systemBarsPadding()
                    .imePadding(),
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = tr("Назад"))
                    }
                    Text(
                        "Новый опрос",
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(
                        enabled = valid,
                        onClick = {
                            onSend(question.trim(), filled, anonymous, multiple)
                            onDismiss()
                        },
                    ) { Text("Отправить") }
                }
                Column(
                    Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SectionLabel("Вопрос")
                    SettingGroup {
                        item {
                            PlateField(question, { question = it.take(MaxQuestion) }, "Задайте вопрос", Modifier.fillMaxWidth())
                        }
                    }
                    SectionLabel("Варианты ответа")
                    SettingGroup {
                        options.forEachIndexed { index, value ->
                            item {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    PlateField(
                                        value,
                                        { options[index] = it.take(MaxOption) },
                                        tr("Вариант {0}", index + 1),
                                        Modifier.weight(1f),
                                    )
                                    if (options.size > 2) {
                                        IconButton(onClick = { options.removeAt(index) }) {
                                            Icon(Icons.Filled.Close, contentDescription = tr("Убрать вариант"))
                                        }
                                    }
                                }
                            }
                        }
                        if (options.size < MaxPollOptions) {
                            item {
                                SettingRow(title = "Добавить вариант", icon = Icons.Filled.Add, onClick = { options.add("") })
                            }
                        }
                    }
                    SectionLabel("Настройки")
                    SettingGroup {
                        item { SwitchRow("Анонимное голосование", anonymous, { anonymous = it }) }
                        item { SwitchRow("Несколько ответов", multiple, { multiple = it }) }
                    }
                }
            }
        }
    }
}
