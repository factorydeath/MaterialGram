package app.materialgram.feature.chat.ui

import app.materialgram.core.i18n.tr
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import app.materialgram.core.i18n.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.materialgram.core.ui.component.LoadingIndicator
import app.materialgram.feature.chat.data.FileState
import app.materialgram.feature.chat.data.MediaItem
import app.materialgram.feature.settings.player.MusicPlayer

/** Музыкальный файл (аудио, не голосовое): играет через единый [MusicPlayer] с очередью и шторкой. */
@Composable
fun AudioFileRow(
    media: MediaItem,
    full: FileState,
    modifier: Modifier = Modifier.widthIn(max = 260.dp).fillMaxWidth(),
    onPlay: () -> Unit = { MusicPlayer.playProfileTrack(media) },
    onDownload: () -> Unit,
) {
    val current by MusicPlayer.current.collectAsState()
    val playing by MusicPlayer.playing.collectAsState()
    val playerLoading by MusicPlayer.loading.collectAsState()
    val position by MusicPlayer.position.collectAsState()
    val duration by MusicPlayer.duration.collectAsState()
    val isCurrent = current?.id == "tg:${media.fileId}"
    val active = isCurrent && playing
    val busy = full.active || (isCurrent && playerLoading)
    val progress = if (isCurrent && duration > 0) (position.toFloat() / duration).coerceIn(0f, 1f) else 0f

    val tint = MaterialTheme.colorScheme.onPrimary
    Row(
        modifier.padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary)
                .clickable(role = Role.Button) {
                    val path = full.path
                    when {
                        path != null -> onPlay()
                        !full.active -> onDownload()
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            when {
                busy -> LoadingIndicator(Modifier.size(28.dp), color = tint)
                full.path == null -> Icon(Icons.Filled.Download, tr("Скачать"), tint = tint)
                active -> Icon(Icons.Filled.Pause, tr("Пауза"), tint = tint)
                else -> Icon(Icons.Filled.PlayArrow, tr("Воспроизвести"), tint = tint)
            }
        }
        Spacer(Modifier.width(10.dp))
        val subColor = LocalContentColor.current.copy(alpha = 0.72f)
        Column(Modifier.weight(1f)) {
            Text(
                media.name.ifBlank { "Аудио" },
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (media.artist.isNotBlank()) {
                Text(
                    media.artist,
                    style = MaterialTheme.typography.bodySmall,
                    color = subColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (isCurrent) {
                app.materialgram.core.ui.component.LinearWavyProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                    amplitude = 2.dp,
                    wavelength = 16.dp,
                    strokeWidth = 3.dp,
                )
            }
            Text(
                "%d:%02d".format(media.duration / 60, media.duration % 60),
                style = MaterialTheme.typography.labelSmall,
                color = subColor,
            )
        }
    }
}
