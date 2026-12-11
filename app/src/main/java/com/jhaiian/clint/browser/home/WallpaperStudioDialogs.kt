package com.jhaiian.clint.browser.home

import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Gif
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.decode.GifDecoder
import coil.decode.ImageDecoderDecoder
import coil.request.ImageRequest
import com.jhaiian.clint.R
import com.jhaiian.clint.ui.theme.LocalClintColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WallpaperEditorScreen(
    spec: WallpaperSpec,
    initialDim: Int,
    initialBlur: Int,
    onDismiss: () -> Unit,
    onApply: (scale: Float, offsetX: Float, offsetY: Float, dim: Int, blur: Int) -> Unit
) {
    BackHandler { onDismiss() }
    val colors = LocalClintColors.current
    val density = LocalDensity.current
    var tempScale by remember(spec.uri) { mutableFloatStateOf(spec.scale.coerceIn(1f, 3f)) }
    var tempOffsetX by remember(spec.uri) { mutableFloatStateOf(spec.offsetX.coerceIn(-1f, 1f)) }
    var tempOffsetY by remember(spec.uri) { mutableFloatStateOf(spec.offsetY.coerceIn(-1f, 1f)) }
    var tempDim by remember(spec.uri) { mutableIntStateOf(initialDim.coerceIn(0, 100)) }
    var tempBlur by remember(spec.uri) { mutableIntStateOf(initialBlur.coerceIn(0, 100)) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        stringResource(R.string.wallpaper_customize_title),
                        color = colors.onSurface,
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = null, tint = colors.onSurface)
                    }
                },
                actions = {
                    TextButton(onClick = { onApply(tempScale, tempOffsetX, tempOffsetY, tempDim, tempBlur) }) {
                        Text(
                            stringResource(R.string.wallpaper_editor_apply),
                            color = colors.primary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = colors.background)
            )
        },
        containerColor = colors.background
    ) { pv ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(pv)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Surface(
                modifier = Modifier.width(240.dp).aspectRatio(9f / 16f),
                shape = RoundedCornerShape(28.dp),
                border = BorderStroke(3.dp, colors.divider),
                shadowElevation = 8.dp,
                color = colors.background
            ) {
                BoxWithConstraints(modifier = Modifier.fillMaxSize().clipToBounds()) {
                    val widthPx = with(density) { maxWidth.toPx() }
                    val heightPx = with(density) { maxHeight.toPx() }

                    HomeWallpaperLayer(
                        spec = spec.copy(scale = tempScale, offsetX = tempOffsetX, offsetY = tempOffsetY),
                        colors = colors,
                        imageDim = tempDim,
                        fullBrightness = false,
                        imageBlur = tempBlur,
                        imageParallax = false,
                        scrollOffsetPx = 0f,
                        isActive = true,
                        previewOnly = false
                    )

                    // 使用归一化偏移（-1..1），并在 1.0x 拖动时自动微放大到 1.15x 留出平移余量，确保首次拖动即刻生效且不露边
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(widthPx, heightPx) {
                                detectDragGestures { change, drag ->
                                    change.consume()
                                    if (tempScale < 1.15f) {
                                        tempScale = 1.15f
                                    }
                                    val maxPanX = ((tempScale - 1f) * widthPx / 2f).coerceAtLeast(1f)
                                    val maxPanY = ((tempScale - 1f) * heightPx / 2f).coerceAtLeast(1f)
                                    tempOffsetX = (tempOffsetX + drag.x / maxPanX).coerceIn(-1f, 1f)
                                    tempOffsetY = (tempOffsetY + drag.y / maxPanY).coerceIn(-1f, 1f)
                                }
                            }
                    )

                    Surface(
                        color = Color.Black.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 10.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.wallpaper_drag_reposition),
                            color = Color.White,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Surface(
                color = colors.cardBackground,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, colors.divider),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    EditorSliderRow(
                        label = stringResource(R.string.wallpaper_zoom_scale),
                        valueText = String.format("%.1fx", tempScale),
                        value = tempScale,
                        range = 1f..3f,
                        onValueChange = { tempScale = it }
                    )
                    EditorSliderRow(
                        label = stringResource(R.string.homepage_image_blur_title),
                        valueText = stringResource(R.string.homepage_percent_value, tempBlur),
                        value = tempBlur.toFloat(),
                        range = 0f..100f,
                        onValueChange = { tempBlur = it.toInt() }
                    )
                    EditorSliderRow(
                        label = stringResource(R.string.homepage_image_dim_title),
                        valueText = stringResource(R.string.homepage_percent_value, tempDim),
                        value = tempDim.toFloat(),
                        range = 0f..100f,
                        onValueChange = { tempDim = it.toInt() }
                    )
                    Button(
                        onClick = {
                            tempScale = 1f
                            tempOffsetX = 0f
                            tempOffsetY = 0f
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.surfaceVariant,
                            contentColor = colors.onSurface
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.wallpaper_reset_position))
                    }
                }
            }
        }
    }
}

