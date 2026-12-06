
package com.autoreel.ai

import android.net.Uri
import android.content.Intent

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext

@Composable
fun VideoMusicPicker(
    selectedMusicUri: Uri?,
    onMusicSelected: (Uri?) -> Unit,
    enabled: Boolean = true
) {

    val context = LocalContext.current

    val musicPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->

        if (uri != null) {

            try {

                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )

            } catch (_: Exception) {
                // Current temporary permission may still be available.
            }

            onMusicSelected(uri)
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth()
    ) {

        Button(
            onClick = {
                musicPicker.launch(arrayOf("audio/*"))
            },
            enabled = enabled,
            modifier = Modifier.fillMaxWidth()
        ) {

            Text(
                if (selectedMusicUri == null) {
                    "🎵 Choose Background Music"
                } else {
                    "🎵 Change Background Music"
                }
            )
        }

        if (selectedMusicUri != null) {

            Spacer(
                modifier = Modifier.height(8.dp)
            )

            OutlinedButton(
                onClick = {
                    onMusicSelected(null)
                },
                enabled = enabled,
                modifier = Modifier.fillMaxWidth()
            ) {

                Text("Remove Background Music")
            }
        }
    }
}
