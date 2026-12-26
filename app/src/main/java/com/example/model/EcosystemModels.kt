package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

// --- Counselor & Appointments ---
enum class AppointmentStatus(val label: String) {
    PENDING("Onay Bekliyor"),
    APPROVED("Onaylandı"),
    REJECTED("Reddedildi"),
    RESCHEDULED("Saat Önerildi"),
    COMPLETED("Tamamlandı"),
    CANCELLED("İptal Edildi");

    companion object {
        fun fromRaw(raw: String?): AppointmentStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

@Keep
@IgnoreExtraProperties
data class CounselorAvailability(
    @DocumentId val id: String = "",
    val counselorId: String = "",
    val counselorName: String = "",
    val courseId: String = "",
    val managerId: String = "",
    val branch: String = "",
    val weeklySchedule: Map<String, String> = emptyMap(), // e.g. "Pazartesi" -> "09:00-17:00"
    val availableSlots: List<String> = emptyList(), // e.g. "09:00", "10:00", "11:00"
    val closedDates: List<String> = emptyList(), // e.g. "28.12.2026"
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppointmentItem(
    @DocumentId val id: String = "",
    val courseId: String = "",
    val classId: String = "",
    val className: String = "",
    val managerId: String = "",
    val counselorId: String = "",
    val counselorName: String = "",
    val studentId: String = "",
    val studentName: String = "",
    val parentIds: List<String> = emptyList(),
    val date: String = "",
    val timeSlot: String = "",
    val slotKey: String = "", // "${counselorId}_${date}_${timeSlot}" for conflict checks
    val topic: String = "",
    val description: String = "",
    val status: String = AppointmentStatus.PENDING.name,
    val suggestedSlot: String = "",
    val verifiedByManager: Boolean = false,
    val studentFeedback: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedStatus: AppointmentStatus get() = AppointmentStatus.fromRaw(status)
}

@Keep
@IgnoreExtraProperties
data class CounselingRecord(
    @DocumentId val id: String = "",
    val courseId: String = "",
    val classId: String = "",
    val counselorId: String = "",
    val counselorName: String = "",
    val studentId: String = "",
    val studentName: String = "",
    val meetingDate: String = "",
    val privateNotes: String = "",
    val nextSteps: String = "",
    val shareableSummary: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class CounselorPerformance(
    val counselorId: String,
    val counselorName: String,
    val totalScheduled: Int,
    val completed: Int,
    val cancelled: Int,
    val rejected: Int,
    val rescheduled: Int,
    val pending: Int,
    val managerVerified: Int
) {
    val completionRatePercent: Int
        get() = if (totalScheduled == 0) 0 else ((completed * 100f) / totalScheduled).toInt().coerceIn(0, 100)
}

// --- Shared Timetable & Etüt (Study Sessions) ---
@Keep
@IgnoreExtraProperties
data class TimetableEntry(
    @DocumentId val id: String = "",
    val courseId: String = "",
    val classId: String = "",
    val className: String = "",
    val managerId: String = "",
    val teacherId: String = "",
    val teacherName: String = "",
    val subject: String = "",
    val room: String = "",
    val dayOfWeek: String = "Pazartesi", // Pazartesi..Pazar
    val startTime: String = "09:00",
    val endTime: String = "09:40",
    val studentIds: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StudySessionItem(
    @DocumentId val id: String = "",
    val courseId: String = "",
    val classId: String = "",
    val className: String = "",
    val managerId: String = "",
    val teacherId: String = "",
    val teacherName: String = "",
    val subject: String = "",
    val topic: String = "",
    val date: String = "",
    val time: String = "16:00",
    val capacity: Int = 10,
    val studentIds: List<String> = emptyList(),
    val enrolledStudentIds: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

// --- In-App Support Center ---
enum class SupportStatus(val label: String) {
    NEW("Yeni"),
    IN_PROGRESS("İnceleniyor"),
    WAITING_USER("Yanıt Bekleniyor"),
    RESOLVED("Çözüldü"),
    CLOSED("Kapatıldı");

    companion object {
        fun fromRaw(raw: String?): SupportStatus =
            entries.firstOrNull { it.name == raw } ?: NEW
    }
}

enum class SupportPriority(val label: String) {
    LOW("Düşük"),
    NORMAL("Normal"),
    HIGH("Yüksek"),
    CRITICAL("Acil");

    companion object {
        fun fromRaw(raw: String?): SupportPriority =
            entries.firstOrNull { it.name == raw } ?: NORMAL
    }
}

@Keep
@IgnoreExtraProperties
data class SupportTicket(
    @DocumentId val id: String = "",
    val ticketCode: String = "",
    val userId: String = "",
    val userName: String = "",
    val userEmail: String = "",
    val userRole: String = UserRole.STUDENT.name,
    val category: String = "Teknik problemler",
    val title: String = "",
    val description: String = "",
    val status: String = SupportStatus.NEW.name,
    val priority: String = SupportPriority.NORMAL.name,
    val unreadForAdmin: Boolean = true,
    val unreadForUser: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedStatus: SupportStatus get() = SupportStatus.fromRaw(status)
    val parsedPriority: SupportPriority get() = SupportPriority.fromRaw(priority)
}

@Keep
@IgnoreExtraProperties
data class SupportMessage(
    @DocumentId val id: String = "",
    val ticketId: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val isFromAdmin: Boolean = false,
    val text: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

// --- Governance: Audit Logs & System Errors ---
@Keep
@IgnoreExtraProperties
data class AuditLogEntry(
    @DocumentId val id: String = "",
    val actorId: String = "",
    val actorName: String = "",
    val actorRole: String = "",
    val action: String = "",
    val targetType: String = "",
    val targetId: String = "",
    val details: String = "",
    val result: String = "SUCCESS",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SystemErrorLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val screen: String = "",
    val code: String = "",
    val message: String = "",
    val resolved: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)

// --- Annual Automatic Grade Promotion Engine (Deterministic & Idempotent) ---
data class PromotionCandidate(
    val userId: String,
    val displayName: String,
    val currentGrade: Int,
    val nextGrade: Int, // 13 means Graduated (Mezun)
    val willGraduate: Boolean,
    val periodKey: String,
    val nextPromotionDate: String
)

object GradePromotionEngine {
    private val dateFmt = SimpleDateFormat("dd.MM.yyyy", Locale.forLanguageTag("tr-TR"))

    fun todayDate(): String = synchronized(dateFmt) { dateFmt.format(Date()) }

    fun computeNextPromotionDate(fromDateStr: String, intervalMonths: Int): String {
        val baseDate = synchronized(dateFmt) {
            runCatching { dateFmt.parse(fromDateStr) }.getOrNull() ?: Date()
        }
        val cal = Calendar.getInstance().apply {
            time = baseDate
            add(Calendar.MONTH, intervalMonths.coerceIn(1, 24))
        }
        return synchronized(dateFmt) { dateFmt.format(cal.time) }
    }

    fun isPromotionDue(user: UserProfile, todayMillis: Long = System.currentTimeMillis()): Boolean {
        if (user.parsedRole != UserRole.STUDENT || user.graduated) return false
        if (user.gradeLevel !in 5..12) return false
        if (user.nextPromotionDate.isBlank()) return false
        val dueMillis = synchronized(dateFmt) {
            runCatching { dateFmt.parse(user.nextPromotionDate)?.time }.getOrNull()
        } ?: return false
        return dueMillis <= todayMillis
    }

    fun buildPeriodKey(nowMillis: Long = System.currentTimeMillis()): String {
        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        return "${cal.get(Calendar.YEAR)}"
    }

    /**
     * Pure deterministic preview: ensures no student is promoted twice in the same period,
     * graduates 12th graders, and preserves full grade history.
     */
    fun computeCandidates(
        users: List<UserProfile>,
        intervalMonths: Int,
        nowMillis: Long = System.currentTimeMillis()
    ): List<PromotionCandidate> {
        val period = buildPeriodKey(nowMillis)
        return users.mapNotNull { u ->
            if (u.lastPromotionPeriod == period) return@mapNotNull null
            if (!isPromotionDue(u, nowMillis)) return@mapNotNull null
            val willGraduate = u.gradeLevel >= 12
            val nextGrade = if (willGraduate) 12 else (u.gradeLevel + 1).coerceAtMost(12)
            val nextDate = if (willGraduate) "" else computeNextPromotionDate(todayDate(), intervalMonths)
            PromotionCandidate(
                userId = u.userId.ifBlank { u.id },
                displayName = u.displayName,
                currentGrade = u.gradeLevel,
                nextGrade = nextGrade,
                willGraduate = willGraduate,
                periodKey = period,
                nextPromotionDate = nextDate
            )
        }
    }
}

object TimetableConflictChecker {
    private fun toMinutes(hhmm: String): Int? {
        val parts = hhmm.trim().split(":")
        if (parts.size != 2) return null
        val h = parts[0].toIntOrNull() ?: return null
        val m = parts[1].toIntOrNull() ?: return null
        if (h !in 0..23 || m !in 0..59) return null
        return h * 60 + m
    }

    fun hasOverlap(startA: String, endA: String, startB: String, endB: String): Boolean {
        val a0 = toMinutes(startA) ?: return false
        val a1 = toMinutes(endA) ?: return false
        val b0 = toMinutes(startB) ?: return false
        val b1 = toMinutes(endB) ?: return false
        return a0 < b1 && b0 < a1
    }

    fun findConflict(candidate: TimetableEntry, existing: List<TimetableEntry>): TimetableEntry? {
        return existing.firstOrNull { e ->
            e.id != candidate.id &&
                e.dayOfWeek.equals(candidate.dayOfWeek, ignoreCase = true) &&
                hasOverlap(candidate.startTime, candidate.endTime, e.startTime, e.endTime) &&
                (e.classId == candidate.classId || (candidate.teacherId.isNotBlank() && e.teacherId == candidate.teacherId))
        }
    }
}

object TopicAdviceEngine {
    /**
     * Generates factual, data-driven teacher suggestion ONLY when real exam topic data exists.
     */
    fun buildSuggestion(insights: List<TopicInsight>): String? {
        val weakest = insights.minByOrNull { it.masteryPercent } ?: return null
        if (weakest.masteryPercent >= 75) return null
        return "${weakest.subject} - ${weakest.topic} konusunda başarı oranı %${weakest.masteryPercent} (${weakest.errorCount} yanlış/boş). Bir sonraki derste bu konuya ek tekrar ayrılması önerilir."
    }
}
