## 1. 架构设计

```mermaid
graph TD
    A[Android用户界面] --> B[Jetpack Compose UI层]
    B --> C[ViewModel层]
    C --> D[Repository层]
    D --> E[Room数据库]
    D --> F[图片存储管理]
    
    subgraph "UI层"
        B
    end
    
    subgraph "业务逻辑层"
        C
        D
    end
    
    subgraph "数据层"
        E
        F
    end
    
    G[系统服务] --> H[相册调用]
    G --> I[相机调用]
    G --> J[键盘输入]
    
    subgraph "系统服务"
        H
        I
        J
    end
```

## 2. 技术描述
- **开发语言**：Kotlin
- **UI框架**：Jetpack Compose
- **最低API级别**：33 (Android 13)
- **依赖注入**：Hilt
- **图片加载**：Coil
- **数据库**：Room
- **构建工具**：Gradle
- **版本控制**：Git

### 核心依赖库
```kotlin
// Jetpack Compose
implementation("androidx.compose.ui:ui:1.5.4")
implementation("androidx.compose.material3:material3:1.1.2")
implementation("androidx.compose.ui:ui-tooling-preview:1.5.4")

// ViewModel和LiveData
implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.7.0")
implementation("androidx.lifecycle:lifecycle-runtime-compose:2.7.0")

// Navigation
implementation("androidx.navigation:navigation-compose:2.7.5")

// Room数据库
implementation("androidx.room:room-runtime:2.6.1")
implementation("androidx.room:room-ktx:2.6.1")
kapt("androidx.room:room-compiler:2.6.1")

// Hilt依赖注入
implementation("com.google.dagger:hilt-android:2.48")
kapt("com.google.dagger:hilt-compiler:2.48")
implementation("androidx.hilt:hilt-navigation-compose:1.1.0")

// Coil图片加载
implementation("io.coil-kt:coil-compose:2.5.0")

// 动画支持
implementation("androidx.compose.animation:animation:1.5.4")
implementation("androidx.compose.foundation:foundation:1.5.4")
```

## 3. 路由定义

| 路由 | 目的 |
|------|------|
| / | 主界面，显示卡片浏览和滑动功能 |
| /edit/{cardId} | 编辑界面，用于编辑指定卡片内容和样式 |
| /imagePicker | 图片选择界面，提供相册和相机选项 |

## 4. 数据模型定义

### 4.1 核心数据类
```kotlin
// 卡片实体
data class CardEntity(
    val id: Long = 0,
    val title: String = "",
    val content: String = "",
    val cardStyle: CardStyle = CardStyle.TITLE_CONTENT,
    val imagePath: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

// 卡片样式枚举
enum class CardStyle {
    TITLE_CONTENT,    // 标题+内容
    CONTENT_ONLY,     // 纯内容
    CENTER_TITLE,     // 居中标题
    IMAGE_CONTENT     // 图片+内容
}

// UI状态类
sealed class CardUiState {
    object Loading : CardUiState()
    data class Success(val cards: List<CardEntity>) : CardUiState()
    data class Error(val message: String) : CardUiState()
}
```

### 4.2 Room数据库定义
```kotlin
// 卡片DAO
@Dao
interface CardDao {
    @Query("SELECT * FROM cards ORDER BY createdAt DESC")
    suspend fun getAllCards(): List<CardEntity>
    
    @Query("SELECT * FROM cards WHERE id = :cardId")
    suspend fun getCardById(cardId: Long): CardEntity?
    
    @Insert
    suspend fun insertCard(card: CardEntity): Long
    
    @Update
    suspend fun updateCard(card: CardEntity)
    
    @Delete
    suspend fun deleteCard(card: CardEntity)
}

// 数据库类
@Database(entities = [CardEntity::class], version = 1)
abstract class CardDatabase : RoomDatabase() {
    abstract fun cardDao(): CardDao
}
```

## 5. 架构组件设计

