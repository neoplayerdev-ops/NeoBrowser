package com.jhaiian.clint.browser.home

import android.content.Context
import android.content.SharedPreferences
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.media.MediaMetadataRetriever
import android.net.Uri
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.jhaiian.clint.R
import com.jhaiian.clint.util.ignoreErrors
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

const val HOMEPAGE_DESIGN_IMAGE = "image"
const val HOMEPAGE_DESIGN_SOLID = "solid"
const val HOMEPAGE_DESIGN_CUSTOM_GRADIENT = "custom_gradient"
const val PREF_HOMEPAGE_IMAGE_VERSION = "homepage_image_version"

const val PREF_HOMEPAGE_WALLPAPER_URI = "homepage_wallpaper_uri"
const val PREF_HOMEPAGE_WALLPAPER_URI_DARK = "homepage_wallpaper_uri_dark"
const val PREF_HOMEPAGE_WALLPAPER_THUMB = "homepage_wallpaper_thumb"
const val PREF_HOMEPAGE_WALLPAPER_THUMB_DARK = "homepage_wallpaper_thumb_dark"
const val PREF_HOMEPAGE_WALLPAPER_SCALE = "homepage_wallpaper_scale"
const val PREF_HOMEPAGE_WALLPAPER_SCALE_DARK = "homepage_wallpaper_scale_dark"
const val PREF_HOMEPAGE_WALLPAPER_OFFSET_X = "homepage_wallpaper_offset_x"
const val PREF_HOMEPAGE_WALLPAPER_OFFSET_X_DARK = "homepage_wallpaper_offset_x_dark"
const val PREF_HOMEPAGE_WALLPAPER_OFFSET_Y = "homepage_wallpaper_offset_y"
const val PREF_HOMEPAGE_WALLPAPER_OFFSET_Y_DARK = "homepage_wallpaper_offset_y_dark"
const val PREF_HOMEPAGE_WALLPAPER_DAILY = "homepage_wallpaper_daily"
const val PREF_HOMEPAGE_WALLPAPER_DAILY_DATE = "homepage_wallpaper_daily_date"
const val PREF_HOMEPAGE_WALLPAPER_DAILY_SEED = "homepage_wallpaper_daily_seed"

internal val LocalHomeCardAlpha = compositionLocalOf { 1f }

private const val HOMEPAGE_IMAGE_FILE = "homepage_background.jpg"
private const val HOMEPAGE_IMAGE_TEMP_FILE = "homepage_background.tmp"
private const val HOMEPAGE_IMAGE_MAX_SIDE = 2048
private const val HOMEPAGE_IMAGE_QUALITY = 88

private const val HOMEPAGE_IMAGE_DIR_NAME = "homepage"
private const val WALLPAPER_CACHE_DIR_NAME = "wallpaper_cache"

enum class WallpaperMediaType {
    STATIC,
    GIF,
    VIDEO
}

data class WallpaperSpec(
    val uri: String,
    val type: WallpaperMediaType,
    val thumbUrl: String? = null,
    val scale: Float = 1f,
    val offsetX: Float = 0f,
    val offsetY: Float = 0f
)

fun homepageImageDir(context: Context): File = File(context.filesDir, HOMEPAGE_IMAGE_DIR_NAME)

fun wallpaperCacheDir(context: Context): File = File(homepageImageDir(context), WALLPAPER_CACHE_DIR_NAME)

fun defaultBundledWallpaperUri(context: Context): String =
    "android.resource://${context.packageName}/${R.drawable.wallpaper_default}"

fun homepageImageFile(context: Context, profileId: String? = null, dark: Boolean = false): File {
    val suffix = if (isDefaultHomepageProfile(profileId)) "" else "@$profileId"
    val name = if (dark) "homepage_background_dark" else "homepage_background"
    return File(homepageImageDir(context), "$name$suffix.jpg")
}

internal fun resolveHomepageImage(context: Context, profileId: String?, dark: Boolean): File? {
    val scopes = if (isDefaultHomepageProfile(profileId)) listOf<String?>(null) else listOf(profileId, null)
    for (scope in scopes) {
        if (dark) homepageImageFile(context, scope, true).takeIf { it.exists() }?.let { return it }
        homepageImageFile(context, scope, false).takeIf { it.exists() }?.let { return it }
    }
    return null
}

