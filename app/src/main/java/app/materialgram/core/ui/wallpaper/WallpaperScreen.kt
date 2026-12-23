package app.materialgram.core.ui.wallpaper

import app.materialgram.core.i18n.tr
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Add
import app.materialgram.core.ui.component.dialogFadeIn
import app.materialgram.core.ui.component.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import app.materialgram.core.ui.component.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.rememberSliderState
import androidx.compose.material3.Surface
import app.materialgram.core.i18n.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.launch

/** Полноэкранный выбор обоев поверх текущего экрана (диалог), навигация не нужна. */
@Composable
fun WallpaperDialog(onDismiss: () -> Unit) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(Modifier.fillMaxSize().dialogFadeIn(), color = MaterialTheme.colorScheme.background) {
            WallpaperScreen(onBack = onDismiss)
        }
    }
}

@Composable
fun WallpaperScreen(onBack: () -> Unit) {
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = tr("Назад")) }
            Text("Обои", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
            WallpaperContent()
            Spacer(Modifier.height(24.dp))
        }
    }
}

/** Содержимое выбора обоев без собственной прокрутки и шапки: встраивается в «Настройки → Внешний вид». */
@Composable
fun WallpaperContent() {
    val context = LocalContext.current
    val store = remember { WallpaperStore.get(context) }
    var target by rememberSaveable { mutableStateOf(WallpaperScope.Chat) }
    val config by store.config(target).collectAsState()
    val adapt by store.adaptAccent.collectAsState()
    val scope = rememberCoroutineScope()
    var tab by rememberSaveable(target) {
        mutableIntStateOf(if (config.kind == WallpaperKind.Pattern) 1 else if (config.kind == WallpaperKind.Photo) 2 else if (config.presetId == CustomPresetId) 3 else 0)
    }
    val edit: ((WallpaperConfig) -> WallpaperConfig) -> Unit = { store.update(target, it) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch {
            runCatching { store.setPhoto(uri, target) }
                .onFailure { Toast.makeText(context, tr("Не удалось загрузить фото"), Toast.LENGTH_SHORT).show() }
        }
    }

    Column(Modifier.fillMaxWidth()) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = target == WallpaperScope.Chat, onClick = { target = WallpaperScope.Chat }, label = { Text("Обои чата") })
            FilterChip(selected = target == WallpaperScope.App, onClick = { target = WallpaperScope.App }, label = { Text("Обои приложения") })
        }
        Spacer(Modifier.height(12.dp))
        Preview(config, target)
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Цвета", "Узоры", "Фото", "Свой").forEachIndexed { i, title ->
                FilterChip(selected = tab == i, onClick = { tab = i }, label = { Text(title) })
            }
        }
        Spacer(Modifier.height(14.dp))
        when (tab) {
            0 -> PresetsTab(config, edit)
            1 -> PatternsTab(config, edit)
            3 -> CustomTab(config, edit)
            else -> PhotoTab(config, edit, onRemove = { store.removePhoto(target) }, onPick = {
                picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            })
        }
        if (config.kind != WallpaperKind.None) {
            Spacer(Modifier.height(12.dp))
            Text("Цвет и свет", style = MaterialTheme.typography.titleSmall)
            LabeledSlider("Насыщенность", config.saturation, 0f..2f) { v -> edit { it.copy(saturation = v) } }
            LabeledSlider("Яркость", config.brightness, 0.3f..1.7f) { v -> edit { it.copy(brightness = v) } }
        }
        Spacer(Modifier.height(16.dp))
        Row(
            Modifier.fillMaxWidth().clickable { store.setAdaptAccent(!adapt) }.padding(vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text("Цвета интерфейса под обои", style = MaterialTheme.typography.bodyLarge)
                Text(
                    "Акцент приложения берётся из преобладающего оттенка обоев",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(checked = adapt, onCheckedChange = { store.setAdaptAccent(it) })
        }
        if (config.kind != WallpaperKind.None) {
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { edit { it.copy(saturation = 1f, brightness = 1f) } },
                    enabled = config.saturation != 1f || config.brightness != 1f,
                    modifier = Modifier.weight(1f),
                ) { Text("Сбросить цвет", maxLines = 1) }
                OutlinedButton(
                    onClick = { edit { it.copy(kind = WallpaperKind.None) } },
                    modifier = Modifier.weight(1f),
                ) { Text("Убрать обои", maxLines = 1) }
            }
        }
    }
}

