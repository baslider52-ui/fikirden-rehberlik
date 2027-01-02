package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import com.example.core.AppRateLimiters
import com.example.core.RateLimitDecision
import com.example.model.ChatMessage
import com.example.model.GeneratedQuiz
import com.example.model.PrivateQuestion
import com.example.model.QuizQuestionItem
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.util.UUID

data class QuestionAttachment(
    val uri: Uri,
    val displayName: String,
    val isPdf: Boolean
)

data class QuestionAnalysisResult(
    val correctAnswer: String,
    val errorType: String,
    val solutionSummary: String,
    val explanation: String,
    val studyRecommendations: List<String>,
    val isDemo: Boolean = false
)

interface AiRepository {
    suspend fun analyzeQuestion(
        context: Context,
        subject: String,
        topic: String,
        gradeLevel: Int,
        studentWrongAnswer: String,
        attachments: List<QuestionAttachment>
    ): Result<QuestionAnalysisResult>

    suspend fun generatePracticeQuiz(
        subject: String,
        gradeLevel: Int,
        recentQuestions: List<PrivateQuestion>
    ): Result<GeneratedQuiz>

    suspend fun chatWithTutor(
        context: Context,
        subject: String,
        gradeLevel: Int,
        history: List<ChatMessage>,
        userMessage: String,
        attachments: List<QuestionAttachment>,
        onDelta: (String) -> Unit
    ): Result<String>
}

private const val AI_TAG = "FikirdenAiRepo"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val MAX_INLINE_BYTES = 18 * 1024 * 1024

private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

class FirebaseAiRepository : AiRepository {

    private val analysisSchema = Schema.obj(
        properties = mapOf(
            "correctAnswer" to Schema.string(description = "Kısa doğru cevap veya şık (örn. B veya 42)"),
            "errorType" to Schema.string(description = "Olası hata türü (Bilgi Eksikliği, Konuyu Yanlış Anlama, Soruyu Yanlış Yorumlama, Olumsuz Soru Kökünü Fark Etmeme, İşlem Hatası, Dikkat Hatası, Yanlış Formül Kullanımı, Kavramları Karıştırma, Sorudaki Önemli Bilgiyi Kaçırma, Çözüm Yöntemini Yanlış Seçme veya yeterli kanıt yoksa Belirsiz)"),
            "solutionSummary" to Schema.string(description = "Adım adım Türkçe çözüm özeti"),
            "explanation" to Schema.string(description = "Kesin teşhis dili kullanmadan, öğrencinin yanlış cevabına göre açıklayıcı geri bildirim. Yeterli kanıt yoksa belirsizliği belirt ve öğrenciden ek açıklama iste."),
            "studyRecommendations" to Schema.array(
                items = Schema.string(),
                description = "3 ile 5 arası somut Türkçe çalışma önerisi"
            )
        )
    )

