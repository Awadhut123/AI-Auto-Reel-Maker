
package com.autoreel.ai

import android.widget.Toast
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import java.io.File

@Composable
fun VideoShareButton(
    videoFile: File,
    enabled: Boolean = true
) {
    val context = LocalContext.current

    Button(
        onClick = {
            try {
                VideoSharing.shareVideo(context, videoFile)
            } catch (e: Exception) {
                Toast.makeText(
                    context,
                    e.message ?: "Unable to share video",
                    Toast.LENGTH_LONG
                ).show()
            }
        },
        enabled = enabled && videoFile.exists()
    ) {
        Text("Share Reel")
    }
}