private fun migrateLegacyHomepageImage(context: Context) {
    val legacy = File(context.filesDir, HOMEPAGE_IMAGE_FILE)
    val target = homepageImageFile(context)
    if (legacy.exists() && !target.exists()) {
        homepageImageDir(context).mkdirs()
        if (!legacy.renameTo(target)) {
            ignoreErrors { legacy.copyTo(target, overwrite = true) }
            legacy.delete()
        }
    }
}

fun isVideoWallpaperUri(uri: String?): Boolean {
    if (uri.isNullOrBlank()) return false
    val lower = uri.lowercase()
    return lower.endsWith(".mp4") || lower.endsWith(".webm") ||
        lower.endsWith(".mkv") || lower.endsWith(".mov") ||
        lower.endsWith(".m3u8") ||
        lower.contains(".mp4?") || lower.contains(".webm?") ||
        lower.contains(".mkv?") || lower.contains(".mov?") ||
        lower.contains(".m3u8?") || lower.contains("video/")
}

fun isGifWallpaperUri(uri: String?): Boolean {
    if (uri.isNullOrBlank()) return false
    val lower = uri.lowercase()
    return lower.endsWith(".gif") || lower.contains(".gif?") || lower.contains("giphy.com")
}

fun detectWallpaperMediaType(context: Context, uri: String?): WallpaperMediaType {
    if (uri.isNullOrBlank()) return WallpaperMediaType.STATIC
    if (uri.startsWith("content://")) {
        val mime = runCatching { context.contentResolver.getType(Uri.parse(uri)) }.getOrNull().orEmpty().lowercase()
        if (mime.startsWith("video/")) return WallpaperMediaType.VIDEO
        if (mime.contains("gif")) return WallpaperMediaType.GIF
    }
    return when {
        isVideoWallpaperUri(uri) -> WallpaperMediaType.VIDEO
        isGifWallpaperUri(uri) -> WallpaperMediaType.GIF
        else -> WallpaperMediaType.STATIC
    }
}

private fun isExistingMediaUri(uri: String?): Boolean {
    if (uri.isNullOrBlank()) return false
    if (uri.startsWith("file://")) {
        val path = runCatching { Uri.parse(uri).path }.getOrNull() ?: return false
        val file = File(path)
        return file.exists() && file.length() > 0L
    }
    return true
}

