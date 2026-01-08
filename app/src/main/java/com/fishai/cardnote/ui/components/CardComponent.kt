package com.fishai.cardnote.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import com.fishai.cardnote.data.CardEntity
import com.fishai.cardnote.data.CardStyle
import com.fishai.cardnote.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import kotlin.math.roundToInt
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.geometry.Offset
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import kotlinx.coroutines.launch
import kotlinx.coroutines.Job
import androidx.compose.ui.graphics.graphicsLayer
import kotlin.math.absoluteValue
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitLongPressOrCancellation
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size

enum class CardArea {
    TITLE,
    CONTENT,
    IMAGE
}

@Composable
fun CardComponent(
    card: CardEntity,
    backgroundColor: Color,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit,
    onContentClick: (CardArea) -> Unit,
    onContentLongClick: ((CardArea) -> Unit)? = null,
    onContentChange: (CardArea, String) -> Unit, // Add callback for content changes
    onExport: (CardEntity, ImageBitmap) -> Unit,
    modifier: Modifier = Modifier
) {
    val isDarkTheme = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val finalBackgroundColor = if (isDarkTheme) MaterialTheme.colorScheme.surfaceVariant else backgroundColor
    val finalBorderColor = if (isDarkTheme) MaterialTheme.colorScheme.outline else BorderColor

    val density = LocalDensity.current
    val offsetY = remember { Animatable(0f) }
    val scale = remember { Animatable(1f) }
    val swipeThreshold = with(density) { 100.dp.toPx() }
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val captureLayer = rememberGraphicsLayer()

    val swipeProgress = (offsetY.value.absoluteValue / swipeThreshold).coerceIn(0f, 1f)
    val swipeScale = 1f - (swipeProgress * 0.08f)

    var cardLayoutCoordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var imageLayoutCoordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }

    Card(
        modifier = modifier
            .onGloballyPositioned { cardLayoutCoordinates = it }
            .offset { IntOffset(0, offsetY.value.roundToInt()) }
            .graphicsLayer {
                scaleX = scale.value * swipeScale
                scaleY = scale.value * swipeScale
            }
            .drawWithContent {
                captureLayer.record {
                    this@drawWithContent.drawContent()
                }
                drawContent()
            }
            .aspectRatio(9f / 16f)
            .padding(horizontal = 8.dp, vertical = 12.dp)
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val isConsumed = down.isConsumed
                    val longPress = awaitLongPressOrCancellation(down.id)
                    
                    var isImageClick = false
                    if (card.cardStyle == CardStyle.IMAGE_CONTENT) {
                        val cardCoords = cardLayoutCoordinates
                        val imageCoords = imageLayoutCoordinates
                        if (cardCoords != null && imageCoords != null && cardCoords.isAttached && imageCoords.isAttached) {
                            val imagePosInCard = cardCoords.localPositionOf(imageCoords, Offset.Zero)
                            val imageSize = imageCoords.size
                            val imageRect = Rect(imagePosInCard, Size(imageSize.width.toFloat(), imageSize.height.toFloat()))
                            if (imageRect.contains(down.position)) {
                                isImageClick = true
                            }
                        }
                    }

                    if (longPress != null && !(isConsumed && isImageClick)) {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        
                        scope.launch {
                            scale.animateTo(
                                targetValue = 0.95f,
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                    stiffness = Spring.StiffnessMedium
                                )
                            )
                        }
                        
                        var pointerId = longPress.id
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == pointerId }
                            
                            if (change == null || !change.pressed) {
                                break
                            }
                            
                            val dragAmount = change.positionChange()
                            if (dragAmount != Offset.Zero) {
                                val newOffset = offsetY.value + dragAmount.y
                                if (newOffset <= 0) {
                                    scope.launch {
                                        offsetY.snapTo(newOffset)
                                    }
                                }
                                change.consume()
                            }
                        }
                        
                        if (offsetY.value < -swipeThreshold) {
                            scope.launch {
                                val bitmap = captureLayer.toImageBitmap()
                                onExport(card, bitmap)
                            }
                        }
                        
                        // Reset animations with bounce
                        scope.launch {
                            offsetY.animateTo(
                                targetValue = 0f,
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioLowBouncy,
                                    stiffness = Spring.StiffnessLow
                                )
                            )
                        }
                        scope.launch {
                            scale.animateTo(
                                targetValue = 1f,
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                    stiffness = Spring.StiffnessMedium
                                )
                            )
                        }
                    }
                }
            },
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = finalBackgroundColor),
        border = BorderStroke(1.dp, finalBorderColor)
    ) {
        when (card.cardStyle) {
            CardStyle.TITLE_CONTENT -> TitleContentCard(card, onContentClick, onEditClick, onDeleteClick, onContentChange)
            CardStyle.CONTENT_ONLY -> ContentOnlyCard(card, onContentClick, onEditClick, onDeleteClick, onContentChange)
            CardStyle.CENTER_TITLE -> CenterTitleCard(card, onContentClick, onEditClick, onDeleteClick, onContentChange)
            CardStyle.IMAGE_CONTENT -> ImageContentCard(
                card, 
                onContentClick, 
                onContentLongClick, 
                onEditClick, 
                onDeleteClick, 
                onContentChange,
                onImagePositioned = { imageLayoutCoordinates = it }
            )
        }
    }
}

@Composable
fun CardHeader(
    title: String,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit,
    onTitleChange: ((String) -> Unit)? = null, // Added callback for title edit
    showTitle: Boolean = true
) {
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 24.dp, end = 16.dp, top = 28.dp, bottom = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            if (showTitle) {
                Column(modifier = Modifier.weight(1f)) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        if (title.isEmpty()) {
                            Text(
                                text = "无标题",
                                style = MaterialTheme.typography.headlineMedium.copy(color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)),
                                maxLines = 1
                            )
                        }
                        var titleState by remember { mutableStateOf(TextFieldValue(text = title)) }
                        BasicTextField(
                            value = titleState,
                            onValueChange = { 
                                titleState = it
                                if (title != it.text) {
                                    onTitleChange?.invoke(it.text)
                                }
                            },
                            textStyle = MaterialTheme.typography.headlineMedium.copy(color = MaterialTheme.colorScheme.onSurface),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            enabled = onTitleChange != null
                        )
                    }
                }
            } else {
                Spacer(modifier = Modifier.weight(1f))
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onDeleteClick) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "删除",
                        tint = TextSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(onClick = onEditClick) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "编辑",
                        tint = TextSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
        HorizontalDivider(color = DividerColor, thickness = 1.dp, modifier = Modifier.padding(horizontal = 24.dp))
    }
}
