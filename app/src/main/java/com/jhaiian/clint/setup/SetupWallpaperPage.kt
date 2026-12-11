package com.jhaiian.clint.setup

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.HideImage
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.jhaiian.clint.R
import com.jhaiian.clint.browser.home.HomeWallpaperLayer
import com.jhaiian.clint.browser.home.LIVE_ANIMATED_WALLPAPERS
import com.jhaiian.clint.browser.home.PRESET_STATIC_WALLPAPERS
import com.jhaiian.clint.browser.home.WallpaperMediaType
import com.jhaiian.clint.browser.home.WallpaperSpec
import com.jhaiian.clint.browser.home.defaultBundledWallpaperUri
import com.jhaiian.clint.browser.home.detectWallpaperMediaType
import com.jhaiian.clint.ui.theme.LocalClintColors

@Composable
internal fun SetupWallpaperPage(state: SetupUiState, metrics: PageMetrics, scrollState: ScrollState) {
    val context = LocalContext.current
    val haptics = rememberSetupHaptics()
    val bundledUri = remember(context) { defaultBundledWallpaperUri(context) }

    val mediaPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            haptics.confirm()
            state.wallpaperMode = "local"
            state.wallpaperUri = uri.toString()
            state.wallpaperThumb = ""
        }
    }

    val previewSpec: WallpaperSpec? = when (state.wallpaperMode) {
        "none" -> null
        "local", "preset" -> state.wallpaperUri.takeIf { it.isNotBlank() }?.let { uri ->
            WallpaperSpec(
                uri = uri,
                type = detectWallpaperMediaType(context, uri),
                thumbUrl = state.wallpaperThumb.ifBlank { null }
            )
        }
        else -> WallpaperSpec(uri = bundledUri, type = WallpaperMediaType.STATIC)
    }

    SetupPage(
        metrics,
        scrollState,
        hero = { heroModifier ->
            Box(
                modifier = heroModifier.padding(top = 18.dp, bottom = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                SetupWallpaperHeroPreview(
                    spec = previewSpec,
                    height = metrics.heroHeight
                )
            }
        }
    ) {
        PageHeader(
            stringResource(R.string.setup_wallpaper_title),
            stringResource(R.string.setup_wallpaper_subtitle),
            metrics
        )
        Spacer(Modifier.height(14.dp))

        LazyRow(
            contentPadding = PaddingValues(horizontal = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .rise(2)
        ) {
            // 默认内置离线壁纸
            item {
                SetupWallpaperCard(
                    title = stringResource(R.string.setup_wallpaper_default),
                    imageModel = bundledUri,
                    selected = state.wallpaperMode == "bundled",
                    isLive = false,
                    onClick = {
                        haptics.tick()
                        state.wallpaperMode = "bundled"
                        state.wallpaperUri = ""
                        state.wallpaperThumb = ""
                    }
                )
            }

            // 本地相册（静态图 / GIF / 视频）
            item {
                SetupWallpaperActionCard(
                    title = stringResource(R.string.setup_wallpaper_local),
                    icon = Icons.Filled.AddPhotoAlternate,
                    selected = state.wallpaperMode == "local",
                    onClick = {
                        haptics.click()
                        mediaPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
                    }
                )
            }

            // 纯色无壁纸
            item {
                SetupWallpaperActionCard(
                    title = stringResource(R.string.setup_wallpaper_none),
                    icon = Icons.Filled.HideImage,
                    selected = state.wallpaperMode == "none",
                    onClick = {
                        haptics.tick()
                        state.wallpaperMode = "none"
                        state.wallpaperUri = ""
                        state.wallpaperThumb = ""
                    }
                )
            }

            // 精选动态壁纸（视频 / GIF）
            items(LIVE_ANIMATED_WALLPAPERS.take(4), key = { it.id }) { preset ->
                SetupWallpaperCard(
                    title = preset.title,
                    imageModel = preset.thumbUrl,
                    selected = state.wallpaperMode == "preset" && state.wallpaperUri == preset.mediaUrl,
                    isLive = true,
                    onClick = {
                        haptics.tick()
                        state.wallpaperMode = "preset"
                        state.wallpaperUri = preset.mediaUrl
                        state.wallpaperThumb = preset.thumbUrl
                    }
                )
            }

            // 精选静态壁纸
            items(PRESET_STATIC_WALLPAPERS.take(4)) { url ->
                SetupWallpaperCard(
                    title = null,
                    imageModel = url,
                    selected = state.wallpaperMode == "preset" && state.wallpaperUri == url,
                    isLive = false,
                    onClick = {
                        haptics.tick()
                        state.wallpaperMode = "preset"
                        state.wallpaperUri = url
                        state.wallpaperThumb = url
                    }
                )
            }
        }
    }
}

@Composable
private fun SetupWallpaperHeroPreview(spec: WallpaperSpec?, height: Dp, modifier: Modifier = Modifier) {
    val colors = LocalClintColors.current
    val previewHeight = (height * 1.05f).coerceIn(210.dp, 275.dp)
    val previewWidth = previewHeight * 0.58f

    Surface(
        shape = RoundedCornerShape(26.dp),
        border = BorderStroke(2.dp, colors.divider),
        shadowElevation = 8.dp,
        color = colors.background,
        modifier = modifier.size(previewWidth, previewHeight)
    ) {
        Box(modifier = Modifier.fillMaxSize().clipToBounds()) {
            if (spec != null) {
                HomeWallpaperLayer(
                    spec = spec,
                    colors = colors,
                    imageDim = 50,
                    fullBrightness = false,
                    imageBlur = 0,
                    imageParallax = false,
                    scrollOffsetPx = 0f,
                    isActive = true,
                    previewOnly = false
                )
            }
            Column(
                modifier = Modifier.fillMaxSize().padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = stringResource(R.string.app_name),
                    color = colors.onSurface,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(14.dp))
                Surface(
                    color = colors.addressBarColor,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, colors.divider),
                    modifier = Modifier.fillMaxWidth().height(30.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = null,
                            tint = colors.primary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    repeat(3) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(RoundedCornerShape(7.dp))
                                .background(colors.cardBackground.copy(alpha = 0.86f))
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SetupWallpaperCard(
    title: String?,
    imageModel: Any,
    selected: Boolean,
    isLive: Boolean,
    onClick: () -> Unit
) {
    val colors = LocalClintColors.current
    Box(
        modifier = Modifier
            .width(96.dp)
            .aspectRatio(0.68f)
            .clip(RoundedCornerShape(16.dp))
            .background(colors.cardBackground)
            .border(
                width = if (selected) 2.5.dp else 1.dp,
                color = if (selected) colors.primary else colors.divider,
                shape = RoundedCornerShape(16.dp)
            )
            .clickable(onClick = onClick)
    ) {
        AsyncImage(
            model = imageModel,
            contentDescription = title,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        if (isLive) {
            Surface(
                color = Color.Black.copy(alpha = 0.65f),
                shape = RoundedCornerShape(6.dp),
                modifier = Modifier.align(Alignment.TopStart).padding(6.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = Color(0xFFFFD700), modifier = Modifier.size(11.dp))
                    Text(stringResource(R.string.setup_wallpaper_live_badge), color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        if (selected) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(colors.primary),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.Check, contentDescription = null, tint = colors.onPrimary, modifier = Modifier.size(13.dp))
            }
        }
        if (!title.isNullOrBlank()) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.55f))
                    .padding(horizontal = 6.dp, vertical = 4.dp)
            ) {
                Text(
                    text = title,
                    color = Color.White,
                    fontSize = 10.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun SetupWallpaperActionCard(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit
) {
    val colors = LocalClintColors.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .width(96.dp)
            .aspectRatio(0.68f)
            .clip(RoundedCornerShape(16.dp))
            .background(colors.cardBackground)
            .border(
                width = if (selected) 2.5.dp else 1.dp,
                color = if (selected) colors.primary else colors.divider,
                shape = RoundedCornerShape(16.dp)
            )
            .clickable(onClick = onClick)
            .padding(8.dp)
    ) {
        Icon(icon, contentDescription = null, tint = colors.primary, modifier = Modifier.size(26.dp))
        Spacer(Modifier.height(8.dp))
        Text(
            text = title,
            color = colors.onSurface,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}
