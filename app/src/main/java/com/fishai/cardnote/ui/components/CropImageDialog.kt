package com.fishai.cardnote.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CropLandscape
import androidx.compose.material.icons.filled.CropPortrait
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.max

import androidx.compose.ui.platform.LocalView
import android.app.Activity
import androidx.core.view.WindowCompat

@Composable
fun CropImageOverlay(
    imageUri: Uri,
    onConfirm: (Bitmap) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current
    
    DisposableEffect(Unit) {
        val window = (context as Activity).window
        val insetsController = WindowCompat.getInsetsController(window, view)
        val originalAppearance = insetsController.isAppearanceLightStatusBars
        
        // Set to false (white icons) for black background
        insetsController.isAppearanceLightStatusBars = false
        
        onDispose {
            insetsController.isAppearanceLightStatusBars = originalAppearance
        }
    }

    var bitmap by remember { mutableStateOf<ImageBitmap?>(null) }
    var aspectRatio by remember { mutableStateOf(4f / 3f) } // Default Horizontal
    
    // Load bitmap
    LaunchedEffect(imageUri) {
        withContext(Dispatchers.IO) {
            try {
                context.contentResolver.openInputStream(imageUri)?.use { stream ->
                    val androidBitmap = BitmapFactory.decodeStream(stream)
                    bitmap = androidBitmap.asImageBitmap()
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    BackHandler(onBack = onDismiss)

    if (bitmap != null) {
        CropContent(
            imageBitmap = bitmap!!,
            initialAspectRatio = aspectRatio,
            onAspectRatioChange = { aspectRatio = it },
            onConfirm = onConfirm,
            onDismiss = onDismiss
        )
    } else {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                .pointerInput(Unit) { detectTapGestures(onTap = {}) },
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator()
        }
    }
}

@Composable
private fun CropContent(
    imageBitmap: ImageBitmap,
    initialAspectRatio: Float,
    onAspectRatioChange: (Float) -> Unit,
    onConfirm: (Bitmap) -> Unit,
    onDismiss: () -> Unit
) {
    var scale by remember { mutableStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    var currentAspectRatio by remember { mutableStateOf(initialAspectRatio) }
    
    // Reset transform when aspect ratio changes
    LaunchedEffect(currentAspectRatio) {
        scale = 1f
        offset = Offset.Zero
    }

    var containerSize by remember { mutableStateOf(IntSize.Zero) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .pointerInput(Unit) { detectTapGestures(onTap = {}) }
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .onSizeChanged { containerSize = it }
        ) {
            if (containerSize != IntSize.Zero) {
                val screenWidth = containerSize.width.toFloat()
                val screenHeight = containerSize.height.toFloat()
        
                // Calculate crop rect size based on aspect ratio and screen size
                val margin = 50f
                val availableWidth = screenWidth - margin * 2
                val availableHeight = screenHeight - margin * 4 // More space for buttons
                
                val cropWidth: Float
                val cropHeight: Float
                
                if (availableWidth / availableHeight > currentAspectRatio) {
                    cropHeight = availableHeight
                    cropWidth = cropHeight * currentAspectRatio
                } else {
                    cropWidth = availableWidth
                    cropHeight = cropWidth / currentAspectRatio
                }
                
                val cropRect = Rect(
                    offset = Offset(
                        (screenWidth - cropWidth) / 2,
                        (screenHeight - cropHeight) / 2 - 120f // Shift up a bit
                    ),
                    size = Size(cropWidth, cropHeight)
                )

                // Image Transform Logic
                val imageWidth = imageBitmap.width.toFloat()
                val imageHeight = imageBitmap.height.toFloat()
                
                // Initial fit scale (cover the crop rect)
                val scaleX = cropWidth / imageWidth
                val scaleY = cropHeight / imageHeight
                val minScale = max(scaleX, scaleY)
                
                var currentScale by remember { mutableStateOf(minScale) }
                var currentOffset by remember { mutableStateOf(Offset.Zero) }

                // Update initial scale/offset to center image
                LaunchedEffect(currentAspectRatio) {
                     currentScale = minScale
                     currentOffset = Offset(
                         cropRect.center.x - imageWidth * currentScale / 2,
                         cropRect.center.y - imageHeight * currentScale / 2
                     )
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) {
                            detectTransformGestures { _, pan, zoom, _ ->
                                currentScale *= zoom
                                // Limit min scale to cover the area
                                currentScale = max(currentScale, minScale)
                                
                                // Apply pan
                                currentOffset += pan
                                
                                // Constrain offset to keep image within crop rect
                                val imageLeft = currentOffset.x
                                val imageTop = currentOffset.y
                                val imageRight = imageLeft + imageWidth * currentScale
                                val imageBottom = imageTop + imageHeight * currentScale
                                
                                if (imageLeft > cropRect.left) currentOffset = currentOffset.copy(x = cropRect.left)
                                if (imageRight < cropRect.right) currentOffset = currentOffset.copy(x = cropRect.right - imageWidth * currentScale)
                                if (imageTop > cropRect.top) currentOffset = currentOffset.copy(y = cropRect.top)
                                if (imageBottom < cropRect.bottom) currentOffset = currentOffset.copy(y = cropRect.bottom - imageHeight * currentScale)
                            }
                        }
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        // Draw Image
                        withTransform({
                            translate(left = currentOffset.x, top = currentOffset.y)
                            scale(scaleX = currentScale, scaleY = currentScale, pivot = Offset.Zero)
                        }) {
                            drawImage(imageBitmap)
                        }
                        
                        // Draw Overlay (Semi-transparent black outside crop rect)
                        clipRect(
                            left = cropRect.left,
                            top = cropRect.top,
                            right = cropRect.right,
                            bottom = cropRect.bottom,
                            clipOp = ClipOp.Difference
                        ) {
                            drawRect(Color.Black.copy(alpha = 0.7f))
                        }
                        
                        // Draw Crop Border
                        drawRect(
                            color = Color.White,
                            topLeft = cropRect.topLeft,
                            size = cropRect.size,
                            style = Stroke(width = 2.dp.toPx())
                        )
                    }
                }
                
                // Controls
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 64.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier
                            .padding(bottom = 24.dp)
                            .background(Color.White.copy(alpha = 0.2f), RoundedCornerShape(24.dp))
                            .padding(8.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        IconButton(onClick = { 
                            currentAspectRatio = 4f / 3f
                            onAspectRatioChange(4f / 3f) 
                        }) {
                            Icon(
                                Icons.Default.CropLandscape, 
                                contentDescription = "Horizontal",
                                tint = if (currentAspectRatio > 1f) Color.White else Color.White.copy(alpha = 0.5f)
                            )
                        }
                        IconButton(onClick = { 
                            currentAspectRatio = 3f / 4f
                            onAspectRatioChange(3f / 4f) 
                        }) {
                            Icon(
                                Icons.Default.CropPortrait, 
                                contentDescription = "Vertical",
                                tint = if (currentAspectRatio < 1f) Color.White else Color.White.copy(alpha = 0.5f)
                            )
                        }
                    }
                    
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(32.dp)
                    ) {
                        Button(
                            onClick = onDismiss,
                            colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(alpha = 0.2f))
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Cancel")
                        }
                        
                        Button(
                            onClick = {
                                // Perform Crop
                                val cropBitmap = cropImage(
                                    source = imageBitmap.asAndroidBitmap(),
                                    cropRect = cropRect,
                                    imageOffset = currentOffset,
                                    scale = currentScale
                                )
                                onConfirm(cropBitmap)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                        ) {
                            Icon(Icons.Default.Check, contentDescription = "Confirm")
                        }
                    }
                }
            }
        }
    }
}

private fun cropImage(
    source: Bitmap,
    cropRect: Rect,
    imageOffset: Offset,
    scale: Float
): Bitmap {
    val relativeX = ((cropRect.left - imageOffset.x) / scale).toInt().coerceAtLeast(0)
    val relativeY = ((cropRect.top - imageOffset.y) / scale).toInt().coerceAtLeast(0)
    val relativeWidth = (cropRect.width / scale).toInt().coerceAtMost(source.width - relativeX)
    val relativeHeight = (cropRect.height / scale).toInt().coerceAtMost(source.height - relativeY)
    
    return Bitmap.createBitmap(
        source,
        relativeX,
        relativeY,
        relativeWidth,
        relativeHeight
    )
}
