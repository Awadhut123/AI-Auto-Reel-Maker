
package com.autoreel.ai

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.media.MediaMetadataRetriever
import android.media.MediaMetadataRetriever.METADATA_KEY_DURATION
import android.widget.Toast

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

import androidx.media3.common.util.UnstableApi

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

import java.io.File
import java.io.IOException

private fun saveVideoToGallery(
    context: Context,
    sourceFile: File
): Uri {

    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
        throw UnsupportedOperationException(
            "Gallery saving requires Android 10 or newer."
        )
    }

    if (!sourceFile.exists() ||
        !sourceFile.isFile ||
        sourceFile.length() <= 0L
    ) {
        throw IOException("Exported video file not found or empty.")
    }

    val resolver = context.contentResolver

    val contentValues = ContentValues().apply {
        put(
            MediaStore.MediaColumns.DISPLAY_NAME,
            sourceFile.name
        )
        put(
            MediaStore.MediaColumns.MIME_TYPE,
            "video/mp4"
        )
        put(
            MediaStore.MediaColumns.RELATIVE_PATH,
            "${Environment.DIRECTORY_MOVIES}/AutoReel AI"
        )
        put(
            MediaStore.MediaColumns.IS_PENDING,
            1
        )
    }

    val videoUri = resolver.insert(
        MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
        contentValues
    ) ?: throw IOException("Unable to create Gallery video.")

    try {

        val outputStream = resolver.openOutputStream(
            videoUri,
            "w"
        ) ?: throw IOException("Unable to open Gallery file.")

        outputStream.use { output ->
            sourceFile.inputStream().use { input ->
                input.copyTo(output)
            }
        }

        val completedValues = ContentValues().apply {
            put(MediaStore.MediaColumns.IS_PENDING, 0)
        }

        val updatedRows = resolver.update(
            videoUri,
            completedValues,
            null,
            null
        )

        if (updatedRows <= 0) {
            throw IOException("Unable to complete Gallery save.")
        }

        return videoUri

    } catch (e: Exception) {
        resolver.delete(videoUri, null, null)
        throw e
    }
}

