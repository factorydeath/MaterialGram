package app.materialgram.feature.chat.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Looper
import androidx.core.content.ContextCompat
import app.materialgram.core.logging.AppLog
import app.materialgram.feature.chat.data.ChatRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

internal fun hasLocationPermission(context: Context): Boolean =
    ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

/**
 * Подписка на обновления положения; возвращает функцию отписки.
 * Сразу отдаёт последнее известное положение, затем свежие.
 */
@SuppressLint("MissingPermission")
internal fun startLocationUpdates(
    context: Context,
    minTimeMs: Long,
    minDistanceM: Float,
    onFix: (Location) -> Unit,
): () -> Unit {
    if (!hasLocationPermission(context)) return {}
    val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return {}
    val listener = object : LocationListener {
        override fun onLocationChanged(location: Location) = onFix(location)
        override fun onProviderEnabled(provider: String) {}
        override fun onProviderDisabled(provider: String) {}
        @Suppress("DEPRECATION", "OVERRIDE_DEPRECATION")
        override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
    }
    val providers = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)
    try {
        providers.mapNotNull { runCatching { lm.getLastKnownLocation(it) }.getOrNull() }
            .maxByOrNull { it.time }?.let(onFix)
        for (p in providers) {
            if (runCatching { lm.isProviderEnabled(p) }.getOrDefault(false)) {
                lm.requestLocationUpdates(p, minTimeMs, minDistanceM, listener, Looper.getMainLooper())
            }
        }
    } catch (_: SecurityException) {
        lm.removeUpdates(listener)
        return {}
    }
    return { runCatching { lm.removeUpdates(listener) } }
}

/**
 * Обновляет координаты своих активных трансляций геопозиции (их регистрирует [track] при разборе сообщений).
 * Работает, пока приложение открыто; сама отключается, когда активных трансляций не осталось.
 */
internal class LiveLocationSharer(
    private val scope: CoroutineScope,
    private val subscribe: ((Double, Double, Double) -> Unit) -> (() -> Unit)?,
    private val update: suspend (Long, Long, Double, Double, Double, Int) -> Unit,
) {
    constructor(context: Context, scope: CoroutineScope, repository: ChatRepository) : this(
        scope,
        { emit ->
            if (!hasLocationPermission(context)) null else startLocationUpdates(context, 10_000L, 10f) { loc ->
                emit(loc.latitude, loc.longitude, loc.accuracy.toDouble())
            }
        },
        repository::updateLiveLocation,
    )

    private class Tracked(val livePeriod: Int, val liveUntil: Long)
    private val tracked = mutableMapOf<Pair<Long, Long>, Tracked>()
    private var stopUpdates: (() -> Unit)? = null
    private var enabled = false
    private var closed = false

    @Synchronized
    fun track(chatId: Long, messageId: Long, livePeriod: Int, liveUntil: Long) {
        if (closed || messageId == 0L) return
        tracked[chatId to messageId] = Tracked(livePeriod, liveUntil)
        if (enabled) ensureRunning()
    }

    @Synchronized
    fun untrack(chatId: Long, messageId: Long) {
        tracked.remove(chatId to messageId)
        if (tracked.isEmpty()) stop()
    }

    @Synchronized
    fun ensureRunning() {
        if (closed) return
        enabled = true
        if (stopUpdates != null || tracked.isEmpty()) return
        stopUpdates = subscribe { lat, lon, accuracy ->
            scope.launch {
                val active = synchronized(this@LiveLocationSharer) {
                    val now = System.currentTimeMillis() / 1000
                    tracked.entries.removeAll { it.value.liveUntil <= now }
                    if (tracked.isEmpty()) stop()
                    tracked.toMap()
                }
                for ((key, t) in active) {
                    if (synchronized(this@LiveLocationSharer) { tracked[key] !== t }) continue
                    try {
                        update(key.first, key.second, lat, lon, accuracy, t.livePeriod)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        AppLog.w("LiveLocation", "update failed chat=${key.first} message=${key.second}", e)
                    }
                }
            }
        }
    }

    @Synchronized
    fun close() {
        closed = true
        tracked.clear()
        stop()
    }

    private fun stop() {
        stopUpdates?.invoke()
        stopUpdates = null
    }
}
