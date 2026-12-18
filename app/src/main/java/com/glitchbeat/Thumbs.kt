package com.glitchbeat

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Кадры-превью для таймлайна и карточек тем (кэш в памяти). */
object Thumbs {
    private val cache = LruCache<String, ImageBitmap>(80)

    suspend fun get(ctx: Context, uri: Uri, ms: Long): ImageBitmap? {
        val key = "$uri#${ms / 250}"
        cache.get(key)?.let { return it }
        return withContext(Dispatchers.IO) {
            val r = MediaMetadataRetriever()
            try {
                r.setDataSource(ctx, uri)
                val b = r.getFrameAtTime(ms * 1000, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                    ?: return@withContext null
                val h = 200
                val w = (b.width * h / b.height.toFloat()).toInt().coerceAtLeast(1)
                val s = Bitmap.createScaledBitmap(b, w, h, true)
                if (s !== b) b.recycle()
                s.asImageBitmap().also { cache.put(key, it) }
            } catch (e: Exception) {
                null
            } finally {
                try { r.release() } catch (_: Exception) {}
            }
        }
    }
}
