
package com.autoreel.ai

import android.net.Uri

import androidx.media3.common.MediaItem
import androidx.media3.common.audio.ChannelMixingAudioProcessor
import androidx.media3.common.audio.ChannelMixingMatrix
import androidx.media3.common.util.UnstableApi
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.EditedMediaItemSequence
import androidx.media3.transformer.Effects

@UnstableApi
object VideoMusicComposition {

    fun createComposition(
        editedVideoItem: EditedMediaItem,
        musicUri: Uri,
        musicVolume: Float = 1f
    ): Composition {

        val safeVolume = musicVolume.coerceIn(0f, 1f)

        // Original video sequence
        val videoSequence =
            EditedMediaItemSequence.Builder(
                listOf(editedVideoItem)
            ).build()

        // Background music volume processor
        val volumeProcessor = ChannelMixingAudioProcessor()

        for (channelCount in 1..8) {

            val coefficients = FloatArray(
                channelCount * channelCount
            ) { index ->

                if (index / channelCount == index % channelCount) {
                    safeVolume
                } else {
                    0f
                }
            }

            val matrix = ChannelMixingMatrix(
                channelCount,
                channelCount,
                coefficients
            )

            volumeProcessor.putChannelMixingMatrix(matrix)
        }

        val musicEffects = Effects(
            listOf(volumeProcessor),
            emptyList()
        )

        // Music item
        val musicItem = EditedMediaItem.Builder(
            MediaItem.fromUri(musicUri)
        )
            .setEffects(musicEffects)
            .build()

        // Loop music until video ends
        val musicSequence =
            EditedMediaItemSequence.Builder(
                listOf(musicItem)
            )
                .setIsLooping(true)
                .build()

        return Composition.Builder(
            videoSequence,
            musicSequence
        ).build()
    }
}
