package com.fishai.cardnote.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.fishai.cardnote.data.CardEntity
import com.fishai.cardnote.ui.theme.CardBackgroundVariant
import java.io.File
import java.text.SimpleDateFormat
import java.util.Locale
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import android.graphics.BitmapFactory
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester

@Composable
fun TitleContentCard(
    card: CardEntity,
    onContentClick: (CardArea) -> Unit,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit,
    onContentChange: (CardArea, String) -> Unit
) {
    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            CardHeader(
                title = card.title,
                onEditClick = onEditClick,
                onDeleteClick = onDeleteClick,
                onTitleChange = { onContentChange(CardArea.TITLE, it) }
            )
            
            Box(modifier = Modifier
                .fillMaxSize()
                .weight(1f)
                .padding(start = 24.dp, end = 24.dp, bottom = 48.dp, top = 20.dp)
            ) {
                val scrollState = rememberScrollState()
                val focusRequester = remember { FocusRequester() }
                var isFocused by remember { mutableStateOf(false) }

                val density = LocalDensity.current
                val lineHeightPx = with(density) { 34.sp.toPx() }
                // Round to nearest integer to avoid accumulation errors between Text layout and Canvas drawing
                val snappedLineHeightPx = kotlin.math.round(lineHeightPx).toFloat()
                val snappedLineHeightSp = with(density) { snappedLineHeightPx.toSp() }

                val lineColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.2f)
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(scrollState)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { focusRequester.requestFocus() }
                        .drawBehind {
                            val strokeWidth = 2f
                            val lineHeight = snappedLineHeightPx
                            val dashEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 5f), 0f)
                            val scrollOffset = scrollState.value.toFloat()
                            
                            val startK = (scrollOffset / lineHeight).toInt()
                            val endK = ((scrollOffset + size.height) / lineHeight).toInt() + 1
                            
                            for (i in startK..endK) {
                                val y = (i + 1) * lineHeight - 14.dp.toPx()
                                drawLine(
                                    color = lineColor,
                                    start = Offset(0f, y),
                                    end = Offset(size.width, y),
                                    strokeWidth = strokeWidth,
                                    pathEffect = dashEffect
                                )
                            }
                        }
                ) {
                    var contentState by remember { mutableStateOf(TextFieldValue(text = card.content)) }
                    
                    FocusOnTapBox(isFocused = isFocused, onFocusRequest = { focusRequester.requestFocus() }) {
                        BasicTextField(
                            value = contentState,
                            onValueChange = { 
                                contentState = it
                                if (card.content != it.text) {
                                    onContentChange(CardArea.CONTENT, it.text) 
                                }
                            },
                            textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface, lineHeight = snappedLineHeightSp),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(focusRequester)
                                .onFocusChanged { isFocused = it.isFocused }
                        )
                    }
                }
            }
        }
        
        Text(
            text = SimpleDateFormat("yyyy/MM/dd HH:mm", Locale.getDefault()).format(java.util.Date(card.updatedAt)),
            style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 24.dp, bottom = 20.dp)
        )
    }
}

@Composable
fun ContentOnlyCard(
    card: CardEntity,
    onContentClick: (CardArea) -> Unit,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit,
    onContentChange: (CardArea, String) -> Unit
) {
    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            CardHeader(
                title = "",
                onEditClick = onEditClick,
                onDeleteClick = onDeleteClick,
                showTitle = false
            )
            Box(modifier = Modifier
                .fillMaxSize()
                .weight(1f)
                .padding(start = 24.dp, end = 24.dp, bottom = 48.dp, top = 20.dp)
            ) {
                val scrollState = rememberScrollState()
                val focusRequester = remember { FocusRequester() }
                var isFocused by remember { mutableStateOf(false) }

                val density = LocalDensity.current
                val lineHeightPx = with(density) { 34.sp.toPx() }
                // Round to nearest integer to avoid accumulation errors between Text layout and Canvas drawing
                val snappedLineHeightPx = kotlin.math.round(lineHeightPx).toFloat()
                val snappedLineHeightSp = with(density) { snappedLineHeightPx.toSp() }

                val lineColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.2f)
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(scrollState)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { focusRequester.requestFocus() }
                        .drawBehind {
                            val strokeWidth = 2f
                            val lineHeight = snappedLineHeightPx
                            val dashEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 5f), 0f)
                            val scrollOffset = scrollState.value.toFloat()
                            
                            val startK = (scrollOffset / lineHeight).toInt()
                            val endK = ((scrollOffset + size.height) / lineHeight).toInt() + 1
                            
                            for (i in startK..endK) {
                                val y = (i + 1) * lineHeight - 14.dp.toPx()
                                drawLine(
                                    color = lineColor,
                                    start = Offset(0f, y),
                                    end = Offset(size.width, y),
                                    strokeWidth = strokeWidth,
                                    pathEffect = dashEffect
                                )
                            }
                        }
                ) {
                    var contentState by remember { mutableStateOf(TextFieldValue(text = card.content)) }
                    
                    FocusOnTapBox(isFocused = isFocused, onFocusRequest = { focusRequester.requestFocus() }) {
                        BasicTextField(
                            value = contentState,
                            onValueChange = { 
                                contentState = it
                                if (card.content != it.text) {
                                    onContentChange(CardArea.CONTENT, it.text)
                                }
                            },
                            textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface, lineHeight = snappedLineHeightSp),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(focusRequester)
                                .onFocusChanged { isFocused = it.isFocused }
                        )
                    }
                }
            }
        }
        Text(
            text = SimpleDateFormat("yyyy/MM/dd HH:mm", Locale.getDefault()).format(java.util.Date(card.updatedAt)),
            style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 24.dp, bottom = 20.dp)
        )
    }
}

