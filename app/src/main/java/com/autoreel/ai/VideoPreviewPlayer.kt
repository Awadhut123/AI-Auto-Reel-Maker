
package com.autoreel.ai

import android.net.Uri
import android.view.ViewGroup
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.C
import androidx.media3.common.Effect
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import kotlinx.coroutines.delay

@OptIn(UnstableApi::class)
@Composable
fun VideoPreviewPlayer(
    videoUri: Uri,
    startTimeMs: Long,
    endTimeMs: Long?,
    videoEffects: List<Effect>
) {
    val context = LocalContext.current

    val player = remember {
        ExoPlayer.Builder(context).build()
    }

    var isPlaying by remember { mutableStateOf(false) }
    var currentPosition by remember { mutableLongStateOf(0L) }
    var previewDuration by remember { mutableLongStateOf(0L) }

    // Apply video effects to preview.
    LaunchedEffect(videoEffects) {
        player.setVideoEffects(videoEffects)
    }

    // Reload preview whenever trim range or video changes.
    LaunchedEffect(videoUri, startTimeMs, endTimeMs) {

        player.pause()

        val clippingBuilder =
            MediaItem.ClippingConfiguration.Builder()
                .setStartPositionMs(startTimeMs.coerceAtLeast(0L))

        if (endTimeMs != null && endTimeMs > startTimeMs) {
            clippingBuilder.setEndPositionMs(endTimeMs)
        }

        val mediaItem = MediaItem.Builder()
            .setUri(videoUri)
            .setClippingConfiguration(clippingBuilder.build())
            .build()

        player.setMediaItem(mediaItem)
        player.prepare()
        player.seekTo(0L)

        currentPosition = 0L
        previewDuration = 0L
        isPlaying = false
    }

    // Observe player state.
    DisposableEffect(player) {

        val listener = object : Player.Listener {

            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onPlaybackStateChanged(state: Int) {
                if (state == Player.STATE_READY) {
                    previewDuration = player.duration
                        .takeIf { it != C.TIME_UNSET && it > 0 }
                        ?: 0L
                }
            }
        }

        player.addListener(listener)

        onDispose {
            player.removeListener(listener)
            player.release()
        }
    }

    // Update timeline while playing.
    LaunchedEffect(player) {
        while (true) {
            currentPosition = player.currentPosition.coerceAtLeast(0L)

            if (player.duration > 0L &&
                player.duration != C.TIME_UNSET
            ) {
                previewDuration = player.duration
            }

            delay(250L)
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth()
    ) {

        AndroidView(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(9f / 16f),

            factory = {
                PlayerView(it).apply {
                    player = this@VideoPreviewPlayer.player
                    useController = false
                    resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                }
            },

            update = {
                it.player = player
                it.resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
            }
        )

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {

            Text(
                text = formatPreviewTime(currentPosition)
            )

            Text(
                text = formatPreviewTime(previewDuration)
            )
        }

        Slider(
            value = if (previewDuration > 0L) {
                currentPosition.coerceIn(0L, previewDuration).toFloat()
            } else {
                0f
            },

            onValueChange = { value ->
                currentPosition = value.toLong()
                player.seekTo(value.toLong())
            },

            valueRange = 0f..(previewDuration.coerceAtLeast(1L).toFloat()),
            enabled = previewDuration > 0L
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center
        ) {

            Button(
                onClick = {
                    if (player.isPlaying) {
                        player.pause()
                    } else {
                        if (player.playbackState == Player.STATE_ENDED) {
                            player.seekTo(0L)
                        }
                        player.play()
                    }
                }
            ) {
                Text(
                    text = if (isPlaying) "Pause" else "Play"
                )
            }
        }
    }
}

private fun formatPreviewTime(timeMs: Long): String {
    val totalSeconds = (timeMs.coerceAtLeast(0L) / 1000L)
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L

    return "%02d:%02d".format(minutes, seconds)
}
