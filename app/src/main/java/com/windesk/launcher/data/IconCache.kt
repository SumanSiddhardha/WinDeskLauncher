package com.windesk.launcher.data

import android.content.Context
import android.content.pm.LauncherApps
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object IconCache {
    private const val MAX_CACHE_ENTRIES = 160
    private val cache = LruCache<String, ImageBitmap>(MAX_CACHE_ENTRIES)

    fun getCached(key: String): ImageBitmap? = cache.get(key)

    suspend fun loadIcon(
        context: Context,
        entry: AppEntry,
        sizePx: Int = 128
    ): ImageBitmap? {
        cache.get(entry.key)?.let { return it }
        return withContext(Dispatchers.IO) {
            cache.get(entry.key)?.let { return@withContext it }
            try {
                val launcherApps = context.getSystemService(LauncherApps::class.java)
                val info = launcherApps
                    ?.getActivityList(entry.packageName, entry.user)
                    ?.firstOrNull { it.componentName.className == entry.className }
                val drawable = info?.getBadgedIcon(context.resources.displayMetrics.densityDpi)
                    ?: context.packageManager.getActivityIcon(entry.componentName)
                val bitmap = drawableToBitmap(drawable, sizePx)
                val imageBitmap = bitmap.asImageBitmap()
                cache.put(entry.key, imageBitmap)
                imageBitmap
            } catch (_: Exception) {
                null
            }
        }
    }

    fun clear() {
        cache.evictAll()
    }

    private fun drawableToBitmap(drawable: Drawable, sizePx: Int): Bitmap {
        if (drawable is BitmapDrawable && drawable.bitmap != null &&
            drawable.bitmap.width <= sizePx * 2 && drawable.bitmap.height <= sizePx * 2
        ) {
            return drawable.bitmap
        }
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas)
        return bitmap
    }
}
