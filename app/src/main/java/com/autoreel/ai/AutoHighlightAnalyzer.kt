
package com.autoreel.ai

import android.graphics.Bitmap
import android.graphics.Color
import android.media.MediaMetadataRetriever
import android.os.Build

import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

import java.io.File

import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.sqrt

data class HighlightClip(
    val startMs: Long,
    val endMs: Long,
    val score: Int
)

object AutoHighlightAnalyzer {

    private const val FRAME_WIDTH = 48
    private const val FRAME_HEIGHT = 27
    private const val MAX_SAMPLES = 60

    private const val HIGHLIGHT_DURATION_MS = 5000L
    private const val WINDOW_STEP_MS = 1000L

    private data class FrameSample(
        val timeMs: Long,
        val score: Float
    )

    private data class FrameAnalysis(
        val score: Float,
        val pixels: IntArray
    )

    suspend fun analyze(
        videoFile: File,
        durationMs: Long,
        maxHighlights: Int = 3
    ): List<HighlightClip> {

        require(videoFile.exists() && videoFile.isFile) {
            "Video file not found"
        }

        require(durationMs > 0L) {
            "Invalid video duration"
        }

        require(maxHighlights > 0) {
            "Maximum highlights must be greater than zero"
        }

        currentCoroutineContext().ensureActive()

        val retriever = MediaMetadataRetriever()
        val samples = mutableListOf<FrameSample>()

        try {
            retriever.setDataSource(videoFile.absolutePath)

            val intervalMs = maxOf(
                1000L,
                ceil(
                    durationMs.toDouble() / MAX_SAMPLES
                ).toLong()
            )

            var previousPixels: IntArray? = null
            var timeMs = 0L

            while (timeMs < durationMs) {

                currentCoroutineContext().ensureActive()

                val frame = try {

                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {

                        retriever.getScaledFrameAtTime(
                            timeMs * 1000L,
                            MediaMetadataRetriever.OPTION_CLOSEST_SYNC,
                            FRAME_WIDTH,
                            FRAME_HEIGHT
                        )

                    } else {

                        retriever.getFrameAtTime(
                            timeMs * 1000L,
                            MediaMetadataRetriever.OPTION_CLOSEST_SYNC
                        )
                    }

                } catch (_: OutOfMemoryError) {
                    break
                }

                if (frame != null) {

                    var smallBitmap: Bitmap? = null

                    try {

                        currentCoroutineContext().ensureActive()

                        smallBitmap = if (
                            frame.width == FRAME_WIDTH &&
                            frame.height == FRAME_HEIGHT
                        ) {
                            frame
                        } else {
                            Bitmap.createScaledBitmap(
                                frame,
                                FRAME_WIDTH,
                                FRAME_HEIGHT,
                                false
                            )
                        }

                        val analysis = analyzeFrame(
                            smallBitmap,
                            previousPixels
                        )

                        samples.add(
                            FrameSample(
                                timeMs = timeMs,
                                score = analysis.score
                            )
                        )

                        previousPixels = analysis.pixels

                    } catch (_: OutOfMemoryError) {

                        break

                    } finally {

                        if (
                            smallBitmap != null &&
                            smallBitmap !== frame &&
                            !smallBitmap.isRecycled
                        ) {
                            smallBitmap.recycle()
                        }

                        if (!frame.isRecycled) {
                            frame.recycle()
                        }
                    }
                }

                timeMs += intervalMs
            }

        } finally {
            retriever.release()
        }

        currentCoroutineContext().ensureActive()

        if (samples.isEmpty()) {
            return emptyList()
        }

        val clipDurationMs = minOf(
            HIGHLIGHT_DURATION_MS,
            durationMs
        )

        if (durationMs <= HIGHLIGHT_DURATION_MS) {

            var totalScore = 0.0

            for (sample in samples) {
                currentCoroutineContext().ensureActive()
                totalScore += sample.score
            }

            val averageScore = totalScore / samples.size

            return listOf(
                HighlightClip(
                    startMs = 0L,
                    endMs = durationMs,
                    score = (averageScore * 100)
                        .toInt()
                        .coerceIn(1, 100)
                )
            )
        }

        val candidates = mutableListOf<HighlightClip>()

        var startMs = 0L

        while (startMs + clipDurationMs <= durationMs) {

            currentCoroutineContext().ensureActive()

            val endMs = startMs + clipDurationMs

            var totalScore = 0.0
            var sampleCount = 0

            for (sample in samples) {

                if (
                    sample.timeMs >= startMs &&
                    sample.timeMs < endMs
                ) {
                    totalScore += sample.score
                    sampleCount++
                }
            }

            if (sampleCount > 0) {

                val averageScore = totalScore / sampleCount

                candidates.add(
                    HighlightClip(
                        startMs = startMs,
                        endMs = endMs,
                        score = (averageScore * 100)
                            .toInt()
                            .coerceIn(1, 100)
                    )
                )
            }

            startMs += WINDOW_STEP_MS
        }

        currentCoroutineContext().ensureActive()

        val selected = mutableListOf<HighlightClip>()

        candidates
            .sortedByDescending { it.score }
            .forEach { candidate ->

                currentCoroutineContext().ensureActive()

                val overlaps = selected.any { existing ->

                    candidate.startMs < existing.endMs &&
                        candidate.endMs > existing.startMs
                }

                if (
                    !overlaps &&
                    selected.size < maxHighlights
                ) {
                    selected.add(candidate)
                }
            }

        currentCoroutineContext().ensureActive()

        return selected.sortedBy { it.startMs }
    }

