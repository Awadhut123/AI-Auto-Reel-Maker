package com.autoreel.ai

import android.net.Uri
import java.util.UUID

data class VideoMusicTrack(
    val id: String = UUID.randomUUID().toString(),
    val uri: Uri,
    val displayName: String = "Background Music",
    val volume: Float = 1f
)