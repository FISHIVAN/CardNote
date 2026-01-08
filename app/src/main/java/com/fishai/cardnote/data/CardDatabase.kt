package com.fishai.cardnote.data

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters

class Converters {
    @TypeConverter
    fun toCardStyle(value: String) = enumValueOf<CardStyle>(value)

    @TypeConverter
    fun fromCardStyle(value: CardStyle) = value.name
}

@Database(entities = [CardEntity::class], version = 2, exportSchema = false)
@TypeConverters(Converters::class)
abstract class CardDatabase : RoomDatabase() {
    abstract fun cardDao(): CardDao
}