    private fun analyzeFrame(
        bitmap: Bitmap,
        previousPixels: IntArray?
    ): FrameAnalysis {

        val pixels = IntArray(
            FRAME_WIDTH * FRAME_HEIGHT
        )

        bitmap.getPixels(
            pixels,
            0,
            FRAME_WIDTH,
            0,
            0,
            FRAME_WIDTH,
            FRAME_HEIGHT
        )

        var totalBrightness = 0.0
        var totalSaturation = 0.0
        var totalBrightnessSquared = 0.0
        var totalDifference = 0.0

        for (index in pixels.indices) {

            val pixel = pixels[index]

            val red = Color.red(pixel)
            val green = Color.green(pixel)
            val blue = Color.blue(pixel)

            val brightness =
                (0.299 * red) +
                    (0.587 * green) +
                    (0.114 * blue)

            val maximum = maxOf(red, green, blue)
            val minimum = minOf(red, green, blue)

            val saturation = if (maximum == 0) {
                0.0
            } else {
                (maximum - minimum).toDouble() /
                    maximum.toDouble()
            }

            totalBrightness += brightness

            totalBrightnessSquared +=
                brightness * brightness

            totalSaturation += saturation

            if (previousPixels != null) {

                val previous = previousPixels[index]

                totalDifference +=
                    abs(red - Color.red(previous)) +
                    abs(green - Color.green(previous)) +
                    abs(blue - Color.blue(previous))
            }
        }

        val count = pixels.size.toDouble()

        val averageBrightness =
            totalBrightness / count

        val averageSaturation =
            totalSaturation / count

        val variance =
            (totalBrightnessSquared / count) -
                (averageBrightness * averageBrightness)

        val contrast = sqrt(
            variance.coerceAtLeast(0.0)
        )

        val brightnessScore = (
            1.0 - abs(averageBrightness - 135.0) / 135.0
        ).coerceIn(0.0, 1.0)

        val contrastScore = (
            contrast / 75.0
        ).coerceIn(0.0, 1.0)

        val saturationScore = (
            averageSaturation / 0.65
        ).coerceIn(0.0, 1.0)

        val motionScore = if (previousPixels == null) {
            0.0
        } else {
            (
                totalDifference / (count * 3.0 * 255.0)
            ).coerceIn(0.0, 1.0)
        }

        val finalScore =
            (brightnessScore * 0.35) +
                (contrastScore * 0.25) +
                (saturationScore * 0.15) +
                (motionScore * 0.25)

        return FrameAnalysis(
            score = finalScore.toFloat(),
            pixels = pixels
        )
    }
}
