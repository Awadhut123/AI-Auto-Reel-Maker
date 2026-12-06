
package com.autoreel.ai

import android.content.Context
import android.net.Uri
import android.os.Handler
import android.os.Looper

import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.Transformer

import kotlinx.coroutines.CancellationException

import java.io.File
import java.util.concurrent.atomic.AtomicBoolean

@UnstableApi
object VideoEditor {

    private val mainHandler = Handler(Looper.getMainLooper())

    private var activeTransformer: Transformer? = null

    private var exportInProgress = false

    /**
     * Creates an EditedMediaItem with trimming and effects.
     */
    fun createEditedMediaItem(
        videoUri: Uri,
        startTimeMs: Long,
        endTimeMs: Long?,
        quality: VideoExportQuality,
        videoEffects: List<androidx.media3.common.Effect>
    ): EditedMediaItem {

        require(startTimeMs >= 0L) {
            "Start time cannot be negative."
        }

        if (endTimeMs != null) {
            require(endTimeMs > startTimeMs) {
                "End time must be greater than start time."
            }
        }

        val clippingConfiguration =
            MediaItem.ClippingConfiguration.Builder()
                .setStartPositionMs(startTimeMs)
                .apply {
                    if (endTimeMs != null) {
                        setEndPositionMs(endTimeMs)
                    }
                }
                .build()

        val mediaItem = MediaItem.Builder()
            .setUri(videoUri)
            .setClippingConfiguration(
                clippingConfiguration
            )
            .build()

        val resolutionEffect =
            VideoExportSettings.createResolutionEffect(
                quality
            )

        val finalEffects =
            buildList {
                addAll(videoEffects)
                add(resolutionEffect)
            }

        val effects = Effects(
            emptyList(),
            finalEffects
        )

        return EditedMediaItem.Builder(mediaItem)
            .setEffects(effects)
            .build()
    }

    /**
     * Exports the edited video.
     * Only one export is allowed at a time.
     */
    fun exportVideo(
        context: Context,
        editedMediaItem: EditedMediaItem,
        outputFile: File,
        onCompleted: (File) -> Unit,
        onExportError: (String) -> Unit,
        backgroundMusicUri: Uri? = null,
        musicVolume: Float = 1f
    ) {

        mainHandler.post {

            if (exportInProgress) {
                onExportError(
                    "Another video export is already running."
                )
                return@post
            }

            exportInProgress = true

            var transformer: Transformer? = null

            val callbackDelivered = AtomicBoolean(false)

            fun finishWithError(message: String) {

                if (!callbackDelivered.compareAndSet(false, true)) {
                    return
                }

                exportInProgress = false

                if (activeTransformer === transformer) {
                    activeTransformer = null
                }

                outputFile.delete()

                onExportError(message)
            }

            try {

                val parent = outputFile.parentFile

                if (parent != null && !parent.exists()) {
                    if (!parent.mkdirs()) {
                        throw IllegalStateException(
                            "Unable to create export directory."
                        )
                    }
                }

                if (outputFile.exists() && !outputFile.delete()) {
                    throw IllegalStateException(
                        "Unable to replace existing output file."
                    )
                }

                val finalEditedItem =
                    if (backgroundMusicUri != null) {

                        VideoMusicComposition.createComposition(
                            editedVideoItem = editedMediaItem,
                            musicUri = backgroundMusicUri,
                            musicVolume = musicVolume.coerceIn(0f, 1f)
                        )

                    } else {
                        null
                    }

                val builder =
                    Transformer.Builder(context.applicationContext)

                val currentTransformer =
                    builder.addListener(
                        object : Transformer.Listener {

                            override fun onCompleted(
                                composition: androidx.media3.transformer.Composition,
                                exportResult: ExportResult
                            ) {

                                if (!callbackDelivered.compareAndSet(false, true)) {
                                    return
                                }

                                exportInProgress = false

                                if (activeTransformer === transformer) {
                                    activeTransformer = null
                                }

                                if (
                                    !outputFile.exists() ||
                                    outputFile.length() <= 0L
                                ) {

                                    outputFile.delete()

                                    onExportError(
                                        "Export finished but output file is empty."
                                    )

                                } else {

                                    onCompleted(outputFile)
                                }
                            }

                            override fun onError(
                                composition: androidx.media3.transformer.Composition,
                                exportResult: ExportResult,
                                exportException: ExportException
                            ) {

                                finishWithError(
                                    exportException.message
                                        ?: "Video export failed."
                                )
                            }
                        }
                    )
                    .build()

                transformer = currentTransformer
                activeTransformer = currentTransformer

                if (finalEditedItem != null) {

                    currentTransformer.start(
                        finalEditedItem,
                        outputFile.absolutePath
                    )

                } else {

                    currentTransformer.start(
                        editedMediaItem,
                        outputFile.absolutePath
                    )
                }

            } catch (e: Exception) {

                finishWithError(
                    e.message ?: "Unable to start video export."
                )
            }
        }
    }
}
