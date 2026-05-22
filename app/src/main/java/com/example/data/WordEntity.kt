package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "words")
data class WordEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val word: String,
    val definition: String,
    val partOfSpeech: String, // Noun, Verb, Adjective, etc.
    val exampleSentence: String,
    val difficulty: String, // Easy, Medium, Hard
    val isLearned: Boolean = false,
    val reviewCount: Int = 0,
    val dateAdded: Long = System.currentTimeMillis()
)
