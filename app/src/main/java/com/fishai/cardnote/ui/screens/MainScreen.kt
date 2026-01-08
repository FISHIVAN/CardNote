package com.fishai.cardnote.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.filled.Check
import androidx.compose.ui.graphics.toArgb
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import androidx.hilt.navigation.compose.hiltViewModel
import com.fishai.cardnote.data.CardEntity
import com.fishai.cardnote.data.CardStyle
import com.fishai.cardnote.ui.components.CardArea
import com.fishai.cardnote.ui.components.CardComponent
import com.fishai.cardnote.ui.theme.*
import com.fishai.cardnote.ui.viewmodel.CardUiState
import com.fishai.cardnote.ui.viewmodel.CardViewModel
import kotlinx.coroutines.launch
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import com.fishai.cardnote.ui.components.CropImageOverlay
import com.fishai.cardnote.ui.components.ImageViewerOverlay
import java.io.FileOutputStream
import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.shadow
import kotlin.math.absoluteValue
import androidx.compose.ui.platform.LocalContext
import android.content.Intent
import androidx.compose.ui.zIndex
import com.fishai.cardnote.utils.MarkdownUtils
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers

enum class MainDestination {
    NOTES,
    SETTINGS
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class, ExperimentalAnimationApi::class, ExperimentalLayoutApi::class)
@Composable
fun MainScreen(
    viewModel: CardViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val themeMode by viewModel.themeMode.collectAsState()
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val isImeVisible = WindowInsets.isImeVisible

    LaunchedEffect(isImeVisible) {
        if (!isImeVisible) {
            focusManager.clearFocus()
        }
    }
    
    var currentDestination by remember { mutableStateOf(MainDestination.NOTES) }
    
    // State for dialogs
    var showStyleSheet by remember { mutableStateOf(false) }
    var selectedCardForStyle by remember { mutableStateOf<CardEntity?>(null) }
    
    // State for deletion animation
    val deletingCardIds = remember { mutableStateListOf<Long>() }
    
    var showEditDialog by remember { mutableStateOf(false) }
    var editingCard by remember { mutableStateOf<CardEntity?>(null) }
    var editingArea by remember { mutableStateOf<CardArea?>(null) }
    var editContent by remember { mutableStateOf("") }

    var cropImageUri by remember { mutableStateOf<Uri?>(null) }
    var croppingCardId by remember { mutableStateOf<Long?>(null) }
    var viewingImagePath by remember { mutableStateOf<String?>(null) }
    
    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let { cropImageUri = it }
    }

    when (val state = uiState) {
        is CardUiState.Loading -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        }
        is CardUiState.Error -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(text = state.message)
            }
        }
        is CardUiState.Success -> {
            val cards = state.cards
            // Pager count = cards.size + 1 (for the "New Card" placeholder at the beginning)
            // Initial page is 1 (first card) if cards exist, otherwise 0 (new card placeholder)
            val pagerState = rememberPagerState(
                initialPage = if (cards.isNotEmpty()) 1 else 0,
                pageCount = { cards.size + 1 }
            )
            
            
            Scaffold(
                contentWindowInsets = WindowInsets(0.dp)
            ) { padding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .graphicsLayer { clip = false }
                        .pointerInput(Unit) {
                            detectTapGestures(onTap = {
                                focusManager.clearFocus()
                            })
                        }
                ) {
                    AnimatedContent(
                        targetState = currentDestination,
                        transitionSpec = {
                            fadeIn(animationSpec = tween(300)) togetherWith
                            fadeOut(animationSpec = tween(300))
                        },
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer { clip = false },
                        label = "MainScreenTransition"
                    ) { target ->
                        if (target == MainDestination.NOTES) {
                            val searchResults by viewModel.searchResults.collectAsState()
                            var isSearchExpanded by remember { mutableStateOf(false) }
                            var searchQuery by remember { mutableStateOf(TextFieldValue("")) }

                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer { clip = false }
                            ) {
                                // Title Bar
                                Row(
                                    modifier = Modifier
                                        .align(Alignment.TopCenter)
                                        .fillMaxWidth()
                                        .statusBarsPadding()
                                        .padding(horizontal = 24.dp)
                                        .padding(top = 16.dp, bottom = 8.dp)
                                        .height(64.dp)
                                        .graphicsLayer { clip = false }
                                        .zIndex(2f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "笔记",
                                        style = MaterialTheme.typography.headlineLarge.copy(
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onBackground
                                        )
                                    )

                                    Box(contentAlignment = Alignment.CenterEnd) {
                                        androidx.compose.animation.AnimatedVisibility(
                                            visible = isSearchExpanded,
                                            enter = expandHorizontally(
                                                expandFrom = Alignment.End,
                                                animationSpec = spring(
                                                    dampingRatio = Spring.DampingRatioLowBouncy,
                                                    stiffness = Spring.StiffnessLow
                                                )
                                            ) + fadeIn(
                                                animationSpec = spring(stiffness = Spring.StiffnessLow)
                                            ),
                                            exit = shrinkHorizontally(
                                                shrinkTowards = Alignment.End,
                                                animationSpec = spring(
                                                    dampingRatio = Spring.DampingRatioNoBouncy,
                                                    stiffness = Spring.StiffnessLow
                                                )
                                            ) + fadeOut(
                                                animationSpec = spring(stiffness = Spring.StiffnessLow)
                                            )
                                        ) {
                                            OutlinedTextField(
                                                value = searchQuery,
                                                onValueChange = { 
                                                    searchQuery = it
                                                    viewModel.searchNotes(it.text)
                                                },
                                                placeholder = { Text("搜索...", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)) },
                                                modifier = Modifier.width(220.dp),
                                                trailingIcon = {
                                                    IconButton(onClick = {
                                                        if (searchQuery.text.isNotEmpty()) {
                                                            searchQuery = TextFieldValue("")
                                                            viewModel.clearSearch()
                                                        } else {
                                                            isSearchExpanded = false
                                                        }
                                                    }) {
                                                        Icon(Icons.Default.Close, contentDescription = "Close Search", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                                    }
                                                },
                                                singleLine = true,
                                                shape = RoundedCornerShape(28.dp),
                                                colors = OutlinedTextFieldDefaults.colors(
                                                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                                                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                                                    focusedBorderColor = AccentPrimary,
                                                    unfocusedBorderColor = MaterialTheme.colorScheme.outline
                                                ),
                                                textStyle = MaterialTheme.typography.bodyMedium
                                            )
                                        }

                                        androidx.compose.animation.AnimatedVisibility(
                                            visible = !isSearchExpanded,
                                            enter = fadeIn(animationSpec = spring(stiffness = Spring.StiffnessLow)) + scaleIn(animationSpec = spring(stiffness = Spring.StiffnessLow)),
                                            exit = fadeOut(animationSpec = spring(stiffness = Spring.StiffnessLow)) + scaleOut(animationSpec = spring(stiffness = Spring.StiffnessLow))
                                        ) {
                                            IconButton(onClick = { isSearchExpanded = true }) {
                                                Icon(Icons.Default.Search, contentDescription = "Search", tint = MaterialTheme.colorScheme.onSurface)
                                            }
                                        }
                                    }
                                }

                                // Main Content Pager
                                HorizontalPager(
                                    state = pagerState,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .graphicsLayer { clip = false }
                                        .zIndex(1f),
                                    contentPadding = PaddingValues(
                                        start = 20.dp, 
                                        end = 20.dp, 
                                        bottom = 84.dp,
                                        top = 88.dp + WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
                                    ),
                                    pageSpacing = 16.dp,
                                    verticalAlignment = Alignment.Top,
                                    key = { page -> if (page == 0) "new_card_placeholder" else if (page - 1 < cards.size) cards[page - 1].id else "unknown_$page" }
                                ) { page ->
                                    val pageOffset = (
                                        (pagerState.currentPage - page) + pagerState.currentPageOffsetFraction
                                    ).absoluteValue

                                    // Calculate scale based on offset
                                    val scale = lerp(
                                        start = 0.85f,
                                        stop = 1f,
                                        fraction = 1f - pageOffset.coerceIn(0f, 1f)
                                    )
                                    val alpha = lerp(
                                        start = 0.5f,
                                        stop = 1f,
                                        fraction = 1f - pageOffset.coerceIn(0f, 1f)
                                    )

                                    if (page == 0) {
                                        NewCardPlaceholder(
                                            onCreateCard = {
                                                val lastStyle = cards.firstOrNull()?.cardStyle ?: CardStyle.TITLE_CONTENT
                                                viewModel.createNewCard(lastStyle)
                                                scope.launch {
                                                    pagerState.animateScrollToPage(1)
                                                }
                                            },
                                            modifier = Modifier.graphicsLayer {
                                                scaleX = scale
                                                scaleY = scale
                                                this.alpha = alpha
                                            }
                                        )
                                    } else {
                                        val cardIndex = page - 1
                                        if (cardIndex < cards.size) {
                                            val card = cards[cardIndex]
                                            val isDeleting = card.id in deletingCardIds
                                            
                                            val deleteAlpha by animateFloatAsState(
                                                targetValue = if (isDeleting) 0f else 1f,
                                                animationSpec = tween(durationMillis = 300),
                                                label = "DeleteAlphaAnimation",
                                                finishedListener = { finalValue ->
                                                    if (finalValue == 0f) {
                                                        viewModel.deleteCard(card)
                                                        deletingCardIds.remove(card.id)
                                                    }
                                                }
                                            )

                                            val context = LocalContext.current
                                            CardComponent(
                                                card = card,
                                                backgroundColor = Color(card.color),
                                                onEditClick = {
                                                    selectedCardForStyle = card
                                                    showStyleSheet = true
                                                },
                                                onDeleteClick = {
                                                    deletingCardIds.add(card.id)
                                                },
                                                onContentClick = { area ->
                                                    if (area == CardArea.IMAGE) {
                                                        if (card.imagePath != null) {
                                                            viewingImagePath = card.imagePath
                                                        } else {
                                                            croppingCardId = card.id
                                                            imagePickerLauncher.launch("image/*")
                                                        }
                                                    }
                                                },
                                                onContentLongClick = { area ->
                                                    if (area == CardArea.IMAGE && card.imagePath != null) {
                                                        croppingCardId = card.id
                                                        imagePickerLauncher.launch("image/*")
                                                    }
                                                },
                                                onContentChange = { area, newValue ->
                                                    if (area == CardArea.TITLE) {
                                                        viewModel.updateCardContent(card.id, newValue, card.content, card.imagePath)
                                                    } else if (area == CardArea.CONTENT) {
                                                        viewModel.updateCardContent(card.id, card.title, newValue, card.imagePath)
                                                    }
                                                },
                                                onExport = { exportCard, bitmap ->
                                                    scope.launch(Dispatchers.IO) {
                                                        try {
                                                                val cachePath = java.io.File(context.cacheDir, "images")
                                                                cachePath.mkdirs()
                                                                val fileName = "card_${exportCard.id}_${System.currentTimeMillis()}.png"
                                                                val file = java.io.File(cachePath, fileName)
                                                                val stream = java.io.FileOutputStream(file)
                                                                bitmap.asAndroidBitmap().compress(android.graphics.Bitmap.CompressFormat.PNG, 100, stream)
                                                                stream.close()
                                                                
                                                                val contentUri = FileProvider.getUriForFile(
                                                                    context,
                                                                    "${context.packageName}.fileprovider",
                                                                    file
                                                                )
                                                                
                                                                val intent = Intent(Intent.ACTION_SEND).apply {
                                                                    type = "image/png"
                                                                    putExtra(Intent.EXTRA_STREAM, contentUri)
                                                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                                                }
                                                                context.startActivity(Intent.createChooser(intent, "分享卡片"))
                                                            } catch (e: Exception) {
                                                                e.printStackTrace()
                                                            }
                                                        }
                                                },
                                                modifier = Modifier.graphicsLayer {
                                                    scaleX = scale
                                                    scaleY = scale
                                                    this.alpha = alpha * deleteAlpha
                                                }
                                            )
                                        }
                                    }
                                }

                            if (isSearchExpanded && searchQuery.text.isNotEmpty()) {
                                Card(
                                    modifier = Modifier
                                        .zIndex(3f)
                                        .align(Alignment.TopEnd)
                                        .statusBarsPadding()
                                        .padding(top = 80.dp, end = 24.dp)
                                        .width(220.dp)
                                        .heightIn(max = 400.dp),
                                    elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                                ) {
                                    if (searchResults.isEmpty()) {
                                        Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                                            Text("无搜索结果", color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    } else {
                                        LazyColumn(modifier = Modifier.fillMaxWidth()) {
                                            items(searchResults) { card ->
                                                ListItem(
                                                    headlineContent = { Text(card.title, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface) },
                                                    supportingContent = { Text(card.content, maxLines = 1, overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onSurfaceVariant) },
                                                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                                                    modifier = Modifier.clickable {
                                                        val index = cards.indexOfFirst { it.id == card.id }
                                                        if (index != -1) {
                                                            scope.launch {
                                                                pagerState.scrollToPage(index + 1)
                                                            }
                                                            isSearchExpanded = false
                                                            searchQuery = TextFieldValue("")
                                                            viewModel.clearSearch()
                                                        }
                                                    }
                                                )
                                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        } else {
                            SettingsScreen(
                                currentThemeMode = themeMode,
                                onThemeModeSelected = { viewModel.updateThemeMode(it) }
                            )
                        }
                    }

                    // Floating Navigation Bar
                    val tabWidth = 86.dp
                    val tabHeight = 44.dp
                    val gap = 4.dp
                    val padding = 4.dp
                    val totalWidth = tabWidth * 2 + gap + padding * 2
                    val totalHeight = tabHeight + padding * 2

                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 48.dp)
                            .size(width = totalWidth, height = totalHeight)
                            .shadow(8.dp, CircleShape)
                            .background(MaterialTheme.colorScheme.surface, CircleShape)
                            .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                    ) {
                        val selectedIndex = if (currentDestination == MainDestination.NOTES) 0 else 1
                        
                        val indicatorOffset by animateDpAsState(
                            targetValue = padding + if (selectedIndex == 0) 0.dp else (tabWidth + gap),
                            animationSpec = tween(durationMillis = 300),
                            label = "IndicatorOffset"
                        )

                        // Indicator
                        Box(
                            modifier = Modifier
                                .offset(x = indicatorOffset, y = padding)
                                .size(width = tabWidth, height = tabHeight)
                                .clip(CircleShape)
                                .background(AccentPrimary)
                        )

                        Row(
                            modifier = Modifier.padding(padding),
                            horizontalArrangement = Arrangement.spacedBy(gap)
                        ) {
                            TabItem(
                                text = "笔记",
                                isSelected = currentDestination == MainDestination.NOTES,
                                onClick = { currentDestination = MainDestination.NOTES },
                                modifier = Modifier.size(width = tabWidth, height = tabHeight)
                            )
                            TabItem(
                                text = "设置",
                                isSelected = currentDestination == MainDestination.SETTINGS,
                                onClick = { currentDestination = MainDestination.SETTINGS },
                                modifier = Modifier.size(width = tabWidth, height = tabHeight)
                            )
                        }
                    }
                }
            }
            
            if (showStyleSheet && selectedCardForStyle != null) {
                ModalBottomSheet(
                    onDismissRequest = { showStyleSheet = false },
                    containerColor = MaterialTheme.colorScheme.surface
                ) {
                    StyleSelectionContent(
                        currentStyle = selectedCardForStyle!!.cardStyle,
                        currentColor = Color(selectedCardForStyle!!.color),
                        onStyleSelected = { style ->
                            viewModel.updateCardStyle(selectedCardForStyle!!.id, style)
                            selectedCardForStyle = selectedCardForStyle!!.copy(cardStyle = style)
                        },
                        onColorSelected = { color ->
                            viewModel.updateCardColor(selectedCardForStyle!!.id, color.toArgb())
                            // Update local state to reflect change immediately if possible, 
                            // but selectedCardForStyle is not observed.
                            // We can update the state manually.
                            selectedCardForStyle = selectedCardForStyle!!.copy(color = color.toArgb())
                        }
                    )
                }
            }
            
            AnimatedVisibility(
                visible = cropImageUri != null && croppingCardId != null,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                // Remember the last valid state to display during exit animation
                val currentUri = rememberUpdatedState(cropImageUri)
                val currentId = rememberUpdatedState(croppingCardId)
                // We need to capture the non-null values. 
                // Since AnimatedVisibility keeps the content alive during exit, 
                // we need to ensure we pass non-null values if they were non-null before.
                // Actually, rememberUpdatedState will update to null when it becomes null.
                // We need to remember the *last non-null* value.
                
                var safeUri by remember { mutableStateOf<Uri?>(null) }
                var safeId by remember { mutableStateOf<Long?>(null) }
                
                if (cropImageUri != null) safeUri = cropImageUri
                if (croppingCardId != null) safeId = croppingCardId
                
                if (safeUri != null && safeId != null) {
                    val context = LocalContext.current
                    CropImageOverlay(
                        imageUri = safeUri!!,
                        onConfirm = { bitmap ->
                            scope.launch(Dispatchers.IO) {
                                try {
                                    val cachePath = java.io.File(context.cacheDir, "card_images")
                                    cachePath.mkdirs()
                                    val fileName = "crop_${safeId}_${System.currentTimeMillis()}.jpg"
                                    val file = java.io.File(cachePath, fileName)
                                    val stream = FileOutputStream(file)
                                    bitmap.compress(Bitmap.CompressFormat.JPEG, 90, stream)
                                    stream.close()
                                    
                                    val uri = Uri.fromFile(file)
                                    viewModel.updateCardImage(safeId!!, uri)
                                } catch (e: Exception) {
                                    e.printStackTrace()
                                }
                                cropImageUri = null
                                croppingCardId = null
                            }
                        },
                        onDismiss = {
                            cropImageUri = null
                            croppingCardId = null
                        }
                    )
                }
            }

            AnimatedVisibility(
                visible = viewingImagePath != null,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                var safePath by remember { mutableStateOf<String?>(null) }
                if (viewingImagePath != null) safePath = viewingImagePath
                
                if (safePath != null) {
                    ImageViewerOverlay(
                        imagePath = safePath!!,
                        onDismiss = { viewingImagePath = null }
                    )
                }
            }

            if (showEditDialog && editingCard != null && editingArea != null) {
                AlertDialog(
                    onDismissRequest = { showEditDialog = false },
                    confirmButton = {
                        TextButton(onClick = {
                            editingCard?.let { card ->
                                if (editingArea == CardArea.TITLE) {
                                    viewModel.updateCardContent(card.id, editContent, card.content, card.imagePath)
                                } else {
                                    viewModel.updateCardContent(card.id, card.title, editContent, card.imagePath)
                                }
                            }
                            showEditDialog = false
                        }) {
                            Text("保存")
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { showEditDialog = false }) {
                            Text("取消")
                        }
                    },
                    title = { Text(if (editingArea == CardArea.TITLE) "编辑标题" else "编辑内容") },
                    text = {
                        OutlinedTextField(
                            value = editContent,
                            onValueChange = { editContent = it },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                )
            }
        }
    }
}

@Composable
fun NewCardPlaceholder(
    onCreateCard: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scale = remember { Animatable(1f) }
    val scope = rememberCoroutineScope()

    Card(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale.value
                scaleY = scale.value
            }
            .aspectRatio(9f / 16f)
            .padding(horizontal = 8.dp, vertical = 12.dp)
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    
                    scope.launch {
                        scale.animateTo(
                            targetValue = 0.95f,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessMedium
                            )
                        )
                    }
                    
                    val up = waitForUpOrCancellation()
                    if (up != null) {
                        // Click action
                        onCreateCard()
                        
                        // Bounce back
                        scope.launch {
                            scale.animateTo(
                                targetValue = 1f,
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                    stiffness = Spring.StiffnessLow
                                )
                            )
                        }
                    } else {
                        // Cancelled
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
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(48.dp)
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "新建卡片",
                    style = MaterialTheme.typography.titleMedium.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                )
            }
        }
    }
}

