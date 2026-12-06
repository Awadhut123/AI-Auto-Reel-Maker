
package com.autoreel.ai

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private fun isValidVideoFile(
    context: Context,
    uri: Uri
): Boolean {

    val mimeType = context.contentResolver.getType(uri)

    if (mimeType == null || !mimeType.startsWith("video/")) {
        Toast.makeText(
            context,
            "Please select a valid video file",
            Toast.LENGTH_LONG
        ).show()

        return false
    }

    return true
}

private suspend fun importVideoToCache(
    context: Context,
    uri: Uri,
    onProgress: (Int) -> Unit
): File? {

    return withContext(Dispatchers.IO) {

        var destinationFile: File? = null

        try {
            var fileName = "autoreel_video"
            var totalBytes = -1L

            context.contentResolver.query(
                uri,
                arrayOf(
                    OpenableColumns.DISPLAY_NAME,
                    OpenableColumns.SIZE
                ),
                null,
                null,
                null
            )?.use { cursor ->

                if (cursor.moveToFirst()) {

                    val nameIndex = cursor.getColumnIndex(
                        OpenableColumns.DISPLAY_NAME
                    )

                    if (nameIndex >= 0) {
                        fileName = cursor.getString(nameIndex)
                            ?: "autoreel_video"
                    }

                    val sizeIndex = cursor.getColumnIndex(
                        OpenableColumns.SIZE
                    )

                    if (sizeIndex >= 0 && !cursor.isNull(sizeIndex)) {
                        totalBytes = cursor.getLong(sizeIndex)
                    }
                }
            }

            val extension = fileName
                .substringAfterLast('.', "mp4")
                .filter { it.isLetterOrDigit() }
                .ifBlank { "mp4" }

            val outputFile = File(
                context.cacheDir,
                "autoreel_${System.currentTimeMillis()}.$extension"
            )

            destinationFile = outputFile

            val inputStream =
                context.contentResolver.openInputStream(uri)
                    ?: return@withContext null

            inputStream.use { input ->

                outputFile.outputStream().use { output ->

                    val buffer = ByteArray(64 * 1024)
                    var copiedBytes = 0L

                    while (true) {

                        val bytesRead = input.read(buffer)

                        if (bytesRead == -1) break

                        output.write(buffer, 0, bytesRead)
                        copiedBytes += bytesRead

                        if (totalBytes > 0) {

                            val progress = (
                                copiedBytes * 100 / totalBytes
                            ).toInt().coerceIn(0, 99)

                            withContext(Dispatchers.Main) {
                                onProgress(progress)
                            }
                        }
                    }
                }
            }

            withContext(Dispatchers.Main) {
                onProgress(100)
            }

            outputFile

        } catch (e: Exception) {

            destinationFile?.delete()
            null
        }
    }
}

private fun isVideoWithinOneMinute(
    context: Context,
    uri: Uri
): Boolean {

    val retriever = MediaMetadataRetriever()

    return try {
        retriever.setDataSource(context, uri)

        val duration = retriever.extractMetadata(
            MediaMetadataRetriever.METADATA_KEY_DURATION
        )?.toLongOrNull()

        if (duration == null) {

            Toast.makeText(
                context,
                "Unable to check video duration",
                Toast.LENGTH_LONG
            ).show()

            false

        } else if (duration > 60000) {

            Toast.makeText(
                context,
                "Please select a video of 60 seconds or less",
                Toast.LENGTH_LONG
            ).show()

            false

        } else {
            true
        }

    } catch (e: Exception) {

        Toast.makeText(
            context,
            "Unable to read this video",
            Toast.LENGTH_LONG
        ).show()

        false

    } finally {
        retriever.release()
    }
}

private val DarkBackground = Color(0xFF101018)
private val CardBackground = Color(0xFF1D1D2B)
private val Purple = Color(0xFF9B6DFF)
private val LightPurple = Color(0xFFC5A8FF)

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

      setContent {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Purple,
            onPrimary = Color.White,
            background = DarkBackground,
            onBackground = Color.White,
            surface = CardBackground,
            onSurface = Color.White,
            secondary = LightPurple,
            onSecondary = Color.White
        )
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = DarkBackground,
            contentColor = Color.White
        ) {
            AutoReelHomeScreen()
        }
    }
      }
    }
}

