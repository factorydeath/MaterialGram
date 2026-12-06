package app.materialgram.feature.settings.appearance

import app.materialgram.core.i18n.tr
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import app.materialgram.core.ui.component.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import app.materialgram.core.ui.component.OutlinedButton
import app.materialgram.core.i18n.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import app.materialgram.core.settings.SettingsRepository
import app.materialgram.core.ui.component.BannerPalettes
import app.materialgram.core.ui.component.BannerPatternNames
import app.materialgram.core.ui.component.BannerShapeNames
import app.materialgram.core.ui.component.CustomBannerImage
import app.materialgram.core.ui.component.ProfileBanner
import app.materialgram.core.ui.component.deleteCustomBanner
import app.materialgram.core.ui.component.saveCustomBanner
import app.materialgram.feature.badge.data.MaterialGramBanner
import app.materialgram.feature.settings.component.SectionLabel
import app.materialgram.feature.settings.component.SettingGroup
import app.materialgram.feature.settings.component.SwitchRow
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.VerifiedUser
import app.materialgram.feature.settings.component.SettingsPageColumn
import kotlinx.coroutines.launch

private data class BannerPreset(val name: String, val banner: MaterialGramBanner)

private val Presets = listOf(
    BannerPreset("Закат", MaterialGramBanner(palette = 1, pattern = 4, shape = 0)),
    BannerPreset("Неон", MaterialGramBanner(palette = 4, pattern = 1, shape = 3)),
    BannerPreset("Изумруд", MaterialGramBanner(palette = 2, pattern = 3, shape = 0)),
    BannerPreset("Космос", MaterialGramBanner(palette = 14, pattern = 1, shape = 3)),
    BannerPreset("Огонь", MaterialGramBanner(palette = 11, pattern = 2, shape = 1)),
    BannerPreset("Золото", MaterialGramBanner(palette = 3, pattern = 5, shape = 0)),
    BannerPreset("Киберпанк", MaterialGramBanner(palette = 8, pattern = 1, shape = 2)),
    BannerPreset("Минимализм", MaterialGramBanner(palette = 9, pattern = 0, shape = 0)),
)

/** Редактор баннера профиля. Баннер увидят только пользователи MaterialGram. */
@Composable
fun BannerScreen(settings: SettingsRepository, contentPadding: PaddingValues) {
    val saved by settings.banner.collectAsState()
    val badge by settings.badge.collectAsState()
    val customVersion by settings.customBanner.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var draft by remember { mutableStateOf(saved ?: MaterialGramBanner()) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            if (saveCustomBanner(context, uri)) {
                settings.setCustomBanner(System.currentTimeMillis())
            } else {
                Toast.makeText(context, tr("Не удалось загрузить картинку"), Toast.LENGTH_SHORT).show()
            }
        }
    }

    val badgeStyle by settings.badgeStyle.collectAsState()

    SettingsPageColumn(contentPadding) {
        SettingGroup {
            item {
                SwitchRow(
                    "Значок MaterialGram",
                    badge,
                    { v -> settings.setBadge(v) },
                    subtitle = "Добавляет невидимую метку к фамилии: другие пользователи MaterialGram увидят значок у вашего имени",
                    icon = Icons.Filled.VerifiedUser,
                )
            }
        }
        SectionLabel("Значок рядом с именем")
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            repeat(app.materialgram.feature.badge.ui.BadgeStyleNames.size) { style ->
                androidx.compose.foundation.layout.Column(
                    horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .then(
                            if (badgeStyle == style) Modifier.border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(16.dp))
                            else Modifier,
                        )
                        .clickable { settings.setBadgeStyle(style) }
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                ) {
                    app.materialgram.feature.badge.ui.BadgeStylePreview(style, Modifier.size(40.dp))
                    Text(
                        app.materialgram.feature.badge.ui.BadgeStyleNames[style],
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
            }
        }
        Text(
            "Другие пользователи MaterialGram увидят этот значок рядом с вашим именем. Для остальных приложений он невидим.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
        )

        if (customVersion > 0L) {
            CustomBannerImage(customVersion, Modifier.fillMaxWidth().height(140.dp))
        } else {
            ProfileBanner(draft, Modifier.fillMaxWidth().height(140.dp))
        }

        SectionLabel("Своя картинка")
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                modifier = Modifier.weight(1f),
            ) { Text(if (customVersion > 0L) "Заменить" else "Выбрать картинку", maxLines = 1) }
            if (customVersion > 0L) {
                OutlinedButton(
                    onClick = {
                        deleteCustomBanner(context)
                        settings.setCustomBanner(0L)
                    },
                    modifier = Modifier.weight(1f),
                ) { Text("К шаблонам", maxLines = 1) }
            }
        }
        Text(
            tr("Картинка хранится только на этом устройстве, видна только вам и заменяет шаблон в вашем профиле. ") +
                    tr("Другим пользователям MaterialGram по-прежнему виден выбранный ниже шаблон."),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
        )

        SectionLabel("Быстрые шаблоны")
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Presets.forEach { preset ->
                FilterChip(
                    selected = draft == preset.banner,
                    onClick = { draft = preset.banner },
                    label = { Text(preset.name) },
                )
            }
        }

        SectionLabel("Цвет")
        BannerPalettes.withIndex().chunked(8).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                row.forEach { (index, colors) ->
                    val selected = draft.palette == index
                    androidx.compose.foundation.layout.Box(
                        Modifier
                            .weight(1f)
                            .aspectRatio(1f)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(colors.first, colors.second)))
                            .then(if (selected) Modifier.border(3.dp, MaterialTheme.colorScheme.primary, CircleShape) else Modifier)
                            .clickable { draft = draft.copy(palette = index) },
                    )
                }
                repeat(8 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }

        SectionLabel("Узор")
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BannerPatternNames.forEachIndexed { index, name ->
                FilterChip(
                    selected = draft.pattern == index,
                    onClick = { draft = draft.copy(pattern = index) },
                    label = { Text(name) },
                )
            }
        }

        SectionLabel("Градиент")
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BannerShapeNames.forEachIndexed { index, name ->
                FilterChip(
                    selected = draft.shape == index,
                    onClick = { draft = draft.copy(shape = index) },
                    label = { Text(name) },
                )
            }
        }

        Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (saved != null) {
                OutlinedButton(
                    onClick = { settings.setBanner(null) },
                    modifier = Modifier.weight(1f),
                ) { Text("Убрать", maxLines = 1) }
            }
            Button(
                onClick = {
                    settings.setBanner(draft)
                    Toast.makeText(context, tr("Баннер сохранён"), Toast.LENGTH_SHORT).show()
                },
                modifier = Modifier.weight(1f),
            ) { Text("Применить", maxLines = 1) }
        }

        Text(
            buildString {
                append(tr("Шаблон записывается невидимыми символами в фамилию "))
                append(tr("и виден только в MaterialGram: для остальных приложений имя выглядит как обычно. "))
                append(tr("Если скрыть фамилию в настройках приватности, шаблон тоже станет невидим."))
                if (!badge) append(tr("\n\nСейчас значок MaterialGram выключен, поэтому баннер не публикуется. Включите значок в разделе «Режим призрака и шпион»."))
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
        )
    }
}