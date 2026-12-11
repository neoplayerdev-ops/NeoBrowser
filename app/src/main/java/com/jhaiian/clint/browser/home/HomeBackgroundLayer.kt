package com.jhaiian.clint.browser.home

import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.view.LayoutInflater
import androidx.annotation.OptIn
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.AudioAttributes
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import coil.decode.GifDecoder
import coil.decode.ImageDecoderDecoder
import coil.request.ImageRequest
import com.jhaiian.clint.R
import com.jhaiian.clint.ui.theme.ClintColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/** 无卡片底衬文字的自适应阴影，防止低遮罩/全亮度下浅深色文字对比度不足 */
internal fun homeTextShadow(hasWallpaper: Boolean, fullBrightness: Boolean, imageDim: Int, isLight: Boolean): Shadow? {
    if (!hasWallpaper || (!fullBrightness && imageDim >= 35)) return null
    val shadowColor = if (isLight) Color.White.copy(alpha = 0.72f) else Color.Black.copy(alpha = 0.72f)
    return Shadow(color = shadowColor, offset = Offset(0f, 1.5f), blurRadius = 6f)
}

@Composable
internal fun HomeWallpaperLayer(
    spec: WallpaperSpec,
    colors: ClintColors,
    imageDim: Int,
    fullBrightness: Boolean,
    imageBlur: Int,
    imageParallax: Boolean,
    scrollOffsetPx: Float,
    isActive: Boolean,
    previewOnly: Boolean = false,
    alpha: Float = 1f,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val blurDp = (imageBlur.coerceIn(0, 100) / 100f) * 24f

    BoxWithConstraints(modifier = modifier.fillMaxSize().clipToBounds()) {
        val widthPx = with(density) { maxWidth.toPx() }
        val heightPx = with(density) { maxHeight.toPx() }
        val baseScale = spec.scale.coerceIn(1f, 3f)
        val parallaxScale = if (imageParallax) 1.15f else 1f
        val totalScale = baseScale * parallaxScale
        val maxPanX = ((totalScale - 1f) * widthPx / 2f).coerceAtLeast(0f)
        val maxPanY = ((totalScale - 1f) * heightPx / 2f).coerceAtLeast(0f)
        val parallaxShift = if (imageParallax) (scrollOffsetPx * 0.15f).coerceAtMost(heightPx * 0.07f) else 0f
        val tx = (spec.offsetX.coerceIn(-1f, 1f) * maxPanX).coerceIn(-maxPanX, maxPanX)
        val ty = ((spec.offsetY.coerceIn(-1f, 1f) * maxPanY) - parallaxShift).coerceIn(-maxPanY, maxPanY)

        val transformModifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                this.alpha = alpha
                scaleX = totalScale
                scaleY = totalScale
                translationX = tx
                translationY = ty
            }
            .then(
                if (blurDp > 0.5f && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    Modifier.blur(blurDp.dp)
                } else {
                    Modifier
                }
            )

        when {
            spec.type == WallpaperMediaType.VIDEO && !previewOnly -> {
                var firstFrameReady by remember(spec.uri) { mutableStateOf(false) }
                var videoFailed by remember(spec.uri) { mutableStateOf(false) }

                // 视频未出首帧或解码失败时，使用封面图或主题色兜底，防止穿透或黑屏
                if (!firstFrameReady || videoFailed) {
                    val fallbackUri = spec.thumbUrl
                    if (!fallbackUri.isNullOrBlank()) {
                        AsyncImage(
                            model = fallbackUri,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = transformModifier
                        )
                    } else {
                        Box(modifier = Modifier.fillMaxSize().background(colors.background))
                    }
                }
                if (!videoFailed) {
                    VideoWallpaperPlayer(
                        videoUri = spec.uri,
                        isActive = isActive,
                        onFirstFrame = { firstFrameReady = true },
                        onError = { videoFailed = true },
                        modifier = transformModifier
                    )
                }
            }

            spec.type == WallpaperMediaType.VIDEO && previewOnly -> {
                val thumbModel = spec.thumbUrl
                if (!thumbModel.isNullOrBlank()) {
                    AsyncImage(
                        model = thumbModel,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = transformModifier
                    )
                } else {
                    Box(modifier = Modifier.fillMaxSize().background(colors.primary.copy(alpha = 0.25f)))
                }
            }

            spec.type == WallpaperMediaType.GIF -> {
                val gifRequest = remember(spec.uri, context) {
                    ImageRequest.Builder(context)
                        .data(spec.uri)
                        .decoderFactory(
                            if (Build.VERSION.SDK_INT >= 28) ImageDecoderDecoder.Factory()
                            else GifDecoder.Factory()
                        )
                        .crossfade(true)
                        .build()
                }
                AsyncImage(
                    model = gifRequest,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = transformModifier
                )
            }

            else -> {
                // Android 8~11 对本地静态图保留降采样模糊，API 31+ 统一走 RenderEffect
                val legacyBlurBitmap by produceState<ImageBitmap?>(null, spec.uri, imageBlur) {
                    value = if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S && imageBlur > 0 && spec.uri.startsWith("file://")) {
                        withContext(Dispatchers.IO) {
                            runCatching {
                                val path = Uri.parse(spec.uri).path ?: return@runCatching null
                                val file = File(path)
                                if (!file.exists()) return@runCatching null
                                val decoded = BitmapFactory.decodeFile(file.absolutePath) ?: return@runCatching null
                                val targetW = (decoded.width / (1f + imageBlur / 100f * 23f)).toInt().coerceAtLeast(16)
                                var current = decoded
                                while (current.width > targetW) {
                                    val nextW = maxOf(targetW, current.width / 2)
                                    val nextH = (current.height.toLong() * nextW / current.width).toInt().coerceAtLeast(1)
                                    val next = android.graphics.Bitmap.createScaledBitmap(current, nextW, nextH, true)
                                    if (current !== decoded) current.recycle()
                                    current = next
                                }
                                if (current !== decoded) decoded.recycle()
                                current.asImageBitmap()
                            }.getOrNull()
                        }
                    } else null
                }

                if (legacyBlurBitmap != null) {
                    Image(
                        bitmap = legacyBlurBitmap!!,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = transformModifier
                    )
                } else {
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(spec.uri)
                            .crossfade(true)
                            .build(),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = transformModifier
                    )
                }
            }
        }

        // 深浅色自适应遮罩：保留 ClintGecko 原生对比度逻辑
        val dimFactor = imageDim / 100f
        if (!fullBrightness && dimFactor > 0f) {
            val scrimTop = (if (colors.isLight) 0.60f else 0.55f) * dimFactor
            val scrimBottom = (if (colors.isLight) 0.84f else 0.80f) * dimFactor
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { this.alpha = alpha }
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                colors.background.copy(alpha = scrimTop),
                                colors.background.copy(alpha = scrimBottom)
                            )
                        )
                    )
            )
        }
    }
}

