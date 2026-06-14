package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "questions")
data class Question(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val paper: String,          // "GS 1", "GS 2", "GS 3", "GS 4"
    val subject: String,        // "History", "Polity", "Economy", "Ethics", etc.
    val year: Int,              // e.g. 2023
    val questionNumber: Int,    // 1 to 20
    val questionText: String,
    val syllabusTopic: String,
    val marks: Int,             // 10 or 15
    val keyPointsTopperStyle: String // Ideal points, structure, headings
)

@Entity(tableName = "evaluations")
data class UserFeedback(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val questionId: Int,                  // -1 if custom uploaded question not in catalog
    val questionText: String,             // Cached question text for direct view
    val paper: String,                    // "GS 1", "GS 2", etc.
    val subject: String,                  // "Polity", "Economy", etc.
    val userAnswerText: String,
    val imagePath: String? = null,        // Local file path to the uploaded written answer
    val isEvaluated: Boolean = false,
    val scoreReceived: Double = 0.0,      // e.g. 5.5
    val maxMarks: Int = 10,               // 10 or 15 marks
    val strengths: String = "",            // JSON list or bullet points
    val weaknesses: String = "",           // JSON list or bullet points
    val topperModelComparison: String = "",// How it differs from topper standards
    val structureAnalysis: String = "",    // Evaluation of Intro, Body, Conclusion
    val suggestionsPathToImprove: String = "",// Key advice
    val suggestedValueAdds: String = "",   // e.g. Add schematic map of India, Article 21, Flowchart
    val modelAnswerTopperStyle: String = "",// Golden answer recommendation
    val timestamp: Long = System.currentTimeMillis(),
    val thinkingProgress: String? = null  // Thinking logs from Gemini-3.1-pro-preview with thinkingLevel HIGH
)

@Entity(tableName = "chat_messages")
data class ChatMessage(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val evaluationId: Int = -1,           // -1 for general UPSC mentor chat, >0 for specific feedback discussion
    val sender: String,                   // "user" or "model" (assistant)
    val text: String,
    val timestamp: Long = System.currentTimeMillis()
)
