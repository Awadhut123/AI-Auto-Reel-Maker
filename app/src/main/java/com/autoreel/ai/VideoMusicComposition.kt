
package com.autoreel.ai

import android.net.Uri

import androidx.media3.common.MediaItem
import androidx.media3.common.audio.DefaultGainProvider
import androidx.media3.common.audio.GainProcessor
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

        // Original video with its original audio.
        val videoSequence =
            EditedMediaItemSequence.withAudioAndVideoFrom(
                listOf(editedVideoItem)
            )

        // Apply volume control to background music.
        val musicEffects = Effects(
            listOf(
                GainProcessor(
                    DefaultGainProvider.Builder(safeVolume)
                        .build()
                )
            ),
            emptyList()
        )

        val musicItem = EditedMediaItem.Builder(
            MediaItem.fromUri(musicUri)
        )
            .setEffects(musicEffects)
            .build()

        // Loop background music until video ends.
        val musicSequence =
            EditedMediaItemSequence.withAudioFrom(
                listOf(musicItem)
            )
                .buildUpon()
                .setIsLooping(true)
                .build()

        // Mix video audio and background music.
        return Composition.Builder(
            videoSequence,
            musicSequence
        ).build()
    }
}
