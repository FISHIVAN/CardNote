package com.fishai.cardnote.utils

import com.fishai.cardnote.data.CardEntity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object MarkdownUtils {
    fun generateMarkdown(card: CardEntity): String {
        val stringBuilder = StringBuilder()
        
        // Title
        if (card.title.isNotEmpty()) {
            stringBuilder.append("# ${card.title}\n\n")
        }
        
        // Content
        if (card.content.isNotEmpty()) {
            stringBuilder.append("${card.content}\n\n")
        }
        
        // Image
        card.imagePath?.let { path ->
            stringBuilder.append("![Image]($path)\n\n")
        }
        
        // Metadata
        val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
        stringBuilder.append("---\n")
        stringBuilder.append("Created: ${dateFormat.format(Date(card.createdAt))}\n")
        stringBuilder.append("Updated: ${dateFormat.format(Date(card.updatedAt))}\n")
        
        return stringBuilder.toString()
    }
}
