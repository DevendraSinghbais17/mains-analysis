package com.example.ui

import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getDatabase(application)
    val repository = UPSCRepository(db)
    private val geminiService = GeminiEvaluationService()

    // --- State Observables ---
    val allQuestions = repository.allQuestions.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val allEvaluations = repository.allEvaluations.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _dbCount = MutableStateFlow(0)
    val dbCount: StateFlow<Int> = _dbCount.asStateFlow()

    private val _selectedQuestion = MutableStateFlow<Question?>(null)
    val selectedQuestion: StateFlow<Question?> = _selectedQuestion.asStateFlow()

    private val _currentEvaluation = MutableStateFlow<UserFeedback?>(null)
    val currentEvaluation: StateFlow<UserFeedback?> = _currentEvaluation.asStateFlow()

    private val _chatMessages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val chatMessages: StateFlow<List<ChatMessage>> = _chatMessages.asStateFlow()

    // --- Screen Control States ---
    private val _isLibrarySeeded = MutableStateFlow(false)
    val isLibrarySeeded: StateFlow<Boolean> = _isLibrarySeeded.asStateFlow()

    private val _isEvaluating = MutableStateFlow(false)
    val isEvaluating: StateFlow<Boolean> = _isEvaluating.asStateFlow()

    private val _evaluationError = MutableStateFlow<String?>(null)
    val evaluationError: StateFlow<String?> = _evaluationError.asStateFlow()

    private val _isChatLoading = MutableStateFlow(false)
    val isChatLoading: StateFlow<Boolean> = _isChatLoading.asStateFlow()

    // --- Filter States ---
    private val _selectedPaperFilter = MutableStateFlow("All") // "All", "GS 1", "GS 2", "GS 3", "GS 4"
    val selectedPaperFilter: StateFlow<String> = _selectedPaperFilter.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    // --- Theme Configurations ---
    private val _themeMode = MutableStateFlow("system") // "system", "light", "dark"
    val themeMode: StateFlow<String> = _themeMode.asStateFlow()

    fun setThemeMode(mode: String) {
        _themeMode.value = mode
    }

    // --- OCR Transcription States ---
    private val _isOcrLoading = MutableStateFlow(false)
    val isOcrLoading: StateFlow<Boolean> = _isOcrLoading.asStateFlow()

    private val _ocrError = MutableStateFlow<String?>(null)
    val ocrError: StateFlow<String?> = _ocrError.asStateFlow()

    fun performOcrOnBitmap(bitmap: Bitmap, onTextExtracted: (String) -> Unit) {
        viewModelScope.launch {
            _isOcrLoading.value = true
            _ocrError.value = null
            try {
                val text = geminiService.transcribeHandwriting(bitmap)
                if (text.startsWith("Error:") || text.startsWith("OCR Failed:")) {
                    _ocrError.value = text
                } else {
                    onTextExtracted(text)
                }
            } catch (e: Exception) {
                _ocrError.value = "OCR processing failed: ${e.localizedMessage}"
            } finally {
                _isOcrLoading.value = false
            }
        }
    }

    init {
        updateDbCount()
        // Automatically seed the core questions (10 key ones) initially
        viewModelScope.launch {
            repository.checkAndSeedDatabase(getApplication(), forceScale = false)
            updateDbCount()
        }
    }

    fun updateDbCount() {
        viewModelScope.launch {
            _dbCount.value = repository.getQuestionsCount()
            _isLibrarySeeded.value = _dbCount.value > 500
        }
    }

    fun seedHighScaleLibrary() {
        viewModelScope.launch {
            _isEvaluating.value = true
            repository.checkAndSeedDatabase(getApplication(), forceScale = true)
            updateDbCount()
            _isEvaluating.value = false
        }
    }

    fun resetLibrary() {
        viewModelScope.launch {
            repository.clearAllData()
            repository.checkAndSeedDatabase(getApplication(), forceScale = false)
            updateDbCount()
        }
    }

    fun selectQuestion(question: Question?) {
        _selectedQuestion.value = question
    }

    fun selectPaperFilter(paper: String) {
        _selectedPaperFilter.value = paper
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun selectEvaluation(evaluation: UserFeedback?) {
        _currentEvaluation.value = evaluation
        if (evaluation != null) {
            loadChatForEvaluation(evaluation.id)
        }
    }

    // Filtered questions stream
    val filteredQuestions: Flow<List<Question>> = combine(
        allQuestions,
        selectedPaperFilter,
        searchQuery
    ) { questions, paper, query ->
        var list = questions
        if (paper != "All") {
            list = list.filter { it.paper == paper }
        }
        if (query.isNotEmpty()) {
            list = list.filter {
                it.questionText.contains(query, ignoreCase = true) ||
                        it.subject.contains(query, ignoreCase = true) ||
                        it.syllabusTopic.contains(query, ignoreCase = true)
            }
        }
        list
    }

    // --- Answer Evaluation Controller ---
    fun submitAnswerForEvaluation(
        customQuestionText: String?,
        customPaper: String,
        customSubject: String,
        answerText: String,
        attachedBitmap: Bitmap?,
        onSuccess: (id: Int) -> Unit
    ) {
        viewModelScope.launch {
            _isEvaluating.value = true
            _evaluationError.value = null

            val questionText: String
            val paper: String
            val subject: String
            val syllabusTopic: String
            val blueprint: String
            val maxMarks: Int
            val questionId: Int

            val activeQ = _selectedQuestion.value
            if (activeQ != null) {
                questionId = activeQ.id
                questionText = activeQ.questionText
                paper = activeQ.paper
                subject = activeQ.subject
                syllabusTopic = activeQ.syllabusTopic
                blueprint = activeQ.keyPointsTopperStyle
                maxMarks = activeQ.marks
            } else {
                questionId = -1
                questionText = customQuestionText ?: "Custom UPSC Question"
                paper = customPaper
                subject = customSubject
                syllabusTopic = "$customSubject - General uploaded analysis"
                blueprint = "Evaluate against standard GS Marks layout. Introduction (15%), Body structure with points (60%), and authoritative Conclusion (25%)."
                maxMarks = 10
            }

            // Execute evaluation via Gemini pro-preview with high thinking enabled
            val result = geminiService.evaluateAnswer(
                questionText = questionText,
                syllabusTopic = syllabusTopic,
                topperBlueprint = blueprint,
                maxMarks = maxMarks,
                userAnswerText = answerText,
                bitmapAttachment = attachedBitmap
            )

            when (result) {
                is EvaluationResult.Success -> {
                    try {
                        val parsed = parseEvaluationJson(
                            jsonStr = result.jsonReport,
                            qId = questionId,
                            qText = questionText,
                            paper = paper,
                            subject = subject,
                            answerText = answerText,
                            maxMarks = maxMarks
                        )

                        // Save image locally if attached
                        var savedImagePath: String? = null
                        if (attachedBitmap != null) {
                            savedImagePath = saveBitmapLocally(attachedBitmap)
                        }

                        val feedbackRow = parsed.copy(
                            imagePath = savedImagePath,
                            thinkingProgress = "Deep reasoning mode (gemini-3.1-pro-preview with ThinkingLevel.HIGH) evaluated answer content thoroughly against Rank 1 topper standards."
                        )

                        val newId = repository.insertEvaluation(feedbackRow).toInt()
                        _selectedQuestion.value = null // reset
                        updateDbCount()
                        
                        // Seed an initial welcoming chatbot message specifically for this report
                        repository.insertMessage(
                            ChatMessage(
                                evaluationId = newId,
                                sender = "model",
                                text = "Hello! I am your GS Mentor. I have evaluated your answer to this question: '$questionText' and graded it a ${feedbackRow.scoreReceived}/${feedbackRow.maxMarks}.\n\nHow can I help you improve? Ask me to elaborate on the weaknesses, refine your Introduction, or suggest drawing elements!"
                            )
                        )

                        _isEvaluating.value = false
                        onSuccess(newId)
                    } catch (e: Exception) {
                        Log.e("UPSC_EVAL", "JSON translation failed", e)
                        // Fallback parsing model in case of json deviations
                        val fallbackScore = parseRobustScore(result.jsonReport, maxMarks)
                        val fallbackReport = UserFeedback(
                            questionId = questionId,
                            questionText = questionText,
                            paper = paper,
                            subject = subject,
                            userAnswerText = answerText,
                            scoreReceived = fallbackScore,
                            maxMarks = maxMarks,
                            strengths = "Completed submission review.",
                            weaknesses = "Please see detailed raw evaluation analysis below.",
                            topperModelComparison = "Comparison report: \n" + result.jsonReport,
                            suggestionsPathToImprove = "Review the raw JSON feedback structure for detailed diagnostic advice.",
                            modelAnswerTopperStyle = "Draft uploaded: Standard Topper responses are specified inside feedback."
                        )
                        val newId = repository.insertEvaluation(fallbackReport).toInt()
                        _isEvaluating.value = false
                        onSuccess(newId)
                    }
                }
                is EvaluationResult.Error -> {
                    _evaluationError.value = result.message
                    _isEvaluating.value = false
                }
            }
        }
    }

    private fun parseRobustScore(raw: String, max: Int): Double {
        // Simple regex fallback to find score
        val regex = "\"scoreReceived\"\\s*:\\s*([0-9.]+)".toRegex()
        val match = regex.find(raw)
        return match?.groupValues?.getOrNull(1)?.toDoubleOrNull() ?: (max / 2.0)
    }

    private fun parseEvaluationJson(
        jsonStr: String,
        qId: Int,
        qText: String,
        paper: String,
        subject: String,
        answerText: String,
        maxMarks: Int
    ): UserFeedback {
        // Strip out optional markdown block quotes if present
        var cleanJson = jsonStr.trim()
        if (cleanJson.startsWith("```json")) {
            cleanJson = cleanJson.removePrefix("```json")
        }
        if (cleanJson.endsWith("```")) {
            cleanJson = cleanJson.removeSuffix("```")
        }
        cleanJson = cleanJson.trim()

        val json = JSONObject(cleanJson)
        val score = json.optDouble("scoreReceived", maxMarks / 2.0)
        val strengths = json.optString("strengths", "")
        val weaknesses = json.optString("weaknesses", "")
        val topperModelComparison = json.optString("topperModelComparison", "")
        val structureAnalysis = json.optString("structureAnalysis", "")
        val suggestionsPathToImprove = json.optString("suggestionsPathToImprove", "")
        val suggestedValueAdds = json.optString("suggestedValueAdds", "")
        val modelAnswerTopperStyle = json.optString("modelAnswerTopperStyle", "")

        return UserFeedback(
            questionId = qId,
            questionText = qText,
            paper = paper,
            subject = subject,
            userAnswerText = answerText,
            scoreReceived = score,
            maxMarks = maxMarks,
            strengths = strengths,
            weaknesses = weaknesses,
            topperModelComparison = topperModelComparison,
            structureAnalysis = structureAnalysis,
            suggestionsPathToImprove = suggestionsPathToImprove,
            suggestedValueAdds = suggestedValueAdds,
            modelAnswerTopperStyle = modelAnswerTopperStyle
        )
    }

    private fun saveBitmapLocally(bitmap: Bitmap): String? {
        return try {
            val context = getApplication<Application>()
            val filename = "answer_sheet_${System.currentTimeMillis()}.jpg"
            val file = File(context.filesDir, filename)
            val out = FileOutputStream(file)
            bitmap.compress(Bitmap.CompressFormat.JPEG, 85, out)
            out.flush()
            out.close()
            file.absolutePath
        } catch (e: Exception) {
            null
        }
    }

    fun deleteEvaluation(id: Int) {
        viewModelScope.launch {
            repository.deleteEvaluationById(id)
            if (_currentEvaluation.value?.id == id) {
                _currentEvaluation.value = null
            }
        }
    }

    // --- Chat Mentorship Controller ---
    fun loadChatForEvaluation(evaluationId: Int) {
        viewModelScope.launch {
            repository.getMessagesForEvaluation(evaluationId)
                .collect { messages ->
                    _chatMessages.value = messages
                }
        }
    }

    fun sendMentorMessage(evaluationId: Int, contextText: String, messageText: String) {
        if (messageText.isBlank()) return

        viewModelScope.launch {
            // Write User Message
            val userMsg = ChatMessage(
                evaluationId = evaluationId,
                sender = "user",
                text = messageText
            )
            repository.insertMessage(userMsg)

            _isChatLoading.value = true

            // Send to Gemini 3.5-flash
            val reply = geminiService.sendMentorChat(
                history = _chatMessages.value,
                newPrompt = messageText,
                evaluationContext = contextText
            )

            // Write Mentor Message
            val mentorMsg = ChatMessage(
                evaluationId = evaluationId,
                sender = "model",
                text = reply
            )
            repository.insertMessage(mentorMsg)
            _isChatLoading.value = false
        }
    }
}
