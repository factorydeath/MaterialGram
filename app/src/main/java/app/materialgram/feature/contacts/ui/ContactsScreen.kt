package app.materialgram.feature.contacts.ui

import app.materialgram.core.ui.component.DialogActionButton
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PersonAdd
import app.materialgram.core.ui.component.AppDialog
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.materialgram.core.i18n.tr
import app.materialgram.core.ui.component.InlineErrorCard
import app.materialgram.core.ui.component.LoadingIndicator
import app.materialgram.core.ui.component.ReportErrorEffect
import app.materialgram.core.ui.error.toUserError
import androidx.compose.material3.MaterialTheme
import java.util.Locale
import androidx.compose.material3.Surface
import app.materialgram.core.i18n.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.materialgram.core.ui.DeviceTier
import app.materialgram.core.ui.rememberDeviceTier
import app.materialgram.core.settings.PlateArea
import app.materialgram.core.ui.component.FileAvatar
import app.materialgram.core.ui.glass.plateColor
import app.materialgram.feature.chat.data.ContactItem
import app.materialgram.feature.settings.component.segmentShape

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ContactsScreen(
    viewModel: ContactsViewModel,
    contentPadding: PaddingValues,
    onOpenChat: (Long) -> Unit,
    /** Строка поиска из нижней/верхней панели; пусто — показываем всех. */
    query: String = "",
) {
    val state by viewModel.state.collectAsState()
    val contacts = remember(state.contacts, query) {
        val q = query.trim()
        if (q.isEmpty()) state.contacts else state.contacts.filter { it.name.contains(q, ignoreCase = true) }
    }
    // Группы по первой букве (A–Я по алфавиту), всё остальное — в «#» в конце.
    val groups = remember(contacts) {
        contacts.sortedBy { it.name.lowercase(Locale.getDefault()) }
            .groupBy { c ->
                val ch = c.name.trim().firstOrNull()
                if (ch != null && ch.isLetter()) ch.uppercaseChar().toString() else "#"
            }
            .toList()
            .sortedWith(compareBy({ it.first == "#" }, { it.first }))
    }
    val motion = MaterialTheme.motionScheme
    val lowTier = rememberDeviceTier() == DeviceTier.Low
    var addOpen by remember { mutableStateOf(false) }
    var removeTarget by remember { mutableStateOf<ContactItem?>(null) }
    // Если список уже загружен, ошибка действия показывается диалогом с подробностями.
    // Пустой экран оставляет объяснение и повтор прямо в списке.
    if (state.contacts.isNotEmpty()) {
        ReportErrorEffect(
            error = state.error,
            onDismiss = viewModel::clearError,
            title = tr("Не удалось выполнить действие"),
        )
    }
    Box(Modifier.fillMaxSize()) {
        when {
            state.loading -> LoadingIndicator(Modifier.align(Alignment.Center), contained = true)
            state.error != null && contacts.isEmpty() -> InlineErrorCard(
                error = state.error.orEmpty().toUserError(tr("Не удалось загрузить контакты")),
                onRetry = viewModel::refresh,
                modifier = Modifier.align(Alignment.Center).padding(contentPadding).padding(24.dp),
            )
            contacts.isEmpty() -> Text(
                if (state.contacts.isEmpty()) "Контактов нет" else "Ничего не найдено",
                Modifier.align(Alignment.Center).padding(contentPadding),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            else -> LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 12.dp,
                    end = 12.dp,
                    top = contentPadding.calculateTopPadding(),
                    bottom = contentPadding.calculateBottomPadding(),
                ),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                groups.forEach { (letter, group) ->
                    // Заголовок-«таблетка» с буквой: прокручивается вместе со списком, не застревая под верхней стеклянной панелью.
                    item(key = "header-$letter", contentType = "header") {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(start = 4.dp, top = 8.dp, bottom = 4.dp),
                        ) {
                            Text(
                                letter,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
                                style = MaterialTheme.typography.labelLargeEmphasized.copy(
                                    fontFamily = app.materialgram.core.ui.theme.roundedFamilyFor(letter),
                                ),
                            )
                        }
                    }
                    itemsIndexed(group, key = { _, c -> c.id }, contentType = { _, _ -> "contact" }) { index, contact ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(
                                    if (lowTier) Modifier else Modifier.animateItem(
                                        fadeInSpec = motion.defaultEffectsSpec(),
                                        placementSpec = motion.defaultSpatialSpec(),
                                        fadeOutSpec = motion.fastEffectsSpec(),
                                    ),
                                ),
                            shape = segmentShape(index, group.size),
                            color = plateColor(PlateArea.Contacts),
                        ) {
                            ContactRow(
                                contact = contact,
                                viewModel = viewModel,
                                onClick = { viewModel.openChat(contact.id, onOpenChat) },
                                onLongClick = { removeTarget = contact },
                            )
                        }
                    }
                }
            }
        }
        FloatingActionButton(
            onClick = { addOpen = true },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 16.dp, bottom = contentPadding.calculateBottomPadding() + 16.dp),
        ) {
            Icon(Icons.Filled.PersonAdd, contentDescription = tr("Добавить контакт"))
        }
    }
    if (addOpen) {
        var phone by remember { mutableStateOf("+") }
        var first by remember { mutableStateOf("") }
        var last by remember { mutableStateOf("") }
        AppDialog(
            onDismissRequest = { addOpen = false },
            title = { Text("Новый контакт") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text("Номер телефона") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = first,
                        onValueChange = { first = it },
                        label = { Text("Имя") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = last,
                        onValueChange = { last = it },
                        label = { Text("Фамилия (необязательно)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                DialogActionButton(
                    text = "Добавить",
                    enabled = phone.trim().length > 3 && first.isNotBlank(),
                    onClick = {
                        addOpen = false
                        viewModel.addContact(phone, first, last, onOpenChat)
                    },
                )
            },
            dismissButton = { DialogActionButton(text = "Отмена", onClick = { addOpen = false }, primary = false) },
        )
    }
    removeTarget?.let { contact ->
        AppDialog(
            onDismissRequest = { removeTarget = null },
            title = { Text("Удалить контакт?") },
            text = { Text(tr("Контакт «{0}» будет удалён из списка контактов.", contact.name)) },
            confirmButton = {
                DialogActionButton(
                    text = "Удалить",
                    destructive = true,
                    onClick = {
                        removeTarget = null
                        viewModel.removeContact(contact.id)
                    },
                )
            },
            dismissButton = { DialogActionButton(text = "Отмена", onClick = { removeTarget = null }, primary = false) },
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ContactRow(
    contact: ContactItem,
    viewModel: ContactsViewModel,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FileAvatar(
            title = contact.name,
            fileId = contact.avatarFileId,
            fileState = viewModel::fileState,
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(contact.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                contact.statusText,
                style = MaterialTheme.typography.bodyMedium,
                color = if (contact.online) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}