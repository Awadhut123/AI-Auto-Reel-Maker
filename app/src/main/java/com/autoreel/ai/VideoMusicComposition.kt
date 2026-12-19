
package com.autoreel.ai

import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.EditedMediaItemSequence
import androidx.media3.transformer.Effects

@UnstableApi
object VideoMusicComposition {

    private const val MAX_MUSIC_TRACKS = 4

    fun createComposition(
        editedVideoItem: EditedMediaItem,
        musicTracks: List<VideoMusicTrack>
    ): Composition {

        require(musicTracks.size <= MAX_MUSIC_TRACKS) {
            "Maximum 4 background music tracks are supported"
        }

        val sequences =
            mutableListOf<EditedMediaItemSequence>()

        // Main video sequence: retain audio only if
        // VideoEditor created the item with original audio enabled.
        sequences.add(
            EditedMediaItemSequence.withAudioAndVideoFrom(
                listOf(editedVideoItem)
            )
        )

        // Each music track becomes a separate audio-only sequence.
        musicTracks.forEach { track ->

            val audioEffects = Effects(
                VideoAudioFormat.createAudioProcessors(
                    volume = track.volume
                ),
                emptyList()
            )

            val musicItem = EditedMediaItem.Builder(
                MediaItem.fromUri(track.uri)
            )
                .setEffects(audioEffects)
                .build()

            val musicSequence =
                EditedMediaItemSequence.withAudioFrom(
                    listOf(musicItem)
                )
                    .buildUpon()
                    .setIsLooping(true)
                    .build()

            sequences.add(musicSequence)
        }

        return Composition.Builder(sequences).build()
    }
}
