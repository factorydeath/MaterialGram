package app.materialgram.feature.settings.player

import androidx.core.net.toUri

import android.annotation.SuppressLint

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.drawable.Icon
import android.media.MediaMetadata
import android.media.MediaMetadataRetriever
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.os.SystemClock
import app.materialgram.MainActivity
import app.materialgram.R
import app.materialgram.core.i18n.tr
import app.materialgram.core.logging.AppLog
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs

/**
 * Медиауведомление и [MediaSession] плеера: шторка, экран блокировки, Bluetooth/наушники, системные
 * медиакнопки. Уведомление не постится напрямую — его забирает [MusicPlaybackService] и показывает
 * через `startForeground`, поэтому воспроизведение и управление живут, пока приложение в фоне.
 */
@SuppressLint("StaticFieldLeak")
object MusicNotification {
    internal const val CHANNEL = "materialgram_music"
    internal const val NOTIFY_ID = 7411

    // Всегда applicationContext: объект живёт весь процесс, утечки Activity здесь нет.
    private lateinit var ctx: Context
    private var session: MediaSession? = null
    private var jobScope: CoroutineScope? = null

    // Для обнаружения перемотки: ожидаемая позиция по последнему состоянию.
    private var baseMs = 0L
    private var baseAt = 0L
    private var baseSpeed = 1f
    private var basePlaying = false

    private var coverBitmap: Bitmap? = null

    private val _cover = MutableStateFlow<Bitmap?>(null)

    /** Обложка текущего трека (для виджета плеера); null — нет трека или обложки. */
    val cover: StateFlow<Bitmap?> = _cover.asStateFlow()

    private val _notification = MutableStateFlow<Notification?>(null)

    /** Готовое уведомление текущего состояния; null — трека нет, сервис должен остановиться. */
    internal val notification: StateFlow<Notification?> = _notification.asStateFlow()

    private data class Snap(val track: MusicTrack?, val cover: String?, val playing: Boolean, val loading: Boolean, val duration: Int)

