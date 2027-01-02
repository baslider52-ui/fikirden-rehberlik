package com.example.model

/**
 * Standardized error taxonomy for Fikirden Mentör (Section 6.1).
 * These categories represent probabilistic hypotheses — never definitive diagnoses.
 */
enum class ErrorCategory(
    val label: String,
    val guidanceHint: String
) {
    KNOWLEDGE_GAP(
        label = "Bilgi Eksikliği",
        guidanceHint = "İlgili konunun temel tanım ve kavramlarını kısa tekrar et."
    ),
    CONCEPT_MISUNDERSTANDING(
        label = "Konuyu Yanlış Anlama",
        guidanceHint = "Konuyu örnek ve karşıt örnek üzerinden yeniden incele."
    ),
    QUESTION_MISINTERPRETATION(
        label = "Soruyu Yanlış Yorumlama",
        guidanceHint = "Soru kökünü kendi cümlelerinle özetleyerek yeniden oku."
    ),
    NEGATIVE_STEM_MISSED(
        label = "Olumsuz Soru Kökünü Fark Etmeme",
        guidanceHint = "'Değildir', 'yanlıştır', 'olamaz' gibi ifadelerin altını çiz."
    ),
    CALCULATION_ERROR(
        label = "İşlem Hatası",
        guidanceHint = "İşlem basamaklarını sade ve alt alta kontrol ederek ilerle."
    ),
    CARELESS_ERROR(
        label = "Dikkat Hatası",
        guidanceHint = "Seçeneği işaretlemeden önce istenen birimi ve soruyu kontrol et."
    ),
    WRONG_FORMULA(
        label = "Yanlış Formül Kullanımı",
        guidanceHint = "Kullanılan formülün geçerli olduğu koşulları gözden geçir."
    ),
    CONCEPT_CONFUSION(
        label = "Kavramları Karıştırma",
        guidanceHint = "Benzer kavramları kısa bir karşılaştırma tablosuyla ayır."
    ),
    MISSED_KEY_INFO(
        label = "Sorudaki Önemli Bilgiyi Kaçırma",
        guidanceHint = "Sorudaki verilenleri ve kısıtlamaları madde madde listele."
    ),
    WRONG_METHOD(
        label = "Çözüm Yöntemini Yanlış Seçme",
        guidanceHint = "Çözüme başlamadan önce en kısa ve uygun yöntemi planla."
    ),
    UNCERTAIN(
        label = "Belirsiz (Ek Açıklama Gerekli)",
        guidanceHint = "Yeterli kanıt olmadığında kendi çözüm adımını paylaşarak analizi netleştir."
    );

    companion object {
        val coreCategories: List<ErrorCategory> = entries.filter { it != UNCERTAIN }

        fun fromLabel(raw: String?): ErrorCategory {
            val normalized = raw?.trim()?.lowercase().orEmpty()
            if (normalized.isBlank()) return UNCERTAIN
            return when {
                "bilgiyi kaçır" in normalized || "önemli bilgi" in normalized -> MISSED_KEY_INFO
                "bilgi" in normalized -> KNOWLEDGE_GAP
                "konuyu yanlış" in normalized || "kavram yanılgısı" in normalized -> CONCEPT_MISUNDERSTANDING
                "yanlış yorum" in normalized || "okuma" in normalized -> QUESTION_MISINTERPRETATION
                "olumsuz" in normalized || "kök" in normalized -> NEGATIVE_STEM_MISSED
                "işlem" in normalized -> CALCULATION_ERROR
                "dikkat" in normalized -> CARELESS_ERROR
                "formül" in normalized -> WRONG_FORMULA
                "karıştır" in normalized -> CONCEPT_CONFUSION
                "yöntem" in normalized -> WRONG_METHOD
                else -> UNCERTAIN
            }
        }
    }
}

/**
 * Factual record of a single option switch during a question attempt (Section 6.2).
 * Only records observable actions; never infers definitive psychological traits.
 */
data class AnswerChangeEvent(
    val fromOption: String,
    val toOption: String,
    val elapsedSeconds: Int = 0
)

data class AnswerChangeSummary(
    val totalChanges: Int,
    val finalOption: String,
    val factualNote: String
) {
    companion object {
        fun fromEvents(events: List<AnswerChangeEvent>, initialOption: String, finalOption: String): AnswerChangeSummary {
            if (events.isEmpty()) {
                return AnswerChangeSummary(
                    totalChanges = 0,
                    finalOption = finalOption,
                    factualNote = "Cevap değişikliği kaydedilmedi (seçim: $finalOption)."
                )
            }
            val path = buildString {
                append(initialOption)
                events.forEach { append(" → ").append(it.toOption) }
            }
            return AnswerChangeSummary(
                totalChanges = events.size,
                finalOption = finalOption,
                factualNote = "İşaretleme sırası: $path. Bu kayıt yalnızca seçim değişimini gösterir; kesin bir öğrenme veya bilişsel çıkarım için tek başına yeterli değildir."
            )
        }
    }
}

/** Standard curriculum hierarchy representation (Section 8). */
data class CurriculumNodeRef(
    val subject: String,
    val unit: String = "",
    val topic: String = "",
    val subTopic: String = ""
) {
    fun formattedPath(): String = listOf(subject, unit, topic, subTopic)
        .filter { it.isNotBlank() }
        .joinToString(" → ")
}

/** Documented priority order for the Student Home screen (Section 4.1). */
enum class StudentHomePriority(val order: Int, val label: String) {
    DAILY_SUMMARY(1, "Günlük çalışma özeti"),
    DAILY_GOAL(2, "Günlük hedef ve ilerleme"),
    KEY_GAPS(3, "Önemli eksikler ve öneriler"),
    RECENT_ANALYSES(4, "Son soru analizleri"),
    UPCOMING_REVIEWS(5, "Yaklaşan tekrarlar"),
    OVERALL_PROGRESS(6, "Genel gelişim durumu")
}
