package com.example.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface QuestionDao {
    @Query("SELECT COUNT(*) FROM questions")
    suspend fun getQuestionsCount(): Int

    @Query("SELECT * FROM questions ORDER BY year DESC, questionNumber ASC")
    fun getAllQuestions(): Flow<List<Question>>

    @Query("SELECT * FROM questions WHERE paper = :paper ORDER BY year DESC, questionNumber ASC")
    fun getQuestionsByPaper(paper: String): Flow<List<Question>>

    @Query("SELECT * FROM questions WHERE questionText LIKE :searchQuery OR subject LIKE :searchQuery OR syllabusTopic LIKE :searchQuery")
    fun searchQuestions(searchQuery: String): Flow<List<Question>>

    @Query("SELECT * FROM questions WHERE id = :id LIMIT 1")
    suspend fun getQuestionById(id: Int): Question?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQuestion(question: Question): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllQuestions(questions: List<Question>)

    @Query("DELETE FROM questions")
    suspend fun clearAllQuestions()
}

@Dao
interface UserFeedbackDao {
    @Query("SELECT * FROM evaluations ORDER BY timestamp DESC")
    fun getAllEvaluations(): Flow<List<UserFeedback>>

    @Query("SELECT * FROM evaluations WHERE id = :id LIMIT 1")
    fun getEvaluationById(id: Int): Flow<UserFeedback?>

    @Query("SELECT * FROM evaluations WHERE id = :id LIMIT 1")
    suspend fun getEvaluationByIdSync(id: Int): UserFeedback?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEvaluation(feedback: UserFeedback): Long

    @Query("DELETE FROM evaluations WHERE id = :id")
    suspend fun deleteEvaluationById(id: Int)

    @Query("DELETE FROM evaluations")
    suspend fun clearAllEvaluations()
}

@Dao
interface ChatMessageDao {
    @Query("SELECT * FROM chat_messages WHERE evaluationId = :evaluationId ORDER BY timestamp ASC")
    fun getMessagesForEvaluation(evaluationId: Int): Flow<List<ChatMessage>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: ChatMessage): Long

    @Query("DELETE FROM chat_messages WHERE evaluationId = :evaluationId")
    suspend fun deleteMessagesForEvaluation(evaluationId: Int)
}