internal fun resolveHomepageWallpaper(
    context: Context,
    prefs: SharedPreferences,
    profileId: String? = null,
    dark: Boolean = false
): WallpaperSpec? {
    val scopes = if (isDefaultHomepageProfile(profileId)) listOf<String?>(null) else listOf(profileId, null)
    for (scope in scopes) {
        if (dark) {
            val darkUri = prefs.getString(homepageKey(PREF_HOMEPAGE_WALLPAPER_URI_DARK, scope), null)
            if (isExistingMediaUri(darkUri)) {
                val safeUri = darkUri!!
                val thumb = prefs.getString(homepageKey(PREF_HOMEPAGE_WALLPAPER_THUMB_DARK, scope), null)
                    ?.takeIf { isExistingMediaUri(it) }
                val scale = prefs.getFloat(homepageKey(PREF_HOMEPAGE_WALLPAPER_SCALE_DARK, scope), 1f).coerceIn(1f, 3f)
                val offsetX = prefs.getFloat(homepageKey(PREF_HOMEPAGE_WALLPAPER_OFFSET_X_DARK, scope), 0f).coerceIn(-1f, 1f)
                val offsetY = prefs.getFloat(homepageKey(PREF_HOMEPAGE_WALLPAPER_OFFSET_Y_DARK, scope), 0f).coerceIn(-1f, 1f)
                return WallpaperSpec(
                    uri = safeUri,
                    type = detectWallpaperMediaType(context, safeUri),
                    thumbUrl = thumb,
                    scale = scale,
                    offsetX = offsetX,
                    offsetY = offsetY
                )
            }
            // 兼容旧版深色静态图文件
            homepageImageFile(context, scope, true).takeIf { it.exists() }?.let { file ->
                return WallpaperSpec(
                    uri = Uri.fromFile(file).toString(),
                    type = WallpaperMediaType.STATIC
                )
            }
        }
        val lightUri = prefs.getString(homepageKey(PREF_HOMEPAGE_WALLPAPER_URI, scope), null)
        if (isExistingMediaUri(lightUri)) {
            val safeUri = lightUri!!
            val thumb = prefs.getString(homepageKey(PREF_HOMEPAGE_WALLPAPER_THUMB, scope), null)
                ?.takeIf { isExistingMediaUri(it) }
            val scale = prefs.getFloat(homepageKey(PREF_HOMEPAGE_WALLPAPER_SCALE, scope), 1f).coerceIn(1f, 3f)
            val offsetX = prefs.getFloat(homepageKey(PREF_HOMEPAGE_WALLPAPER_OFFSET_X, scope), 0f).coerceIn(-1f, 1f)
            val offsetY = prefs.getFloat(homepageKey(PREF_HOMEPAGE_WALLPAPER_OFFSET_Y, scope), 0f).coerceIn(-1f, 1f)
            return WallpaperSpec(
                uri = safeUri,
                type = detectWallpaperMediaType(context, safeUri),
                thumbUrl = thumb,
                scale = scale,
                offsetX = offsetX,
                offsetY = offsetY
            )
        }
        // 兼容旧版浅色静态图文件
        homepageImageFile(context, scope, false).takeIf { it.exists() }?.let { file ->
            return WallpaperSpec(
                uri = Uri.fromFile(file).toString(),
                type = WallpaperMediaType.STATIC
            )
        }
    }
    return null
}

fun readHomepageDesign(context: Context, prefs: SharedPreferences, profileId: String? = null): String {
    migrateLegacyHomepageImage(context)
    val raw = prefs.getString(homepageResolvedKey(prefs, PREF_HOMEPAGE_DESIGN, profileId), HOMEPAGE_DESIGN_PLAIN) ?: HOMEPAGE_DESIGN_PLAIN
    return when (raw) {
        HOMEPAGE_DESIGN_GRADIENT, HOMEPAGE_DESIGN_SOLID, HOMEPAGE_DESIGN_CUSTOM_GRADIENT -> raw
        HOMEPAGE_DESIGN_IMAGE -> if (resolveHomepageWallpaper(context, prefs, profileId, false) != null) HOMEPAGE_DESIGN_IMAGE else HOMEPAGE_DESIGN_PLAIN
        else -> HOMEPAGE_DESIGN_PLAIN
    }
}

fun saveHomepageBackground(context: Context, uri: Uri, profileId: String? = null, dark: Boolean = false): Boolean = runCatching {
    val resolver = context.contentResolver
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching false

    var sample = 1
    while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= HOMEPAGE_IMAGE_MAX_SIDE) sample *= 2
    val options = BitmapFactory.Options().apply { inSampleSize = sample }
    val decoded = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
        ?: return@runCatching false

    val orientation = runCatching {
        resolver.openInputStream(uri)?.use {
            ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
        }
    }.getOrNull() ?: ExifInterface.ORIENTATION_NORMAL

    val matrix = Matrix()
    val longSide = maxOf(decoded.width, decoded.height)
    if (longSide > HOMEPAGE_IMAGE_MAX_SIDE) {
        val scale = HOMEPAGE_IMAGE_MAX_SIDE.toFloat() / longSide
        matrix.postScale(scale, scale)
    }
    when (orientation) {
        ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
        ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
        ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
        ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
        ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
        ExifInterface.ORIENTATION_TRANSPOSE -> {
            matrix.postRotate(90f)
            matrix.postScale(-1f, 1f)
        }
        ExifInterface.ORIENTATION_TRANSVERSE -> {
            matrix.postRotate(270f)
            matrix.postScale(-1f, 1f)
        }
    }
    val result = if (matrix.isIdentity) decoded
    else Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)
    if (result !== decoded) decoded.recycle()

    val temp = File(context.filesDir, HOMEPAGE_IMAGE_TEMP_FILE)
    val written = FileOutputStream(temp).use { result.compress(Bitmap.CompressFormat.JPEG, HOMEPAGE_IMAGE_QUALITY, it) }
    result.recycle()
    if (!written) {
        temp.delete()
        return@runCatching false
    }
    homepageImageDir(context).mkdirs()
    val target = homepageImageFile(context, profileId, dark)
    if (!temp.renameTo(target)) {
        temp.copyTo(target, overwrite = true)
        temp.delete()
    }
    true
}.getOrDefault(false)