### 5.1 ViewModel架构
```kotlin
@HiltViewModel
class CardViewModel @Inject constructor(
    private val cardRepository: CardRepository
) : ViewModel() {
    
    private val _uiState = MutableStateFlow<CardUiState>(CardUiState.Loading)
    val uiState: StateFlow<CardUiState> = _uiState.asStateFlow()
    
    private val _currentCardIndex = MutableStateFlow(0)
    val currentCardIndex: StateFlow<Int> = _currentCardIndex.asStateFlow()
    
    fun loadCards() {
        viewModelScope.launch {
            try {
                val cards = cardRepository.getAllCards()
                _uiState.value = CardUiState.Success(cards)
            } catch (e: Exception) {
                _uiState.value = CardUiState.Error(e.message ?: "未知错误")
            }
        }
    }
    
    fun createNewCard(style: CardStyle) {
        viewModelScope.launch {
            val newCard = CardEntity(
                cardStyle = style,
                createdAt = System.currentTimeMillis()
            )
            cardRepository.insertCard(newCard)
            loadCards()
        }
    }
    
    fun updateCardStyle(cardId: Long, newStyle: CardStyle) {
        viewModelScope.launch {
            val card = cardRepository.getCardById(cardId)?.copy(
                cardStyle = newStyle,
                updatedAt = System.currentTimeMillis()
            )
            card?.let {
                cardRepository.updateCard(it)
                loadCards()
            }
        }
    }
    
    fun updateCardContent(cardId: Long, title: String, content: String, imagePath: String?) {
        viewModelScope.launch {
            val card = cardRepository.getCardById(cardId)?.copy(
                title = title,
                content = content,
                imagePath = imagePath,
                updatedAt = System.currentTimeMillis()
            )
            card?.let {
                cardRepository.updateCard(it)
                loadCards()
            }
        }
    }
}
```

### 5.2 Repository层设计
```kotlin
class CardRepository @Inject constructor(
    private val cardDao: CardDao,
    private val imageStorage: ImageStorage
) {
    suspend fun getAllCards(): List<CardEntity> = cardDao.getAllCards()
    
    suspend fun getCardById(cardId: Long): CardEntity? = cardDao.getCardById(cardId)
    
    suspend fun insertCard(card: CardEntity): Long = cardDao.insertCard(card)
    
    suspend fun updateCard(card: CardEntity) = cardDao.updateCard(card)
    
    suspend fun deleteCard(card: CardEntity) = cardDao.deleteCard(card)
    
    suspend fun saveImage(uri: Uri): String {
        return imageStorage.saveImage(uri)
    }
    
    suspend fun deleteImage(imagePath: String) {
        imageStorage.deleteImage(imagePath)
    }
}
```

## 6. UI组件架构

### 6.1 卡片组件设计
```kotlin
@Composable
fun CardComponent(
    card: CardEntity,
    onEditClick: () -> Unit,
    onContentClick: (CardArea) -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .aspectRatio(9f / 16f)
            .padding(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
        shape = RoundedCornerShape(12.dp)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            when (card.cardStyle) {
                CardStyle.TITLE_CONTENT -> TitleContentCard(
                    card = card,
                    onContentClick = onContentClick
                )
                CardStyle.CONTENT_ONLY -> ContentOnlyCard(
                    card = card,
                    onContentClick = onContentClick
                )
                CardStyle.CENTER_TITLE -> CenterTitleCard(
                    card = card,
                    onContentClick = onContentClick
                )
                CardStyle.IMAGE_CONTENT -> ImageContentCard(
                    card = card,
                    onContentClick = onContentClick
                )
            }
            
            // 编辑按钮
            IconButton(
                onClick = onEditClick,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Edit,
                    contentDescription = "编辑卡片"
                )
            }
        }
    }
}
```

