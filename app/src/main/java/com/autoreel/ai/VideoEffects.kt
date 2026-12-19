package com.autoreel.ai

import androidx.media3.common.Effect
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.Brightness
import androidx.media3.effect.Contrast
import androidx.media3.effect.HslAdjustment
import androidx.media3.effect.Presentation

@UnstableApi
object VideoEffects {

    fun createVerticalReelEffect(): Effect {
        return Presentation.createForAspectRatio(
            9f / 16f,
            Presentation.LAYOUT_SCALE_TO_FIT_WITH_CROP
        )
    }

    fun createColorEffects(
        brightness: Float = 0f,
        contrast: Float = 0f,
        saturation: Float = 0f,
        hue: Float = 0f,
        lightness: Float = 0f
    ): List<Effect> {

        val effects = mutableListOf<Effect>()

        val safeBrightness =
            brightness.coerceIn(-1f, 1f)

        val safeContrast =
            contrast.coerceIn(-1f, 1f)

        val safeSaturation =
            saturation.coerceIn(-100f, 100f)

        val safeHue =
            hue.coerceIn(-180f, 180f)

        val safeLightness =
            lightness.coerceIn(-100f, 100f)

        if (safeBrightness != 0f) {
            effects.add(
                Brightness(safeBrightness)
            )
        }

        if (safeContrast != 0f) {
            effects.add(
                Contrast(safeContrast)
            )
        }

        if (
            safeSaturation != 0f ||
            safeHue != 0f ||
            safeLightness != 0f
        ) {

            effects.add(
                HslAdjustment.Builder()
                    .adjustHue(safeHue)
                    .adjustSaturation(safeSaturation)
                    .adjustLightness(safeLightness)
                    .build()
            )
        }

        return effects
    }

    fun createEffects(
        verticalReel: Boolean = true,
        brightness: Float = 0f,
        contrast: Float = 0f,
        saturation: Float = 0f,
        hue: Float = 0f,
        lightness: Float = 0f
    ): List<Effect> {

        return buildList {

            if (verticalReel) {
                add(createVerticalReelEffect())
            }

            addAll(
                createColorEffects(
                    brightness = brightness,
                    contrast = contrast,
                    saturation = saturation,
                    hue = hue,
                    lightness = lightness
                )
            )
        }
    }
}