@Composable
fun SettingsScreen(
    currentThemeMode: Int,
    onThemeModeSelected: (Int) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 24.dp)
                .padding(top = 16.dp, bottom = 8.dp)
                .height(64.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "设置",
                style = MaterialTheme.typography.headlineLarge.copy(
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
            )
        }
        
        Column(modifier = Modifier.padding(horizontal = 24.dp)) {
            // Theme Settings
            Text("主题设置", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            Spacer(modifier = Modifier.height(16.dp))
            
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
            ) {
            // Follow System
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onThemeModeSelected(0) }
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("跟随系统", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Switch(
                    checked = currentThemeMode == 0,
                    onCheckedChange = { 
                        if (it) {
                            onThemeModeSelected(0)
                        } else {
                            onThemeModeSelected(1) // Default to Light when turning off system follow
                        }
                    },
                    colors = SwitchDefaults.colors(
                        uncheckedTrackColor = MaterialTheme.colorScheme.surfaceVariant,
                        uncheckedBorderColor = MaterialTheme.colorScheme.outline
                    )
                )
            }
            
            HorizontalDivider(color = MaterialTheme.colorScheme.outline, thickness = 0.5.dp)
            
            // Manual Dark Mode
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { 
                        if (currentThemeMode != 0) {
                            onThemeModeSelected(if (currentThemeMode == 1) 2 else 1)
                        } else {
                            // If currently following system, switching this toggle means we leave system mode.
                            // Default to Dark if we are toggling "Dark Mode" on.
                            // But here we have a single toggle? "Manual Dark Mode Switch".
                            // If we have "Follow System" on, "Dark Mode" switch should be disabled or reflect system state?
                            // User said "Ensure logic not conflict".
                            // If "Follow System" is ON, this switch should be disabled or hidden?
                            // Or better: "Follow System" switch. If OFF, show "Dark Mode" switch.
                            onThemeModeSelected(2) // Default to dark when manually enabling?
                        }
                    }
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("深色模式", style = MaterialTheme.typography.bodyLarge, color = if (currentThemeMode == 0) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f) else MaterialTheme.colorScheme.onSurfaceVariant)
                Switch(
                    checked = currentThemeMode == 2,
                    onCheckedChange = { 
                        onThemeModeSelected(if (it) 2 else 1) 
                    },
                    enabled = currentThemeMode != 0,
                    colors = SwitchDefaults.colors(
                        uncheckedTrackColor = MaterialTheme.colorScheme.surfaceVariant,
                        uncheckedBorderColor = MaterialTheme.colorScheme.outline
                    )
                )
            }
            }
        }
    }
}

