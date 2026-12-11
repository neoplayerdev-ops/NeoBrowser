package com.jhaiian.clint.browser.home

import com.jhaiian.clint.R

data class AnimatedWallpaperPreset(
    val id: String,
    val title: String,
    val category: String,
    val thumbUrl: String,
    val mediaUrl: String,
    val isVideo: Boolean = false
)

data class OnlineWallpaper(
    val id: String,
    val thumbUrl: String,
    val fullUrl: String,
    val description: String,
    val source: String,
    val isVideo: Boolean = false,
    val isGif: Boolean = false
)

val LIVE_ANIMATED_WALLPAPERS = listOf(
    AnimatedWallpaperPreset(
        id = "ocean_pexels",
        title = "Calm Ocean Waves",
        category = "Nature",
        thumbUrl = "https://images.unsplash.com/photo-1507525428034-b723cf961d3e?w=600&auto=format&fit=crop",
        mediaUrl = "https://videos.pexels.com/video-files/5853147/5853147-hd_2048_1080_30fps.mp4",
        isVideo = true
    ),
    AnimatedWallpaperPreset(
        id = "sunset_pexels",
        title = "Sunset Horizon",
        category = "Nature",
        thumbUrl = "https://images.unsplash.com/photo-1506815444479-bfdb1e96c566?w=600&auto=format&fit=crop",
        mediaUrl = "https://videos.pexels.com/video-files/11335978/11335978-hd_1920_1080_30fps.mp4",
        isVideo = true
    ),
    AnimatedWallpaperPreset(
        id = "sunlight_pexels",
        title = "Sunlight Through Trees",
        category = "Nature",
        thumbUrl = "https://images.unsplash.com/photo-1448375240586-882707db888b?w=600&auto=format&fit=crop",
        mediaUrl = "https://videos.pexels.com/video-files/11265968/11265968-hd_1920_1080_25fps.mp4",
        isVideo = true
    ),
    AnimatedWallpaperPreset(
        id = "city_pexels",
        title = "City Skyscrapers",
        category = "City",
        thumbUrl = "https://images.unsplash.com/photo-1477959858617-67f85cf4f1df?w=600&auto=format&fit=crop",
        mediaUrl = "https://videos.pexels.com/video-files/12685044/12685044-hd_1920_1080_30fps.mp4",
        isVideo = true
    ),
    AnimatedWallpaperPreset(
        id = "rainy_night_pexels",
        title = "Rainy Night City",
        category = "City",
        thumbUrl = "https://images.unsplash.com/photo-1519692933481-e162a57d6721?w=600&auto=format&fit=crop",
        mediaUrl = "https://videos.pexels.com/video-files/855432/855432-hd_1840_1034_25fps.mp4",
        isVideo = true
    ),
    AnimatedWallpaperPreset(
        id = "abstract_pexels",
        title = "Abstract Colors",
        category = "Abstract",
        thumbUrl = "https://images.unsplash.com/photo-1550684848-fac1c5b4e853?w=600&auto=format&fit=crop",
        mediaUrl = "https://videos.pexels.com/video-files/10881637/10881637-hd_1920_1080_25fps.mp4",
        isVideo = true
    ),
    AnimatedWallpaperPreset(
        id = "plants_pexels",
        title = "Plants by River",
        category = "Nature",
        thumbUrl = "https://images.unsplash.com/photo-1500382017468-9049fed747ef?w=600&auto=format&fit=crop",
        mediaUrl = "https://videos.pexels.com/video-files/1208094/1208094-hd_1920_1080_30fps.mp4",
        isVideo = true
    ),
    AnimatedWallpaperPreset(
        id = "woods_pexels",
        title = "Walking in Woods",
        category = "Nature",
        thumbUrl = "https://images.unsplash.com/photo-1470071459604-3b5ec3a7fe05?w=600&auto=format&fit=crop",
        mediaUrl = "https://videos.pexels.com/video-files/8424070/8424070-hd_1920_1080_30fps.mp4",
        isVideo = true
    ),
    AnimatedWallpaperPreset(
        id = "pinterest_hls",
        title = "Pinterest City Clip",
        category = "City",
        thumbUrl = "https://images.unsplash.com/photo-1518709268805-4e9042af9f23?w=600&auto=format&fit=crop",
        mediaUrl = "https://v1.pinimg.com/videos/iht/hls/d0/b6/93/d0b69328b1f41ad0271fe4374baa688b.m3u8",
        isVideo = true
    ),
    AnimatedWallpaperPreset(
        id = "blue_sea_pexels",
        title = "Blue Sea Waves",
        category = "Nature",
        thumbUrl = "https://images.unsplash.com/photo-1506703719100-a0f3a48c0f86?w=600&auto=format&fit=crop",
        mediaUrl = "https://videos.pexels.com/video-files/5668625/5668625-hd_2048_1080_30fps.mp4",
        isVideo = true
    ),
    AnimatedWallpaperPreset(
        id = "matrix_rain",
        title = "Matrix Digital Code",
        category = "Sci-Fi",
        thumbUrl = "https://images.unsplash.com/photo-1526374965328-7f61d4dc18c5?w=600&auto=format&fit=crop",
        mediaUrl = "https://media.giphy.com/media/v1.Y2lkPTc5MGI3NjExdW9uaXZ4OWYwNGd1bmM1c3Q4ZGFzeXJ4NnM2azE5enptcW5vdDVzdiZlcD12MV9pbnRlcm5hbF9naWZfYnlfaWQmY3Q9Zw/L1R1tvI9svkIWwpVYr/giphy.gif",
        isVideo = false
    ),
    AnimatedWallpaperPreset(
        id = "lofi_cafe",
        title = "Lo-Fi Coffee Shop",
        category = "Lo-Fi",
        thumbUrl = "https://images.unsplash.com/photo-1501339847302-ac426a4a7cbb?w=600&auto=format&fit=crop",
        mediaUrl = "https://media.giphy.com/media/v1.Y2lkPTc5MGI3NjExOHpucjNlOWRxeWFvZmVudDFndDFjcHZtZ3d1NHEycDdmcDduYmsyeCZlcD12MV9pbnRlcm5hbF9naWZfYnlfaWQmY3Q9Zw/d480lR5b5h8k9X0M/giphy.gif",
        isVideo = false
    )
)

