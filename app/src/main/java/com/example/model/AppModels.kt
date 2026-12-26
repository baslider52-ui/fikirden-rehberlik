package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class UserRole(val label: String, val shortLabel: String, val description: String) {
    STUDENT("Öğrenci", "Öğrenci", "Ders, deneme, kaynak ve AI soru analizi takibi"),
    PARENT("Veli", "Veli", "QR ile bağlanıp genel deneme ve gelişim takibi"),
    TEACHER("Öğretmen", "Öğretmen", "Atanan sınıflarda ayrıntılı konu ve ders analizi"),
    COUNSELOR("Rehber Öğretmen", "Rehber", "Sınıf takibi, haftalık program ve birebir rehberlik randevuları"),
    COURSE_MANAGER("Kurs Yöneticisi", "Yönetici", "Sınıf, öğretmen, katılım kodu ve toplu deneme yönetimi");

    companion object {
        fun fromRaw(raw: String?): UserRole =
            entries.firstOrNull { it.name == raw } ?: STUDENT
    }
}

enum class GradeStage(val label: String, val examLabel: String) {
    MIDDLE_SCHOOL("Ortaokul (5-8)", "LGS"),
    HIGH_SCHOOL("Lise (9-12)", "YKS"),
    NONE("Genel", "Genel");