@Composable
fun AutoReelHomeScreen() {

    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    var isImporting by remember {
        mutableStateOf(false)
    }

    var importProgress by remember {
        mutableIntStateOf(0)
    }

    var importedVideoFile by remember {
        mutableStateOf<File?>(null)
    }

    var isVideoExported by remember {
    mutableStateOf(false)
    }

    var showVideoOptions by remember {
        mutableStateOf(false)
    }

    var showVideoEditor by remember {
        mutableStateOf(false)
    }

    var selectedVideoUri by remember {
        mutableStateOf<Uri?>(null)
    }

    fun startVideoImport(uri: Uri) {

        coroutineScope.launch {

            isImporting = true
            importProgress = 0
            importedVideoFile = null
            selectedVideoUri = null
            showVideoEditor = false
          isVideoExported = false

            val file = importVideoToCache(
                context,
                uri
            ) { progress ->

                importProgress = progress
            }

            isImporting = false

            if (file != null) {

                importedVideoFile = file
                selectedVideoUri = uri

                Toast.makeText(
                    context,
                    "Video imported successfully!",
                    Toast.LENGTH_SHORT
                ).show()

            } else {

                selectedVideoUri = null

                Toast.makeText(
                    context,
                    "Video import failed. Please try again.",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->

        if (uri != null) {

            if (
                isValidVideoFile(context, uri) &&
                isVideoWithinOneMinute(context, uri)
            ) {
                startVideoImport(uri)
            } else {
                selectedVideoUri = null
            }
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->

        if (result.resultCode == Activity.RESULT_OK) {

            val uri = result.data?.data

            if (uri != null) {

                if (
                    isValidVideoFile(context, uri) &&
                    isVideoWithinOneMinute(context, uri)
                ) {
                    startVideoImport(uri)
                } else {
                    selectedVideoUri = null
                }

            } else {

                selectedVideoUri = null

                Toast.makeText(
                    context,
                    "Unable to get recorded video",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    Column(
    modifier = Modifier
        .fillMaxSize()
        .background(DarkBackground)
        .then(
            if (showVideoEditor && importedVideoFile != null) {
                Modifier
            } else {
                Modifier.verticalScroll(rememberScrollState())
            }
        )
        .padding(20.dp)
) {

        if (showVideoEditor && importedVideoFile != null) {

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {

                TextButton(
                    onClick = {
                        showVideoEditor = false
                    }
                ) {
                    Text(
                        text = "← Back to Home",
                        color = LightPurple
                    )
                }
            }

            VideoEditorScreen(
                videoFile = importedVideoFile!!,
                onExportCompleted = { exportedFile ->

                    importedVideoFile = exportedFile
                    selectedVideoUri = Uri.fromFile(exportedFile)
                    showVideoEditor = false
                  isVideoExported = true


                  

                    
                }
            )

        } else {

            if (isImporting) {

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = CardBackground,
                    shape = RoundedCornerShape(16.dp)
                ) {

                    Column(
                        modifier = Modifier.padding(16.dp)
                    ) {

                        Text(
                            text = "Importing Your Video...",
                            color = Color.White,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        LinearProgressIndicator(
                            progress = {
                                importProgress / 100f
                            },
                            modifier = Modifier.fillMaxWidth(),
                            color = Purple,
                            trackColor = Color.DarkGray
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = "$importProgress% Completed",
                            color = LightPurple,
                            fontSize = 13.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {

                Column {

                    Text(
                        text = "AutoReel AI",
                        color = Color.White,
                        fontSize = 25.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        text = "Create amazing reels with AI",
                        color = Color.LightGray,
                        fontSize = 12.sp
                    )
                }

                Text(
                    text = "✦ AI",
                    color = LightPurple,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(28.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color(0xFF542A9E),
                                Color(0xFF25204A),
                                Color(0xFF17172B)
                            )
                        ),
                        shape = RoundedCornerShape(24.dp)
                    )
                    .padding(22.dp)
            ) {

                Column {

                    Text(
                        text = "YOUR VIDEO,",
                        color = Color.White,
                        fontSize = 25.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        text = "YOUR NEXT REEL ✨",
                        color = LightPurple,
                        fontSize = 25.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = "Turn ordinary videos into amazing reels.",
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 13.sp
                    )

                    Spacer(modifier = Modifier.height(22.dp))

                    Button(
                        onClick = {
                            showVideoOptions = true
                        },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !isImporting,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Purple
                        ),
                        shape = RoundedCornerShape(14.dp)
                    ) {

                        Text(
                            text = "+  Create New Reel",
                            color = Color.White,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(vertical = 5.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            if (selectedVideoUri != null) {

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = CardBackground,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, Purple)
                ) {

                    Column(
                        modifier = Modifier.padding(16.dp)
                    ) {

                        Text(
                            text = "✓ Video Selected",
                            color = LightPurple,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = "Your video is ready for editing.",
                            color = Color.LightGray,
                            fontSize = 13.sp
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        Button(
                            onClick = {
                                showVideoEditor = true
                            },
                            modifier = Modifier.fillMaxWidth(),
                            enabled = importedVideoFile != null,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Purple
                            )
                        ) {
                            Text("Open Video Editor")
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        OutlinedButton(
                            onClick = {
                                showVideoOptions = true
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Choose Another Video")
                        }
                      if (
    isVideoExported &&
    importedVideoFile != null &&
    importedVideoFile!!.exists()
) {
    Spacer(modifier = Modifier.height(10.dp))

    VideoShareButton(
        videoFile = importedVideoFile!!
    )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))
            }

            Text(
                text = "Choose a Style",
                color = Color.White,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {

                TemplateCard("🔥", "Trending", Modifier.weight(1f))
                TemplateCard("🎬", "Cinematic", Modifier.weight(1f))
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {

                TemplateCard("✨", "Aesthetic", Modifier.weight(1f))
                TemplateCard("⚡", "Fast Beat", Modifier.weight(1f))
            }

            Spacer(modifier = Modifier.height(28.dp))

            Text(
                text = "My Reels",
                color = Color.White,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(12.dp))

            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = CardBackground,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, Color(0xFF343448))
            ) {

                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {

                    Text(
                        text = "🎥",
                        fontSize = 32.sp
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "No reels created yet",
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold
                    )

                    Text(
                        text = "Your finished videos will appear here.",
                        color = Color.LightGray,
                        fontSize = 12.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = "Made with AutoReel AI ✦",
                color = Color.Gray,
                fontSize = 11.sp,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )

            Spacer(modifier = Modifier.height(12.dp))
        }
    }

    if (showVideoOptions) {

        AlertDialog(
            onDismissRequest = {
                showVideoOptions = false
            },
            containerColor = CardBackground,
            title = {

                Text(
                    text = "Create New Reel",
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {

                Column {

                    Text(
                        text = "Choose how you want to add your video.",
                        color = Color.LightGray
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Button(
                        onClick = {

                            showVideoOptions = false

                            galleryLauncher.launch(
                                PickVisualMediaRequest(
                                    ActivityResultContracts.PickVisualMedia.VideoOnly
                                )
                            )
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Purple
                        )
                    ) {
                        Text("📁  Choose from Gallery")
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedButton(
                        onClick = {

                            showVideoOptions = false

                            val cameraIntent = Intent(
                                MediaStore.ACTION_VIDEO_CAPTURE
                            ).apply {

                                putExtra(
                                    MediaStore.EXTRA_DURATION_LIMIT,
                                    60
                                )
                            }

                            if (
                                cameraIntent.resolveActivity(
                                    context.packageManager
                                ) != null
                            ) {
                                cameraLauncher.launch(cameraIntent)
                            } else {
                                Toast.makeText(
                                    context,
                                    "No camera app available",
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {

                        Text(
                            text = "📷  Record Video",
                            color = LightPurple
                        )
                    }
                }
            },
            confirmButton = {

                TextButton(
                    onClick = {
                        showVideoOptions = false
                    }
                ) {
                    Text("Cancel", color = LightPurple)
                }
            }
        )
    }
}

@Composable
fun TemplateCard(
    emoji: String,
    title: String,
    modifier: Modifier = Modifier
) {

    Surface(
        modifier = modifier.height(105.dp),
        color = CardBackground,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, Color(0xFF343448))
    ) {

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {

            Text(
                text = emoji,
                fontSize = 27.sp
            )

            Spacer(modifier = Modifier.height(7.dp))

            Text(
                text = title,
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
        }

    }
}