val PRESET_STATIC_WALLPAPERS = listOf(
    "https://images.unsplash.com/photo-1618005182384-a83a8bd57fbe?q=80&w=600&auto=format&fit=crop",
    "https://images.unsplash.com/photo-1550684848-fac1c5b4e853?q=80&w=600&auto=format&fit=crop",
    "https://images.unsplash.com/photo-1579546929518-9e396f3cc809?q=80&w=600&auto=format&fit=crop",
    "https://images.unsplash.com/photo-1558591710-4b4a1ae0f04d?q=80&w=600&auto=format&fit=crop",
    "https://images.unsplash.com/photo-1528459801416-a9e53bbf4e17?q=80&w=600&auto=format&fit=crop",
    "https://images.unsplash.com/photo-1604871000636-074fa5117945?q=80&w=600&auto=format&fit=crop",
    "https://images.unsplash.com/photo-1563089145-599997674d42?q=80&w=600&auto=format&fit=crop",
    "https://images.unsplash.com/photo-1541701494587-cb58502866ab?q=80&w=600&auto=format&fit=crop"
)

val WALLPAPER_CATEGORIES = listOf(
    "live_wallpapers",
    "featured",
    "nature",
    "space",
    "abstract",
    "city",
    "ocean",
    "minimal",
    "dark",
    "neon",
    "mountain",
    "flowers",
    "technology"
)

fun wallpaperCategoryLabelRes(key: String): Int = when (key) {
    "live_wallpapers" -> R.string.wallpaper_cat_live
    "featured" -> R.string.wallpaper_cat_featured
    "nature" -> R.string.wallpaper_cat_nature
    "space" -> R.string.wallpaper_cat_space
    "abstract" -> R.string.wallpaper_cat_abstract
    "city" -> R.string.wallpaper_cat_city
    "ocean" -> R.string.wallpaper_cat_ocean
    "minimal" -> R.string.wallpaper_cat_minimal
    "dark" -> R.string.wallpaper_cat_dark
    "neon" -> R.string.wallpaper_cat_neon
    "mountain" -> R.string.wallpaper_cat_mountains
    "flowers" -> R.string.wallpaper_cat_flowers
    else -> R.string.wallpaper_cat_technology
}

fun generateCategoryWallpapers(categoryKey: String, count: Int = 48): List<OnlineWallpaper> {
    if (categoryKey == "live_wallpapers") {
        return LIVE_ANIMATED_WALLPAPERS.map { preset ->
            val src = when {
                preset.mediaUrl.contains("pexels.com") -> "Pexels Video"
                preset.mediaUrl.contains("giphy.com") -> "Giphy GIF"
                preset.mediaUrl.contains("pinimg.com") -> "HLS Stream"
                else -> "Live Media"
            }
            OnlineWallpaper(
                id = preset.id,
                thumbUrl = preset.thumbUrl,
                fullUrl = preset.mediaUrl,
                description = preset.title,
                source = src,
                isVideo = preset.isVideo,
                isGif = !preset.isVideo
            )
        }
    }
    return (1..count).map { index ->
        val seed = "${categoryKey}_$index"
        OnlineWallpaper(
            id = seed,
            thumbUrl = "https://picsum.photos/seed/$seed/400/600",
            fullUrl = "https://picsum.photos/seed/$seed/1600/2560",
            description = categoryKey.replaceFirstChar { it.uppercase() },
            source = "Picsum Photos"
        )
    }
}
