package com.fishai.cardnote.data

import android.net.Uri
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CardRepository @Inject constructor(
    private val cardDao: CardDao,
    private val imageStorage: ImageStorage
) {
    suspend fun getAllCards(): List<CardEntity> = cardDao.getAllCards()
    
    suspend fun getCardById(cardId: Long): CardEntity? = cardDao.getCardById(cardId)

    suspend fun searchCards(query: String): List<CardEntity> = cardDao.searchCards(query)
    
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