    companion object {
        fun fromRaw(raw: String?): GradeStage =
            entries.firstOrNull { it.name == raw } ?: NONE

        fun fromGrade(grade: Int): GradeStage = when (grade) {
            in 5..8 -> MIDDLE_SCHOOL
            in 9..12 -> HIGH_SCHOOL
            else -> NONE
        }
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val role: String = UserRole.STUDENT.name,
    val gradeLevel: Int = 8,
    val gradeStage: String = GradeStage.MIDDLE_SCHOOL.name,
    val linkCode: String = "",
    val courseId: String = "",
    val classId: String = "",
    val courseName: String = "",
    val className: String = "",
    val branch: String = "",
    val branchName: String = "",
    val parentIds: List<String> = emptyList(),
    val linkedStudentIds: List<String> = emptyList(),
    val suspended: Boolean = false,
    val suspensionReason: String = "",
    val initialGradeLevel: Int = 0,
    val gradeStartDate: String = "",
    val lastPromotedAt: String = "",
    val nextPromotionDate: String = "",
    val lastPromotionPeriod: String = "",
    val graduated: Boolean = false,
    val gradeHistory: List<String> = emptyList(),
    val lastActiveAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedRole: UserRole get() = UserRole.fromRaw(role)
    val parsedStage: GradeStage get() = GradeStage.fromRaw(gradeStage)
    val gradeLabel: String get() = if (graduated) "Mezun" else if (gradeLevel in 5..12) "$gradeLevel. Sınıf" else "—"
}

@Keep
@IgnoreExtraProperties
data class ResourceBook(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val publisher: String = "",
    val subject: String = "",
    val totalTests: Int = 20,
    val completedTests: Int = 0,
    val totalQuestions: Int = 400,
    val solvedQuestions: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val progressFraction: Float
        get() = if (totalQuestions <= 0) 0f else (solvedQuestions.toFloat() / totalQuestions).coerceIn(0f, 1f)
}

@Keep
@IgnoreExtraProperties
data class SubjectResult(
    val subject: String = "",
    val correct: Int = 0,
    val wrong: Int = 0,
    val blank: Int = 0,
    val net: Double = 0.0
)

@Keep
@IgnoreExtraProperties
data class ExamSummary(
    @DocumentId val id: String = "",
    val studentId: String = "",
    val studentName: String = "",
    val publisher: String = "",
    val bookletName: String = "",
    val examDate: String = "",
    val examType: String = "TYT",
    val totalNet: Double = 0.0,
    val totalCorrect: Int = 0,
    val totalWrong: Int = 0,
    val totalBlank: Int = 0,
    val pdfAttachedName: String = "",
    val subjectResults: List<SubjectResult> = emptyList(),
    val classRank: Int = 0,
    val courseRank: Int = 0,
    val classTotal: Int = 0,
    val courseTotal: Int = 0,
    val courseId: String = "",
    val classId: String = "",
    val managerId: String = "",
    val parentIds: List<String> = emptyList(),
    val teacherIds: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StudentSummary(
    @DocumentId val id: String = "",
    val studentId: String = "",
    val displayName: String = "",
    val gradeLevel: Int = 8,
    val gradeStage: String = GradeStage.MIDDLE_SCHOOL.name,
    val averageNet: Double = 0.0,
    val lastExamNet: Double = 0.0,
    val lastExamName: String = "",
    val classRank: Int = 0,
    val courseRank: Int = 0,
    val generalEvaluation: String = "",
    val courseId: String = "",
    val classId: String = "",
    val className: String = "",
    val managerId: String = "",
    val parentIds: List<String> = emptyList(),
    val teacherIds: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PrivateQuestion(
    @DocumentId val id: String = "",
    val userId: String = "",
    val subject: String = "",
    val topic: String = "",
    val studentWrongAnswer: String = "",
    val attachmentNames: List<String> = emptyList(),
    val attachmentCount: Int = 0,
    val correctAnswer: String = "",
    val errorType: String = "",
    val solutionSummary: String = "",
    val explanation: String = "",
    val studyRecommendations: List<String> = emptyList(),
    val demoAnalysis: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class QuizQuestionItem(
    val id: String,
    val subject: String,
    val topic: String,
    val questionText: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String
)

data class GeneratedQuiz(
    val id: String,
    val title: String,
    val subject: String,
    val questions: List<QuizQuestionItem>,
    val demoGenerated: Boolean = false,
    val selectedAnswers: Map<Int, Int> = emptyMap(),
    val submitted: Boolean = false
) {
    val score: Int
        get() = questions.indices.count { selectedAnswers[it] == questions[it].correctIndex }
}

@Keep
@IgnoreExtraProperties
data class Course(
    @DocumentId val id: String = "",
    val name: String = "",
    val managerId: String = "",
    val joinCode: String = "",
    val branches: List<String> = emptyList(),
    val disabled: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CourseClass(
    @DocumentId val id: String = "",
    val courseId: String = "",
    val managerId: String = "",
    val name: String = "",
    val branchName: String = "",
    val gradeLevel: Int = 12,
    val joinCode: String = "",
    val counselorId: String = "",
    val counselorName: String = "",
    val teacherIds: List<String> = emptyList(),
    val teacherSubjects: Map<String, String> = emptyMap(),
    val studentIds: List<String> = emptyList(),
    val studentCount: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BulkExam(
    @DocumentId val id: String = "",
    val courseId: String = "",
    val classId: String = "",
    val managerId: String = "",
    val teacherIds: List<String> = emptyList(),
    val publisher: String = "",
    val bookletName: String = "",
    val examDate: String = "",
    val examType: String = "TYT",
    val resultsCount: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class TopicInsight(
    val subject: String,
    val topic: String,
    val masteryPercent: Int,
    val errorCount: Int,
    val dominantErrorType: String
)

data class TeacherPerson(
    val id: String,
    val name: String,
    val branch: String
)

data class RankedStudent(
    val studentId: String,
    val name: String,
    val className: String,
    val averageNet: Double,
    val lastNet: Double,
    val classRank: Int,
    val courseRank: Int
)

data class ChatMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val attachmentNames: List<String> = emptyList(),
    val attachmentUris: List<String> = emptyList(),
    val attachmentIsPdf: List<Boolean> = emptyList(),
    val subject: String = "",
    val isStreaming: Boolean = false,
    val isError: Boolean = false,
    val timestampLabel: String = ""
)

@Keep
@IgnoreExtraProperties
data class ChatThread(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val preview: String = "",
    val messageCount: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatMessageDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val sender: String = "user",
    val text: String = "",
    val attachmentNames: List<String> = emptyList(),
    val hasError: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppNotification(
    @DocumentId val id: String = "",
    val recipientId: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val title: String = "",
    val body: String = "",
    val type: String = "GENERAL",
    val read: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CourseTeacher(
    @DocumentId val id: String = "",
    val teacherId: String = "",
    val displayName: String = "",
    val branch: String = "",
    val courseId: String = "",
    val managerId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class GlobalAppConfig(
    @DocumentId val id: String = "global",
    val maintenanceMode: Boolean = false,
    val maintenanceMessage: String = "Uygulamamız şu anda bakım molasında. Kısa süre içinde tekrar hizmetinizdeyiz.",
    val emergencyShutdown: Boolean = false,
    val aiEnabled: Boolean = true,
    val coursePanelEnabled: Boolean = true,
    val homeworkEnabled: Boolean = true,
    val counselingEnabled: Boolean = true,
    val timetableEnabled: Boolean = true,
    val studySessionsEnabled: Boolean = true,
    val supportEnabled: Boolean = true,
    val promotionIntervalMonths: Int = 12,
    val globalAnnouncement: String = "",
    val disabledCourseIds: List<String> = emptyList(),
    val minSupportedVersion: String = "",
    val mandatoryUpdateMessage: String = "",
    val lastNotifiedReleaseTag: String = "",
    val updatedBy: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

enum class AttendanceStatus(val label: String) {
    PRESENT("Var"),
    ABSENT("Yok"),
    LATE("Geç"),
    EXCUSED("İzinli");

    companion object {
        fun fromRaw(raw: String?): AttendanceStatus =
            entries.firstOrNull { it.name == raw } ?: PRESENT
    }
}

@Keep
@IgnoreExtraProperties
data class HomeworkItem(
    @DocumentId val id: String = "",
    val courseId: String = "",
    val classId: String = "",
    val className: String = "",
    val managerId: String = "",
    val teacherId: String = "",
    val teacherName: String = "",
    val subject: String = "",
    val title: String = "",
    val description: String = "",
    val dueDate: String = "",
    val studentIds: List<String> = emptyList(),
    val completedStudentIds: List<String> = emptyList(),
    val parentIds: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AttendanceRecord(
    @DocumentId val id: String = "",
    val courseId: String = "",
    val classId: String = "",
    val className: String = "",
    val managerId: String = "",
    val teacherId: String = "",
    val teacherName: String = "",
    val studentId: String = "",
    val studentName: String = "",
    val parentIds: List<String> = emptyList(),
    val date: String = "",
    val status: String = AttendanceStatus.PRESENT.name,
    val note: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedStatus: AttendanceStatus get() = AttendanceStatus.fromRaw(status)
}

@Keep
@IgnoreExtraProperties
data class AnnouncementItem(
    @DocumentId val id: String = "",
    val courseId: String = "",
    val classId: String = "",
    val className: String = "",
    val managerId: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val title: String = "",
    val body: String = "",
    val studentIds: List<String> = emptyList(),
    val parentIds: List<String> = emptyList(),
    val teacherIds: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ScheduledExam(
    @DocumentId val id: String = "",
    val courseId: String = "",
    val classId: String = "",
    val className: String = "",
    val managerId: String = "",
    val creatorId: String = "",
    val publisher: String = "",
    val bookletName: String = "",
    val examType: String = "TYT",
    val examDate: String = "",
    val examTime: String = "10:00",
    val studentIds: List<String> = emptyList(),
    val parentIds: List<String> = emptyList(),
    val teacherIds: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class PlatformStats(
    val totalUsers: Int = 0,
    val studentCount: Int = 0,
    val parentCount: Int = 0,
    val teacherCount: Int = 0,
    val counselorCount: Int = 0,
    val managerCount: Int = 0,
    val courseCount: Int = 0,
    val examCount: Int = 0,
    val homeworkCount: Int = 0,
    val announcementCount: Int = 0,
    val openSupportCount: Int = 0,
    val unresolvedErrorCount: Int = 0,
    val pendingAppointmentCount: Int = 0,
    val graduatedStudentCount: Int = 0,
    val suspendedUserCount: Int = 0
)

object AdminConfig {
    const val DEVELOPER_ADMIN_EMAIL = "mehmetilkerbas@gmail.com"
    const val DEVELOPER_ADMIN_NAME = "Geliştirici"

    fun isDeveloperAdmin(email: String?): Boolean =
        email?.trim()?.equals(DEVELOPER_ADMIN_EMAIL, ignoreCase = true) == true
}

sealed interface UiState<out T> {
    data object Idle : UiState<Nothing>
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
