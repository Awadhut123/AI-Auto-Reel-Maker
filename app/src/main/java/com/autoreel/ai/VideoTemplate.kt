package com.autoreel.ai

import androidx.media3.common.Effect
import androidx.media3.common.util.UnstableApi

enum class VideoTemplate(
    val title: String,
    val description: String,
    val brightness: Float,
    val contrast: Float,
    val saturation: Float,
    val hue: Float,
    val lightness: Float
) {

    ORIGINAL(
        "Original",
        "Natural video colors",
        0f, 0f, 0f, 0f, 0f
    ),

    CINEMATIC(
        "Cinematic",
        "Moody cinematic look",
        -0.04f, 0.25f, -12f, -4f, -3f
    ),

    TRENDING(
        "Trending",
        "Bright social media look",
        0.08f, 0.15f, 20f, 0f, 4f
    ),

    AESTHETIC(
        "Aesthetic",
        "Soft aesthetic colors",
        0.10f, -0.08f, -8f, 5f, 8f
    ),

    FAST_BEAT(
        "Fast Beat",
        "High contrast energetic look",
        0.04f, 0.30f, 15f, 0f, 0f
    ),

    WARM(
        "Warm",
        "Warm color tone",
        0.04f, 0.08f, 8f, -12f, 3f
    ),

    COOL(
        "Cool",
        "Cool color tone",
        0f, 0.12f, -4f, 12f, -2f
    ),

    TRAVEL(
        "Travel",
        "Vibrant outdoor colors",
        0.08f, 0.18f, 18f, -3f, 3f
    ),

    PORTRAIT(
        "Portrait",
        "Soft natural portrait look",
        0.06f, -0.05f, -5f, 2f, 5f
    )
}

@UnstableApi
object VideoTemplateEffects {

    fun createEffects(
        template: VideoTemplate,
        brightness: Float = 0f,
        contrast: Float = 0f,
        saturation: Float = 0f,
        hue: Float = 0f,
        lightness: Float = 0f
    ): List<Effect> {

        return VideoEffects.createColorEffects(
            brightness = (
                template.brightness + brightness
            ).coerceIn(-1f, 1f),

            contrast = (
                template.contrast + contrast
            ).coerceIn(-1f, 1f),

            saturation = (
                template.saturation + saturation
            ).coerceIn(-100f, 100f),

            hue = (
                template.hue + hue
            ).coerceIn(-180f, 180f),

            lightness = (
                template.lightness + lightness
            ).coerceIn(-100f, 100f)
        )
    }
}