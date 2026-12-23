@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class, androidx.compose.material3.ExperimentalMaterial3Api::class)

package app.materialgram.feature.settings.player

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilledTonalIconToggleButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import app.materialgram.core.ui.component.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.materialgram.core.i18n.Text
import app.materialgram.core.i18n.tr

/**
 * Слайдер перемотки с временем. Лист: позицию и длительность читает только он, поэтому раз в
 * тик перекомпонуется один этот блок, а не весь полноэкранный плеер.
 *
 * Пока палец на слайдере, показывается положение пальца, а перемотка применяется один раз при отпускании.
 */
@Composable
internal fun PlayerSeekBar(trackKey: String, modifier: Modifier = Modifier) {
    val position by MusicPlayer.position.collectAsState()
    val duration by MusicPlayer.duration.collectAsState()
    val loading by MusicPlayer.loading.collectAsState()
    val hasTrack = rememberHasTrack()
    var dragging by remember(trackKey) { mutableStateOf<Float?>(null) }
    val muted = MaterialTheme.colorScheme.onSurfaceVariant

    val fraction = (dragging ?: if (duration > 0) position.toFloat() / duration else 0f).coerceIn(0f, 1f)
    Column(modifier) {
        Slider(
            value = fraction,
            onValueChange = { dragging = it },
            onValueChangeFinished = {
                dragging?.let { MusicPlayer.seekTo(it) }
                dragging = null
            },
            enabled = hasTrack && duration > 0 && !loading,
            modifier = Modifier.fillMaxWidth(),
        )
        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp)) {
            val shownPos = if (dragging != null) (duration * fraction).toInt() else position
            Text(formatDuration(shownPos), style = MaterialTheme.typography.labelMedium, color = muted)
            Spacer(Modifier.weight(1f))
            Text(formatDuration(duration), style = MaterialTheme.typography.labelMedium, color = muted)
        }
    }
}

/** Кнопка «Нравится». */
@Composable
internal fun PlayerLikeButton(track: MusicTrack, modifier: Modifier = Modifier) {
    val favorites by MusicPlayer.favorites.collectAsState()
    val scheme = MaterialTheme.colorScheme
    val fav = track.key in favorites
    IconButton(onClick = { MusicPlayer.toggleFavorite(track) }, modifier = modifier) {
        Icon(
            if (fav) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
            contentDescription = tr("Нравится"),
            tint = if (fav) scheme.primary else scheme.onSurface,
        )
    }
}

/** Текст ошибки полного экрана (до двух строк). Если ошибки нет — ничего не рисует, место под неё резервирует геометрия. */
@Composable
internal fun PlayerErrorText(modifier: Modifier = Modifier) {
    val error by MusicPlayer.error.collectAsState()
    error?.let {
        Text(
            it,
            modifier = modifier,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** «Перемешать»: переключатель, во включённом состоянии подсвечен. */
@Composable
internal fun PlayerShuffleButton(modifier: Modifier = Modifier) {
    val shuffle by MusicPlayer.shuffle.collectAsState()
    FilledTonalIconToggleButton(
        checked = shuffle,
        onCheckedChange = { MusicPlayer.toggleShuffle() },
        modifier = modifier,
        shape = CircleShape,
    ) {
        Icon(Icons.Filled.Shuffle, contentDescription = tr("Перемешать"))
    }
}

/** «Повтор»: выключен / весь список / один трек (значок RepeatOne). Включён — любой режим, кроме OFF. */
@Composable
internal fun PlayerRepeatButton(modifier: Modifier = Modifier) {
    val repeat by MusicPlayer.repeat.collectAsState()
    FilledTonalIconToggleButton(
        checked = repeat != RepeatMode.OFF,
        onCheckedChange = { MusicPlayer.cycleRepeat() },
        modifier = modifier,
        shape = CircleShape,
    ) {
        Icon(
            if (repeat == RepeatMode.ONE) Icons.Filled.RepeatOne else Icons.Filled.Repeat,
            contentDescription = tr("Повтор"),
        )
    }
}

/** «Предыдущий». */
@Composable
internal fun PlayerPrevButton(modifier: Modifier = Modifier) {
    FilledTonalIconButton(onClick = { MusicPlayer.prev() }, modifier = modifier, shape = CircleShape) {
        Icon(Icons.Filled.SkipPrevious, contentDescription = tr("Предыдущий"), modifier = Modifier.size(28.dp))
    }
}

/** «Следующий». */
@Composable
internal fun PlayerNextButton(modifier: Modifier = Modifier) {
    FilledTonalIconButton(onClick = { MusicPlayer.next() }, modifier = modifier, shape = CircleShape) {
        Icon(Icons.Filled.SkipNext, contentDescription = tr("Следующий"), modifier = Modifier.size(28.dp))
    }
}

/** Главная кнопка «играть/пауза» полного экрана; значок и загрузка — общий [PlayPauseGlyph]. */
@Composable
internal fun PlayerPlayButton(modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val playing by MusicPlayer.playing.collectAsState()
    FilledIconButton(
        onClick = MusicPlayer::toggle,
        modifier = modifier,
        shape = CircleShape,
        colors = IconButtonDefaults.filledIconButtonColors(
            containerColor = scheme.primaryContainer, contentColor = scheme.onPrimaryContainer,
        ),
    ) {
        PlayPauseGlyph(iconSize = 40.dp)
    }
}

/** Чип скорости: по нажатию — следующая из [MusicPlayer.SPEEDS]. */
@Composable
internal fun PlayerSpeedChip(modifier: Modifier = Modifier) {
    val speed by MusicPlayer.speed.collectAsState()
    OutlinedButton(
        onClick = MusicPlayer::cycleSpeed,
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 12.dp),
    ) {
        Text(speedLabel(speed))
    }
}

/** Формат файла (MP3, FLAC…), по правому краю слота. Для трека без формата ничего не рисует. */
@Composable
internal fun PlayerFormatLabel(track: MusicTrack, modifier: Modifier = Modifier) {
    if (track.format.isBlank()) return
    Box(modifier, contentAlignment = Alignment.CenterEnd) {
        Text(track.format, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** Кнопка «Ещё» с меню трека. Состояние шторки хранит сама кнопка, поэтому Host о меню не знает. */
@Composable
internal fun PlayerMenuButton(track: MusicTrack, modifier: Modifier = Modifier) {
    var menu by remember { mutableStateOf<MusicTrack?>(null) }
    IconButton(onClick = { menu = track }, modifier = modifier) {
        Icon(Icons.Filled.MoreVert, contentDescription = tr("Ещё"))
    }
    menu?.let { TrackMenuSheet(it, playlistId = null, onDismiss = { menu = null }) }
}
