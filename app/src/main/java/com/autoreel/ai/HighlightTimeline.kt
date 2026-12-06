
package com.autoreel.ai

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Composable
fun HighlightTimeline(
    durationSeconds: Float,
    highlights: List<HighlightClip>,
    selectedStartSeconds: Float,
    selectedEndSeconds: Float,
    modifier: Modifier = Modifier
) {

    if (durationSeconds <= 0f) {
        return
    }

    val safeDuration = durationSeconds

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
    ) {

        Text(
            text = "Auto Highlights Timeline",
            style = MaterialTheme.typography.titleSmall
        )

        Spacer(modifier = Modifier.height(8.dp))

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(32.dp)
        ) {

            val trackHeight = 10.dp.toPx()
            val trackTop = (size.height - trackHeight) / 2f

            drawRoundRect(
                color = Color.DarkGray,
                topLeft = Offset(0f, trackTop),
                size = Size(size.width, trackHeight),
                cornerRadius = CornerRadius(8.dp.toPx())
            )

            highlights.forEach { clip ->

                val startFraction = (
                    clip.startMs / 1000f / safeDuration
                ).coerceIn(0f, 1f)

                val endFraction = (
                    clip.endMs / 1000f / safeDuration
                ).coerceIn(0f, 1f)

                val left = startFraction * size.width
                val right = endFraction * size.width

                if (right > left) {

                    drawRoundRect(
                        color = Color(0xFF9B6DFF),
                        topLeft = Offset(left, trackTop),
                        size = Size(
                            right - left,
                            trackHeight
                        ),
                        cornerRadius = CornerRadius(8.dp.toPx())
                    )
                }
            }

            val selectedStart = (
                selectedStartSeconds / safeDuration
            ).coerceIn(0f, 1f) * size.width

            val selectedEnd = (
                selectedEndSeconds / safeDuration
            ).coerceIn(0f, 1f) * size.width

            if (selectedEnd > selectedStart) {

                drawRoundRect(
                    color = Color(0xFF4CAF50),
                    topLeft = Offset(
                        selectedStart,
                        trackTop + 3.dp.toPx()
                    ),
                    size = Size(
                        selectedEnd - selectedStart,
                        trackHeight - 6.dp.toPx()
                    ),
                    cornerRadius = CornerRadius(6.dp.toPx())
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "Purple = Suggested Highlights",
            style = MaterialTheme.typography.bodySmall,
            color = Color(0xFFC5A8FF)
        )

        Text(
            text = "Green = Currently Selected Video Range",
            style = MaterialTheme.typography.bodySmall,
            color = Color(0xFF4CAF50)
        )
    }
}
