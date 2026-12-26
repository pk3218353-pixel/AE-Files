package com.aefiles.es.feature.mediaviewer.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aefiles.es.feature.mediaviewer.data.util.FileOpenerHelper
import com.aefiles.es.feature.mediaviewer.domain.model.MediaItem
import com.aefiles.es.feature.mediaviewer.domain.model.MediaType
import com.aefiles.es.feature.mediaviewer.presentation.audio.AudioPlayerScreen
import com.aefiles.es.feature.mediaviewer.presentation.image.ImageViewerScreen
import com.aefiles.es.feature.mediaviewer.presentation.text.TextEditorScreen
import com.aefiles.es.feature.mediaviewer.presentation.video.VideoPlayerScreen
import java.io.File

@Composable
fun UniversalMediaViewerScreen(
    mediaItem: MediaItem,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    when (mediaItem.mediaType) {
        MediaType.IMAGE -> {
            ImageViewerScreen(
                mediaItem = mediaItem,
                onBack = onBack,
                modifier = modifier
            )
        }
        MediaType.VIDEO -> {
            VideoPlayerScreen(
                mediaItem = mediaItem,
                onBack = onBack,
                modifier = modifier
            )
        }
        MediaType.AUDIO -> {
            AudioPlayerScreen(
                mediaItem = mediaItem,
                onBack = onBack,
                modifier = modifier
            )
        }
        MediaType.TEXT -> {
            TextEditorScreen(
                mediaItem = mediaItem,
                onBack = onBack,
                modifier = modifier
            )
        }
        MediaType.DOCUMENT,
        MediaType.ARCHIVE,
        MediaType.OTHER -> {
            // Fallback for file types handled by external applications via "Open With" chooser
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .background(Color(0xFF0A0E14)),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(24.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .background(Color(0xFF1E293B), RoundedCornerShape(20.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Description,
                            contentDescription = null,
                            tint = Color(0xFF38BDF8),
                            modifier = Modifier.size(36.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = mediaItem.name,
                        style = MaterialTheme.typography.titleMedium.copy(
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = "${mediaItem.formattedSize} • ${mediaItem.mimeType}",
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = Color(0xFF94A3B8),
                            fontSize = 12.sp
                        )
                    )

                    Spacer(modifier = Modifier.height(24.dp))

                    Button(
                        onClick = {
                            val path = mediaItem.path
                            if (!path.isNullOrBlank()) {
                                FileOpenerHelper.openWithChooser(context, File(path))
                            } else {
                                FileOpenerHelper.openWithChooser(context, mediaItem.uri, mediaItem.mimeType)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF00E5FF),
                            contentColor = Color.Black
                        ),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.OpenInNew,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = "Open with another App", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
