package com.autoreel.ai

import android.content.Intent
import android.net.Uri

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

@Composable
fun VideoMusicPicker(
    musicTracks: List<VideoMusicTrack>,
    onTracksChanged: (List<VideoMusicTrack>) -> Unit,
    enabled: Boolean = true
) {

    val context = LocalContext.current

    val musicPicker =
        rememberLauncherForActivityResult(
            ActivityResultContracts.OpenMultipleDocuments()
        ) { uris ->

            if (uris.isEmpty()) return@rememberLauncherForActivityResult

            val updatedTracks =
                musicTracks.toMutableList()

            uris.forEach { uri ->

                if (updatedTracks.size >= 4) {
                    return@forEach
                }

                if (updatedTracks.any { it.uri == uri }) {
                    return@forEach
                }

                try {
                    context.contentResolver
                        .takePersistableUriPermission(
                            uri,
                            Intent.FLAG_GRANT_READ_URI_PERMISSION
                        )
                } catch (_: Exception) {
                }

                val name =
                    uri.lastPathSegment
                        ?.substringAfterLast('/')
                        ?.substringAfterLast(':')
                        ?: "Background Music"

                updatedTracks.add(
                    VideoMusicTrack(
                        uri = uri,
                        displayName = name
                    )
                )
            }

            onTracksChanged(updatedTracks)
        }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {

        Button(
            onClick = {
                musicPicker.launch(arrayOf("audio/*"))
            },
            enabled = enabled &&
                musicTracks.size < 4,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Add Background Music")
        }

        Text(
            text = "${musicTracks.size}/4 music tracks selected",
            style = MaterialTheme.typography.bodySmall
        )

        musicTracks.forEach { track ->

            Card(
                modifier = Modifier.fillMaxWidth()
            ) {

                Column(
                    modifier = Modifier.padding(12.dp)
                ) {

                    Text(
                        text = track.displayName,
                        style = MaterialTheme.typography.titleSmall
                    )

                    Text(
                        text = "Volume: ${(track.volume * 100).toInt()}%"
                    )

                    Slider(
                        value = track.volume,
                        onValueChange = { newVolume ->

                            onTracksChanged(
                                musicTracks.map {
                                    if (it.id == track.id) {
                                        it.copy(
                                            volume = newVolume
                                        )
                                    } else {
                                        it
                                    }
                                }
                            )
                        },
                        valueRange = 0f..1f,
                        enabled = enabled
                    )

                    OutlinedButton(
                        onClick = {

                            onTracksChanged(
                                musicTracks.filterNot {
                                    it.id == track.id
                                }
                            )
                        },
                        enabled = enabled,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Remove Track")
                    }
                }
            }
        }
    }
}