package app.materialgram.feature.chat.ui

import app.materialgram.core.i18n.tr
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import app.materialgram.core.ui.component.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import app.materialgram.core.ui.component.TextButton
import app.materialgram.core.ui.component.OutlinedButton
import app.materialgram.core.i18n.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import app.materialgram.core.ui.component.LoadingIndicator
import app.materialgram.feature.chat.data.StickerSetFull
import kotlinx.coroutines.launch
import app.materialgram.core.ui.error.UiErrorReporter

/** Лист со всеми стикерами набора: открывается тапом по стикеру в чате. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StickerSetSheet(setId: Long, viewModel: ChatViewModel, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var set by remember(setId) { mutableStateOf<StickerSetFull?>(null) }
    var failed by remember(setId) { mutableStateOf(false) }
    var reload by remember(setId) { mutableIntStateOf(0) }
    var busy by remember { mutableStateOf(false) }

    LaunchedEffect(setId, reload) {
        failed = false
        runCatching { viewModel.loadStickerSetFull(setId) }
            .onSuccess { set = it }
            .onFailure { failed = true }
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 12.dp)) {
            val current = set
            when {
                failed -> Box(Modifier.fillMaxWidth().heightIn(min = 160.dp), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Не удалось загрузить набор", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        TextButton(onClick = { reload++ }) { Text("Повторить") }
                    }
                }
                current == null -> Box(Modifier.fillMaxWidth().heightIn(min = 160.dp), contentAlignment = Alignment.Center) {
                    LoadingIndicator(Modifier.size(32.dp))
                }
                else -> {
                    Text(current.title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp))
                    Text(
                        tr("{0} стикеров", current.stickers.size),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(76.dp),
                        modifier = Modifier.fillMaxWidth().heightIn(max = 380.dp).padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        items(current.stickers, key = { it.fileId }, contentType = { "sticker" }) { sticker ->
                            StickerThumb(sticker, viewModel, 76.dp) {
                                viewModel.sendSticker(sticker)
                                onDismiss()
                            }
                        }
                    }
                    val action: () -> Unit = {
                        if (!busy) {
                            busy = true
                            scope.launch {
                                runCatching { viewModel.setStickerSetInstalled(current.id, !current.installed) }
                                    .onSuccess { set = current.copy(installed = !current.installed) }
                                    .onFailure { UiErrorReporter.report(it, tr("Не удалось изменить набор")) }
                                busy = false
                            }
                        }
                    }
                    if (current.installed) {
                        OutlinedButton(onClick = action, enabled = !busy, modifier = Modifier.fillMaxWidth()) { Text("Удалить набор") }
                    } else {
                        Button(onClick = action, enabled = !busy, modifier = Modifier.fillMaxWidth()) { Text("Добавить набор") }
                    }
                    Box(Modifier.size(12.dp))
                }
            }
        }
    }
}