@OptIn(UnstableApi::class)
@Composable
fun VideoEditorScreen(
    videoFile: File,
    onExportCompleted: (File) -> Unit
) {

    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    // VIDEO DURATION

    var durationMs by remember(videoFile) {
        mutableLongStateOf(-1L)
    }

    LaunchedEffect(videoFile) {

        durationMs = withContext(Dispatchers.IO) {

            val retriever = MediaMetadataRetriever()

            try {
                retriever.setDataSource(videoFile.absolutePath)

                retriever.extractMetadata(
                    METADATA_KEY_DURATION
                )?.toLongOrNull() ?: 0L

            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                0L
            } finally {
                try {
                    retriever.release()
                } catch (_: Exception) {
                }
            }
        }
    }

    if (durationMs < 0L) {
        Text("Reading video duration...")
        return
    }

    if (durationMs == 0L) {
        Text("Unable to read video duration.")
        return
    }

    val durationSeconds = durationMs / 1000f
    val canTrim = durationMs >= 2000L

    // TRIMMING

    var startSeconds by remember(videoFile) {
        mutableFloatStateOf(0f)
    }

    var endSeconds by remember(videoFile) {
        mutableFloatStateOf(durationSeconds)
    }

    // COLOR CORRECTION

    var brightness by remember(videoFile) {
        mutableFloatStateOf(0f)
    }

    var contrast by remember(videoFile) {
        mutableFloatStateOf(0f)
    }

    var saturation by remember(videoFile) {
        mutableFloatStateOf(0f)
    }

    var hue by remember(videoFile) {
        mutableFloatStateOf(0f)
    }

    var lightness by remember(videoFile) {
        mutableFloatStateOf(0f)
    }

    // BACKGROUND EFFECT

    var backgroundBlur by remember(videoFile) {
        mutableStateOf(false)
    }

    // EXPORT SETTINGS

    var selectedQuality by remember(videoFile) {
        mutableStateOf(VideoExportQuality.HD_720P)
    }

    var selectedTemplate by remember(videoFile) {
        mutableStateOf(VideoTemplate.ORIGINAL)
    }

    var keepOriginalAudio by remember(videoFile) {
        mutableStateOf(false)
    }

    var isExporting by remember(videoFile) {
        mutableStateOf(false)
    }

    // MULTIPLE MUSIC TRACKS

    var musicTracks by remember(videoFile) {
        mutableStateOf<List<VideoMusicTrack>>(emptyList())
    }

    // AUTO HIGHLIGHTS

    var isAnalyzing by remember(videoFile) {
        mutableStateOf(false)
    }

    var highlightResults by remember(videoFile) {
        mutableStateOf<List<HighlightClip>>(emptyList())
    }

    var highlightError by remember(videoFile) {
        mutableStateOf<String?>(null)
    }

    val isBusy = isExporting || isAnalyzing

    // COMMON COLOR EFFECTS

    val colorEffects = remember(
        selectedTemplate,
        brightness,
        contrast,
        saturation,
        hue,
        lightness
    ) {

        VideoTemplateEffects.createEffects(
            template = selectedTemplate,
            brightness = brightness,
            contrast = contrast,
            saturation = saturation,
            hue = hue,
            lightness = lightness
        )
    }

    // SAME VISUAL EFFECTS FOR PREVIEW AND EXPORT

    val commonVideoEffects = remember(
        colorEffects,
        backgroundBlur
    ) {

        buildList {

            add(
                VideoEffects.createVerticalReelEffect()
            )

            addAll(colorEffects)

            if (backgroundBlur) {
                add(
                    VideoBackgroundEffects
                        .createPortraitBlurBackground()
                )
            }
        }
    }

    val startMs = (
        startSeconds * 1000f
    ).toLong().coerceIn(0L, durationMs)

    val endMs = (
        endSeconds * 1000f
    ).toLong().coerceIn(startMs, durationMs)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
    ) {

        Text(
            text = "Video Editor",
            style = MaterialTheme.typography.headlineSmall
        )

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = "Video Duration: ${durationSeconds.toInt()} seconds"
        )

        HorizontalDivider(
            modifier = Modifier.padding(vertical = 16.dp)
        )

        // VIDEO PREVIEW

        Text(
            text = "Video Preview",
            style = MaterialTheme.typography.titleMedium
        )

        Spacer(modifier = Modifier.height(10.dp))

        VideoPreviewPlayer(
            videoUri = Uri.fromFile(videoFile),
            startTimeMs = startMs,
            endTimeMs = endMs,
            videoEffects = commonVideoEffects
        )

        HorizontalDivider(
            modifier = Modifier.padding(vertical = 16.dp)
        )

        // AUTO HIGHLIGHTS

        Text(
            text = "AI Auto Highlights",
            style = MaterialTheme.typography.titleMedium
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = "Find interesting video sections automatically.",
            style = MaterialTheme.typography.bodySmall
        )

        Spacer(modifier = Modifier.height(10.dp))

        Button(
            onClick = {

                if (isBusy) {
                    return@Button
                }

                coroutineScope.launch {

                    isAnalyzing = true
                    highlightError = null
                    highlightResults = emptyList()

                    try {

                        val results = withContext(Dispatchers.IO) {

                            AutoHighlightAnalyzer.analyze(
                                videoFile = videoFile,
                                durationMs = durationMs,
                                maxHighlights = 3
                            )
                        }

                        highlightResults = results

                        if (results.isEmpty()) {
                            highlightError =
                                "No highlights found. Try another video."
                        }

                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        highlightError =
                            e.message ?: "Unable to analyze video."
                    } finally {
                        isAnalyzing = false
                    }
                }
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = !isBusy
        ) {
            Text(
                if (isAnalyzing) {
                    "Analyzing Video..."
                } else {
                    "Find Auto Highlights"
                }
            )
        }

        if (isAnalyzing) {

            Spacer(modifier = Modifier.height(10.dp))

            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth()
            )

            Text(
                text = "Analyzing video frames on your phone.",
                style = MaterialTheme.typography.bodySmall
            )
        }

        if (highlightError != null) {

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = highlightError!!,
                color = MaterialTheme.colorScheme.error
            )
        }

        if (highlightResults.isNotEmpty()) {

            Spacer(modifier = Modifier.height(12.dp))

            HighlightTimeline(
                durationSeconds = durationSeconds,
                highlights = highlightResults,
                selectedStartSeconds = startSeconds,
                selectedEndSeconds = endSeconds
            )

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "Suggested Highlights",
                style = MaterialTheme.typography.titleSmall
            )

            Spacer(modifier = Modifier.height(8.dp))

            highlightResults.forEachIndexed { index, clip ->

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp)
                ) {

                    Column(
                        modifier = Modifier.padding(12.dp)
                    ) {

                        HighlightThumbnail(
                            videoFile = videoFile,
                            timeMs = clip.startMs
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        Text("Highlight ${index + 1}")

                        Text(
                            "Start: ${"%.1f".format(clip.startMs / 1000f)} sec"
                        )

                        Text(
                            "End: ${"%.1f".format(clip.endMs / 1000f)} sec"
                        )

                        Text("Visual Score: ${clip.score}/100")

                        Spacer(modifier = Modifier.height(8.dp))

                        OutlinedButton(
                            onClick = {

                                if (!isBusy) {

                                    startSeconds =
                                        (clip.startMs / 1000f)
                                            .coerceIn(0f, durationSeconds)

                                    endSeconds =
                                        (clip.endMs / 1000f)
                                            .coerceIn(
                                                startSeconds,
                                                durationSeconds
                                            )
                                }
                            },
                            enabled = !isBusy,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Use This Highlight")
                        }
                    }
                }
            }

            OutlinedButton(
                onClick = {
                    if (!isBusy) {
                        startSeconds = 0f
                        endSeconds = durationSeconds
                    }
                },
                enabled = !isBusy,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Show Full Video / Reset Highlight")
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Visual Score is based on brightness, contrast, color and frame changes.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.secondary
            )
        }

        HorizontalDivider(
            modifier = Modifier.padding(vertical = 16.dp)
        )

        // STYLE PRESETS

        VideoTemplateSelector(
            selectedTemplate = selectedTemplate,
            onTemplateSelected = {
                if (!isBusy) {
                    selectedTemplate = it
                }
            }
        )

        HorizontalDivider(
            modifier = Modifier.padding(vertical = 16.dp)
        )

        // VIDEO TRIMMING

        Text(
            text = "Video Trimming",
            style = MaterialTheme.typography.titleMedium
        )

        if (canTrim) {

            Text("Start: ${startSeconds.toInt()} sec")

            Slider(
                value = startSeconds.coerceIn(
                    0f,
                    durationSeconds - 1f
                ),
                onValueChange = {
                    startSeconds = it.coerceAtMost(
                        endSeconds - 1f
                    )
                },
                valueRange = 0f..(durationSeconds - 1f),
                enabled = !isBusy
            )

            Text("End: ${endSeconds.toInt()} sec")

            Slider(
                value = endSeconds.coerceIn(
                    startSeconds + 1f,
                    durationSeconds
                ),
                onValueChange = {
                    endSeconds = it.coerceAtLeast(
                        startSeconds + 1f
                    )
                },
                valueRange = (startSeconds + 1f)..durationSeconds,
                enabled = !isBusy
            )

        } else {

            Text("Video is too short for trimming controls.")
        }

        HorizontalDivider(
            modifier = Modifier.padding(vertical = 16.dp)
        )

        // EXPORT QUALITY

        Text(
            text = "Export Quality",
            style = MaterialTheme.typography.titleMedium
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {

            Button(
                onClick = {
                    selectedQuality = VideoExportQuality.HD_720P
                },
                enabled = !isBusy
            ) {
                Text("720p")
            }

            Button(
                onClick = {
                    selectedQuality = VideoExportQuality.FULL_HD_1080P
                },
                enabled = !isBusy
            ) {
                Text("1080p")
            }
        }

        Text("Selected: ${selectedQuality.displayName}")

        HorizontalDivider(
            modifier = Modifier.padding(vertical = 16.dp)
        )

        // ADVANCED COLOR CORRECTION

        Text(
            text = "Advanced Color Correction",
            style = MaterialTheme.typography.titleMedium
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text("Brightness: ${"%.2f".format(brightness)}")

        Slider(
            value = brightness,
            onValueChange = { brightness = it },
            valueRange = -1f..1f,
            enabled = !isBusy
        )

        Text("Contrast: ${"%.2f".format(contrast)}")

        Slider(
            value = contrast,
            onValueChange = { contrast = it },
            valueRange = -1f..1f,
            enabled = !isBusy
        )

        Text("Saturation: ${saturation.toInt()}")

        Slider(
            value = saturation,
            onValueChange = { saturation = it },
            valueRange = -100f..100f,
            enabled = !isBusy
        )

        Text("Hue: ${hue.toInt()}°")

        Slider(
            value = hue,
            onValueChange = { hue = it },
            valueRange = -180f..180f,
            enabled = !isBusy
        )

        Text("Lightness: ${lightness.toInt()}")

        Slider(
            value = lightness,
            onValueChange = { lightness = it },
            valueRange = -100f..100f,
            enabled = !isBusy
        )

        OutlinedButton(
            onClick = {
                brightness = 0f
                contrast = 0f
                saturation = 0f
                hue = 0f
                lightness = 0f
                selectedTemplate = VideoTemplate.ORIGINAL
            },
            enabled = !isBusy,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Reset Color Correction")
        }

        HorizontalDivider(
            modifier = Modifier.padding(vertical = 16.dp)
        )

        // BACKGROUND EFFECT

        Text(
            text = "Cinematic Background Effect",
            style = MaterialTheme.typography.titleMedium
        )

        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {

            Checkbox(
                checked = backgroundBlur,
                onCheckedChange = {
                    backgroundBlur = it
                },
                enabled = !isBusy
            )

            Text("Portrait Background Blur")
        }

        HorizontalDivider(
            modifier = Modifier.padding(vertical = 16.dp)
        )

        // ORIGINAL VIDEO AUDIO

        Text(
            text = "Original Video Audio",
            style = MaterialTheme.typography.titleMedium
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {

            Text(
                text = if (keepOriginalAudio) {
                    "Original Audio ON"
                } else {
                    "Original Audio OFF"
                },
                modifier = Modifier.weight(1f)
            )

            Switch(
                checked = keepOriginalAudio,
                onCheckedChange = {
                    keepOriginalAudio = it
                },
                enabled = !isBusy
            )
        }

        HorizontalDivider(
            modifier = Modifier.padding(vertical = 16.dp)
        )

        // MULTIPLE BACKGROUND MUSIC

        Text(
            text = "Background Music",
            style = MaterialTheme.typography.titleMedium
        )

        Spacer(modifier = Modifier.height(8.dp))

        VideoMusicPicker(
            musicTracks = musicTracks,
            onTracksChanged = {
                if (!isBusy) {
                    musicTracks = it
                }
            },
            enabled = !isBusy
        )

        HorizontalDivider(
            modifier = Modifier.padding(vertical = 16.dp)
        )

        // EXPORT

        Button(
            onClick = {

                if (isBusy) {
                    return@Button
                }

                if (endMs <= startMs) {
                    Toast.makeText(
                        context,
                        "Please select a valid video duration.",
                        Toast.LENGTH_LONG
                    ).show()
                    return@Button
                }

                isExporting = true

                try {

                    val editedItem =
                        VideoEditor.createEditedMediaItem(
                            videoUri = Uri.fromFile(videoFile),
                            startTimeMs = startMs,
                            endTimeMs = endMs,
                            quality = selectedQuality,
                            videoEffects = commonVideoEffects,
                            keepOriginalAudio = keepOriginalAudio
                        )

                    val outputFile = File(
                        context.cacheDir,
                        "autoreel_export_${System.currentTimeMillis()}.mp4"
                    )

                    VideoEditor.exportVideo(
                        context = context,
                        editedMediaItem = editedItem,
                        outputFile = outputFile,

                        onCompleted = { exportedFile ->

                            coroutineScope.launch {

                                try {

                                    withContext(Dispatchers.IO) {
                                        saveVideoToGallery(
                                            context,
                                            exportedFile
                                        )
                                    }

                                    Toast.makeText(
                                        context,
                                        "Video saved successfully to Gallery!",
                                        Toast.LENGTH_LONG
                                    ).show()

                                } catch (e: CancellationException) {
                                    throw e
                                } catch (e: Exception) {

                                    Toast.makeText(
                                        context,
                                        "Gallery save failed: ${e.message}",
                                        Toast.LENGTH_LONG
                                    ).show()

                                } finally {
                                    isExporting = false
                                }

                                onExportCompleted(exportedFile)
                            }
                        },

                        onExportError = { error ->

                            isExporting = false

                            Toast.makeText(
                                context,
                                "Export failed: $error",
                                Toast.LENGTH_LONG
                            ).show()
                        },

                        backgroundMusicTracks = musicTracks
                    )

                } catch (e: Exception) {

                    isExporting = false

                    Toast.makeText(
                        context,
                        e.message ?: "Unable to export video",
                        Toast.LENGTH_LONG
                    ).show()
                }
            },

            modifier = Modifier.fillMaxWidth(),
            enabled = !isBusy
        ) {

            Text(
                if (isExporting) {
                    "Exporting / Saving Video..."
                } else {
                    "Create Reel"
                }
            )
        }

        if (isExporting) {

            Spacer(modifier = Modifier.height(12.dp))

            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth()
            )

            Text(
                "Please wait while your video is exporting and saving."
            )
        }
    }
}