    private val quizSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Türkçe alıştırma testi başlığı"),
            "questions" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "subject" to Schema.string(description = "Ders adı"),
                        "topic" to Schema.string(description = "Konu adı"),
                        "questionText" to Schema.string(description = "Türkçe çoktan seçmeli soru metni"),
                        "options" to Schema.array(
                            items = Schema.string(),
                            description = "4 adet şık (A), B), C), D))"
                        ),
                        "correctIndex" to Schema.integer(description = "0-3 arası doğru şık indeksi"),
                        "explanation" to Schema.string(description = "Kısa Türkçe çözüm açıklaması")
                    )
                ),
                description = "4 adet kişiselleştirilmiş alıştırma sorusu"
            )
        )
    )

    private fun analysisConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = analysisSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private fun quizConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = quizSchema
        maxOutputTokens = 6144
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private val primaryAnalysisModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = analysisConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackAnalysisModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = analysisConfig(ThinkingLevel.MINIMAL)
        )
    }

    private val primaryQuizModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = quizConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackQuizModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = quizConfig(ThinkingLevel.MINIMAL)
        )
    }

    private fun chatConfig(level: ThinkingLevel) = generationConfig {
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private val chatSystemInstruction = content {
        text(
            "Sen Fikirden Mentör uygulamasının tek, uzman ve samimi Türkçe yapay zeka eğitim koçusun. " +
                "Öğrenci ayrıca ders seçmez; gönderilen soru metninden, fotoğraftan veya PDF'ten dersi ve konuyu kendin analiz edip tespit et. " +
                "Yanlış yapılan sorularda yalnızca doğru cevabı vermekle kalma; hatanın olası nedenini kesin teşhis iddiası olmadan açıkla " +
                "(Bilgi Eksikliği, Konuyu Yanlış Anlama, Soruyu Yanlış Yorumlama, Olumsuz Soru Kökünü Fark Etmeme, İşlem Hatası, Dikkat Hatası, " +
                "Yanlış Formül Kullanımı, Kavramları Karıştırma, Sorudaki Önemli Bilgiyi Kaçırma, Çözüm Yöntemini Yanlış Seçme). " +
                "Yeterli kanıt yoksa bunu dürüstçe belirt ve öğrenciden kendi çözüm adımını paylaşmasını iste. " +
                "Uygun olduğunda benzer bir pekiştirme sorusu ve kısa tekrar önerisi sun. " +
                "Takip sorularında önceki sohbeti hatırla ve doğal mesajlaşma akışını koru. " +
                "Ham markdown yıldız yığınları yerine temiz düz Türkçe başlıklar ve kısa satır başları kullan."
        )
    }

    private val primaryChatModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = chatConfig(ThinkingLevel.LOW),
            systemInstruction = chatSystemInstruction
        )
    }

    private val fallbackChatModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = chatConfig(ThinkingLevel.MINIMAL),
            systemInstruction = chatSystemInstruction
        )
    }

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) || TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(AI_TAG, "Primary model timed out; falling back to flash-lite", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) throw e
            Log.w(AI_TAG, "Primary model transient failure; falling back to flash-lite", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    override suspend fun analyzeQuestion(
        context: Context,
        subject: String,
        topic: String,
        gradeLevel: Int,
        studentWrongAnswer: String,
        attachments: List<QuestionAttachment>
    ): Result<QuestionAnalysisResult> = try {
        val rateDecision = AppRateLimiters.aiRequests.tryAcquire()
        if (rateDecision is RateLimitDecision.Rejected) {
            return Result.failure(
                IllegalStateException("Çok sık istek gönderildi. Lütfen ${rateDecision.retryAfterSeconds} saniye sonra tekrar deneyin.")
            )
        }
        val mediaParts = withContext(Dispatchers.IO) {
            loadAttachments(context, attachments)
        }
        val promptContent = content {
            text(
                buildString {
                    appendLine("Sen Fikirden Mentör adlı Türkçe eğitim platformunun uzman rehber öğretmenisin.")
                    appendLine("Öğrenci sınıf seviyesi: $gradeLevel. sınıf.")
                    appendLine("Ders: $subject.")
                    if (topic.isNotBlank()) appendLine("Konu: $topic.")
                    if (studentWrongAnswer.isNotBlank()) {
                        appendLine("Öğrencinin verdiği yanlış cevap / düşüncesi: $studentWrongAnswer")
                    } else {
                        appendLine("Öğrenci yanlış cevap açıklaması girmedi; kesin teşhis yerine olasılık belirt ve gerekirse ek açıklama iste.")
                    }
                    appendLine("Eklenen görsel veya PDF sorularını incele. Adım adım Türkçe çözüm, doğru cevap, olası hata türü, açıklayıcı geri bildirim ve uygulanabilir çalışma önerileri üret.")
                    if (attachments.isEmpty()) {
                        appendLine("Not: Ek dosya yüklenmediği için konu ve öğrenci notuna göre kavramsal hata analizi ve çözüm stratejisi oluştur.")
                    }
                }
            )
            mediaParts.forEach { part ->
                when (part) {
                    is MediaPayload.ImagePart -> image(part.bitmap)
                    is MediaPayload.PdfPart -> inlineData(part.bytes, "application/pdf")
                }
            }
        }

        val jsonText = runWithFallback(primaryAnalysisModel, fallbackAnalysisModel) { model ->
            val sb = StringBuilder()
            model.generateContentStream(promptContent).collect { chunk ->
                sb.append(chunk.text.orEmpty())
            }
            sb.toString()
        }

        if (jsonText.isBlank()) {
            Result.failure(IllegalStateException("Yapay zeka boş yanıt döndürdü."))
        } else {
            val obj = JSONObject(jsonText)
            val recsArray = obj.optJSONArray("studyRecommendations")
            val recs = buildList {
                if (recsArray != null) {
                    for (i in 0 until recsArray.length()) {
                        val item = recsArray.optString(i)
                        if (item.isNotBlank()) add(item)
                    }
                }
            }
            Result.success(
                QuestionAnalysisResult(
                    correctAnswer = obj.optString("correctAnswer", "Belirtilmedi"),
                    errorType = obj.optString("errorType", "Genel Tekrar"),
                    solutionSummary = obj.optString("solutionSummary", ""),
                    explanation = obj.optString("explanation", ""),
                    studyRecommendations = recs,
                    isDemo = false
                )
            )
        }
    } catch (e: TimeoutCancellationException) {
        Log.e(AI_TAG, "Soru analizi zaman aşımına uğradı", e)
        Result.failure(IllegalStateException("Analiz zaman aşımına uğradı. Lütfen tekrar deneyin."))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.e(AI_TAG, "Gemini soru analizi başarısız", e)
        Result.failure(e)
    }

    override suspend fun generatePracticeQuiz(
        subject: String,
        gradeLevel: Int,
        recentQuestions: List<PrivateQuestion>
    ): Result<GeneratedQuiz> = try {
        val rateDecision = AppRateLimiters.aiRequests.tryAcquire()
        if (rateDecision is RateLimitDecision.Rejected) {
            return Result.failure(
                IllegalStateException("Çok sık istek gönderildi. Lütfen ${rateDecision.retryAfterSeconds} saniye sonra tekrar deneyin.")
            )
        }
        val topicsSummary = recentQuestions.take(5).joinToString("; ") { q ->
            "${q.subject} - ${q.topic.ifBlank { "Genel" }} (Hata: ${q.errorType.ifBlank { "Bilinmiyor" }})"
        }
        val prompt = buildString {
            appendLine("Sen Fikirden Mentör uygulamasında kişiye özel deneme/alıştırma sorusu hazırlayan Türkçe bir öğretmensin.")
            appendLine("Öğrenci seviyesi: $gradeLevel. sınıf. Odak ders: $subject.")
            if (topicsSummary.isNotBlank()) {
                appendLine("Öğrencinin son hata yaptığı konular: $topicsSummary.")
            }
            appendLine("Bu konulara yönelik 4 adet özgün, kaliteli, çoktan seçmeli Türkçe soru üret. Her soruda 4 şık (A), B), C), D)), correctIndex (0-3) ve kısa açıklama bulunsun. Cevap anahtarını üretmeden önce kendi içinde kontrol et.")
        }

        val jsonText = runWithFallback(primaryQuizModel, fallbackQuizModel) { model ->
            val sb = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                sb.append(chunk.text.orEmpty())
            }
            sb.toString()
        }

        if (jsonText.isBlank()) {
            Result.failure(IllegalStateException("Alıştırma testi üretilemedi (boş yanıt)."))
        } else {
            val obj = JSONObject(jsonText)
            val arr = obj.getJSONArray("questions")
            val items = buildList {
                for (i in 0 until arr.length()) {
                    val q = arr.getJSONObject(i)
                    val optArr = q.getJSONArray("options")
                    val options = (0 until optArr.length()).map { optArr.getString(it) }
                    val safeCorrect = q.optInt("correctIndex", 0).coerceIn(0, (options.size - 1).coerceAtLeast(0))
                    add(
                        QuizQuestionItem(
                            id = UUID.randomUUID().toString(),
                            subject = q.optString("subject", subject),
                            topic = q.optString("topic", "Genel"),
                            questionText = q.getString("questionText"),
                            options = options,
                            correctIndex = safeCorrect,
                            explanation = q.optString("explanation", "")
                        )
                    )
                }
            }
            Result.success(
                GeneratedQuiz(
                    id = UUID.randomUUID().toString(),
                    title = obj.optString("title", "$subject Pekiştirme Testi"),
                    subject = subject,
                    questions = items,
                    demoGenerated = false
                )
            )
        }
    } catch (e: TimeoutCancellationException) {
        Log.e(AI_TAG, "Alıştırma testi zaman aşımı", e)
        Result.failure(IllegalStateException("Test üretimi zaman aşımına uğradı. Lütfen tekrar deneyin."))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.e(AI_TAG, "Gemini test üretimi başarısız", e)
        Result.failure(e)
    }

    override suspend fun chatWithTutor(
        context: Context,
        subject: String,
        gradeLevel: Int,
        history: List<ChatMessage>,
        userMessage: String,
        attachments: List<QuestionAttachment>,
        onDelta: (String) -> Unit
    ): Result<String> = try {
        val rateDecision = AppRateLimiters.aiRequests.tryAcquire()
        if (rateDecision is RateLimitDecision.Rejected) {
            return Result.failure(
                IllegalStateException("Çok sık mesaj gönderildi. Lütfen ${rateDecision.retryAfterSeconds} saniye sonra tekrar deneyin.")
            )
        }
        val mediaParts = withContext(Dispatchers.IO) {
            loadAttachments(context, attachments)
        }
        val validTurns = history
            .filter { !it.isError && !it.isStreaming && it.text.isNotBlank() }
            .takeLast(20)
        val pairedTurns = mutableListOf<ChatMessage>()
        var expectUser = true
        for (msg in validTurns) {
            if (msg.isUser == expectUser) {
                pairedTurns.add(msg)
                expectUser = !expectUser
            }
        }
        // Always end history with a model turn so the upcoming sendMessageStream(user) alternates cleanly
        if (pairedTurns.isNotEmpty() && pairedTurns.last().isUser) {
            pairedTurns.removeAt(pairedTurns.lastIndex)
        }
        val chatHistory = pairedTurns.takeLast(14).map { msg ->
            content(role = if (msg.isUser) "user" else "model") {
                text(msg.text)
            }
        }

        val userPrompt = buildString {
            appendLine("[Öğrenci seviyesi: $gradeLevel. sınıf]")
            if (subject.isNotBlank() && subject != "Genel" && subject != "Karma") {
                appendLine("[İsteğe bağlı odak: $subject]")
            }
            if (userMessage.isNotBlank()) {
                append(userMessage.trim())
            } else if (attachments.isNotEmpty()) {
                append("Eklediğim soru görselini/PDF dosyasını analiz edip hangi dersten ve konudan olduğunu belirterek adım adım çözer misin?")
            }
        }

        val currentContent = content(role = "user") {
            text(userPrompt)
            mediaParts.forEach { part ->
                when (part) {
                    is MediaPayload.ImagePart -> image(part.bitmap)
                    is MediaPayload.PdfPart -> inlineData(part.bytes, "application/pdf")
                }
            }
        }

        val fullReply = runWithFallback(primaryChatModel, fallbackChatModel) { model ->
            val chat = model.startChat(history = chatHistory)
            val sb = StringBuilder()
            onDelta("")
            chat.sendMessageStream(currentContent).collect { chunk ->
                val piece = chunk.text.orEmpty()
                if (piece.isNotEmpty()) {
                    sb.append(piece)
                    onDelta(sb.toString())
                }
            }
            sb.toString()
        }

        if (fullReply.isBlank()) {
            Result.failure(IllegalStateException("Yapay zeka boş yanıt döndürdü. Lütfen tekrar deneyin."))
        } else {
            Result.success(fullReply.trim())
        }
    } catch (e: TimeoutCancellationException) {
        Log.e(AI_TAG, "AI sohbet zaman aşımı", e)
        Result.failure(IllegalStateException("Yanıt zaman aşımına uğradı. Lütfen tekrar deneyin."))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.e(AI_TAG, "AI sohbet hatası", e)
        Result.failure(e)
    }

    private sealed interface MediaPayload {
        data class ImagePart(val bitmap: Bitmap) : MediaPayload
        data class PdfPart(val bytes: ByteArray) : MediaPayload
    }

    private fun loadAttachments(context: Context, attachments: List<QuestionAttachment>): List<MediaPayload> {
        val result = mutableListOf<MediaPayload>()
        var totalBytes = 0
        for (att in attachments.take(5)) {
            try {
                if (att.isPdf) {
                    val remaining = MAX_INLINE_BYTES - totalBytes
                    if (remaining > 0) {
                        val bytes = context.contentResolver.openInputStream(att.uri)?.use {
                            readBytesUpTo(it, remaining)
                        }
                        if (bytes != null) {
                            totalBytes += bytes.size
                            result.add(MediaPayload.PdfPart(bytes))
                        } else {
                            Log.w(AI_TAG, "PDF dosyası boyut sınırını aştı veya okunamadı.")
                        }
                    }
                } else {
                    val decoded = decodeScaledBitmap(context, att.uri, maxDim = 1024)
                    if (decoded != null) {
                        val estBytes = ByteArrayOutputStream().use { bos ->
                            decoded.compress(Bitmap.CompressFormat.JPEG, 82, bos)
                            bos.size()
                        }
                        if (totalBytes + estBytes < MAX_INLINE_BYTES) {
                            totalBytes += estBytes
                            result.add(MediaPayload.ImagePart(decoded))
                        } else {
                            decoded.recycle()
                        }
                    }
                }
            } catch (e: Exception) {
                Log.w(AI_TAG, "Ek dosya okunamadı", e)
            }
        }
        return result
    }

    private fun readBytesUpTo(input: java.io.InputStream, maxBytes: Int): ByteArray? {
        val buffer = ByteArray(8 * 1024)
        val out = ByteArrayOutputStream()
        var total = 0
        while (true) {
            val read = input.read(buffer)
            if (read == -1) break
            total += read
            if (total > maxBytes) return null
            out.write(buffer, 0, read)
        }
        return out.toByteArray()
    }

    private fun decodeScaledBitmap(context: Context, uri: Uri, maxDim: Int): Bitmap? {
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, boundsOpts)
        }
        if (boundsOpts.outWidth <= 0 || boundsOpts.outHeight <= 0) return null
        var sample = 1
        while (boundsOpts.outWidth / sample > maxDim || boundsOpts.outHeight / sample > maxDim) {
            sample *= 2
        }
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        return context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, opts)
        }
    }
}
