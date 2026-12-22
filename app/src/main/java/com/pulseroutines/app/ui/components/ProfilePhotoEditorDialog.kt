package com.pulseroutines.app.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.RotateLeft
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.rounded.BrightnessMedium
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.pulseroutines.app.engine.ImageCropHelper
import com.pulseroutines.app.ui.theme.LocalGlassPalette
import kotlin.math.roundToInt

/**
 * Built-in EXIF-upright circular profile photo cropper & editor.
 * Supports pinch-to-zoom, drag-to-pan, 90° left/right rotation, and brightness adjustment.
 */
@Composable
fun ProfilePhotoEditorDialog(
    sourceBitmap: Bitmap,
    onDismiss: () -> Unit,
    onApply: (Bitmap) -> Unit
) {
    val glass = LocalGlassPalette.current
    val colors = MaterialTheme.colorScheme

    var rotationDeg by remember { mutableFloatStateOf(0f) }
    var zoom by remember { mutableFloatStateOf(1f) }
    var panX by remember { mutableFloatStateOf(0f) }
    var panY by remember { mutableFloatStateOf(0f) }
    var brightness by remember { mutableFloatStateOf(0f) }

    val imageBitmap = remember(sourceBitmap) { sourceBitmap.asImageBitmap() }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp),
            shape = RoundedCornerShape(30.dp),
            color = colors.surface,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("Edit Profile Photo", style = MaterialTheme.typography.titleLarge, color = colors.onSurface)
                        Text("Pinch, drag, rotate or brighten", style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                    }
                    TextButton(onClick = {
                        rotationDeg = 0f
                        zoom = 1f
                        panX = 0f
                        panY = 0f
                        brightness = 0f
                    }) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Reset")
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Interactive circular crop viewport
                val colorMatrix = remember(brightness) {
                    ColorMatrix(
                        floatArrayOf(
                            1f, 0f, 0f, 0f, brightness,
                            0f, 1f, 0f, 0f, brightness,
                            0f, 0f, 1f, 0f, brightness,
                            0f, 0f, 0f, 1f, 0f
                        )
                    )
                }

                Box(
                    modifier = Modifier
                        .size(236.dp)
                        .clip(CircleShape)
                        .background(Color.Black)
                        .border(2.5.dp, glass.coralBg, CircleShape)
                        .pointerInput(Unit) {
                            detectTransformGestures { _, pan, gestureZoom, _ ->
                                zoom = (zoom * gestureZoom).coerceIn(1f, 3f)
                                val scaleFactor = (size.width * 0.45f).coerceAtLeast(1f)
                                panX = (panX + pan.x / scaleFactor).coerceIn(-1.2f, 1.2f)
                                panY = (panY + pan.y / scaleFactor).coerceIn(-1.2f, 1.2f)
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(
                        modifier = Modifier
                            .size(236.dp)
                            .graphicsLayer {
                                rotationZ = rotationDeg
                            }
                    ) {
                        val effectiveRotated = ((rotationDeg.roundToInt() % 180) != 0)
                        val srcW = if (effectiveRotated) sourceBitmap.height.toFloat() else sourceBitmap.width.toFloat()
                        val srcH = if (effectiveRotated) sourceBitmap.width.toFloat() else sourceBitmap.height.toFloat()
                        val baseScale = maxOf(size.width / srcW, size.height / srcH)
                        val finalScale = baseScale * zoom

                        val drawW = sourceBitmap.width * finalScale
                        val drawH = sourceBitmap.height * finalScale
                        // Apply pan in screen space inverse-rotated
                        val rad = Math.toRadians(-rotationDeg.toDouble())
                        val cos = kotlin.math.cos(rad).toFloat()
                        val sin = kotlin.math.sin(rad).toFloat()
                        val dx = panX * size.width * 0.45f
                        val dy = panY * size.height * 0.45f
                        val localDx = dx * cos - dy * sin
                        val localDy = dx * sin + dy * cos

                        drawImage(
                            image = imageBitmap,
                            dstOffset = IntOffset(
                                ((size.width - drawW) / 2f + localDx).roundToInt(),
                                ((size.height - drawH) / 2f + localDy).roundToInt()
                            ),
                            dstSize = IntSize(drawW.roundToInt().coerceAtLeast(1), drawH.roundToInt().coerceAtLeast(1)),
                            colorFilter = ColorFilter.colorMatrix(colorMatrix)
                        )
                    }
                    // Subtle rule-of-thirds circle guide
                    Canvas(modifier = Modifier.size(236.dp)) {
                        val r = size.minDimension / 2f
                        drawLine(Color.White.copy(alpha = 0.22f), Offset(0f, size.height / 3f), Offset(size.width, size.height / 3f), 1f)
                        drawLine(Color.White.copy(alpha = 0.22f), Offset(0f, size.height * 2f / 3f), Offset(size.width, size.height * 2f / 3f), 1f)
                        drawCircle(Color.White.copy(alpha = 0.14f), r * 0.65f, center)
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Rotate buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { rotationDeg = (rotationDeg - 90f) % 360f },
                        shape = RoundedCornerShape(99.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.RotateLeft, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Rotate L")
                    }
                    OutlinedButton(
                        onClick = { rotationDeg = (rotationDeg + 90f) % 360f },
                        shape = RoundedCornerShape(99.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.RotateRight, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Rotate R")
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Zoom slider
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Rounded.ZoomIn, contentDescription = null, tint = colors.onSurfaceVariant, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Zoom", style = MaterialTheme.typography.labelMedium, modifier = Modifier.width(70.dp))
                    Slider(
                        value = zoom,
                        onValueChange = { zoom = it },
                        valueRange = 1f..3f,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Brightness slider
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Rounded.BrightnessMedium, contentDescription = null, tint = colors.onSurfaceVariant, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Brightness", style = MaterialTheme.typography.labelMedium, modifier = Modifier.width(70.dp))
                    Slider(
                        value = brightness,
                        onValueChange = { brightness = it },
                        valueRange = -40f..40f,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(99.dp),
                        modifier = Modifier.weight(1f)
                    ) { Text("Cancel") }
                    Button(
                        onClick = {
                            val edited = ImageCropHelper.renderEditedAvatar(
                                source = sourceBitmap,
                                rotationDegrees = rotationDeg,
                                zoom = zoom,
                                panXFraction = panX,
                                panYFraction = panY,
                                brightness = brightness,
                                outputSizePx = 512
                            )
                            onApply(edited)
                        },
                        shape = RoundedCornerShape(99.dp),
                        modifier = Modifier.weight(1f)
                    ) { Text("Apply Photo") }
                }
            }
        }
    }
}
