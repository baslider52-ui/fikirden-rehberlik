package com.example

import com.example.model.GradePromotionEngine
import com.example.model.TimetableConflictChecker
import com.example.model.TimetableEntry
import com.example.model.TopicAdviceEngine
import com.example.model.TopicInsight
import com.example.model.UserProfile
import com.example.model.UserRole
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class EcosystemLogicTest {

    private val dateFmt = SimpleDateFormat("dd.MM.yyyy", Locale.forLanguageTag("tr-TR"))

    @Test
    fun gradePromotion_promotesDueStudentsAndGraduatesTwelfthGraders() {
        val nowCal = Calendar.getInstance().apply { set(2026, Calendar.SEPTEMBER, 15, 12, 0, 0) }
        val nowMillis = nowCal.timeInMillis
        val dueDate = "01.09.2026"
        val futureDate = "01.09.2027"
        val currentPeriod = GradePromotionEngine.buildPeriodKey(nowMillis)

        val users = listOf(
            UserProfile(
                id = "u1",
                userId = "u1",
                displayName = "Ali",
                role = UserRole.STUDENT.name,
                gradeLevel = 9,
                nextPromotionDate = dueDate
            ),
            UserProfile(
                id = "u2",
                userId = "u2",
                displayName = "Ayşe",
                role = UserRole.STUDENT.name,
                gradeLevel = 12,
                nextPromotionDate = dueDate
            ),
            UserProfile(
                id = "u3",
                userId = "u3",
                displayName = "Mehmet",
                role = UserRole.STUDENT.name,
                gradeLevel = 10,
                nextPromotionDate = dueDate,
                lastPromotionPeriod = currentPeriod
            ),
            UserProfile(
                id = "u4",
                userId = "u4",
                displayName = "Zeynep",
                role = UserRole.STUDENT.name,
                gradeLevel = 7,
                nextPromotionDate = futureDate
            ),
            UserProfile(
                id = "u5",
                userId = "u5",
                displayName = "Fatma Öğretmen",
                role = UserRole.TEACHER.name,
                gradeLevel = 9,
                nextPromotionDate = dueDate
            ),
            UserProfile(
                id = "u6",
                userId = "u6",
                displayName = "Can Mezun",
                role = UserRole.STUDENT.name,
                gradeLevel = 12,
                graduated = true,
                nextPromotionDate = dueDate
            )
        )

        val candidates = GradePromotionEngine.computeCandidates(users, intervalMonths = 12, nowMillis = nowMillis)
        assertEquals(2, candidates.size)

        val ninthGrader = candidates.first { it.userId == "u1" }
        assertEquals(9, ninthGrader.currentGrade)
        assertEquals(10, ninthGrader.nextGrade)
        assertFalse(ninthGrader.willGraduate)
        assertEquals(currentPeriod, ninthGrader.periodKey)
        assertTrue(ninthGrader.nextPromotionDate.isNotBlank())

        val twelfthGrader = candidates.first { it.userId == "u2" }
        assertEquals(12, twelfthGrader.currentGrade)
        assertTrue(twelfthGrader.willGraduate)
        assertEquals("", twelfthGrader.nextPromotionDate)
    }

    @Test
    fun gradePromotion_computesNextDateAddingMonths() {
        val next = GradePromotionEngine.computeNextPromotionDate("15.09.2026", 12)
        val parsed = dateFmt.parse(next)
        assertNotNull(parsed)
        assertEquals("15.09.2027", next)
    }

    @Test
    fun timetableConflict_detectsClassAndTeacherOverlapsOnly() {
        val existing = listOf(
            TimetableEntry(
                id = "e1",
                classId = "c1",
                teacherId = "t1",
                dayOfWeek = "Pazartesi",
                startTime = "09:00",
                endTime = "09:40"
            )
        )

        val sameClassOverlap = TimetableEntry(
            id = "e2",
            classId = "c1",
            teacherId = "t2",
            dayOfWeek = "Pazartesi",
            startTime = "09:30",
            endTime = "10:10"
        )
        assertNotNull(TimetableConflictChecker.findConflict(sameClassOverlap, existing))

        val sameTeacherOverlap = TimetableEntry(
            id = "e3",
            classId = "c2",
            teacherId = "t1",
            dayOfWeek = "pazartesi",
            startTime = "09:20",
            endTime = "10:00"
        )
        assertNotNull(TimetableConflictChecker.findConflict(sameTeacherOverlap, existing))

        val backToBackNoOverlap = TimetableEntry(
            id = "e4",
            classId = "c1",
            teacherId = "t1",
            dayOfWeek = "Pazartesi",
            startTime = "09:40",
            endTime = "10:20"
        )
        assertNull(TimetableConflictChecker.findConflict(backToBackNoOverlap, existing))

        val differentDay = TimetableEntry(
            id = "e5",
            classId = "c1",
            teacherId = "t1",
            dayOfWeek = "Salı",
            startTime = "09:00",
            endTime = "09:40"
        )
        assertNull(TimetableConflictChecker.findConflict(differentDay, existing))

        val sameEntryIdIgnored = TimetableEntry(
            id = "e1",
            classId = "c1",
            teacherId = "t1",
            dayOfWeek = "Pazartesi",
            startTime = "09:00",
            endTime = "09:40"
        )
        assertNull(TimetableConflictChecker.findConflict(sameEntryIdIgnored, existing))
    }

    @Test
    fun topicAdvice_returnsNullWhenEmptyOrStrongAndFactualAdviceWhenWeak() {
        assertNull(TopicAdviceEngine.buildSuggestion(emptyList()))

        val strong = listOf(
            TopicInsight("Matematik", "Fonksiyonlar", masteryPercent = 82, errorCount = 2, dominantErrorType = "Dikkat")
        )
        assertNull(TopicAdviceEngine.buildSuggestion(strong))

        val mixed = listOf(
            TopicInsight("Matematik", "Fonksiyonlar", masteryPercent = 82, errorCount = 2, dominantErrorType = "Dikkat"),
            TopicInsight("Fizik", "Kuvvet ve Hareket", masteryPercent = 48, errorCount = 7, dominantErrorType = "Bilgi Eksikliği")
        )
        val suggestion = TopicAdviceEngine.buildSuggestion(mixed)
        assertNotNull(suggestion)
        assertTrue(suggestion!!.contains("Fizik"))
        assertTrue(suggestion.contains("Kuvvet ve Hareket"))
        assertTrue(suggestion.contains("%48"))
        assertTrue(suggestion.contains("7 yanlış/boş"))
    }
}