@OptIn(UnstableApi::class)
@Composable
private fun VideoWallpaperPlayer(
    videoUri: String,
    isActive: Boolean,
    onFirstFrame: () -> Unit,
    onError: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var isResumed by remember { mutableStateOf(true) }
    var errorCount by remember(videoUri) { mutableIntStateOf(0) }
    val maxRetries = 3

    // 严格按 videoUri 记忆 ExoPlayer，避免 MainActivity.onResume 刷新 layout 时闪烁重建
    val exoPlayer = remember(videoUri) {
        val httpFactory = DefaultHttpDataSource.Factory()
            .setUserAgent(
                "Mozilla/5.0 (Linux; Android 14; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Mobile Safari/537.36"
            )
            .setAllowCrossProtocolRedirects(true)
        val dataSourceFactory = DefaultDataSource.Factory(context, httpFactory)
        val mediaSourceFactory = DefaultMediaSourceFactory(context).setDataSourceFactory(dataSourceFactory)

        ExoPlayer.Builder(context)
            .setMediaSourceFactory(mediaSourceFactory)
            .build()
            .apply {
                repeatMode = Player.REPEAT_MODE_ONE
                volume = 0f
                // 禁止抢占用户后台音乐焦点
                setAudioAttributes(AudioAttributes.DEFAULT, false)
                setMediaItem(MediaItem.fromUri(Uri.parse(videoUri)))
                addListener(object : Player.Listener {
                    override fun onRenderedFirstFrame() {
                        onFirstFrame()
                    }

                    override fun onPlayerError(error: PlaybackException) {
                        errorCount++
                        if (errorCount >= maxRetries) {
                            playWhenReady = false
                            stop()
                            onError()
                        } else {
                            prepare()
                            playWhenReady = isActive && isResumed
                        }
                    }
                })
                prepare()
                playWhenReady = isActive && isResumed
            }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> isResumed = true
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> isResumed = false
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(exoPlayer, isActive, isResumed) {
        val shouldPlay = isActive && isResumed
        exoPlayer.playWhenReady = shouldPlay
        if (shouldPlay && exoPlayer.playbackState == Player.STATE_IDLE) {
            exoPlayer.prepare()
        }
    }

    DisposableEffect(exoPlayer) {
        onDispose {
            exoPlayer.stop()
            exoPlayer.release()
        }
    }

    AndroidView(
        factory = { ctx ->
            (LayoutInflater.from(ctx).inflate(R.layout.view_wallpaper_player, null, false) as PlayerView).apply {
                player = exoPlayer
            }
        },
        update = { view ->
            if (view.player !== exoPlayer) {
                view.player = exoPlayer
            }
        },
        modifier = modifier
    )
}
