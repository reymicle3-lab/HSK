package com.company.hsk2

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.ColumnInfo
import com.google.gson.annotations.SerializedName

@Entity(tableName = "dictionary")
data class Word(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    @SerializedName("word") val hanzi: String,

    @ColumnInfo(name = "pinyin_tone")
    @SerializedName("pinyin_tone")
    val pinyin: String,

    // New field to store pinyin without tone marks
    val pinyinNoTone: String,

    @SerializedName("meaning") val english: String,
    val level: String = "level_1"
)