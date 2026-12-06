
package com.autoreel.ai

import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.unit.dp
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.Effect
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

    val player = remember(videoUri) {
        ExoPlayer.Builder(context).build()
    }

    var currentPosition by remember(videoUri) {
        mutableFloatStateOf(0f)
    }

    var duration by remember(videoUri) {
        mutableFloatStateOf(1f)
    }

    var isPlaying by remember(videoUri) {
        mutableFloatStateOf(0f)
    }

    LaunchedEffect(player, videoUri) {
        player.setMediaItem(
            MediaItem.Builder()
                .setUri(videoUri)
                .setClippingConfiguration(
                    MediaItem.ClippingConfiguration.Builder()
                        .setStartPositionMs(startTimeMs)
                        .apply {
                            if (endTimeMs != null) {
                                setEndPositionMs(endTimeMs)
                            }
                        }
                        .build()
                )
                .build()
        )

        player.setVideoEffects(videoEffects)
        player.prepare()
        player.playWhenReady = false
    }

    LaunchedEffect(player, videoEffects) {
        if (player.playbackState != Player.STATE_IDLE) {
            player.setVideoEffects(videoEffects)
        }
    }

    LaunchedEffect(player, startTimeMs, endTimeMs) {
        if (player.playbackState != Player.STATE_IDLE) {
            player.seekTo(startTimeMs)
        }
    }

    LaunchedEffect(player) {
        while (true) {
            currentPosition = player.currentPosition.toFloat()
            duration = player.duration
                .takeIf { it > 0 }
                ?.toFloat() ?: 1f
            isPlaying = if (player.isPlaying) 1f else 0f
            delay(250)
        }
    }

    DisposableEffect(player) {
        onDispose {
            player.release()
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        AndroidView(
            modifier = Modifier
                .fillMaxWidth(),
            factory = { viewContext ->
                PlayerView(viewContext).apply {
                    this.player = player
                    useController = false
                    resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                    setShowBuffering(PlayerView.SHOW_BUFFERING_WHEN_PLAYING)
                }
            },
            update = { view ->
                view.player = player
            }
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = if (isPlaying > 0f) "Playing" else "Paused"
            )

            Button(
                onClick = {
                    if (player.isPlaying) {
                        player.pause()
                    } else {
                        player.play()
                    }
                }
            ) {
                Text(if (player.isPlaying) "Pause" else "Play")
            }
        }

        Slider(
            value = currentPosition.coerceIn(0f, duration),
            onValueChange = {
                currentPosition = it
                player.seekTo(it.toLong())
            },
            valueRange = 0f..duration
        )
    }
}
