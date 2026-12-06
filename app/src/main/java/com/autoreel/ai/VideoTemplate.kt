
package com.autoreel.ai

import androidx.media3.common.Effect
import androidx.media3.common.util.UnstableApi

enum class VideoTemplate(
    val title: String,
    val description: String,
    val brightness: Float,
    val contrast: Float,
    val saturation: Float
) {
    ORIGINAL(
        "Original",
        "Original video look",
        0f, 0f, 0f
    ),
    TRENDING(
        "Trending",
        "Bright and vibrant",
        0.05f, 0.15f, 18f
    ),
    CINEMATIC(
        "Cinematic",
        "Dramatic cinematic look",
        -0.08f, 0.25f, -12f
    ),
    AESTHETIC(
        "Aesthetic",
        "Soft and clean look",
        0.08f, -0.08f, -8f
    ),
    FAST_BEAT(
        "Fast Beat",
        "High contrast vibrant look",
        0.03f, 0.30f, 25f
    )
}

@UnstableApi
object VideoTemplateEffects {

    fun createEffects(
        template: VideoTemplate,
        brightness: Float = 0f,
        contrast: Float = 0f,
        saturation: Float = 0f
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
            ).coerceIn(-100f, 100f)
        )
    }
}