/** 从本地 Uri 保存壁纸媒体（支持静态图、GIF、视频），保留原格式并使用唯一文件名防止 Coil 缓存不刷新 */
fun saveLocalHomepageMedia(
    context: Context,
    prefs: SharedPreferences,
    uri: Uri,
    profileId: String? = null,
    dark: Boolean = false
): WallpaperSpec? = runCatching {
    val mime = context.contentResolver.getType(uri).orEmpty().lowercase()
    val rawPath = uri.toString().lowercase()
    val ext = when {
        mime.contains("video/mp4") || rawPath.endsWith(".mp4") -> "mp4"
        mime.contains("video/webm") || rawPath.endsWith(".webm") -> "webm"
        mime.contains("video/x-matroska") || rawPath.endsWith(".mkv") -> "mkv"
        mime.contains("video/quicktime") || rawPath.endsWith(".mov") -> "mov"
        mime.startsWith("video/") -> "mp4"
        mime.contains("gif") || rawPath.endsWith(".gif") -> "gif"
        mime.contains("webp") || rawPath.endsWith(".webp") -> "webp"
        mime.contains("png") || rawPath.endsWith(".png") -> "png"
        else -> "jpg"
    }
    val dir = homepageImageDir(context).apply { mkdirs() }
    val stamp = System.currentTimeMillis()
    val scopeTag = if (isDefaultHomepageProfile(profileId)) "default" else profileId!!
    val darkTag = if (dark) "_dark" else ""
    val temp = File(dir, "media_${scopeTag}${darkTag}_${stamp}.tmp")
    val target = File(dir, "media_${scopeTag}${darkTag}_${stamp}.$ext")

    val copied = context.contentResolver.openInputStream(uri)?.use { input ->
        FileOutputStream(temp).use { output ->
            input.copyTo(output)
        }
        true
    } ?: false
    if (!copied || !temp.exists() || temp.length() == 0L) {
        temp.delete()
        return@runCatching null
    }
    if (!temp.renameTo(target)) {
        temp.copyTo(target, overwrite = true)
        temp.delete()
    }

    val mediaUri = Uri.fromFile(target).toString()
    val type = detectWallpaperMediaType(context, mediaUri)
    val thumbUri = if (type == WallpaperMediaType.VIDEO) {
        extractVideoThumbnail(context, target, "thumb_${scopeTag}${darkTag}_${stamp}.jpg")
    } else null

    saveHomepageWallpaperSpec(
        context = context,
        prefs = prefs,
        spec = WallpaperSpec(uri = mediaUri, type = type, thumbUrl = thumbUri),
        profileId = profileId,
        dark = dark
    )
}.getOrNull()

private fun extractVideoThumbnail(context: Context, videoFile: File, thumbName: String): String? = runCatching {
    val retriever = MediaMetadataRetriever()
    try {
        retriever.setDataSource(videoFile.absolutePath)
        val frame = retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC) ?: return@runCatching null
        val dir = homepageImageDir(context).apply { mkdirs() }
        val thumbFile = File(dir, thumbName)
        FileOutputStream(thumbFile).use { out ->
            frame.compress(Bitmap.CompressFormat.JPEG, 85, out)
        }
        frame.recycle()
        Uri.fromFile(thumbFile).toString()
    } finally {
        runCatching { retriever.release() }
    }
}.getOrNull()

