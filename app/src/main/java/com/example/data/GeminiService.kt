package com.example.data

import android.graphics.Bitmap
import android.util.Base64
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.ResponseBody
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query
import java.io.ByteArrayOutputStream
import java.util.concurrent.TimeUnit

// --- Model Constants ---
object GeminiModels {
    const val GEMINI_FLASH = "gemini-3.5-flash"
    const val GEMINI_PRO = "gemini-3.1-pro-preview"
}

// --- Request Enums/Helper ---
enum class ThinkingLevel {
    HIGH,
    LOW
}

// --- Request & Response Data Classes (Moshi-Compiles) ---

@JsonClass(generateAdapter = true)
data class GenerateContentRequest(
    val contents: List<Content>,
    val generationConfig: GenerationConfig? = null,
    val systemInstruction: Content? = null
)

@JsonClass(generateAdapter = true)
data class Content(
    val parts: List<Part>,
    val role: String? = null
)

@JsonClass(generateAdapter = true)
data class Part(
    val text: String? = null,
    val inlineData: InlineData? = null
)

@JsonClass(generateAdapter = true)
data class InlineData(
    val mimeType: String,
    val data: String
)

@JsonClass(generateAdapter = true)
data class GenerationConfig(
    val responseMimeType: String? = null,
    val responseSchema: ResponseSchema? = null,
    val temperature: Float? = null,
    val topP: Float? = null,
    val topK: Int? = null,
    val thinkingConfig: ThinkingConfig? = null,
    val responseModalities: List<String>? = null
)

@JsonClass(generateAdapter = true)
data class ThinkingConfig(
    val thinkingLevel: String // string representation like "HIGH", "LOW"
)

@JsonClass(generateAdapter = true)
data class ResponseSchema(
    val type: String,
    val properties: Map<String, SchemaProperty>? = null,
    val required: List<String>? = null,
    val items: ResponseSchema? = null
)

@JsonClass(generateAdapter = true)
data class SchemaProperty(
    val type: String,
    val description: String? = null,
    val items: ResponseSchema? = null
)

@JsonClass(generateAdapter = true)
data class GenerateContentResponse(
    val candidates: List<Candidate>? = null
)

@JsonClass(generateAdapter = true)
data class Candidate(
    val content: Content? = null
)

// --- Retrofit API Interface ---
interface GeminiApi {
    @POST("v1beta/models/{model}:generateContent")
    suspend fun generateContent(
        @Path("model") model: String,
        @Query("key") apiKey: String,
        @Body request: GenerateContentRequest
    ): GenerateContentResponse
}

// --- Retrofit Client & Service Object ---
object GeminiNetworkClient {
    private const val BASE_URL = "https://generativelanguage.googleapis.com/"

    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(90, TimeUnit.SECONDS)
        .readTimeout(90, TimeUnit.SECONDS)
        .writeTimeout(90, TimeUnit.SECONDS)
        .build()

    private val retrofit = Retrofit.Builder()
        .baseUrl(BASE_URL)
        .client(okHttpClient)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()

    val apiService: GeminiApi = retrofit.create(GeminiApi::class.java)
}

// --- Service Class to coordinate calls ---
class GeminiEvaluationService {

    private fun Bitmap.toBase64(): String {
        val outputStream = ByteArrayOutputStream()
        compress(Bitmap.CompressFormat.JPEG, 75, outputStream)
        return Base64.encodeToString(outputStream.toByteArray(), Base64.NO_WRAP)
    }

    /**
     * Evaluates a user's handwritten answer sheet photo or typed answer against toppers' standards.
     * Uses gemini-3.1-pro-preview with HIGH thinking level for optimal quality.
     */
    suspend fun evaluateAnswer(
        questionText: String,
        syllabusTopic: String,
        topperBlueprint: String,
        maxMarks: Int,
        userAnswerText: String,
        bitmapAttachment: Bitmap?
    ): EvaluationResult = withContext(Dispatchers.IO) {
        val apiKey = com.example.BuildConfig.GEMINI_API_KEY
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
            return@withContext EvaluationResult.Error("API Key is not configured in the Secrets panel.")
        }

