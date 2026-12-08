
package com.autoreel.ai

import android.net.Uri

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView

import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.Effect
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import androidx.compose.ui.unit.dp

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

    var currentPositionMs by remember(videoUri) {
        mutableLongStateOf(0L)
    }

    var durationMs by remember(videoUri) {
        mutableLongStateOf(1L)
    }

    var isPlaying by remember(videoUri) {
        mutableStateOf(false)
    }

    // LOAD VIDEO AND UPDATE TRIM RANGE

    LaunchedEffect(
        player,
        videoUri,
        startTimeMs,
        endTimeMs
    ) {

        player.pause()

        currentPositionMs = 0L

        val clippingConfiguration =
            MediaItem.ClippingConfiguration.Builder()
                .setStartPositionMs(startTimeMs.coerceAtLeast(0L))
                .apply {
                    if (endTimeMs != null) {
                        setEndPositionMs(
                            endTimeMs.coerceAtLeast(startTimeMs + 1L)
                        )
                    }
                }
                .build()

        val mediaItem = MediaItem.Builder()
            .setUri(videoUri)
            .setClippingConfiguration(clippingConfiguration)
            .build()

        player.setMediaItem(mediaItem)

        player.prepare()

        player.playWhenReady = false

        player.seekTo(0L)
    }

    // UPDATE VIDEO EFFECTS

    LaunchedEffect(player, videoEffects) {

        player.setVideoEffects(videoEffects)
    }

    // UPDATE PREVIEW POSITION

    LaunchedEffect(player) {

        while (true) {

            val actualDuration = player.duration

            if (
                actualDuration > 0L &&
                actualDuration != androidx.media3.common.C.TIME_UNSET
            ) {
                durationMs = actualDuration
            }

            currentPositionMs =
                player.currentPosition.coerceAtLeast(0L)

            isPlaying = player.isPlaying

            delay(250)
        }
    }

    // RELEASE PLAYER

    DisposableEffect(player) {

        onDispose {
            player.release()
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {

        // VIDEO VIEW

        AndroidView(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(9f / 16f),

            factory = { viewContext ->

                PlayerView(viewContext).apply {

                    this.player = player

                    useController = false

                    resizeMode =
                        AspectRatioFrameLayout.RESIZE_MODE_FIT

                    setShowBuffering(
                        PlayerView.SHOW_BUFFERING_WHEN_PLAYING
                    )
                }
            },

            update = { view ->

                view.player = player
            }
        )

        // PLAYBACK STATUS

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {

            Text(
                if (isPlaying) "Playing" else "Paused"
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

                Text(
                    if (isPlaying) "Pause" else "Play"
                )
            }
        }

        // PREVIEW TIMELINE

        val safeDuration = durationMs.coerceAtLeast(1L)

        Slider(
            value = currentPositionMs
                .coerceIn(0L, safeDuration)
                .toFloat(),

            onValueChange = { newPosition ->

                currentPositionMs = newPosition.toLong()

                player.seekTo(
                    newPosition.toLong()
                )
            },

            valueRange = 0f..safeDuration.toFloat()
        )

        Text(
            text = "Preview: ${currentPositionMs / 1000L}s / ${safeDuration / 1000L}s"
        )
    }
}