/** 保存壁纸配置到指定 Profile/深浅色槽位，并清理被替换掉的旧私有文件 */
fun saveHomepageWallpaperSpec(
    context: Context,
    prefs: SharedPreferences,
    spec: WallpaperSpec,
    profileId: String? = null,
    dark: Boolean = false
): WallpaperSpec {
    val uriKey = homepageKey(if (dark) PREF_HOMEPAGE_WALLPAPER_URI_DARK else PREF_HOMEPAGE_WALLPAPER_URI, profileId)
    val thumbKey = homepageKey(if (dark) PREF_HOMEPAGE_WALLPAPER_THUMB_DARK else PREF_HOMEPAGE_WALLPAPER_THUMB, profileId)
    val scaleKey = homepageKey(if (dark) PREF_HOMEPAGE_WALLPAPER_SCALE_DARK else PREF_HOMEPAGE_WALLPAPER_SCALE, profileId)
    val offsetXKey = homepageKey(if (dark) PREF_HOMEPAGE_WALLPAPER_OFFSET_X_DARK else PREF_HOMEPAGE_WALLPAPER_OFFSET_X, profileId)
    val offsetYKey = homepageKey(if (dark) PREF_HOMEPAGE_WALLPAPER_OFFSET_Y_DARK else PREF_HOMEPAGE_WALLPAPER_OFFSET_Y, profileId)

    val oldUri = prefs.getString(uriKey, null)
    val oldThumb = prefs.getString(thumbKey, null)

    val editor = prefs.edit()
        .putString(uriKey, spec.uri)
        .putFloat(scaleKey, spec.scale.coerceIn(1f, 3f))
        .putFloat(offsetXKey, spec.offsetX.coerceIn(-1f, 1f))
        .putFloat(offsetYKey, spec.offsetY.coerceIn(-1f, 1f))
        .putString(homepageKey(PREF_HOMEPAGE_DESIGN, profileId), HOMEPAGE_DESIGN_IMAGE)
        .putLong(homepageKey(PREF_HOMEPAGE_IMAGE_VERSION, profileId), System.currentTimeMillis())

    if (spec.thumbUrl != null) {
        editor.putString(thumbKey, spec.thumbUrl)
    } else {
        editor.remove(thumbKey)
    }
    editor.apply()

    // 清理被替换的旧私有媒体文件（不误删公共缓存目录和当前仍在使用的文件）
    deleteOwnedPrivateFileIfUnused(context, prefs, oldUri, spec.uri)
    deleteOwnedPrivateFileIfUnused(context, prefs, oldThumb, spec.thumbUrl)
    return spec
}

fun saveWallpaperTransform(
    prefs: SharedPreferences,
    profileId: String?,
    dark: Boolean,
    scale: Float,
    offsetX: Float,
    offsetY: Float
) {
    val scaleKey = homepageKey(if (dark) PREF_HOMEPAGE_WALLPAPER_SCALE_DARK else PREF_HOMEPAGE_WALLPAPER_SCALE, profileId)
    val offsetXKey = homepageKey(if (dark) PREF_HOMEPAGE_WALLPAPER_OFFSET_X_DARK else PREF_HOMEPAGE_WALLPAPER_OFFSET_X, profileId)
    val offsetYKey = homepageKey(if (dark) PREF_HOMEPAGE_WALLPAPER_OFFSET_Y_DARK else PREF_HOMEPAGE_WALLPAPER_OFFSET_Y, profileId)
    prefs.edit()
        .putFloat(scaleKey, scale.coerceIn(1f, 3f))
        .putFloat(offsetXKey, offsetX.coerceIn(-1f, 1f))
        .putFloat(offsetYKey, offsetY.coerceIn(-1f, 1f))
        .putLong(homepageKey(PREF_HOMEPAGE_IMAGE_VERSION, profileId), System.currentTimeMillis())
        .apply()
}

