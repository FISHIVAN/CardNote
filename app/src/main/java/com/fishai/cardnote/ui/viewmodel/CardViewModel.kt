package com.fishai.cardnote.ui.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.compose.ui.graphics.Color
import com.fishai.cardnote.data.CardEntity
import com.fishai.cardnote.data.CardRepository
import com.fishai.cardnote.data.CardStyle
import com.fishai.cardnote.data.UserPreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed class CardUiState {
    object Loading : CardUiState()
    data class Success(val cards: List<CardEntity>) : CardUiState()
    data class Error(val message: String) : CardUiState()
}

@HiltViewModel
class CardViewModel @Inject constructor(
    private val cardRepository: CardRepository,
    private val userPreferencesRepository: UserPreferencesRepository
) : ViewModel() {
    
    private val _uiState = MutableStateFlow<CardUiState>(CardUiState.Loading)
    val uiState: StateFlow<CardUiState> = _uiState.asStateFlow()
    
    val themeMode: StateFlow<Int> = userPreferencesRepository.themeMode
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = 0 // Default System
        )
        
    private val _searchResults = MutableStateFlow<List<CardEntity>>(emptyList())
    val searchResults: StateFlow<List<CardEntity>> = _searchResults.asStateFlow()
    
    init {
        loadCards()
    }
    
    fun searchNotes(query: String) {
        viewModelScope.launch {
            if (query.isBlank()) {
                _searchResults.value = emptyList()
            } else {
                _searchResults.value = cardRepository.searchCards(query)
            }
        }
    }

    fun clearSearch() {
        _searchResults.value = emptyList()
    }
    
    fun loadCards() {
        viewModelScope.launch {
            try {
                val cards = cardRepository.getAllCards()
                if (cards.isEmpty()) {
                     val initialCard = CardEntity(
                         title = "欢迎使用",
                         content = "左滑查看更多，点击编辑",
                         cardStyle = CardStyle.TITLE_CONTENT
                     )
                     cardRepository.insertCard(initialCard)
                     _uiState.value = CardUiState.Success(listOf(initialCard))
                } else {
                    _uiState.value = CardUiState.Success(cards)
                }
            } catch (e: Exception) {
                _uiState.value = CardUiState.Error(e.message ?: "未知错误")
            }
        }
    }
    
    fun createNewCard(style: CardStyle = CardStyle.TITLE_CONTENT) {
        viewModelScope.launch {
            val newCard = CardEntity(
                cardStyle = style,
                createdAt = System.currentTimeMillis()
            )
            cardRepository.insertCard(newCard)
            loadCards()
        }
    }

    fun updateThemeMode(mode: Int) {
        viewModelScope.launch {
            userPreferencesRepository.saveThemeMode(mode)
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

    fun updateCardColor(cardId: Long, color: Int) {
        viewModelScope.launch {
            val card = cardRepository.getCardById(cardId)?.copy(
                color = color,
                updatedAt = System.currentTimeMillis()
            )
            card?.let {
                cardRepository.updateCard(it)
                loadCards()
            }
        }
    }

    fun updateCardImage(cardId: Long, uri: Uri) {
        viewModelScope.launch {
            val path = cardRepository.saveImage(uri)
            val card = cardRepository.getCardById(cardId)?.copy(
                imagePath = path,
                updatedAt = System.currentTimeMillis()
            )
            card?.let {
                cardRepository.updateCard(it)
                loadCards()
            }
        }
    }

    fun deleteCard(card: CardEntity) {
        viewModelScope.launch {
            cardRepository.deleteCard(card)
            loadCards()
        }
    }
}
