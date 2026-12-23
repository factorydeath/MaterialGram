package app.materialgram.feature.chat.ui

import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.media.MediaMuxer
import java.io.File
import java.nio.ByteBuffer

/** Длительность видео в миллисекундах; 0 — не удалось определить. */
internal fun videoDurationMs(path: String): Long = runCatching {
    MediaMetadataRetriever().run {
        try {
            setDataSource(path)
            extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
        } finally {
            release()
        }
    }
}.getOrDefault(0L)

/**
 * Обрезает видео по ближайшему ключевому кадру без перекодирования: копирует видео- и аудиодорожки
 * из [startMs]..[endMs] в новый MP4. Без изменений или при ошибке возвращает исходный путь.
 */
internal fun trimVideo(path: String, startMs: Long, endMs: Long): String {
    if (startMs <= 0L && endMs <= 0L) return path
    return runCatching {
        val extractor = MediaExtractor()
        extractor.setDataSource(path)
        val outFile = File(File(path).parentFile, "trimmed_${System.currentTimeMillis()}.mp4")
        val muxer = MediaMuxer(outFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
        try {
            val rotation = runCatching {
                MediaMetadataRetriever().run {
                    try {
                        setDataSource(path)
                        extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0
                    } finally {
                        release()
                    }
                }
            }.getOrDefault(0)
            if (rotation != 0) muxer.setOrientationHint(rotation)

            val trackMap = HashMap<Int, Int>()
            var videoTrack = -1
            var maxInput = 1 shl 20
            for (i in 0 until extractor.trackCount) {
                val format = extractor.getTrackFormat(i)
                val mime = format.getString(MediaFormat.KEY_MIME) ?: continue
                if (!mime.startsWith("video/") && !mime.startsWith("audio/")) continue
                extractor.selectTrack(i)
                trackMap[i] = muxer.addTrack(format)
                if (mime.startsWith("video/")) videoTrack = i
                if (format.containsKey(MediaFormat.KEY_MAX_INPUT_SIZE)) {
                    val size = format.getInteger(MediaFormat.KEY_MAX_INPUT_SIZE)
                    if (size > maxInput) maxInput = size
                }
            }
            if (trackMap.isEmpty()) {
                outFile.delete()
                return path
            }

            val startUs = startMs.coerceAtLeast(0L) * 1000L
            val endUs = if (endMs > 0L) endMs * 1000L else Long.MAX_VALUE
            extractor.seekTo(startUs, MediaExtractor.SEEK_TO_PREVIOUS_SYNC)

            val buffer = ByteBuffer.allocateDirect(maxInput)
            val info = MediaCodec.BufferInfo()
            muxer.start()
            var baseUs = startUs
            var sawVideo = videoTrack < 0
            var written = 0
            while (true) {
                val track = extractor.sampleTrackIndex
                if (track < 0) break
                val timeUs = extractor.sampleTime
                if (timeUs < 0L || timeUs > endUs) break
                val size = extractor.readSampleData(buffer, 0)
                if (size < 0) break
                if (track == videoTrack && !sawVideo) {
                    // Первый сэмпл после seek — ключевой кадр; от него отсчитываем время.
                    baseUs = timeUs
                    sawVideo = true
                }
                if (timeUs >= baseUs) {
                    val flags = if (extractor.sampleFlags and MediaExtractor.SAMPLE_FLAG_SYNC != 0) {
                        MediaCodec.BUFFER_FLAG_KEY_FRAME
                    } else {
                        0
                    }
                    info.set(0, size, (timeUs - baseUs).coerceAtLeast(0L), flags)
                    muxer.writeSampleData(trackMap.getValue(track), buffer, info)
                    written++
                }
                extractor.advance()
            }
            if (written == 0) {
                runCatching { muxer.stop() }
                outFile.delete()
                return path
            }
            muxer.stop()
            outFile.absolutePath
        } finally {
            runCatching { muxer.release() }
            runCatching { extractor.release() }
        }
    }.getOrDefault(path)
}