fun clearHomepageWallpaper(
    context: Context,
    prefs: SharedPreferences,
    profileId: String? = null,
    dark: Boolean = false
) {
    val uriKey = homepageKey(if (dark) PREF_HOMEPAGE_WALLPAPER_URI_DARK else PREF_HOMEPAGE_WALLPAPER_URI, profileId)
    val thumbKey = homepageKey(if (dark) PREF_HOMEPAGE_WALLPAPER_THUMB_DARK else PREF_HOMEPAGE_WALLPAPER_THUMB, profileId)
    val scaleKey = homepageKey(if (dark) PREF_HOMEPAGE_WALLPAPER_SCALE_DARK else PREF_HOMEPAGE_WALLPAPER_SCALE, profileId)
    val offsetXKey = homepageKey(if (dark) PREF_HOMEPAGE_WALLPAPER_OFFSET_X_DARK else PREF_HOMEPAGE_WALLPAPER_OFFSET_X, profileId)
    val offsetYKey = homepageKey(if (dark) PREF_HOMEPAGE_WALLPAPER_OFFSET_Y_DARK else PREF_HOMEPAGE_WALLPAPER_OFFSET_Y, profileId)

    val oldUri = prefs.getString(uriKey, null)
    val oldThumb = prefs.getString(thumbKey, null)

    val editor = prefs.edit()
        .remove(uriKey)
        .remove(thumbKey)
        .remove(scaleKey)
        .remove(offsetXKey)
        .remove(offsetYKey)
        .putLong(homepageKey(PREF_HOMEPAGE_IMAGE_VERSION, profileId), System.currentTimeMillis())
    if (!dark) {
        editor.putString(homepageKey(PREF_HOMEPAGE_DESIGN, profileId), HOMEPAGE_DESIGN_PLAIN)
    }
    editor.apply()

    homepageImageFile(context, profileId, dark).takeIf { it.exists() }?.delete()
    deleteOwnedPrivateFileIfUnused(context, prefs, oldUri, null)
    deleteOwnedPrivateFileIfUnused(context, prefs, oldThumb, null)
}

fun clearDownloadedWallpaperCache(context: Context, prefs: SharedPreferences): Int {
    val activePaths = prefs.all.values
        .mapNotNull { it as? String }
        .filter { it.startsWith("file://") }
        .mapNotNull { runCatching { Uri.parse(it).path }.getOrNull() }
        .toSet()
    var removed = 0
    wallpaperCacheDir(context).listFiles()?.forEach { file ->
        if (file.absolutePath !in activePaths && file.delete()) {
            removed++
        }
    }
    return removed
}

private fun deleteOwnedPrivateFileIfUnused(
    context: Context,
    prefs: SharedPreferences,
    candidateUri: String?,
    newUri: String?
) {
    if (candidateUri.isNullOrBlank() || candidateUri == newUri || !candidateUri.startsWith("file://")) return
    val path = runCatching { Uri.parse(candidateUri).path }.getOrNull() ?: return
    val file = File(path)
    val homeDir = homepageImageDir(context).absolutePath
    val cacheDir = wallpaperCacheDir(context).absolutePath
    // 仅清理 homepage 目录下的私有文件，公共缓存目录由缓存清理统一管理
    if (!file.absolutePath.startsWith(homeDir) || file.absolutePath.startsWith(cacheDir)) return
    val stillReferenced = prefs.all.values.any { it == candidateUri }
    if (!stillReferenced && file.exists()) {
        file.delete()
    }
}