    @OptIn(ExperimentalCoroutinesApi::class)
    fun init(context: Context) {
        if (session != null && jobScope != null) return
        ctx = context.applicationContext
        val nm = ctx.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL, tr("Музыка"), NotificationManager.IMPORTANCE_LOW).apply { setShowBadge(false) },
        )

        val s = session ?: MediaSession(ctx, "MaterialGramMusic").apply {
            setFlags(MediaSession.FLAG_HANDLES_MEDIA_BUTTONS or MediaSession.FLAG_HANDLES_TRANSPORT_CONTROLS)
            setCallback(object : MediaSession.Callback() {
                override fun onPlay() { if (!MusicPlayer.playing.value) MusicPlayer.toggle() }
                override fun onPause() { if (MusicPlayer.playing.value) MusicPlayer.toggle() }
                override fun onSkipToNext() = MusicPlayer.next()
                override fun onSkipToPrevious() = MusicPlayer.prev()
                override fun onSeekTo(pos: Long) {
                    val d = MusicPlayer.duration.value
                    if (d > 0) MusicPlayer.seekTo(pos.toFloat() / d)
                }
                override fun onStop() = MusicPlayer.stop()
            })
        }
        session = s

        jobScope?.cancel()
        AppLog.section("MusicNotification", "init")
        val sc = CoroutineScope(
            SupervisorJob() + Dispatchers.Main.immediate +
                CoroutineExceptionHandler { _, e -> AppLog.e("MusicNotification", "notification coroutine failed", e) },
        )
        jobScope = sc

        // Обложка трека Telegram: путь к файлу появляется, когда он скачан.
        val trackWithCover = MusicPlayer.current.flatMapLatest { t ->
            val flow = t?.coverFileId?.let { MusicPlayer.fileState(it) }
            if (flow == null) flowOf(t to null as String?) else flow.map { t to it.path }
        }.distinctUntilChanged()

        sc.launch {
            combine(trackWithCover, MusicPlayer.playing, MusicPlayer.loading, MusicPlayer.duration) { tc, playing, loading, dur ->
                Snap(tc.first, tc.second, playing, loading, dur)
            }.distinctUntilChanged().collectLatest { render(it) }
        }

        // Перемотка внутри приложения: система сама двигает ползунок, ей нужно сообщить только скачок.
        sc.launch {
            MusicPlayer.position.collect { pos ->
                if (MusicPlayer.current.value == null) return@collect
                val expected = baseMs + if (basePlaying) ((SystemClock.elapsedRealtime() - baseAt) * baseSpeed).toLong() else 0L
                if (abs(pos - expected) > 1500) pushState(MusicPlayer.playing.value, MusicPlayer.loading.value)
            }
        }
    }

    internal fun notifySeek() {
        if (session == null || MusicPlayer.current.value == null) return
        pushState(MusicPlayer.playing.value, MusicPlayer.loading.value)
    }

    internal fun release() {
        AppLog.section("MusicNotification", "release")
        jobScope?.cancel()
        jobScope = null
        runCatching {
            session?.isActive = false
            session?.release()
        }
        session = null
        coverKey = null
        coverBitmap = null
        _cover.value = null
        _notification.value = null
    }

    private suspend fun render(s: Snap) {
        val sess = session ?: return
        val t = s.track
        if (t == null) {
            sess.isActive = false
            coverKey = null
            coverBitmap = null
            _cover.value = null
            _notification.value = null
            return
        }
        val key = "${t.id}|${s.cover}"
        if (key == coverKey) {
            _notification.value = build(s, t, coverBitmap)
            return
        }
        // Сначала показываем уведомление сразу (без обложки), затем догружаем обложку и обновляем его.
        _cover.value = null
        _notification.value = build(s, t, null)
        val bmp = loadCover(t, s.cover)
        coverKey = key
        coverBitmap = bmp
        _cover.value = bmp
        if (bmp != null) _notification.value = build(s, t, bmp)
    }

    /** Собирает уведомление и синхронизирует метаданные/состояние сессии. Постит его сервис. */
    private fun build(s: Snap, t: MusicTrack, bmp: Bitmap?): Notification {
        val sess = session ?: error("MusicNotification.init() не вызван")
        sess.setMetadata(
            MediaMetadata.Builder()
                .putString(MediaMetadata.METADATA_KEY_TITLE, t.title)
                .putString(MediaMetadata.METADATA_KEY_ARTIST, t.artist)
                .putString(MediaMetadata.METADATA_KEY_ALBUM, t.album)
                .putLong(MediaMetadata.METADATA_KEY_DURATION, s.duration.toLong())
                .apply { if (bmp != null) putBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART, bmp) }
                .build(),
        )
        pushState(s.playing, s.loading)
        sess.isActive = true
        val open = openIntent()
        sess.setSessionActivity(open)

        val b = Notification.Builder(ctx, CHANNEL)
            .setSmallIcon(R.drawable.ic_music_note)
            .setContentTitle(t.title)
            .setContentText(t.artist.ifBlank { t.album.ifBlank { tr("Музыка") } })
            .setSubText(t.album.takeIf { it.isNotBlank() && t.artist.isNotBlank() })
            .setContentIntent(open)
            .setDeleteIntent(serviceAction(MusicPlaybackService.ACTION_STOP))
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setCategory(Notification.CATEGORY_TRANSPORT)
            .setOnlyAlertOnce(true)
            .setShowWhen(false)
            .setOngoing(true)
            .addAction(action(android.R.drawable.ic_media_previous, tr("Назад"), MusicPlaybackService.ACTION_PREV))
            .addAction(
                if (s.playing) action(android.R.drawable.ic_media_pause, tr("Пауза"), MusicPlaybackService.ACTION_TOGGLE)
                else action(android.R.drawable.ic_media_play, tr("Играть"), MusicPlaybackService.ACTION_TOGGLE),
            )
            .addAction(action(android.R.drawable.ic_media_next, tr("Вперёд"), MusicPlaybackService.ACTION_NEXT))
            .addAction(action(android.R.drawable.ic_menu_close_clear_cancel, tr("Стоп"), MusicPlaybackService.ACTION_STOP))
            .setStyle(Notification.MediaStyle().setMediaSession(sess.sessionToken).setShowActionsInCompactView(0, 1, 2))
        if (bmp != null) b.setLargeIcon(bmp)
        return b.build()
    }

    /** Уведомление-заглушка на время старта сервиса: startForeground нужно вызвать сразу. */
    internal fun placeholder(): Notification {
        val open = openIntent()
        return Notification.Builder(ctx, CHANNEL)
            .setSmallIcon(R.drawable.ic_music_note)
            .setContentTitle(tr("Музыка"))
            .setContentText(tr("Подготовка трека…"))
            .setContentIntent(open)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setCategory(Notification.CATEGORY_TRANSPORT)
            .setOnlyAlertOnce(true)
            .setShowWhen(false)
            .setOngoing(true)
            .build()
    }

    /** Убирает уведомление и гасит сессию; вызывается при остановке сервиса. */
    internal fun clear() {
        session?.isActive = false
        coverKey = null
        coverBitmap = null
        _cover.value = null
        _notification.value = null
        if (::ctx.isInitialized) ctx.getSystemService(NotificationManager::class.java).cancel(NOTIFY_ID)
    }

    private fun openIntent(): PendingIntent {
        val intent = Intent(ctx, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            .putExtra(MusicPlaybackService.EXTRA_OPEN_MUSIC, true)
        return PendingIntent.getActivity(
            ctx, 0, intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    }

    private fun action(icon: Int, title: String, act: String): Notification.Action =
        Notification.Action.Builder(Icon.createWithResource(ctx, icon), title, serviceAction(act)).build()

    private fun serviceAction(act: String): PendingIntent = PendingIntent.getForegroundService(
        ctx, act.hashCode(),
        Intent(ctx, MusicPlaybackService::class.java).setAction(act),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    private fun pushState(playing: Boolean, loading: Boolean) {
        val sess = session ?: return
        val pos = MusicPlayer.position.value.toLong()
        val speed = if (playing) MusicPlayer.speed.value else 0f
        val state = when {
            loading -> PlaybackState.STATE_BUFFERING
            playing -> PlaybackState.STATE_PLAYING
            else -> PlaybackState.STATE_PAUSED
        }
        baseMs = pos
        baseAt = SystemClock.elapsedRealtime()
        baseSpeed = MusicPlayer.speed.value
        basePlaying = playing
        sess.setPlaybackState(
            PlaybackState.Builder()
                .setActions(
                    PlaybackState.ACTION_PLAY or PlaybackState.ACTION_PAUSE or PlaybackState.ACTION_PLAY_PAUSE or
                        PlaybackState.ACTION_SKIP_TO_NEXT or PlaybackState.ACTION_SKIP_TO_PREVIOUS or
                        PlaybackState.ACTION_SEEK_TO or PlaybackState.ACTION_STOP,
                )
                .setState(state, pos, speed, SystemClock.elapsedRealtime())
                .build(),
        )
    }

    private var coverKey: String? = null

    /**
     * Обложка трека: Telegram — файл превью (пока не скачан, берём миниатюру); файл на устройстве — картинка из тегов.
     * Всё уменьшается до ~512 px.
     */
    private suspend fun loadCover(t: MusicTrack, tgPath: String?): Bitmap? = withContext(Dispatchers.IO) {
        runCatching {
            when (t.source) {
                MusicSource.TELEGRAM ->
                    tgPath?.let { decodeFile(it) } ?: t.miniThumb?.let { decodeBytes(it) }
                MusicSource.DEVICE -> t.uri?.let { uri ->
                    val r = MediaMetadataRetriever()
                    try {
                        r.setDataSource(ctx, uri.toUri())
                        r.embeddedPicture?.let { decodeBytes(it) }
                    } finally {
                        runCatching { r.release() }
                    }
                }
            }
        }.onFailure { AppLog.w("MusicNotification", "cannot load cover: ${t.source}", it) }.getOrNull()
    }

    private fun sampleFor(w: Int): Int {
        var sample = 1
        while (w / (sample * 2) >= 512) sample *= 2
        return sample
    }

    private fun decodeFile(path: String): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, bounds)
        return BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = sampleFor(bounds.outWidth) })
    }

    private fun decodeBytes(b: ByteArray): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(b, 0, b.size, bounds)
        return BitmapFactory.decodeByteArray(b, 0, b.size, BitmapFactory.Options().apply { inSampleSize = sampleFor(bounds.outWidth) })
    }
}
