package com.example.data

import com.example.model.GradeStage
import com.example.model.SubjectResult
import kotlin.math.roundToInt

data class SubjectSpec(
    val name: String,
    val shortName: String,
    val maxQuestions: Int
)

object Curriculum {
    val middleSchoolSubjects = listOf(
        SubjectSpec("Türkçe", "Türkçe", 20),
        SubjectSpec("Matematik", "Matematik", 20),
        SubjectSpec("Fen Bilimleri", "Fen", 20),
        SubjectSpec("T.C. İnkılap / Sosyal", "Sosyal", 10),
        SubjectSpec("İngilizce", "İngilizce", 10),
        SubjectSpec("Din Kültürü", "Din", 10)
    )

    val highSchoolSubjects = listOf(
        SubjectSpec("Türkçe / Edebiyat", "Türkçe", 40),
        SubjectSpec("Matematik", "Matematik", 40),
        SubjectSpec("Geometri", "Geometri", 10),
        SubjectSpec("Fizik", "Fizik", 14),
        SubjectSpec("Kimya", "Kimya", 13),
        SubjectSpec("Biyoloji", "Biyoloji", 13),
        SubjectSpec("Tarih", "Tarih", 10),
        SubjectSpec("Coğrafya", "Coğrafya", 10),
        SubjectSpec("İngilizce", "İngilizce", 10)
    )

    fun subjectsForGrade(gradeLevel: Int): List<SubjectSpec> =
        if (gradeLevel in 5..8) middleSchoolSubjects else highSchoolSubjects

    fun subjectsForStage(stage: GradeStage): List<SubjectSpec> =
        if (stage == GradeStage.MIDDLE_SCHOOL) middleSchoolSubjects else highSchoolSubjects

    fun examTypesForGrade(gradeLevel: Int): List<String> =
        if (gradeLevel in 5..8) {
            listOf("LGS Genel", "Branş Denemesi", "Kurumsal Deneme")
        } else {
            listOf("TYT", "AYT", "Branş Denemesi", "Kurumsal Deneme")
        }

    /**
     * Standard Turkish exam net formula:
     * LGS (5-8): Doğru - Yanlış / 3
     * YKS (9-12): Doğru - Yanlış / 4
     */
    fun calculateNet(correct: Int, wrong: Int, gradeLevel: Int): Double {
        val divisor = if (gradeLevel in 5..8) 3.0 else 4.0
        val raw = correct - (wrong / divisor)
        return (raw * 100.0).roundToInt() / 100.0
    }

    fun calculateSubjectResult(
        subject: String,
        correct: Int,
        wrong: Int,
        blank: Int,
        gradeLevel: Int
    ): SubjectResult = SubjectResult(
        subject = subject,
        correct = correct.coerceAtLeast(0),
        wrong = wrong.coerceAtLeast(0),
        blank = blank.coerceAtLeast(0),
        net = calculateNet(correct.coerceAtLeast(0), wrong.coerceAtLeast(0), gradeLevel)
    )

    fun netFormulaLabel(gradeLevel: Int): String =
        if (gradeLevel in 5..8) "LGS kuralı: 3 yanlış 1 doğruyu götürür" else "YKS kuralı: 4 yanlış 1 doğruyu götürür"

    private val secureRandom = java.security.SecureRandom()
    private val turkishLocale: java.util.Locale = java.util.Locale.forLanguageTag("tr-TR")

    fun generateCode(prefix: String = "FR"): String {
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        val suffix = buildString(6) {
            repeat(6) { append(chars[secureRandom.nextInt(chars.length)]) }
        }
        return "$prefix$suffix"
    }

    fun formatNet(net: Double): String {
        val raw = (net * 100.0).roundToInt() / 100.0
        val rounded = if (raw == 0.0) 0.0 else raw
        return if (rounded % 1.0 == 0.0) {
            rounded.toInt().toString()
        } else {
            String.format(turkishLocale, "%.2f", rounded)
        }
    }
}