        val prompt = """
            You are an expert UPSC Mains GS Examiner who has evaluated actual UPSC GS papers and trained toppers.
            Evaluate the following candidate's answer against elite Toppers' Standards (ranks 1 to 50).
            Toppers typically write answers with:
            - A clear, factual 3-line Introduction (historic background, definition, dynamic index/stats, or constitutional Article).
            - A multi-dimensional Body with sub-headings, clean bullet points, schematic diagrams, flowcharts, or map references.
            - Highly structured and relevant point-by-point content addressing ALL parts of the question.
            - A balanced, positive, solution-oriented Conclusion emphasizing NITI Aayog guidelines, SDG targets, or constitutional values.
            
            UPSC QUESTION DETAILS:
            - Question Text: "$questionText"
            - Topic: "$syllabusTopic"
            - Ideal Topper Blueprint: "$topperBlueprint"
            - Max Marks: $maxMarks marks
            
            CANDIDATE'S ANSWER SUBMISSION:
            - Written Typed Text: "$userAnswerText"
            
            [INSTRUCTION FOR ATTACHED IMAGE]
            If there is an image uploaded, it is a photograph of the candidate's actual hand-written answer sheet.
            Transcribe the handwriting, pay attention to the structure, spatial presentation, maps drawn, or tables made, and incorporate this visual assessment into your strengths, weaknesses, and structure analysis!
            
            You MUST return a JSON response matching this EXACT schema:
            {
              "scoreReceived": Double (A score out of $maxMarks, typical topper scores ranging from 4.0 to 9.0 out of 10, or 6.0 to 12.0 out of 15. Marks are awarded very strictly in UPSC!),
              "strengths": "String with markdown bullet points of what the candidate did well (e.g. handwriting clarity, structure, specific points).",
              "weaknesses": "String with markdown bullet points of what was missing (e.g. lack of Articles, lack of maps, generic conclusion).",
              "topperModelComparison": "A detailed comparison explaining exactly how this answer compares to a Rank 1 topper's paper. Highlight structural differences, fact density, and presentation.",
              "structureAnalysis": "Criticism of Intro, Body, Conclusion individually with sub-scores if possible.",
              "suggestionsPathToImprove": "3 to 4 actionable, specific improvement tips for this candidate.",
              "suggestedValueAdds": "Specific things they could have added, such as a flowchart of Article 356, a map of the Deccan region, or a quote from the Second ARC.",
              "modelAnswerTopperStyle": "Write out a model answer (intro, body with headings, map layout indication, conclusion) in the exact format a topper would write on an actual UPSC exam sheet."
            }
            Do NOT enclose the JSON in markdown code blocks like ```json ... ```. Output raw JSON directly.
        """.trimIndent()

        val parts = mutableListOf<Part>()
        parts.add(Part(text = prompt))
        if (bitmapAttachment != null) {
            val base64 = bitmapAttachment.toBase64()
            parts.add(Part(inlineData = InlineData(mimeType = "image/jpeg", data = base64)))
        }

        val request = GenerateContentRequest(
            contents = listOf(Content(parts = parts)),
            generationConfig = GenerationConfig(
                responseMimeType = "application/json",
                // Set Thinking level to HIGH and do not set maxOutputTokens
                thinkingConfig = ThinkingConfig(thinkingLevel = "HIGH")
            ),
            systemInstruction = Content(
                parts = listOf(Part(text = "You are a strict UPSC Mains senior evaluation officer. Run in deep thinking mode to analyze every small detail of the answer (especially comparing with Toppers blueprint) and respond ONLY with the requested JSON structure."))
            )
        )

