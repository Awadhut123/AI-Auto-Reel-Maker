
package com.autoreel.ai

import android.graphics.Bitmap
import android.media.MediaMetadataRetriever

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

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

import java.io.File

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

        value = withContext(Dispatchers.IO) {

            val retriever = MediaMetadataRetriever()

            try {

                retriever.setDataSource(
                    videoFile.absolutePath
                )

                val frame = retriever.getFrameAtTime(
                    timeMs * 1000L,
                    MediaMetadataRetriever.OPTION_CLOSEST_SYNC
                )

                if (frame != null) {

                    val thumbnail = Bitmap.createScaledBitmap(
                        frame,
                        320,
                        180,
                        true
                    )

                    if (thumbnail !== frame) {
                        frame.recycle()
                    }

                    thumbnail

                } else {
                    null
                }

            } catch (_: Exception) {

                null

            } finally {

                try {
                    retriever.release()
                } catch (_: Exception) {
                }
            }
        }
    }

    DisposableEffect(bitmap) {

        onDispose {
            bitmap?.recycle()
        }
    }

    if (bitmap != null) {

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