@Composable
fun CenterTitleCard(
    card: CardEntity,
    onContentClick: (CardArea) -> Unit,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit,
    onContentChange: (CardArea, String) -> Unit
) {
    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 60.dp),
            contentAlignment = Alignment.Center
        ) {
             if (card.title.isEmpty()) {
                 Text(
                    text = "输入内容...",
                    style = MaterialTheme.typography.headlineSmall.copy(
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                        fontWeight = androidx.compose.ui.text.font.FontWeight.Medium
                    ),
                    textAlign = TextAlign.Center
                )
            }
            var titleState by remember { mutableStateOf(TextFieldValue(text = card.title)) }
            val focusRequester = remember { FocusRequester() }
            var isFocused by remember { mutableStateOf(false) }

            FocusOnTapBox(isFocused = isFocused, onFocusRequest = { focusRequester.requestFocus() }) {
                BasicTextField(
                    value = titleState,
                    onValueChange = {
                        titleState = it
                        if (card.title != it.text) {
                            onContentChange(CardArea.TITLE, it.text)
                        }
                    },
                    textStyle = MaterialTheme.typography.headlineSmall.copy(
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                        fontWeight = androidx.compose.ui.text.font.FontWeight.Medium
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester)
                        .onFocusChanged { isFocused = it.isFocused }
                )
            }
        }

        Box(modifier = Modifier.align(Alignment.TopCenter)) {
            CardHeader(
                title = "",
                onEditClick = onEditClick,
                onDeleteClick = onDeleteClick,
                showTitle = false
            )
        }

        Text(
            text = SimpleDateFormat("yyyy/MM/dd HH:mm", Locale.getDefault()).format(java.util.Date(card.updatedAt)),
            style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 24.dp, bottom = 20.dp)
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ImageContentCard(
    card: CardEntity,
    onContentClick: (CardArea) -> Unit,
    onContentLongClick: ((CardArea) -> Unit)? = null,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit,
    onContentChange: (CardArea, String) -> Unit,
    onImagePositioned: ((LayoutCoordinates) -> Unit)? = null
) {
    val isVerticalImage = remember(card.imagePath) {
        if (card.imagePath != null) {
            val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(card.imagePath, options)
            options.outHeight > options.outWidth
        } else {
            false
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(if (isVerticalImage) 3f else 1f)
                    .padding(start = 24.dp, end = 24.dp, top = 24.dp, bottom = 16.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(16.dp))
                        .combinedClickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { onContentClick(CardArea.IMAGE) },
                            onLongClick = { onContentLongClick?.invoke(CardArea.IMAGE) }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (card.imagePath != null) {
                        AsyncImage(
                            model = File(card.imagePath),
                            contentDescription = null,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(color = CardBackgroundVariant),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = "添加图片",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                modifier = Modifier.size(48.dp)
                            )
                        }
                    }
                }
            }
            
            CardHeader(
                title = card.title,
                onEditClick = onEditClick,
                onDeleteClick = onDeleteClick,
                showTitle = true,
                onTitleChange = { onContentChange(CardArea.TITLE, it) }
            )
            
            Box(modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(start = 24.dp, end = 24.dp, bottom = 48.dp, top = 20.dp)
            ) {
                val scrollState = rememberScrollState()
                val focusRequester = remember { FocusRequester() }
                var isFocused by remember { mutableStateOf(false) }

                val density = LocalDensity.current
                val lineHeightPx = with(density) { 34.sp.toPx() }
                val snappedLineHeightPx = kotlin.math.round(lineHeightPx).toFloat()
                val snappedLineHeightSp = with(density) { snappedLineHeightPx.toSp() }

                val lineColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.2f)
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(scrollState)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { focusRequester.requestFocus() }
                        .drawBehind {
                            val strokeWidth = 2f
                            val lineHeight = snappedLineHeightPx
                            val dashEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 5f), 0f)
                            val scrollOffset = scrollState.value.toFloat()
                            
                            val startK = (scrollOffset / lineHeight).toInt()
                            val endK = ((scrollOffset + size.height) / lineHeight).toInt() + 1
                            
                            for (i in startK..endK) {
                                val y = (i + 1) * lineHeight - 14.dp.toPx()
                                drawLine(
                                    color = lineColor,
                                    start = Offset(0f, y),
                                    end = Offset(size.width, y),
                                    strokeWidth = strokeWidth,
                                    pathEffect = dashEffect
                                )
                            }
                        }
                ) {
                    if (card.content.isEmpty()) {
                        Text(
                            text = "添加描述...",
                            style = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    var contentState by remember { mutableStateOf(TextFieldValue(text = card.content)) }
                    
                    FocusOnTapBox(isFocused = isFocused, onFocusRequest = { focusRequester.requestFocus() }) {
                        BasicTextField(
                            value = contentState,
                            onValueChange = { 
                                contentState = it
                                if (card.content != it.text) {
                                    onContentChange(CardArea.CONTENT, it.text)
                                }
                            },
                            textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface, lineHeight = snappedLineHeightSp),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(focusRequester)
                                .onFocusChanged { isFocused = it.isFocused }
                        )
                    }
                }
            }
        }
        Text(
            text = SimpleDateFormat("yyyy/MM/dd HH:mm", Locale.getDefault()).format(java.util.Date(card.updatedAt)),
            style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 24.dp, bottom = 20.dp)
        )
    }
}

@Composable
fun FocusOnTapBox(
    isFocused: Boolean,
    onFocusRequest: () -> Unit,
    content: @Composable () -> Unit
) {
    Box {
        content()
        if (!isFocused) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            down.consume()
                            val up = waitForUpOrCancellation()
                            if (up != null) {
                                onFocusRequest()
                            }
                        }
                    }
            )
        }
    }
}