        try {
            val response = GeminiNetworkClient.apiService.generateContent(
                model = GeminiModels.GEMINI_PRO, // gemini-3.1-pro-preview
                apiKey = apiKey,
                request = request
            )

            val textResponse = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
            if (textResponse != null) {
                EvaluationResult.Success(textResponse)
            } else {
                EvaluationResult.Error("Received empty response from evaluator model.")
            }
        } catch (e: Exception) {
            EvaluationResult.Error(e.localizedMessage ?: "Network or API protocol failure.")
        }
    }

    /**
     * Multi-turn UPSC Mentorship Coaching session.
     * Uses gemini-3.5-flash for rapid chat capabilities.
     */
    suspend fun sendMentorChat(
        history: List<ChatMessage>,
        newPrompt: String,
        evaluationContext: String? = null
    ): String = withContext(Dispatchers.IO) {
        val apiKey = com.example.BuildConfig.GEMINI_API_KEY
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
            return@withContext "Error: API Key is not configured in the Secrets panel."
        }

        val systemInstText = """
            You are 'UPSC GS Mentor', an elite coaching guide for the Union Public Service Commission Civil Services Examination of India.
            You help aspirants with:
            - Deconstructing complex syllabus areas (Polity, Economy, General History, Ethics).
            - Formulating toppers' style structured points for GS Mains Mains.
            - Discussing their previous answer sheets and suggests how to raise scores from 4 marks to 7.5.
            
            Keep your coaching style supportive, extremely analytical, highly structured, and filled with standard UPSC terminology (e.g., LWE, SLOCs, 2nd ARC, NITI Aayog).
            Always write responses with bullet points, brief bold subheadings, and clear structures.
        """.trimIndent()

        val contents = mutableListOf<Content>()
        
        // Add chat history
        history.forEach { msg ->
            val role = if (msg.sender == "user") "user" else "model"
            contents.add(Content(parts = listOf(Part(text = msg.text)), role = role))
        }

        // Contextual prompt appending
        val fullPrompt = if (evaluationContext != null) {
            "Contexualizing conversation about my answer evaluation:\n[CONTeXT]: $evaluationContext\n\n[USER QUESTION]: $newPrompt"
        } else {
            newPrompt
        }
        contents.add(Content(parts = listOf(Part(text = fullPrompt)), role = "user"))

        val request = GenerateContentRequest(
            contents = contents,
            generationConfig = GenerationConfig(temperature = 0.7f),
            systemInstruction = Content(parts = listOf(Part(text = systemInstText)))
        )

        try {
            val response = GeminiNetworkClient.apiService.generateContent(
                model = GeminiModels.GEMINI_FLASH, // gemini-3.5-flash
                apiKey = apiKey,
                request = request
            )
            response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text ?: "I am experiencing issues processing your response. Please try again."
        } catch (e: Exception) {
            "An error occurred: ${e.localizedMessage}"
        }
    }

    /**
     * Performs direct OCR on the uploaded image to transcribe handwriting.
     * Uses gemini-3.5-flash for speed and stellar OCR transcript capability.
     */
    suspend fun transcribeHandwriting(bitmap: Bitmap): String = withContext(Dispatchers.IO) {
        val apiKey = com.example.BuildConfig.GEMINI_API_KEY
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
            return@withContext "Error: API Key is not configured."
        }

        val prompt = "You are a highly accurate OCR transcript engine specialized in UPSC answer sheets. Transcribe ALL handwritten or typed text from this page exactly as written, preserving paragraphs and formatting. Do NOT add any notes, comments, corrections or greetings. Output ONLY the transcribed content directly."

        val request = GenerateContentRequest(
            contents = listOf(
                Content(
                    parts = listOf(
                        Part(text = prompt),
                        Part(inlineData = InlineData(mimeType = "image/jpeg", data = bitmap.toBase64()))
                    )
                )
            ),
            generationConfig = GenerationConfig(temperature = 0.1f)
        )

        try {
            val response = GeminiNetworkClient.apiService.generateContent(
                model = GeminiModels.GEMINI_FLASH,
                apiKey = apiKey,
                request = request
            )
            val text = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
            text ?: "OCR Failed: Empty transcript returned."
        } catch (e: Exception) {
            "OCR Failed: ${e.localizedMessage}"
        }
    }
}

sealed interface EvaluationResult {
    data class Success(val jsonReport: String) : EvaluationResult
    data class Error(val message: String) : EvaluationResult
}