@Composable
private fun EditorSliderRow(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    val colors = LocalClintColors.current
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, color = colors.onSurface, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            Text(valueText, color = colors.primary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = colors.primary,
                activeTrackColor = colors.primary
            )
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun OnlineWallpaperGalleryScreen(
    currentUri: String?,
    onBack: () -> Unit,
    onApplyWallpaper: (spec: WallpaperSpec) -> Unit,
    onEditWallpaper: (spec: WallpaperSpec) -> Unit
) {
    BackHandler { onBack() }
    val colors = LocalClintColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    var selectedCategoryIndex by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var activeSearch by remember { mutableStateOf("") }
    var downloadingId by remember { mutableStateOf<String?>(null) }
    val downloadFailedText = stringResource(R.string.wallpaper_download_failed)
    val appliedText = stringResource(R.string.wallpaper_applied_toast)
    val fallbackStreamText = stringResource(R.string.wallpaper_using_online_toast)

    val wallpapers = remember(selectedCategoryIndex, activeSearch) {
        if (activeSearch.isNotBlank()) {
            generateCategoryWallpapers(activeSearch.trim(), 48)
        } else {
            generateCategoryWallpapers(WALLPAPER_CATEGORIES[selectedCategoryIndex], 48)
        }
    }

    Scaffold(
        topBar = {
            Column(modifier = Modifier.fillMaxWidth().background(colors.background)) {
                TopAppBar(
                    title = {
                        Text(
                            stringResource(R.string.wallpaper_gallery_title),
                            color = colors.onSurface,
                            fontWeight = FontWeight.Bold
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, tint = colors.onSurface)
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = colors.background)
                )
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text(stringResource(R.string.wallpaper_search_hint), fontSize = 14.sp) },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(20.dp)) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = {
                                searchQuery = ""
                                activeSearch = ""
                            }) {
                                Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(18.dp))
                            }
                        }
                    },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = {
                        activeSearch = searchQuery
                        focusManager.clearFocus()
                    }),
                    singleLine = true,
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(WALLPAPER_CATEGORIES) { index, key ->
                        val selected = selectedCategoryIndex == index && activeSearch.isEmpty()
                        Surface(
                            shape = CircleShape,
                            color = if (selected) colors.primary else colors.cardBackground,
                            border = if (!selected) BorderStroke(1.dp, colors.divider) else null,
                            modifier = Modifier.clickable {
                                selectedCategoryIndex = index
                                activeSearch = ""
                                searchQuery = ""
                            }
                        ) {
                            Text(
                                text = stringResource(wallpaperCategoryLabelRes(key)),
                                color = if (selected) colors.onPrimary else colors.onSurface,
                                fontSize = 13.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
                HorizontalDivider(color = colors.divider)
            }
        },
        containerColor = colors.background
    ) { pv ->
        LazyVerticalGrid(
            columns = GridCells.Adaptive(156.dp),
            contentPadding = PaddingValues(14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize().padding(pv)
        ) {
            items(wallpapers, key = { it.id }) { item ->
                val isDownloading = downloadingId == item.id
                val isSelected = currentUri == item.fullUrl
                val mediaType = when {
                    item.isVideo -> WallpaperMediaType.VIDEO
                    item.isGif -> WallpaperMediaType.GIF
                    else -> WallpaperMediaType.STATIC
                }
                val tileModel: Any = if (item.isGif) {
                    remember(item.fullUrl) {
                        ImageRequest.Builder(context)
                            .data(item.fullUrl)
                            .decoderFactory(
                                if (Build.VERSION.SDK_INT >= 28) ImageDecoderDecoder.Factory()
                                else GifDecoder.Factory()
                            )
                            .crossfade(true)
                            .build()
                    }
                } else {
                    item.thumbUrl
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(0.68f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(colors.cardBackground)
                        .border(
                            width = if (isSelected) 2.5.dp else 1.dp,
                            color = if (isSelected) colors.primary else colors.divider,
                            shape = RoundedCornerShape(16.dp)
                        )
                        .combinedClickable(
                            onClick = {
                                if (downloadingId != null) return@combinedClickable
                                scope.launch {
                                    downloadingId = item.id
                                    val cached = withContext(Dispatchers.IO) { downloadWallpaperToCache(context, item.fullUrl) }
                                    downloadingId = null
                                    val resolved = cached ?: item.fullUrl
                                    val msg = if (cached != null) appliedText else fallbackStreamText
                                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                    onApplyWallpaper(WallpaperSpec(resolved, mediaType, item.thumbUrl))
                                }
                            },
                            onLongClick = {
                                if (downloadingId != null) return@combinedClickable
                                scope.launch {
                                    downloadingId = item.id
                                    val cached = withContext(Dispatchers.IO) { downloadWallpaperToCache(context, item.fullUrl) }
                                    downloadingId = null
                                    if (cached != null) {
                                        onEditWallpaper(WallpaperSpec(cached, mediaType, item.thumbUrl))
                                    } else {
                                        Toast.makeText(context, downloadFailedText, Toast.LENGTH_SHORT).show()
                                    }
                                }
                            }
                        )
                ) {
                    AsyncImage(
                        model = tileModel,
                        contentDescription = item.description,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    if (item.isVideo || item.isGif) {
                        Surface(
                            color = Color.Black.copy(alpha = 0.68f),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.align(Alignment.TopStart).padding(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = if (item.isVideo) Icons.Filled.PlayArrow else Icons.Filled.Gif,
                                    contentDescription = null,
                                    tint = Color(0xFFFFD700),
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = item.description,
                                    color = Color.White,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    if (isDownloading) {
                        Box(
                            modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.45f)),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = colors.primary, modifier = Modifier.size(28.dp), strokeWidth = 2.5.dp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun WallpaperCustomUrlDialog(
    onDismiss: () -> Unit,
    onApply: (WallpaperSpec) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var urlText by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    val appliedText = stringResource(R.string.wallpaper_applied_toast)
    val fallbackStreamText = stringResource(R.string.wallpaper_using_online_toast)

    AlertDialog(
        onDismissRequest = { if (!loading) onDismiss() },
        title = { Text(stringResource(R.string.wallpaper_custom_url_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.wallpaper_custom_url_desc), fontSize = 13.sp)
                OutlinedTextField(
                    value = urlText,
                    onValueChange = { urlText = it },
                    placeholder = { Text(stringResource(R.string.wallpaper_custom_url_placeholder)) },
                    singleLine = true,
                    enabled = !loading,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                enabled = !loading && urlText.trim().isNotEmpty(),
                onClick = {
                    val clean = urlText.trim()
                    scope.launch {
                        loading = true
                        val cached = withContext(Dispatchers.IO) { downloadWallpaperToCache(context, clean) }
                        loading = false
                        val resolved = cached ?: clean
                        val type = detectWallpaperMediaType(context, clean)
                        Toast.makeText(
                            context,
                            if (cached != null) appliedText else fallbackStreamText,
                            Toast.LENGTH_SHORT
                        ).show()
                        onApply(WallpaperSpec(resolved, type))
                    }
                }
            ) {
                if (loading) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                } else {
                    Text(stringResource(R.string.wallpaper_apply))
                }
            }
        },
        dismissButton = {
            TextButton(enabled = !loading, onClick = onDismiss) {
                Text(stringResource(android.R.string.cancel))
            }
        }
    )
}