### 6.2 滑动切换组件
```kotlin
@Composable
fun CardPager(
    cards: List<CardEntity>,
    currentIndex: Int,
    onPageChanged: (Int) -> Unit,
    onCreateNewCard: (CardStyle) -> Unit,
    onEditCard: (CardEntity) -> Unit,
    onContentClick: (CardEntity, CardArea) -> Unit,
    modifier: Modifier = Modifier
) {
    val pagerState = rememberPagerState(initialPage = currentIndex)
    val scope = rememberCoroutineScope()
    
    HorizontalPager(
        state = pagerState,
        count = cards.size + 1, // 额外一页用于创建新卡片
        modifier = modifier.fillMaxSize()
    ) { page ->
        if (page < cards.size) {
            CardComponent(
                card = cards[page],
                onEditClick = { onEditCard(cards[page]) },
                onContentClick = { area -> onContentClick(cards[page], area) }
            )
        } else {
            // 创建新卡片页面
            NewCardPlaceholder(
                onCreateCard = { style ->
                    onCreateNewCard(style)
                    scope.launch {
                        pagerState.animateScrollToPage(page - 1)
                    }
                }
            )
        }
    }
    
    // 监听滑动事件，检测是否需要创建新卡片
    LaunchedEffect(pagerState.currentPage) {
        onPageChanged(pagerState.currentPage)
    }
}
```

## 7. 性能优化策略

### 7.1 图片加载优化
```kotlin
// 使用Coil进行图片加载，配置内存缓存和磁盘缓存
@Composable
fun OptimizedImage(
    imagePath: String,
    modifier: Modifier = Modifier,
    contentDescription: String? = null
) {
    AsyncImage(
        model = ImageRequest.Builder(LocalContext.current)
            .data(imagePath)
            .memoryCachePolicy(CachePolicy.ENABLED)
            .diskCachePolicy(CachePolicy.ENABLED)
            .scale(Scale.FILL)
            .build(),
        contentDescription = contentDescription,
        modifier = modifier,
        contentScale = ContentScale.Crop
    )
}
```

### 7.2 卡片数据分页加载
```kotlin
// 实现分页加载，避免一次性加载过多卡片数据
class PagedCardRepository @Inject constructor(
    private val cardDao: CardDao
) {
    fun getCardsPaged(pageSize: Int = 20): Flow<PagingData<CardEntity>> {
        return Pager(
            config = PagingConfig(
                pageSize = pageSize,
                enablePlaceholders = false,
                maxSize = 100 // 限制内存中的最大数量
            ),
            pagingSourceFactory = { CardPagingSource(cardDao) }
        ).flow
    }
}
```

### 7.3 内存管理
- 使用`rememberSaveable`保存UI状态，避免配置更改时重新加载
- 实现图片的懒加载，只在卡片可见时加载对应图片
- 使用`DisposableEffect`及时释放不再使用的资源
- 配置合理的内存缓存大小，避免OOM异常

## 8. 测试架构

### 8.1 单元测试
```kotlin
@Test
fun testCardCreation() {
    val viewModel = CardViewModel(mockRepository)
    val initialCardCount = viewModel.uiState.value.cards.size
    
    viewModel.createNewCard(CardStyle.TITLE_CONTENT)
    
    assertEquals(initialCardCount + 1, viewModel.uiState.value.cards.size)
}

@Test
fun testCardStyleUpdate() {
    val viewModel = CardViewModel(mockRepository)
    val testCardId = 1L
    
    viewModel.updateCardStyle(testCardId, CardStyle.CENTER_TITLE)
    
    val updatedCard = viewModel.uiState.value.cards.find { it.id == testCardId }
    assertEquals(CardStyle.CENTER_TITLE, updatedCard?.cardStyle)
}
```

### 8.2 UI测试
```kotlin
@Composable
@Test
fun testCardSwipeGesture() {
    composeTestRule.setContent {
        CardNoteApp()
    }
    
    // 测试左滑切换卡片
    composeTestRule.onNodeWithTag("card_pager")
        .performTouchInput { swipeLeft() }
    
    // 验证卡片已切换
    composeTestRule.onNodeWithText("Card 2").assertIsDisplayed()
}
```

### 8.3 集成测试
- 测试完整的用户操作流程：创建→编辑→保存→浏览
- 验证数据持久化的正确性
- 测试横竖屏切换的数据保持
- 验证内存使用和性能指标