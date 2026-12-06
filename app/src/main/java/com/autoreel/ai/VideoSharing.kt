
package com.autoreel.ai

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File

object VideoSharing {

    fun shareVideo(
        context: Context,
        videoFile: File
    ) {
        require(videoFile.exists() && videoFile.isFile) {
            "Video file not found"
        }

        require(videoFile.length() > 0L) {
            "Video file is empty"
        }

        val videoUri: Uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            videoFile
        )

        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "video/mp4"
            putExtra(Intent.EXTRA_STREAM, videoUri)

            clipData = ClipData.newUri(
                context.contentResolver,
                "AutoReel AI Video",
                videoUri
            )

            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        context.startActivity(
            Intent.createChooser(
                shareIntent,
                "Share Your Reel"
            )
        )
    }
}
