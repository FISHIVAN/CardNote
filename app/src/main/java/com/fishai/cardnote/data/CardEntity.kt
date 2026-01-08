package com.fishai.cardnote.data

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class CardStyle {
    TITLE_CONTENT,
    CONTENT_ONLY,
    CENTER_TITLE,
    IMAGE_CONTENT
}

@Entity(tableName = "cards")
data class CardEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val title: String = "",
    val content: String = "",
    val cardStyle: CardStyle = CardStyle.TITLE_CONTENT,
    val imagePath: String? = null,
    val color: Int = 0xFFFFFFFF.toInt(),
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)