@Composable
private fun Preview(config: WallpaperConfig, target: WallpaperScope) {
    val shape = RoundedCornerShape(20.dp)
    Box(Modifier.fillMaxWidth().height(200.dp).clip(shape).background(MaterialTheme.colorScheme.surfaceVariant)) {
        WallpaperBackground(config, Modifier.fillMaxSize(), patternScale = 0.8f, scope = target)
        Column(Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.Bottom) {
            Bubble("Привет! Как тебе такие обои?", mine = false)
            Spacer(Modifier.height(6.dp))
            Bubble("Выглядит отлично", mine = true)
        }
    }
}

@Composable
private fun Bubble(text: String, mine: Boolean) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = if (mine) Arrangement.End else Arrangement.Start) {
        Text(
            text,
            color = Color.White,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier
                .clip(RoundedCornerShape(16.dp))
                .background(if (mine) MaterialTheme.colorScheme.primary.copy(alpha = 0.9f) else Color(0xFF3A3A40))
                .padding(horizontal = 12.dp, vertical = 8.dp),
        )
    }
}

@Composable
private fun PresetsTab(config: WallpaperConfig, edit: ((WallpaperConfig) -> WallpaperConfig) -> Unit) {
    val tiles = WallpaperPresets
    tiles.chunked(4).forEach { row ->
        Row(Modifier.fillMaxWidth().padding(bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            row.forEach { p ->
                val selected = config.kind == WallpaperKind.Preset && config.presetId == p.id
                Tile(
                    selected = selected,
                    title = p.title,
                    modifier = Modifier.weight(1f),
                    onClick = { edit { it.copy(kind = WallpaperKind.Preset, presetId = p.id) } },
                ) {
                    WallpaperBackground(
                        WallpaperConfig(kind = WallpaperKind.Preset, presetId = p.id),
                        Modifier.fillMaxSize(),
                    )
                }
            }
            repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
        }
    }
}

@Composable
private fun PatternsTab(config: WallpaperConfig, edit: ((WallpaperConfig) -> WallpaperConfig) -> Unit) {
    Text("Подложка", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Spacer(Modifier.height(8.dp))
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        (listOf(config.resolveCustomPreset()) + WallpaperPresets).forEach { p ->
            val selected = config.presetId == p.id
            Box(
                Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(if (p.colors.size == 1) listOf(p.colors[0], p.colors[0]) else p.colors))
                    .border(
                        BorderStroke(if (selected) 3.dp else 1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
                        CircleShape,
                    )
                    .clickable { edit { it.copy(kind = WallpaperKind.Pattern, presetId = p.id) } },
            )
        }
    }
    Spacer(Modifier.height(14.dp))
    WallpaperPattern.entries.chunked(3).forEach { row ->
        Row(Modifier.fillMaxWidth().padding(bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            row.forEach { pattern ->
                val selected = config.kind == WallpaperKind.Pattern && config.pattern == pattern
                Tile(
                    selected = selected,
                    title = pattern.title,
                    modifier = Modifier.weight(1f),
                    onClick = { edit { it.copy(kind = WallpaperKind.Pattern, pattern = pattern) } },
                ) {
                    WallpaperBackground(
                        WallpaperConfig(
                            kind = WallpaperKind.Pattern,
                            presetId = config.presetId,
                            pattern = pattern,
                            patternIntensity = config.patternIntensity.coerceAtLeast(0.14f),
                            customColors = config.customColors,
                            gradientType = config.gradientType,
                            gradientAngle = config.gradientAngle,
                        ),
                        Modifier.fillMaxSize(),
                        patternScale = 0.6f,
                    )
                }
            }
            repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
        }
    }
    LabeledSlider("Яркость узора", config.patternIntensity, 0.04f..0.4f) { v -> edit { it.copy(patternIntensity = v) } }
}

@Composable
private fun PhotoTab(
    config: WallpaperConfig,
    edit: ((WallpaperConfig) -> WallpaperConfig) -> Unit,
    onPick: () -> Unit,
    onRemove: () -> Unit,
) {
    val hasPhoto = config.photoStamp != 0L
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (hasPhoto && config.kind != WallpaperKind.Photo) {
            // Фото уже сохранено, но выбран другой тип обоев: вернуть его одной кнопкой.
            Button(
                onClick = { edit { it.copy(kind = WallpaperKind.Photo) } },
                modifier = Modifier.weight(1f),
            ) { Text("Включить фото", maxLines = 1) }
            OutlinedButton(onClick = onPick, modifier = Modifier.weight(1f)) { Text("Другое фото", maxLines = 1) }
        } else {
            Button(onClick = onPick, modifier = Modifier.weight(1f)) {
                Text(if (hasPhoto) "Выбрать другое фото" else "Выбрать фото из галереи", maxLines = 1)
            }
        }
    }
    if (hasPhoto) {
        Spacer(Modifier.height(8.dp))
        LabeledSlider("Затемнение", config.photoDim, 0f..0.8f) { v -> edit { it.copy(photoDim = v) } }
        LabeledSlider("Размытие", config.photoBlur, 0f..24f) { v -> edit { it.copy(photoBlur = v) } }
        LabeledSlider("Масштаб", config.photoScale, 1f..3f) { v -> edit { it.copy(photoScale = v) } }
        // Сдвиг ограничен запасом, который даёт масштаб: за край фото не уезжает.
        val reserve = ((config.photoScale - 1f) / 2f).coerceAtLeast(0f)
        if (reserve > 0.001f) {
            LabeledSlider("Сдвиг по горизонтали", config.photoOffsetX.coerceIn(-reserve, reserve), -reserve..reserve) { v ->
                edit { it.copy(photoOffsetX = v) }
            }
            LabeledSlider("Сдвиг по вертикали", config.photoOffsetY.coerceIn(-reserve, reserve), -reserve..reserve) { v ->
                edit { it.copy(photoOffsetY = v) }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = { edit { it.copy(photoScale = 1f, photoOffsetX = 0f, photoOffsetY = 0f) } },
                modifier = Modifier.weight(1f),
            ) { Text("Сбросить кадр", maxLines = 1) }
            OutlinedButton(onClick = onRemove, modifier = Modifier.weight(1f)) { Text("Удалить фото", maxLines = 1) }
        }
    } else {
        Spacer(Modifier.height(8.dp))
        Text(
            "Фото сохраняется внутри приложения и подгоняется под экран.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun LabeledSlider(label: String, value: Float, range: ClosedFloatingPointRange<Float>, onChange: (Float) -> Unit) {
    Column(Modifier.padding(top = 4.dp)) {
        Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        val coerced = value.coerceIn(range.start, range.endInclusive)
        val state = rememberSliderState(value = coerced, trackRange = range)
        state.value = coerced
        Slider(state = state, onValueChange = onChange)
    }
}

@Composable
private fun Tile(
    selected: Boolean,
    title: String,
    modifier: Modifier,
    onClick: () -> Unit,
    content: @Composable () -> Unit,
) {
    val shape = RoundedCornerShape(14.dp)
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(0.75f)
                .clip(shape)
                .border(
                    BorderStroke(if (selected) 3.dp else 1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
                    shape,
                )
                .clickable(onClick = onClick),
        ) {
            content()
            if (selected) {
                Box(
                    Modifier.align(Alignment.Center).size(28.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center,
                ) { Icon(Icons.Filled.Check, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(18.dp)) }
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(title, style = MaterialTheme.typography.labelSmall, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal, maxLines = 1)
    }
}

/** Готовая строка для экрана настроек: тап открывает выбор обоев. Вставить одной строкой `WallpaperSettingsRow()`. */
@Composable
fun WallpaperSettingsRow(modifier: Modifier = Modifier) {
    var open by remember { mutableStateOf(false) }
    Column(
        modifier.fillMaxWidth().clickable { open = true }.padding(horizontal = 16.dp, vertical = 14.dp),
    ) {
        Text("Обои", style = MaterialTheme.typography.bodyLarge)
        Text(
            "Цвета, узоры и своё фото для приложения и чата",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    if (open) WallpaperDialog(onDismiss = { open = false })
}

private fun WallpaperConfig.resolveCustomPreset(): WallpaperPreset =
    WallpaperPreset(CustomPresetId, "Свой", customColors.map { Color(it) }.ifEmpty { listOf(Color.Black) })

/** Редактор своего фона: до 5 цветовых точек (HSV-ползунки), тип градиента и угол. */
@Composable
private fun CustomTab(config: WallpaperConfig, edit: ((WallpaperConfig) -> WallpaperConfig) -> Unit) {
    var selected by remember { mutableIntStateOf(0) }
    val colors = config.customColors
    val index = selected.coerceIn(0, colors.lastIndex)
    // Любая правка включает «свой» фон; узор, если он выбран, остаётся.
    fun apply(transform: (WallpaperConfig) -> WallpaperConfig) = edit {
        transform(it).copy(
            kind = if (it.kind == WallpaperKind.Pattern) WallpaperKind.Pattern else WallpaperKind.Preset,
            presetId = CustomPresetId,
        )
    }

    Text("Цвета (до 5)", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Spacer(Modifier.height(8.dp))
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        colors.forEachIndexed { i, c ->
            Box(
                Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(Color(c))
                    .border(
                        BorderStroke(if (i == index) 3.dp else 1.dp, if (i == index) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
                        CircleShape,
                    )
                    .clickable { selected = i },
            )
        }
        if (colors.size < 5) {
            Box(
                Modifier.size(44.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant).clickable {
                    apply { it.copy(customColors = it.customColors + it.customColors.last()) }
                    selected = colors.size
                },
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.Filled.Add, contentDescription = tr("Добавить цвет"), modifier = Modifier.size(20.dp)) }
        }
        if (colors.size > 1) {
            Box(
                Modifier.size(44.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant).clickable {
                    apply { it.copy(customColors = it.customColors.filterIndexed { i, _ -> i != index }) }
                    selected = 0
                },
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.Filled.Close, contentDescription = tr("Удалить цвет"), modifier = Modifier.size(20.dp)) }
        }
    }

    val hsv = remember(colors[index]) {
        FloatArray(3).also { android.graphics.Color.colorToHSV(colors[index], it) }
    }
    fun setHsv(h: Float = hsv[0], sat: Float = hsv[1], v: Float = hsv[2]) {
        val argb = android.graphics.Color.HSVToColor(floatArrayOf(h.coerceIn(0f, 360f), sat.coerceIn(0f, 1f), v.coerceIn(0f, 1f)))
        apply { it.copy(customColors = it.customColors.toMutableList().also { l -> l[index] = argb }) }
    }
    LabeledSlider("Оттенок", hsv[0], 0f..360f) { setHsv(h = it) }
    LabeledSlider("Насыщенность", hsv[1], 0f..1f) { setHsv(sat = it) }
    LabeledSlider("Яркость", hsv[2], 0f..1f) { setHsv(v = it) }

    if (colors.size > 1) {
        Spacer(Modifier.height(8.dp))
        Text("Градиент", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GradientType.entries.forEach { t ->
                FilterChip(selected = config.gradientType == t, onClick = { apply { it.copy(gradientType = t) } }, label = { Text(t.title) })
            }
        }
        if (config.gradientType != GradientType.Radial) {
            LabeledSlider("Угол", config.gradientAngle, 0f..360f) { v -> apply { it.copy(gradientAngle = v) } }
        }
    }
}