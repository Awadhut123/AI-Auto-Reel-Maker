
package com.autoreel.ai

import android.content.Context
import android.net.Uri
import androidx.media3.common.Effect
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.Transformer
import java.io.File

@UnstableApi
object VideoEditor {

    fun createEditedMediaItem(
        videoUri: Uri,
        startTimeMs: Long,
        endTimeMs: Long?,
        quality: VideoExportQuality,
        videoEffects: List<Effect>,
        keepOriginalAudio: Boolean = false
    ): EditedMediaItem {

        val safeStart = startTimeMs.coerceAtLeast(0L)

        val clippingBuilder =
            MediaItem.ClippingConfiguration.Builder()
                .setStartPositionMs(safeStart)

        if (endTimeMs != null && endTimeMs > safeStart) {
            clippingBuilder.setEndPositionMs(endTimeMs)
        }

        val mediaItem = MediaItem.Builder()
            .setUri(videoUri)
            .setClippingConfiguration(clippingBuilder.build())
            .build()

        val finalEffects = buildList {
            add(VideoExportSettings.createResolutionEffect(quality))
            addAll(videoEffects)
        }

        return EditedMediaItem.Builder(mediaItem)
            .setEffects(
                Effects(
                    emptyList(),
                    finalEffects
                )
            )
            .setRemoveAudio(!keepOriginalAudio)
            .build()
    }

    fun exportVideo(
        context: Context,
        editedMediaItem: EditedMediaItem,
        outputFile: File,
        onCompleted: (File) -> Unit,
        onExportError: (String) -> Unit,
        backgroundMusicTracks: List<VideoMusicTrack> = emptyList()
    ) {

        var transformer: Transformer? = null

        try {
            require(backgroundMusicTracks.size <= 4) {
                "Maximum 4 background music tracks are supported"
            }

            val parent = outputFile.parentFile
            if (parent != null && !parent.exists()) {
                check(parent.mkdirs()) {
                    "Unable to create export directory"
                }
            }

            if (outputFile.exists()) {
                check(outputFile.delete()) {
                    "Unable to replace existing export file"
                }
            }

            val listener = object : Transformer.Listener {

                override fun onCompleted(
                    composition: Composition,
                    exportResult: ExportResult
                ) {
                    if (outputFile.exists() && outputFile.length() > 0L) {
                        onCompleted(outputFile)
                    } else {
                        outputFile.delete()
                        onExportError("Export completed but output file is empty")
                    }
                }

                override fun onError(
                    composition: Composition,
                    exportResult: ExportResult,
                    exportException: ExportException
                ) {
                    outputFile.delete()

                    onExportError(
                        exportException.message
                            ?: "Video export failed"
                    )
                }
            }

            transformer = Transformer.Builder(context)
                .setVideoMimeType(MimeTypes.VIDEO_H264)
                .setAudioMimeType(MimeTypes.AUDIO_AAC)
                .addListener(listener)
                .build()

            if (backgroundMusicTracks.isNotEmpty()) {

                val composition =
                    VideoMusicComposition.createComposition(
                        editedVideoItem = editedMediaItem,
                        musicTracks = backgroundMusicTracks
                    )

                transformer.start(
                    composition,
                    outputFile.absolutePath
                )

            } else {

                transformer.start(
                    editedMediaItem,
                    outputFile.absolutePath
                )
            }

        } catch (exception: Exception) {

            outputFile.delete()

            onExportError(
                exception.message ?: "Unable to start video export"
            )
        }
    }
}
