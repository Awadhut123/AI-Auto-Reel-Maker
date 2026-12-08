
package com.autoreel.ai

import android.graphics.Bitmap
import android.media.MediaMetadataRetriever

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.awaitDispose
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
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
        var generatedBitmap: Bitmap? = null

        try {
            val loadedBitmap = withContext(Dispatchers.IO) {
                extractHighlightThumbnail(
                    videoFile = videoFile,
                    timeMs = timeMs
                )
            }

            generatedBitmap = loadedBitmap
            value = loadedBitmap

            awaitDispose {
                value?.let { thumbnail ->
                    if (!thumbnail.isRecycled) {
                        thumbnail.recycle()
                    }
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            value = null
        } finally {
            // जर coroutine cancel झाली आणि Bitmap UI पर्यंत
            // पोहोचला नाही, तर तो इथे release होईल.
            generatedBitmap?.let { thumbnail ->
                if (value !== thumbnail && !thumbnail.isRecycled) {
                    thumbnail.recycle()
                }
            }
        }
    }

    if (bitmap != null && !bitmap!!.isRecycled) {
        Image(
            bitmap = bitmap!!.asImageBitmap(),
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

private suspend fun extractHighlightThumbnail(
    videoFile: File,
    timeMs: Long
): Bitmap? = withContext(Dispatchers.IO) {

    currentCoroutineContext().ensureActive()

    if (!videoFile.isFile || videoFile.length() <= 0L) {
        return@withContext null
    }

    val retriever = MediaMetadataRetriever()

    var frame: Bitmap? = null
    var thumbnail: Bitmap? = null
    var ownershipTransferred = false

    try {
        retriever.setDataSource(videoFile.absolutePath)

        currentCoroutineContext().ensureActive()

        val safeTimeMs = timeMs.coerceAtLeast(0L)
            .coerceAtMost(Long.MAX_VALUE / 1000L)

        frame = retriever.getFrameAtTime(
            safeTimeMs * 1000L,
            MediaMetadataRetriever.OPTION_CLOSEST_SYNC
        )

        currentCoroutineContext().ensureActive()

        val originalFrame = frame ?: return@withContext null

        val scale = min(
            320f / originalFrame.width,
            180f / originalFrame.height
        )

        val targetWidth = (originalFrame.width * scale)
            .toInt()
            .coerceAtLeast(1)

        val targetHeight = (originalFrame.height * scale)
            .toInt()
            .coerceAtLeast(1)

        thumbnail = Bitmap.createScaledBitmap(
            originalFrame,
            targetWidth,
            targetHeight,
            true
        )

        currentCoroutineContext().ensureActive()

        ownershipTransferred = true
        thumbnail

    } finally {
        // मूळ frame release
        frame?.let {
            if (it !== thumbnail && !it.isRecycled) {
                it.recycle()
            }
        }

        // Cancellation किंवा error झाल्यास तयार झालेला
        // thumbnail देखील release होईल.
        if (!ownershipTransferred) {
            thumbnail?.let {
                if (it !== frame && !it.isRecycled) {
                    it.recycle()
                }
            }
        }

        try {
            retriever.release()
        } catch (_: Exception) {
            // Ignore release errors
        }
    }
}
