@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class, androidx.compose.material3.ExperimentalMaterial3Api::class)

package app.materialgram.feature.settings.player

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shuffle
import app.materialgram.core.ui.component.Button
import androidx.compose.material3.FilledIconButton
import app.materialgram.core.ui.component.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.materialgram.core.i18n.Text
import app.materialgram.core.i18n.tr
import app.materialgram.core.ui.component.LoadingIndicator
import app.materialgram.core.ui.lazyItemAppear
import app.materialgram.core.ui.motionBlurVertical
import app.materialgram.feature.chat.data.ChatRepository
import app.materialgram.feature.settings.component.segmentShape
import app.materialgram.feature.settings.extras.MusicEmptyState

/** Внутренние вкладки раздела «Музыка». */
private enum class MusicTab { Home, Library, Local }

/**
 * Раздел «Музыка» в настройках: главная со всеми треками (Telegram и устройство), библиотека
 * с плейлистами, альбомами и историей, а также список файлов на устройстве.
 */
@Composable
fun MusicScreen(repository: ChatRepository, contentPadding: PaddingValues) {
    val context = LocalContext.current
    remember(repository) { MusicPlayer.attach(context, repository); true }
    var tab by rememberSaveable { mutableStateOf(MusicTab.Home) }

    // Поиск и вложенные экраны принадлежат конкретной вкладке: чистим их только при смене вкладки пользователем (не при повороте).
    var lastTab by rememberSaveable { mutableStateOf(tab) }
    LaunchedEffect(tab) {
        if (lastTab != tab) {
            lastTab = tab
            MusicUi.query = ""
            MusicUi.resetNav()
        }
    }

    BackHandler(enabled = MusicUi.homePlaylist != null && !MusicUi.playerExpanded) {
        MusicUi.homePlaylist = null
        MusicUi.query = ""
    }

    Column(Modifier.fillMaxSize().padding(top = contentPadding.calculateTopPadding())) {
        SingleChoiceSegmentedButtonRow(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
            MusicTab.entries.forEachIndexed { index, item ->
                SegmentedButton(
                    selected = tab == item,
                    onClick = { tab = item },
                    shape = SegmentedButtonDefaults.itemShape(index, MusicTab.entries.size),
                ) {
                    Text(
                        when (item) {
                            MusicTab.Home -> tr("Главная")
                            MusicTab.Library -> tr("Библиотека")
                            MusicTab.Local -> tr("На устройстве")
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        // На списке категорий «Библиотеки» поиска нет — как и раньше в верхней панели.
        MusicTopBar(playlists = tab == MusicTab.Library)
        val innerPadding = PaddingValues(bottom = contentPadding.calculateBottomPadding())
        Box(Modifier.weight(1f).fillMaxWidth()) {
            when (tab) {
                MusicTab.Home -> MusicHome(innerPadding)
                MusicTab.Library -> MusicLibraryScreen(repository, innerPadding)
                MusicTab.Local -> MusicLocalScreen(repository, innerPadding)
            }
        }
    }
}

private const val HomeGridColumns = 4
private const val HomeGridCells = 8

/** Плитка сетки: [id] == null — плитка «Новый плейлист». */
private class HomeTile(val id: String?, val name: String, val cover: MusicTrack?, val favorite: Boolean)

/** Формы обложек плейлистов (Material 3 Expressive): у каждой плитки своя, по кругу. */
private val TilePolygons = listOf(
    MaterialShapes.Cookie9Sided,
    MaterialShapes.Flower,
    MaterialShapes.SoftBurst,
    MaterialShapes.Cookie6Sided,
    MaterialShapes.Pentagon,
    MaterialShapes.Cookie12Sided,
    MaterialShapes.Clover4Leaf,
)

/**
 * Плейлисты сеткой 4×2: «Понравившиеся», затем свои плейлисты; пустое место занимает плитка «Новый».
 */
@Composable
private fun HomePlaylistGrid(
    playlists: List<Playlist>,
    library: List<MusicTrack>,
    favorites: Set<String>,
    onOpen: (String) -> Unit,
    onNew: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tiles = remember(playlists, library, favorites) {
        val byKey = library.associateBy { it.key }
        buildList {
            add(HomeTile(FAVORITES_ID, tr("Понравившиеся"), library.firstOrNull { it.key in favorites }, true))
            playlists.take(HomeGridCells - 1).forEach { p ->
                add(HomeTile(p.id, p.name, p.entries.firstNotNullOfOrNull { byKey[it.key] }, false))
            }
            if (size < HomeGridCells) add(HomeTile(null, tr("Новый"), null, false))
        }
    }
    Column(modifier.fillMaxWidth().padding(bottom = 10.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        tiles.withIndex().chunked(HomeGridColumns).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { (index, tile) ->
                    PlaylistTile(
                        tile, index,
                        onClick = { if (tile.id == null) onNew() else onOpen(tile.id) },
                        modifier = Modifier.weight(1f),
                    )
                }
                repeat(HomeGridColumns - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun PlaylistTile(tile: HomeTile, index: Int, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    // Нажатая плитка «проседает» пружиной, как у выразительных кнопок.
    val scale by animateFloatAsState(
        if (pressed) 0.9f else 1f,
        MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "tileScale",
    )
    val shape: Shape = if (tile.id == null) CircleShape else TilePolygons[index % TilePolygons.size].toShape()
    Column(
        modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(RoundedCornerShape(20.dp))
            .clickable(interactionSource = source, indication = LocalIndication.current, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        val coverModifier = Modifier.fillMaxWidth().aspectRatio(1f)
        if (tile.id == null) {
            Surface(coverModifier, shape = shape, color = scheme.tertiaryContainer) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.Add, contentDescription = null, tint = scheme.onTertiaryContainer)
                }
            }
        } else {
            PlaylistCover(tile.cover, tile.favorite, coverModifier, shape)
        }
        Text(
            tile.name, style = MaterialTheme.typography.labelMedium, maxLines = 1,
            overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(),
        )
    }
}

/**
 * Карточка «Сейчас играет» (или «Ваша музыка», пока ничего не играет): крупная обложка-«печенье»,
 * выразительный заголовок и большая кнопка, которая при воспроизведении превращается из круга в квадрат.
 */
@Composable
internal fun MusicHero(
    current: MusicTrack?,
    playing: Boolean,
    loading: Boolean = false,
    total: Int,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val radius by animateDpAsState(
        if (playing) 22.dp else 36.dp,
        MaterialTheme.motionScheme.defaultSpatialSpec(),
        label = "heroButton",
    )
    Surface(
        shape = RoundedCornerShape(36.dp),
        color = scheme.primaryContainer,
        contentColor = scheme.onPrimaryContainer,
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
            if (current != null) {
                MusicTrackDisc(current, active = true, playing = playing, size = 96.dp)
            } else {
                TrackCover(null, Modifier.size(96.dp), MaterialShapes.Cookie9Sided.toShape(), iconSize = 40.dp)
            }
            Column(Modifier.weight(1f).padding(horizontal = 16.dp)) {
                Text(
                    tr(if (current != null) "Сейчас играет" else "Ваша музыка"),
                    style = MaterialTheme.typography.labelLargeEmphasized,
                    color = scheme.onPrimaryContainer.copy(alpha = 0.75f),
                )
                Text(
                    current?.title ?: tr("Треки: {0}", total),
                    style = MaterialTheme.typography.titleLargeEmphasized,
                    maxLines = 2, overflow = TextOverflow.Ellipsis,
                )
                val artist = current?.artist.orEmpty()
                if (artist.isNotBlank()) {
                    Text(
                        artist, style = MaterialTheme.typography.bodyMedium,
                        color = scheme.onPrimaryContainer.copy(alpha = 0.75f),
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            FilledIconButton(
                onClick = onToggle,
                modifier = Modifier.size(72.dp),
                shape = RoundedCornerShape(radius),
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = scheme.primary,
                    contentColor = scheme.onPrimary,
                ),
            ) {
                if (loading && current != null) {
                    LoadingIndicator(Modifier.size(32.dp), color = scheme.onPrimary)
                } else {
                    Icon(
                        if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = tr(if (playing) "Пауза" else "Играть"),
                        modifier = Modifier.size(36.dp),
                    )
                }
            }
        }
    }
}

/** Кнопка действия страницы: капсула, которая при нажатии сжимается в скруглённый прямоугольник. */
@Composable
internal fun MusicActionButton(
    text: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tonal: Boolean = false,
    enabled: Boolean = true,
) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val radius by animateDpAsState(
        if (pressed) 12.dp else 28.dp,
        MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "actionRadius",
    )
    val shape = RoundedCornerShape(radius)
    val padding = PaddingValues(horizontal = 20.dp)
    val content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit = {
        Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(8.dp))
        Text(text, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
    if (tonal) {
        FilledTonalButton(
            onClick, modifier.height(56.dp), enabled = enabled, shape = shape,
            contentPadding = padding, interactionSource = source, content = content,
        )
    } else {
        Button(
            onClick, modifier.height(56.dp), enabled = enabled, shape = shape,
            contentPadding = padding, interactionSource = source, content = content,
        )
    }
}

/** Главная: все треки Telegram и устройства, плейлисты, быстрые действия и полный список. */
@Composable
private fun MusicHome(contentPadding: PaddingValues) {
    var creating by remember { mutableStateOf(false) }
    MusicDrillDeep(
        target = MusicUi.homePlaylist,
        depth = { playlist -> if (playlist != null) 1 else 0 },
    ) { playlist ->
        if (playlist != null) {
            PlaylistDetail(playlist, contentPadding, onBack = { MusicUi.homePlaylist = null })
        } else {
            HomeRoot(contentPadding, onNewPlaylist = { creating = true })
        }
    }
    if (creating) {
        PlaylistNameDialog(
            title = "Новый плейлист", initial = "", confirm = "Создать",
            onConfirm = {
                creating = false
                MusicUi.query = ""
                MusicUi.homePlaylist = PlaylistStore.create(it)
            },
            onDismiss = { creating = false },
        )
    }
}

@Composable
private fun HomeRoot(contentPadding: PaddingValues, onNewPlaylist: () -> Unit) {
    val library by MusicPlayer.library.collectAsState()
    val current by MusicPlayer.current.collectAsState()
    val playing by MusicPlayer.playing.collectAsState()
    val loading by MusicPlayer.loading.collectAsState()
    val listLoading by MusicPlayer.listLoading.collectAsState()
    val busy by MusicPlayer.busy.collectAsState()
    val playlists by PlaylistStore.playlists.collectAsState()
    val favorites by MusicPlayer.favorites.collectAsState()
    var menu by remember { mutableStateOf<MusicTrack?>(null) }
    val query = MusicUi.query
    val showHeader = query.isBlank()
    val visible = remember(library, query) { library.filter { it.matches(query) } }

    val listState = rememberLazyListState()
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize().motionBlurVertical(),
        contentPadding = PaddingValues(
            start = 12.dp, end = 12.dp,
            top = contentPadding.calculateTopPadding() + 4.dp,
            bottom = contentPadding.calculateBottomPadding() + 16.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        if (showHeader) {
            item("hero") {
                MusicHero(
                    current = current, playing = playing, loading = loading, total = library.size,
                    onToggle = {
                        when {
                            current != null -> MusicPlayer.toggle()
                            visible.isNotEmpty() -> MusicPlayer.playFrom(visible, visible.random().id)
                            else -> Unit
                        }
                    },
                    modifier = Modifier.padding(top = 4.dp, bottom = 4.dp).animateItem(),
                )
            }
            item("playlists-header") { MusicSectionHeader(tr("Плейлисты"), modifier = Modifier.animateItem()) }
            item("playlists") {
                HomePlaylistGrid(
                    playlists = playlists, library = library, favorites = favorites,
                    onOpen = { MusicUi.query = ""; MusicUi.homePlaylist = it },
                    onNew = onNewPlaylist,
                    modifier = Modifier.animateItem(),
                )
            }
        }
        item("actions") {
            Row(
                Modifier.fillMaxWidth().padding(vertical = 6.dp).animateItem(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MusicActionButton(
                    text = tr("Случайный"), icon = Icons.Filled.Shuffle,
                    enabled = visible.size > 1,
                    onClick = { MusicPlayer.playFrom(visible, visible.filter { it.id != current?.id }.random().id) },
                    modifier = Modifier.weight(1f),
                )
                MusicActionButton(
                    text = tr("Из Telegram"), icon = Icons.Filled.Refresh, tonal = true,
                    enabled = !listLoading,
                    onClick = MusicPlayer::reloadTelegram,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        if (listLoading || busy) {
            item("loading") {
                Box(Modifier.fillMaxWidth().padding(12.dp).animateItem(), contentAlignment = Alignment.Center) {
                    LoadingIndicator(Modifier.size(48.dp))
                }
            }
        }
        if (visible.isEmpty()) {
            if (!listLoading) {
                item("empty") {
                    Box(Modifier.animateItem()) {
                        MusicEmptyState(
                            tr(if (library.isEmpty()) "Пока нет музыки" else "Ничего не найдено"),
                            Icons.Filled.MusicNote,
                        )
                    }
                }
            }
        } else {
            item("header") { MusicSectionHeader(tr("Треки"), visible.size, Modifier.animateItem()) }
            itemsIndexed(visible, key = { _, t -> "t:" + t.id }, contentType = { _, _ -> "track" }) { i, t ->
                MusicTrackCard(
                    track = t,
                    shape = segmentShape(i, visible.size),
                    active = current?.id == t.id,
                    playing = playing,
                    onClick = { MusicPlayer.playFrom(visible, t.id) },
                    onMore = { menu = t },
                    modifier = Modifier.lazyItemAppear(listState, "t:" + t.id).animateItem(),
                )
            }
        }
    }

    menu?.let { TrackMenuSheet(it, playlistId = null, onDismiss = { menu = null }) }
}