/** 原子下载在线壁纸（图片/GIF/视频）到公共缓存目录，避免断网留下损坏文件 */
fun downloadWallpaperToCache(context: Context, url: String): String? = runCatching {
    val dir = wallpaperCacheDir(context).apply { mkdirs() }
    val lower = url.lowercase()
    val ext = when {
        lower.contains(".mp4") -> ".mp4"
        lower.contains(".webm") -> ".webm"
        lower.contains(".mkv") -> ".mkv"
        lower.contains(".mov") -> ".mov"
        lower.contains(".m3u8") -> return@runCatching url // HLS 流媒体直接返回原地址
        lower.contains(".gif") -> ".gif"
        lower.contains(".webp") -> ".webp"
        lower.contains(".png") -> ".png"
        else -> ".jpg"
    }
    val hash = MessageDigest.getInstance("MD5")
        .digest(url.toByteArray())
        .joinToString("") { "%02x".format(it) }
    val target = File(dir, "$hash$ext")
    if (target.exists() && target.length() > 0L) {
        return@runCatching Uri.fromFile(target).toString()
    }

    val temp = File(dir, "$hash$ext.tmp")
    var currentUrl = url
    var redirects = 0
    var connection: HttpURLConnection? = null
    try {
        while (redirects < 5) {
            val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                setRequestProperty(
                    "User-Agent",
                    "Mozilla/5.0 (Linux; Android 14; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Mobile Safari/537.36"
                )
                connectTimeout = 15000
                readTimeout = 30000
                instanceFollowRedirects = true
            }
            conn.connect()
            val code = conn.responseCode
            if (code == HttpURLConnection.HTTP_MOVED_TEMP ||
                code == HttpURLConnection.HTTP_MOVED_PERM ||
                code == 303 || code == 307 || code == 308
            ) {
                val next = conn.getHeaderField("Location")
                conn.disconnect()
                if (next.isNullOrBlank()) break
                currentUrl = next
                redirects++
                continue
            }
            if (code == HttpURLConnection.HTTP_OK) {
                connection = conn
                break
            } else {
                conn.disconnect()
                return@runCatching null
            }
        }
        val activeConn = connection ?: return@runCatching null
        activeConn.inputStream.use { input ->
            FileOutputStream(temp).use { output ->
                input.copyTo(output)
            }
        }
        if (!temp.exists() || temp.length() == 0L) {
            temp.delete()
            return@runCatching null
        }
        if (!temp.renameTo(target)) {
            temp.copyTo(target, overwrite = true)
            temp.delete()
        }
        Uri.fromFile(target).toString()
    } finally {
        connection?.disconnect()
        if (temp.exists()) temp.delete()
    }
}.getOrNull()

/** 每日自动更换壁纸（仅作用于默认槽位，不覆盖用户单独设置的深色模式专属壁纸） */
fun checkAndRotateDailyWallpaper(context: Context, prefs: SharedPreferences): Boolean {
    if (!prefs.getBoolean(PREF_HOMEPAGE_WALLPAPER_DAILY, false)) return false
    val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    val lastDate = prefs.getString(PREF_HOMEPAGE_WALLPAPER_DAILY_DATE, null)
    if (lastDate == today) return false

    val seed = today.hashCode()
    val url = "https://picsum.photos/seed/clint_daily_$seed/1600/2560"
    val localUri = downloadWallpaperToCache(context, url) ?: url
    saveHomepageWallpaperSpec(
        context = context,
        prefs = prefs,
        spec = WallpaperSpec(uri = localUri, type = WallpaperMediaType.STATIC, thumbUrl = url),
        profileId = null,
        dark = false
    )
    prefs.edit()
        .putString(PREF_HOMEPAGE_WALLPAPER_DAILY_DATE, today)
        .putInt(PREF_HOMEPAGE_WALLPAPER_DAILY_SEED, seed)
        .apply()
    return true
}

private fun softenBitmap(source: Bitmap, blur: Int): Bitmap {
    val targetWidth = (source.width / (1f + blur / 100f * 23f)).toInt().coerceAtLeast(16)
    var current = source
    while (current.width > targetWidth) {
        val nextWidth = maxOf(targetWidth, current.width / 2)
        val nextHeight = (current.height.toLong() * nextWidth / current.width).toInt().coerceAtLeast(1)
        val next = Bitmap.createScaledBitmap(current, nextWidth, nextHeight, true)
        if (current !== source) current.recycle()
        current = next
    }
    return current
}

fun loadHomepageBackground(context: Context, profileId: String? = null, dark: Boolean = false, blur: Int = 0): ImageBitmap? = runCatching {
    val file = resolveHomepageImage(context, profileId, dark) ?: return@runCatching null
    val decoded = BitmapFactory.decodeFile(file.absolutePath) ?: return@runCatching null
    val result = if (blur > 0) softenBitmap(decoded, blur) else decoded
    if (result !== decoded) decoded.recycle()
    result.asImageBitmap()
}.getOrNull()