@Composable
fun TabItem(
    text: String, 
    isSelected: Boolean, 
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val textColor by animateColorAsState(
        targetValue = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = tween(durationMillis = 300),
        label = "TabTextAnimation"
    )

    Box(
        modifier = modifier
            .clip(CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = textColor,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.graphicsLayer {
                // Ensure text is rendered on top if needed, though layout order usually handles this.
                // Adding a slight shadow can also help readability if needed, but keeping it clean for now.
            }
        )
    }
}
@Composable
fun StyleSelectionContent(
    currentStyle: CardStyle,
    currentColor: Color,
    onStyleSelected: (CardStyle) -> Unit,
    onColorSelected: (Color) -> Unit
) {
    val colors = listOf(
        Color(0xFFFFFFFF), // White
        Color(0xFFFFF8E1), // Light Yellow
        Color(0xFFE3F2FD), // Light Blue
        Color(0xFFF3E5F5), // Light Purple
        Color(0xFFE8F5E9), // Light Green
        Color(0xFFFFEBEE), // Light Red
        Color(0xFFFFF3E0), // Light Orange
        Color(0xFFE0F2F1), // Light Teal
        Color(0xFFF5F5F5), // Light Gray
        Color(0xFFCFD8DC)  // Blue Gray
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .padding(24.dp)
    ) {
        Text(
            text = "卡片样式",
            style = MaterialTheme.typography.titleLarge.copy(
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            ),
            modifier = Modifier.padding(bottom = 16.dp)
        )
        
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            val styles = listOf(
                Triple(CardStyle.TITLE_CONTENT, Icons.Outlined.Description, "标准"),
                Triple(CardStyle.CONTENT_ONLY, Icons.AutoMirrored.Filled.List, "纯文本"), // Changed to AutoMirrored if needed or just List
                Triple(CardStyle.CENTER_TITLE, Icons.Default.Menu, "居中"), // Using Menu as placeholder for Center
                Triple(CardStyle.IMAGE_CONTENT, Icons.Outlined.Image, "图片")
            )
            
            styles.forEach { (style, icon, label) ->
                val isSelected = style == currentStyle
                val containerColor = if (isSelected) AccentPrimary else MaterialTheme.colorScheme.surfaceVariant
                val iconColor = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .padding(8.dp)
                ) {
                    val interactionSource = remember { MutableInteractionSource() }
                    val isPressed by interactionSource.collectIsPressedAsState()
                    val scale by animateFloatAsState(
                        targetValue = if (isPressed) 0.9f else if (isSelected) 1.05f else 1f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioHighBouncy,
                            stiffness = Spring.StiffnessLow
                        ),
                        label = "ScaleAnimation"
                    )
                    
                    Box(
                        modifier = Modifier
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                            }
                            .size(56.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(containerColor)
                            .border(1.dp, if (isSelected) AccentPrimary else MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
                            .clickable(
                                interactionSource = interactionSource,
                                indication = null
                            ) { onStyleSelected(style) },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = label,
                            tint = iconColor,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = label,
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = if (isSelected) AccentPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                        )
                    )
                }
            }
        }
        
        Spacer(modifier = Modifier.height(24.dp))
        
        Text(
            text = "卡片颜色",
            style = MaterialTheme.typography.titleLarge.copy(
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            ),
            modifier = Modifier.padding(bottom = 16.dp)
        )
        
        // 2 Rows of 5 colors
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                colors.take(5).forEach { color ->
                    ColorItem(color, currentColor, onColorSelected)
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                colors.drop(5).take(5).forEach { color ->
                    ColorItem(color, currentColor, onColorSelected)
                }
            }
        }
        
        Spacer(modifier = Modifier.height(32.dp))
    }
}

@Composable
fun ColorItem(color: Color, currentColor: Color, onSelect: (Color) -> Unit) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(color)
            .border(
                width = if (currentColor.toArgb() == color.toArgb()) 2.dp else 1.dp,
                color = if (currentColor.toArgb() == color.toArgb()) AccentPrimary else MaterialTheme.colorScheme.outline,
                shape = CircleShape
            )
            .clickable { onSelect(color) }
    ) {
        if (currentColor.toArgb() == color.toArgb()) {
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = null,
                tint = if (color == Color(0xFFFFFFFF)) Color.Black else Color.Black.copy(alpha = 0.6f),
                modifier = Modifier.align(Alignment.Center).size(24.dp)
            )
        }
    }
}

