package app.materialgram.feature.chat.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed as gridItemsIndexed
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.materialgram.core.i18n.Text
import app.materialgram.core.ui.DeviceTier
import app.materialgram.core.ui.rememberDeviceTier
import app.materialgram.feature.chat.data.StickerItem
import kotlinx.coroutines.delay

/** Вкладки нижней панели чата. */
enum class PickerTab(val title: String) { Emoji("Эмодзи"), Stickers("Стикеры"), Gif("GIF") }

/** Переключатель вкладок панели эмодзи / стикеров / GIF. */
@Composable
fun PickerTabs(selected: PickerTab, onSelect: (PickerTab) -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        PickerTab.entries.forEach { tab ->
            Surface(
                onClick = { onSelect(tab) },
                shape = CircleShape,
                color = pickerChipColor(tab == selected),
            ) {
                Text(
                    tab.title,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }
}

/** Категории: значок вкладки и список эмодзи через пробел. */
private val EmojiCategories: List<Pair<String, List<String>>> = listOf(
    "😀" to ("😀 😃 😄 😁 😆 😅 🤣 😂 🙂 🙃 😉 😊 😇 🥰 😍 🤩 😘 😗 😚 😙 😋 😛 😜 🤪 😝 🤑 🤗 🤭 🤫 🤔 🤐 🤨 😐 😑 😶 😏 😒 🙄 😬 🤥 😌 😔 😪 🤤 😴 😷 🤒 🤕 🤢 🤮 🤧 🥵 🥶 🥴 😵 🤯 🤠 🥳 😎 🤓 🧐 😕 😟 🙁 ☹️ 😮 😯 😲 😳 🥺 😦 😧 😨 😰 😥 😢 😭 😱 😖 😣 😞 😓 😩 😫 🥱 😤 😡 😠 🤬 😈 👿 💀 💩 🤡 👻 👽 🤖").split(" "),
    "👍" to ("👍 👎 👌 ✌️ 🤞 🤟 🤘 🤙 👈 👉 👆 👇 ☝️ ✋ 🤚 🖐 🖖 👋 🤝 🙏 ✍️ 💪 👏 🙌 👐 🤲 🤜 🤛 ✊ 👊 💅 🤳 👀 👁 👂 👃 👄 🦷 👅 🧠").split(" "),
    "❤️" to ("❤️ 🧡 💛 💚 💙 💜 🖤 🤍 🤎 💔 ❣️ 💕 💞 💓 💗 💖 💘 💝 💟 ✨ ⭐ 🌟 💫 🔥 💥 💢 💦 💤 🎉 🎊 🎈 🎁 🏆 🥇 💯 ✅ ❌ ⚡ ☀️ 🌙 🌈 ☁️ ❄️").split(" "),
    "🐶" to ("🐶 🐱 🐭 🐹 🐰 🦊 🐻 🐼 🐨 🐯 🦁 🐮 🐷 🐸 🐵 🙈 🙉 🙊 🐔 🐧 🐦 🐤 🦆 🦅 🦉 🦇 🐺 🐗 🐴 🦄 🐝 🐛 🦋 🐌 🐞 🐜 🐢 🐍 🦎 🐙 🦑 🦀 🐠 🐟 🐬 🐳 🐋 🦈 🐊 🐘 🦒 🐑 🐐 🐕 🐈 🌵 🌲 🌳 🌴 🌸 🌹 🌻 🍀").split(" "),
    "🍕" to ("🍏 🍎 🍐 🍊 🍋 🍌 🍉 🍇 🍓 🍒 🍑 🥭 🍍 🥥 🥝 🍅 🥑 🥦 🥕 🌽 🌶 🥔 🍞 🧀 🥚 🍳 🥞 🥓 🍔 🍟 🍕 🌭 🥪 🌮 🌯 🍝 🍜 🍲 🍣 🍱 🍤 🍙 🍚 🍦 🍩 🍪 🎂 🍰 🍫 🍬 🍭 🍿 ☕ 🍵 🍺 🍻 🥂 🍷 🥃 🍸 🍹").split(" "),
    "⚽" to ("⚽ 🏀 🏈 ⚾ 🎾 🏐 🏉 🎱 🏓 🏸 🥊 🥋 🎯 ⛳ 🎣 🎮 🎲 🧩 🎭 🎨 🎬 🎤 🎧 🎸 🎹 🥁 🎺 🎻 📷 📱 💻 ⌚ 💡 🔋 🔑 🔒 💰 💎 🚗 🚕 🚌 🚓 🚑 🚒 ✈️ 🚀 🚁 🚲 🏍 ⛵ 🏠 🏝 🗽 🗼 🌍").split(" "),
)

/** Сетка эмодзи с категориями и наборами премиум-эмодзи; выбранный эмодзи уходит в [onPick] или [onPickCustom]. */
@Composable
fun EmojiTab(
    onPick: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ChatViewModel? = null,
    onPickCustom: ((StickerItem) -> Unit)? = null,
) {
    var category by remember { mutableIntStateOf(0) }
    var previous by remember { mutableIntStateOf(0) }
    val customSets by (viewModel?.customEmojiSets ?: kotlinx.coroutines.flow.MutableStateFlow(emptyList())).collectAsState()
    LaunchedEffect(viewModel) { viewModel?.loadCustomEmojiSets() }
    val stdCount = EmojiCategories.size
    val totalCount = stdCount + customSets.size
    val safeCat = category.coerceIn(0, (totalCount - 1).coerceAtLeast(0))
    val isCustom = safeCat >= stdCount
    // Вся сетка выезжает из-за края экрана одним целым: справа при открытии и при переходе вперёд, слева при переходе назад.
    val slide = remember(safeCat) { Animatable(1f) }
    val dir = if (safeCat >= previous) 1f else -1f
    LaunchedEffect(safeCat) {
        slide.snapTo(1f)
        slide.animateTo(0f, spring(dampingRatio = 0.85f, stiffness = 260f))
    }
    val screenWidthDp = LocalConfiguration.current.screenWidthDp
    val tier = rememberDeviceTier()
    Column(modifier.fillMaxWidth()) {
        LazyRow(
            Modifier.fillMaxWidth().padding(vertical = 4.dp),
            contentPadding = PaddingValues(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            itemsIndexed(EmojiCategories, key = { index, _ -> index }, contentType = { _, _ -> "emoji-category" }) { index, (icon, _) ->
                Surface(
                    onClick = { previous = safeCat; category = index },
                    shape = CircleShape,
                    color = pickerChipColor(index == safeCat),
                ) {
                    Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                        Text(icon, fontSize = 20.sp)
                    }
                }
            }
            itemsIndexed(customSets, key = { _, s -> "ce_${s.id}" }, contentType = { _, _ -> "emoji-set" }) { idx, set ->
                val tabIndex = stdCount + idx
                val cover = set.stickers.firstOrNull()
                Surface(
                    onClick = { previous = safeCat; category = tabIndex },
                    shape = CircleShape,
                    color = pickerChipColor(tabIndex == safeCat),
                ) {
                    Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                        if (cover != null && cover.customEmojiId != 0L && viewModel != null) {
                            Box(Modifier.size(26.dp)) {
                                CustomEmojiView(cover.customEmojiId, viewModel, false, false, 20.sp)
                            }
                        } else {
                            Text(set.title.take(1), fontSize = 18.sp)
                        }
                    }
                }
            }
        }
        LazyVerticalGrid(
            columns = GridCells.Adaptive(44.dp),
            modifier = Modifier.fillMaxWidth().weight(1f).graphicsLayer {
                translationX = slide.value * dir * screenWidthDp.dp.toPx()
            },
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
        ) {
            if (!isCustom) {
                val items = EmojiCategories[safeCat].second
                gridItemsIndexed(items, key = { _, e -> "$safeCat$e" }, contentType = { _, _ -> "emoji" }) { _, emoji ->
                    Box(
                        Modifier.size(44.dp).clip(CircleShape).clickable { onPick(emoji) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(emoji, fontSize = 26.sp)
                    }
                }
            } else if (viewModel != null) {
                val stickers = customSets[safeCat - stdCount].stickers
                gridItemsIndexed(stickers, key = { idx, s -> "ce_${s.customEmojiId}_${s.fileId}_$idx" }, contentType = { _, _ -> "emoji-sticker" }) { _, st ->
                    Box(
                        Modifier.size(44.dp).clip(CircleShape).clickable {
                            if (st.customEmojiId != 0L && onPickCustom != null) onPickCustom(st)
                            else if (st.emoji.isNotEmpty()) onPick(st.emoji)
                        },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (st.customEmojiId != 0L) {
                            Box(Modifier.size(30.dp)) {
                                CustomEmojiView(
                                    id = st.customEmojiId,
                                    viewModel = viewModel,
                                    animated = viewModel.animateEmoji && tier != DeviceTier.Low,
                                    allowVideo = tier == DeviceTier.High,
                                    fallbackSize = 24.sp,
                                )
                            }
                        } else {
                            Text(st.emoji, fontSize = 26.sp)
                        }
                    }
                }
            }
        }
    }
}