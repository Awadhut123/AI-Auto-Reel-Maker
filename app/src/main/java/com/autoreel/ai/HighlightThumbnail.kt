
package com.autoreel.ai

import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.os.Build

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

import java.io.File

import kotlin.math.min

@Composable
fun HighlightThumbnail(
    videoFile: File,
    timeMs: Long,
    modifier: Modifier = Modifier
) {

    val bitmap by produceState<Bitmap?>(
        initialValue = null,
        videoFile,
        timeMs
    ) {

        value = null

        try {

            value = withContext(Dispatchers.IO) {
                extractThumbnail(videoFile, timeMs)
            }

        } catch (e: CancellationException) {

            throw e

        } catch (_: Exception) {

            value = null

        }
    }

    DisposableEffect(bitmap) {

        onDispose {

            bitmap?.let {

                if (!it.isRecycled) {
                    it.recycle()
                }
            }
        }
    }

    val currentBitmap = bitmap

    if (
        currentBitmap != null &&
        !currentBitmap.isRecycled
    ) {

        Image(
            bitmap = currentBitmap.asImageBitmap(),
            contentDescription = "Highlight video preview",
            modifier = modifier
                .fillMaxWidth()
                .height(150.dp),
            contentScale = ContentScale.Crop
        )

    } else {

        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(150.dp),
            contentAlignment = Alignment.Center
        ) {

            Text("Loading highlight preview...")
        }
    }
}

private suspend fun extractThumbnail(
    videoFile: File,
    timeMs: Long
): Bitmap? = withContext(Dispatchers.IO) {

    if (
        !videoFile.isFile ||
        videoFile.length() <= 0L
    ) {
        return@withContext null
    }

    val retriever = MediaMetadataRetriever()

    var frame: Bitmap? = null
    var thumbnail: Bitmap? = null
    var transferred = false

    try {

        retriever.setDataSource(videoFile.absolutePath)

        val safeTime = timeMs
            .coerceAtLeast(0L)
            .coerceAtMost(Long.MAX_VALUE / 1000L)

        frame = if (
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1
        ) {

            retriever.getScaledFrameAtTime(
                safeTime * 1000L,
                MediaMetadataRetriever.OPTION_CLOSEST_SYNC,
                320,
                180
            )

        } else {

            retriever.getFrameAtTime(
                safeTime * 1000L,
                MediaMetadataRetriever.OPTION_CLOSEST_SYNC
            )
        }

        val original = frame
            ?: return@withContext null

        val scale = min(
            320f / original.width,
            180f / original.height
        )

        thumbnail = if (
            original.width <= 320 &&
            original.height <= 180
        ) {

            original

        } else {

            Bitmap.createScaledBitmap(
                original,
                (original.width * scale)
                    .toInt()
                    .coerceAtLeast(1),
                (original.height * scale)
                    .toInt()
                    .coerceAtLeast(1),
                true
            )
        }

        transferred = true

        thumbnail

    } catch (_: OutOfMemoryError) {

        null

    } finally {

        frame?.let {

            if (
                it !== thumbnail &&
                !it.isRecycled
            ) {
                it.recycle()
            }
        }

        if (!transferred) {

            thumbnail?.let {

                if (!it.isRecycled) {
                    it.recycle()
                }
            }
        }

        try {
            retriever.release()
        } catch (_: Exception) {
        }
    }
}
