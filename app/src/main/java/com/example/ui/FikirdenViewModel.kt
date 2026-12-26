package com.example.ui

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AiRepository
import com.example.data.Curriculum
import com.example.data.EcosystemRepository
import com.example.data.FikirdenExtensionsRepository
import com.example.data.FikirdenRepository
import com.example.data.FirebaseAiRepository
import com.example.data.QuestionAttachment
import com.example.model.AdminConfig
import com.example.model.AnnouncementItem
import com.example.model.AppNotification
import com.example.model.AppointmentItem
import com.example.model.AppointmentStatus
import com.example.model.AttendanceRecord
import com.example.model.AttendanceStatus
import com.example.model.AuditLogEntry
import com.example.model.BulkExam
import com.example.model.ChatMessage
import com.example.model.ChatThread
import com.example.model.CounselingRecord
import com.example.model.CounselorAvailability
import com.example.model.Course
import com.example.model.CourseClass
import com.example.model.CourseTeacher
import com.example.model.ExamSummary
import com.example.model.GeneratedQuiz
import com.example.model.GlobalAppConfig
import com.example.model.GradePromotionEngine
import com.example.model.GradeStage
import com.example.model.HomeworkItem
import com.example.model.PlatformStats
import com.example.model.PrivateQuestion
import com.example.model.PromotionCandidate
import com.example.model.RankedStudent
import com.example.model.ResourceBook
import com.example.model.ScheduledExam
import com.example.model.StudentSummary
import com.example.model.StudySessionItem
import com.example.model.SubjectResult
import com.example.model.SupportMessage
import com.example.model.SupportPriority
import com.example.model.SupportStatus
import com.example.model.SupportTicket
import com.example.model.SystemErrorLog
import com.example.model.TeacherPerson
import com.example.model.TimetableEntry
import com.example.model.TopicInsight
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.model.UserRole
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.math.roundToInt

data class FikirdenUiState(
    val needsOnboarding: Boolean = false,
    val profile: UserProfile? = null,
    val isLoading: Boolean = false,
    val snackMessage: String? = null,
    val errorMessage: String? = null,

    // Notifications (all roles, real-time)
    val notifications: List<AppNotification> = emptyList(),
    val latestIncomingNotification: AppNotification? = null,

    // Student data
    val books: List<ResourceBook> = emptyList(),
    val exams: List<ExamSummary> = emptyList(),
    val privateQuestions: List<PrivateQuestion> = emptyList(),
    val rankings: List<RankedStudent> = emptyList(),

    // AI Question Analysis, Conversational Chat History & Quiz
    val aiAnalysisState: UiState<PrivateQuestion> = UiState.Idle,
    val chatThreads: List<ChatThread> = emptyList(),
    val activeThreadId: String? = null,
    val chatMessages: List<ChatMessage> = emptyList(),
    val isChatSending: Boolean = false,
    val quizState: UiState<GeneratedQuiz> = UiState.Idle,
    val activeQuiz: GeneratedQuiz? = null,

    // Parent data (strictly NO privateQuestions / AI data!)
    val linkedStudents: List<StudentSummary> = emptyList(),
    val selectedChildId: String? = null,
    val childExams: Map<String, List<ExamSummary>> = emptyMap(),

    // Teacher data (assigned classes & topic insights, NO private question files)
    val assignedStudents: List<StudentSummary> = emptyList(),
    val selectedTeacherStudentId: String? = null,
    val topicInsights: List<TopicInsight> = emptyList(),

    // Course Manager data
    val managedCourse: Course? = null,
    val courseClasses: List<CourseClass> = emptyList(),
    val courseTeachers: List<CourseTeacher> = emptyList(),
    val teachers: List<TeacherPerson> = emptyList(),
    val bulkExams: List<BulkExam> = emptyList(),

    // Global App Config & Developer Admin Control
    val globalConfig: GlobalAppConfig = GlobalAppConfig(),
    val isDeveloperAdmin: Boolean = false,
    val isAdminLoading: Boolean = false,
    val platformStats: PlatformStats = PlatformStats(),
    val adminUsers: List<UserProfile> = emptyList(),

    // Eyotek-style Course & School Modules
    val homeworks: List<HomeworkItem> = emptyList(),
    val attendanceRecords: List<AttendanceRecord> = emptyList(),
    val announcements: List<AnnouncementItem> = emptyList(),
    val scheduledExams: List<ScheduledExam> = emptyList(),

    // Ecosystem: Governance, Counselor, Timetable, Etüt & Support
    val adminCourses: List<Course> = emptyList(),
    val auditLogs: List<AuditLogEntry> = emptyList(),
    val systemErrors: List<SystemErrorLog> = emptyList(),
    val promotionCandidates: List<PromotionCandidate> = emptyList(),
    val isPromotionRunning: Boolean = false,
    val counselorAvailabilities: List<CounselorAvailability> = emptyList(),
    val appointments: List<AppointmentItem> = emptyList(),
    val counselingRecords: List<CounselingRecord> = emptyList(),
    val timetables: List<TimetableEntry> = emptyList(),
    val studySessions: List<StudySessionItem> = emptyList(),
    val supportTickets: List<SupportTicket> = emptyList(),
    val activeSupportTicketId: String? = null,
    val supportMessages: List<SupportMessage> = emptyList()
) {
    val activeRole: UserRole get() = profile?.parsedRole ?: UserRole.STUDENT
    val activeGradeLevel: Int get() = profile?.gradeLevel?.takeIf { it in 5..12 } ?: 12
    val activeStage: GradeStage get() = GradeStage.fromGrade(activeGradeLevel)
    val unreadNotificationCount: Int get() = notifications.count { !it.read }
    val unreadSupportCountForAdmin: Int get() = supportTickets.count { it.unreadForAdmin }
    val unreadSupportCountForUser: Int get() = supportTickets.count { it.unreadForUser }
    val selectedChild: StudentSummary? get() = linkedStudents.firstOrNull { it.studentId == selectedChildId } ?: linkedStudents.firstOrNull()
    val selectedTeacherStudent: StudentSummary? get() = assignedStudents.firstOrNull { it.studentId == selectedTeacherStudentId } ?: assignedStudents.firstOrNull()
    val activeSupportTicket: SupportTicket? get() = supportTickets.firstOrNull { it.id == activeSupportTicketId }
}

class FikirdenViewModel(
    private val repository: FikirdenRepository,
    private val extensionsRepository: FikirdenExtensionsRepository? = null,
    private val ecosystemRepository: EcosystemRepository? = null,
    private val aiRepository: AiRepository = FirebaseAiRepository(),
    private val currentUserId: String,
    private val initialEmail: String = "",
    private val initialDisplayName: String = ""
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        FikirdenUiState(
            isLoading = true,
            isDeveloperAdmin = AdminConfig.isDeveloperAdmin(initialEmail)
        )
    )
    val uiState: StateFlow<FikirdenUiState> = _uiState.asStateFlow()

    private var profileJob: Job? = null
    private var notificationsJob: Job? = null
    private var booksJob: Job? = null
    private var examsJob: Job? = null
    private var questionsJob: Job? = null
    private var chatThreadsJob: Job? = null
    private var chatMessagesJob: Job? = null
    private var ownSummaryJob: Job? = null
    private var courseRankingsJob: Job? = null
    private var linkedJob: Job? = null
    private var teacherJob: Job? = null
    private var teacherExamsJob: Job? = null
    private var courseJob: Job? = null
    private var courseTeachersJob: Job? = null
    private var managerStudentsJob: Job? = null
    private var classesJob: Job? = null
    private var bulkExamsJob: Job? = null
    private var globalConfigJob: Job? = null
    private var homeworksJob: Job? = null
    private var attendanceJob: Job? = null
    private var announcementsJob: Job? = null
    private var scheduledExamsJob: Job? = null
    private var auditLogsJob: Job? = null
    private var systemErrorsJob: Job? = null
    private var supportTicketsJob: Job? = null
    private var supportMessagesJob: Job? = null
    private var availabilityJob: Job? = null
    private var appointmentsJob: Job? = null
    private var counselingRecordsJob: Job? = null
    private var timetableJob: Job? = null
    private var studySessionsJob: Job? = null
    private var studentClassJob: Job? = null
    private var lastObservedRole: UserRole? = null
    private var lastObservedCourseId: String? = null
    private var lastObservedStudentCourseId: String? = null
    private var lastSharingSignature: String? = null
    private var ownStudentSummary: StudentSummary? = null
    private var cachedTeacherExams: List<ExamSummary> = emptyList()
    private var cachedCourseRankingStudents: List<StudentSummary> = emptyList()
    private var notificationsPrimed: Boolean = false
    private val seenNotificationIds = mutableSetOf<String>()
    private var devAutoProvisioned: Boolean = false

    init {
        startAuthenticatedObservers()
    }

    private fun startAuthenticatedObservers() {
        if (currentUserId.isBlank()) return

        profileJob?.cancel()
        profileJob = viewModelScope.launch {
            repository.observeUserProfile(currentUserId)
                .catch { error -> handleStreamFailure("Profil yüklenemedi", error) }
                .collect { profile ->
                    if (profile == null) {
                        if (AdminConfig.isDeveloperAdmin(initialEmail)) {
                            autoProvisionDeveloperProfile()
                        } else {
                            _uiState.update {
                                it.copy(
                                    isLoading = false,
                                    needsOnboarding = true,
                                    profile = null
                                )
                            }
                        }
                    } else {
                        val isDev = AdminConfig.isDeveloperAdmin(profile.email) || AdminConfig.isDeveloperAdmin(initialEmail)
                        val normalizedProfile = if (isDev && profile.displayName != AdminConfig.DEVELOPER_ADMIN_NAME) {
                            syncDeveloperDisplayName(profile)
                            profile.copy(displayName = AdminConfig.DEVELOPER_ADMIN_NAME)
                        } else {
                            profile
                        }
                        val roleChanged = lastObservedRole != normalizedProfile.parsedRole
                        lastObservedRole = normalizedProfile.parsedRole
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                needsOnboarding = false,
                                isDeveloperAdmin = it.isDeveloperAdmin || isDev,
                                profile = normalizedProfile
                            )
                        }
                        if (!isDev) {
                            if (roleChanged) {
                                attachRoleListeners(normalizedProfile)
                            } else if (normalizedProfile.parsedRole == UserRole.STUDENT && normalizedProfile.courseId != lastObservedStudentCourseId) {
                                attachStudentCourseRankingsListener(normalizedProfile.courseId)
                            }
                        }
                    }
                }
        }

        notificationsJob?.cancel()
        notificationsJob = viewModelScope.launch {
            repository.observeNotifications(currentUserId)
                .catch { /* Non-fatal if notifications listener fails briefly */ }
                .collect { items ->
                    var newlyArrived: AppNotification? = null
                    if (!notificationsPrimed) {
                        notificationsPrimed = true
                        items.forEach { seenNotificationIds.add(it.id) }
                    } else {
                        val fresh = items.firstOrNull { !it.read && it.id !in seenNotificationIds }
                        items.forEach { seenNotificationIds.add(it.id) }
                        if (fresh != null) {
                            newlyArrived = fresh
                        }
                    }
                    _uiState.update {
                        it.copy(
                            notifications = items,
                            latestIncomingNotification = newlyArrived ?: it.latestIncomingNotification
                        )
                    }
                }
        }

        val extRepo = extensionsRepository
        if (extRepo != null) {
            globalConfigJob?.cancel()
            globalConfigJob = viewModelScope.launch {
                extRepo.observeGlobalConfig().collect { cfg ->
                    _uiState.update {
                        it.copy(
                            globalConfig = cfg,
                            isDeveloperAdmin = it.isDeveloperAdmin || AdminConfig.isDeveloperAdmin(it.profile?.email)
                        )
                    }
                }
            }
        }

        val ecoRepo = ecosystemRepository
        if (ecoRepo != null) {
            val isDev = AdminConfig.isDeveloperAdmin(initialEmail)
            supportTicketsJob?.cancel()
            supportTicketsJob = viewModelScope.launch {
                ecoRepo.observeSupportTickets(currentUserId, isDev).collect { tickets ->
                    _uiState.update { it.copy(supportTickets = tickets) }
                }
            }
            if (isDev) {
                auditLogsJob?.cancel()
                auditLogsJob = viewModelScope.launch {
                    ecoRepo.observeAuditLogs().collect { logs ->
                        _uiState.update { it.copy(auditLogs = logs) }
                    }
                }
                systemErrorsJob?.cancel()
                systemErrorsJob = viewModelScope.launch {
                    ecoRepo.observeSystemErrors().collect { errs ->
                        _uiState.update { it.copy(systemErrors = errs) }
                    }
                }
                refreshAdminData()
            }
        }
    }

    private fun autoProvisionDeveloperProfile() {
        val fallback = UserProfile(
            userId = currentUserId,
            displayName = AdminConfig.DEVELOPER_ADMIN_NAME,
            email = initialEmail.trim().ifBlank { AdminConfig.DEVELOPER_ADMIN_EMAIL },
            role = UserRole.COURSE_MANAGER.name,
            gradeLevel = 0,
            gradeStage = GradeStage.NONE.name
        )
        if (!devAutoProvisioned) {
            devAutoProvisioned = true
            viewModelScope.launch {
                val res = repository.upsertUserProfile(
                    displayName = AdminConfig.DEVELOPER_ADMIN_NAME,
                    email = fallback.email,
                    role = UserRole.COURSE_MANAGER,
                    gradeLevel = 0
                )
                val resolved = res.getOrDefault(fallback).let { p ->
                    if (p.displayName == AdminConfig.DEVELOPER_ADMIN_NAME) p
                    else p.copy(displayName = AdminConfig.DEVELOPER_ADMIN_NAME)
                }
                val roleChanged = lastObservedRole != resolved.parsedRole
                lastObservedRole = resolved.parsedRole
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        needsOnboarding = false,
                        isDeveloperAdmin = true,
                        profile = resolved
                    )
                }
                refreshAdminData()
            }
        }
    }

    private fun syncDeveloperDisplayName(existing: UserProfile) {
        if (devAutoProvisioned) return
        devAutoProvisioned = true
        viewModelScope.launch {
            repository.upsertUserProfile(
                displayName = AdminConfig.DEVELOPER_ADMIN_NAME,
                email = existing.email.ifBlank { initialEmail },
                role = existing.parsedRole,
                gradeLevel = existing.gradeLevel,
                branch = existing.branch
            )
        }
    }

    private fun attachRoleListeners(profile: UserProfile) {
        booksJob?.cancel()
        examsJob?.cancel()
        questionsJob?.cancel()
        chatThreadsJob?.cancel()
        chatMessagesJob?.cancel()
        ownSummaryJob?.cancel()
        courseRankingsJob?.cancel()
        linkedJob?.cancel()
        teacherJob?.cancel()
        teacherExamsJob?.cancel()
        courseJob?.cancel()
        courseTeachersJob?.cancel()
        managerStudentsJob?.cancel()
        classesJob?.cancel()
        bulkExamsJob?.cancel()
        homeworksJob?.cancel()
        attendanceJob?.cancel()
        announcementsJob?.cancel()
        scheduledExamsJob?.cancel()
        availabilityJob?.cancel()
        appointmentsJob?.cancel()
        counselingRecordsJob?.cancel()
        timetableJob?.cancel()
        studySessionsJob?.cancel()
        studentClassJob?.cancel()
        lastObservedCourseId = null
        lastObservedStudentCourseId = null
        lastSharingSignature = null
        ownStudentSummary = null
        cachedTeacherExams = emptyList()
        cachedCourseRankingStudents = emptyList()

        val extRepo = extensionsRepository
        if (extRepo != null) {
            val role = profile.parsedRole
            homeworksJob = viewModelScope.launch {
                extRepo.observeHomeworks(currentUserId, role).collect { list ->
                    _uiState.update { it.copy(homeworks = list) }
                }
            }
            attendanceJob = viewModelScope.launch {
                extRepo.observeAttendance(currentUserId, role).collect { list ->
                    _uiState.update { it.copy(attendanceRecords = list) }
                }
            }
            announcementsJob = viewModelScope.launch {
                extRepo.observeAnnouncements(currentUserId, role).collect { list ->
                    _uiState.update { it.copy(announcements = list) }
                }
            }
            scheduledExamsJob = viewModelScope.launch {
                extRepo.observeScheduledExams(currentUserId, role).collect { list ->
                    _uiState.update { it.copy(scheduledExams = list) }
                }
            }
        }

        val ecoRepo = ecosystemRepository
        if (ecoRepo != null) {
            val role = profile.parsedRole
            appointmentsJob = viewModelScope.launch {
                ecoRepo.observeAppointments(currentUserId, role).collect { items ->
                    _uiState.update { it.copy(appointments = items) }
                }
            }
            timetableJob = viewModelScope.launch {
                ecoRepo.observeTimetable(currentUserId, role).collect { items ->
                    _uiState.update { it.copy(timetables = items) }
                }
            }
            studySessionsJob = viewModelScope.launch {
                ecoRepo.observeStudySessions(currentUserId, role).collect { items ->
                    _uiState.update { it.copy(studySessions = items) }
                }
            }
            if (profile.courseId.isNotBlank() && (role == UserRole.STUDENT || role == UserRole.COUNSELOR || role == UserRole.COURSE_MANAGER)) {
                availabilityJob = viewModelScope.launch {
                    ecoRepo.observeAvailabilityForCourse(profile.courseId).collect { avails ->
                        _uiState.update { it.copy(counselorAvailabilities = avails) }
                    }
                }
            }
            if (role == UserRole.STUDENT && profile.courseId.isNotBlank()) {
                studentClassJob = viewModelScope.launch {
                    ecoRepo.observeCourseClassesForStudent(profile.courseId, currentUserId).collect { classes ->
                        _uiState.update { it.copy(courseClasses = classes) }
                    }
                }
            }
        }

        when (profile.parsedRole) {
            UserRole.STUDENT -> {
                booksJob = viewModelScope.launch {
                    repository.observeResourceBooks(currentUserId)
                        .catch { handleStreamFailure("Kaynaklar yüklenemedi", it) }
                        .collect { books -> _uiState.update { it.copy(books = books) } }
                }
                examsJob = viewModelScope.launch {
                    repository.observeStudentExams(currentUserId)
                        .catch { handleStreamFailure("Denemeler yüklenemedi", it) }
                        .collect { exams -> _uiState.update { it.copy(exams = sortExamsChronologically(exams)) } }
                }
                questionsJob = viewModelScope.launch {
                    repository.observePrivateQuestions(currentUserId)
                        .catch { handleStreamFailure("Sorular yüklenemedi", it) }
                        .collect { qs -> _uiState.update { it.copy(privateQuestions = qs) } }
                }
                chatThreadsJob = viewModelScope.launch {
                    repository.observeChatThreads(currentUserId)
                        .catch { /* Non-fatal if history empty or offline */ }
                        .collect { threads -> _uiState.update { it.copy(chatThreads = threads) } }
                }
                ownSummaryJob = viewModelScope.launch {
                    repository.observeOwnStudentSummary(currentUserId)
                        .catch { /* Non-fatal if summary not created yet */ }
                        .collect { summary ->
                            ownStudentSummary = summary
                            if (summary != null) {
                                val sig = listOf(
                                    summary.parentIds.sorted().joinToString(","),
                                    summary.teacherIds.sorted().joinToString(","),
                                    summary.courseId,
                                    summary.classId,
                                    summary.managerId
                                ).joinToString("|")
                                if (sig != lastSharingSignature) {
                                    lastSharingSignature = sig
                                    launch { repository.syncStudentSharingLinksToExams(summary) }
                                }
                                if (summary.courseId != lastObservedStudentCourseId) {
                                    attachStudentCourseRankingsListener(summary.courseId)
                                }
                            }
                            if (cachedCourseRankingStudents.isEmpty()) {
                                val ownRanking = if (summary != null && (summary.classRank > 0 || summary.courseRank > 0)) {
                                    listOf(
                                        RankedStudent(
                                            studentId = summary.studentId,
                                            name = summary.displayName,
                                            className = summary.className.ifBlank { _uiState.value.profile?.className.orEmpty() },
                                            averageNet = summary.averageNet,
                                            lastNet = summary.lastExamNet,
                                            classRank = summary.classRank,
                                            courseRank = summary.courseRank
                                        )
                                    )
                                } else {
                                    emptyList()
                                }
                                _uiState.update { it.copy(rankings = ownRanking) }
                            }
                        }
                }
                if (profile.courseId.isNotBlank()) {
                    attachStudentCourseRankingsListener(profile.courseId)
                }
            }
            UserRole.PARENT -> {
                linkedJob = viewModelScope.launch {
                    repository.observeLinkedStudentsForParent(currentUserId)
                        .catch { handleStreamFailure("Bağlı öğrenciler yüklenemedi", it) }
                        .collect { students ->
                            _uiState.update { s ->
                                s.copy(
                                    linkedStudents = students,
                                    selectedChildId = s.selectedChildId?.takeIf { id -> students.any { it.studentId == id } }
                                        ?: students.firstOrNull()?.studentId
                                )
                            }
                            if (students.isNotEmpty()) observeChildExams()
                        }
                }
            }
            UserRole.TEACHER -> {
                teacherJob = viewModelScope.launch {
                    repository.observeAssignedStudentsForTeacher(currentUserId)
                        .catch { handleStreamFailure("Öğrenci listesi yüklenemedi", it) }
                        .collect { students ->
                            val nextSelected = _uiState.value.selectedTeacherStudentId
                                ?.takeIf { id -> students.any { it.studentId == id } }
                                ?: students.firstOrNull()?.studentId
                            _uiState.update { s ->
                                s.copy(
                                    assignedStudents = students,
                                    selectedTeacherStudentId = nextSelected,
                                    topicInsights = computeTopicInsights(nextSelected, cachedTeacherExams)
                                )
                            }
                        }
                }
                teacherExamsJob = viewModelScope.launch {
                    repository.observeExamsForTeacher(currentUserId)
                        .catch { handleStreamFailure("Öğrenci deneme analizleri yüklenemedi", it) }
                        .collect { exams ->
                            cachedTeacherExams = exams
                            _uiState.update { s ->
                                s.copy(
                                    topicInsights = computeTopicInsights(
                                        s.selectedTeacherStudent?.studentId,
                                        cachedTeacherExams
                                    )
                                )
                            }
                        }
                }
            }
            UserRole.COUNSELOR -> {
                val eco = ecosystemRepository
                if (eco != null) {
                    counselingRecordsJob = viewModelScope.launch {
                        eco.observeCounselingRecords(currentUserId).collect { recs ->
                            _uiState.update { it.copy(counselingRecords = recs) }
                        }
                    }
                    if (profile.courseId.isNotBlank()) {
                        classesJob = viewModelScope.launch {
                            eco.observeCounselorClasses(profile.courseId, currentUserId).collect { clsList ->
                                _uiState.update { it.copy(courseClasses = clsList) }
                            }
                        }
                        teacherJob = viewModelScope.launch {
                            eco.observeCounselorStudents(profile.courseId).collect { students ->
                                _uiState.update { it.copy(assignedStudents = students) }
                            }
                        }
                    }
                }
            }
            UserRole.COURSE_MANAGER -> {
                courseJob = viewModelScope.launch {
                    repository.observeManagedCourses(currentUserId)
                        .catch { handleStreamFailure("Kurs bilgileri yüklenemedi", it) }
                        .collect { courses ->
                            val active = courses.firstOrNull()
                            _uiState.update { it.copy(managedCourse = active) }
                            if (active != null && active.id != lastObservedCourseId) {
                                lastObservedCourseId = active.id
                                launch { repository.ensureTeacherJoinCode(active) }
                                observeCourseDetails(active.id)
                                val eco = ecosystemRepository
                                if (eco != null) {
                                    availabilityJob?.cancel()
                                    availabilityJob = viewModelScope.launch {
                                        eco.observeAvailabilityForCourse(active.id).collect { avails ->
                                            _uiState.update { it.copy(counselorAvailabilities = avails) }
                                        }
                                    }
                                }
                            }
                        }
                }
                managerStudentsJob = viewModelScope.launch {
                    repository.observeStudentsForManager(currentUserId)
                        .catch { handleStreamFailure("Kurs öğrencileri yüklenemedi", it) }
                        .collect { students ->
                            _uiState.update { s ->
                                s.copy(
                                    assignedStudents = students,
                                    rankings = computeManagerRankings(students, s.courseClasses)
                                )
                            }
                        }
                }
            }
        }
    }

    private fun computeTopicInsights(studentId: String?, allExams: List<ExamSummary>): List<TopicInsight> {
        if (studentId.isNullOrBlank()) return emptyList()
        val studentSubjects = allExams
            .filter { it.studentId == studentId }
            .flatMap { it.subjectResults }
        if (studentSubjects.isEmpty()) return emptyList()

        return studentSubjects
            .groupBy { it.subject.ifBlank { "Genel" } }
            .map { (subject, rows) ->
                val totalCorrect = rows.sumOf { it.correct }
                val totalWrong = rows.sumOf { it.wrong }
                val totalBlank = rows.sumOf { it.blank }
                val totalQuestions = totalCorrect + totalWrong + totalBlank
                val mastery = if (totalQuestions > 0) {
                    ((totalCorrect.toDouble() / totalQuestions.toDouble()) * 100.0).roundToInt().coerceIn(0, 100)
                } else {
                    0
                }
                val dominant = when {
                    totalWrong == 0 && totalBlank == 0 -> "Hatasız"
                    totalWrong >= totalBlank * 2 -> "Bilgi / İşlem Hatası"
                    totalBlank > totalWrong -> "Zaman / Boş Bırakma"
                    else -> "Karma Eksik"
                }
                TopicInsight(
                    subject = subject,
                    topic = "${rows.size} deneme özeti",
                    errorCount = totalWrong + totalBlank,
                    dominantErrorType = dominant,
                    masteryPercent = mastery
                )
            }
            .sortedBy { it.masteryPercent }
    }

    private fun computeManagerRankings(
        students: List<StudentSummary>,
        classes: List<CourseClass>
    ): List<RankedStudent> {
        if (students.isEmpty()) return emptyList()
        val classNames = classes.associate { it.id to it.name }
        val classRanks = students.groupBy { it.classId }
            .flatMap { (_, list) ->
                list.sortedByDescending { it.averageNet }
                    .mapIndexed { idx, s -> s.studentId to (idx + 1) }
            }.toMap()
        return students
            .sortedByDescending { it.averageNet }
            .mapIndexed { idx, s ->
                RankedStudent(
                    studentId = s.studentId,
                    name = s.displayName,
                    className = classNames[s.classId].orEmpty()
                        .ifBlank { s.className }
                        .ifBlank { "${s.gradeLevel}. Sınıf" },
                    averageNet = s.averageNet,
                    lastNet = s.lastExamNet,
                    classRank = classRanks[s.studentId] ?: (idx + 1),
                    courseRank = idx + 1
                )
            }
    }

    private fun attachStudentCourseRankingsListener(courseId: String) {
        lastObservedStudentCourseId = courseId
        courseRankingsJob?.cancel()
        if (courseId.isBlank()) {
            cachedCourseRankingStudents = emptyList()
            _uiState.update { it.copy(rankings = emptyList()) }
            return
        }
        courseRankingsJob = viewModelScope.launch {
            repository.observeCourseRankings(courseId)
                .catch { /* Keep fallback ranking silently if unavailable */ }
                .collect { students ->
                    cachedCourseRankingStudents = students
                    val ranked = computeManagerRankings(students, emptyList())
                    _uiState.update { it.copy(rankings = ranked) }
                }
        }
    }

    private fun sortExamsChronologically(exams: List<ExamSummary>): List<ExamSummary> {
        val formatter = SimpleDateFormat("dd.MM.yyyy", Locale.forLanguageTag("tr-TR"))
        return exams.sortedWith(
            compareBy<ExamSummary>(
                { runCatching { formatter.parse(it.examDate)?.time }.getOrNull() ?: Long.MAX_VALUE },
                { it.createdAt?.seconds ?: 0L },
                { it.id }
            )
        )
    }

    private fun observeCourseDetails(courseId: String) {
        classesJob?.cancel()
        classesJob = viewModelScope.launch {
            repository.observeCourseClasses(courseId, currentUserId)
                .catch { handleStreamFailure("Sınıflar yüklenemedi", it) }
                .collect { classes ->
                    _uiState.update { s ->
                        s.copy(
                            courseClasses = classes,
                            rankings = computeManagerRankings(s.assignedStudents, classes)
                        )
                    }
                }
        }
        courseTeachersJob?.cancel()
        courseTeachersJob = viewModelScope.launch {
            repository.observeCourseTeachers(courseId, currentUserId)
                .catch { /* Non-fatal if roster empty */ }
                .collect { roster ->
                    _uiState.update { s ->
                        s.copy(
                            courseTeachers = roster,
                            teachers = roster.map { t ->
                                TeacherPerson(
                                    id = t.teacherId,
                                    name = t.displayName,
                                    branch = t.branch.ifBlank { "Branş Belirtilmedi" }
                                )
                            }
                        )
                    }
                }
        }
        bulkExamsJob?.cancel()
        bulkExamsJob = viewModelScope.launch {
            repository.observeBulkExams(courseId, currentUserId)
                .catch { handleStreamFailure("Toplu denemeler yüklenemedi", it) }
                .collect { exams -> _uiState.update { it.copy(bulkExams = exams) } }
        }
    }

    private fun observeChildExams() {
        if (examsJob?.isActive == true) return
        examsJob = viewModelScope.launch {
            repository.observeExamsForParent(currentUserId)
                .catch { handleStreamFailure("Öğrenci denemeleri yüklenemedi", it) }
                .collect { exams ->
                    _uiState.update { s ->
                        s.copy(
                            childExams = exams.groupBy { it.studentId }
                                .mapValues { (_, list) -> sortExamsChronologically(list) }
                        )
                    }
                }
        }
    }

    private fun handleStreamFailure(prefix: String, error: Throwable) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        Log.w(TAG, prefix, rootError)
        _uiState.update {
            it.copy(
                isLoading = false,
                errorMessage = "$prefix: ${rootError.message ?: "Bilinmeyen hata"}"
            )
        }
    }

    fun clearMessage() {
        _uiState.update { it.copy(snackMessage = null, errorMessage = null) }
    }

    fun consumeIncomingNotification() {
        _uiState.update { it.copy(latestIncomingNotification = null) }
    }

    fun markNotificationRead(notificationId: String) {
        viewModelScope.launch { repository.markNotificationRead(notificationId) }
    }

    fun markAllNotificationsRead() {
        val unreadIds = _uiState.value.notifications.filter { !it.read }.map { it.id }
        if (unreadIds.isEmpty()) return
        viewModelScope.launch { repository.markAllNotificationsRead(unreadIds) }
    }

    fun completeOnboarding(
        displayName: String,
        role: UserRole,
        gradeLevel: Int,
        optionalCourseCode: String,
        parentLinkCode: String = "",
        teacherBranch: String = "",
        teacherJoinCode: String = ""
    ) {
        val safeName = displayName.trim().ifBlank { initialDisplayName.ifBlank { "Kullanıcı" } }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val result = repository.upsertUserProfile(
                displayName = safeName,
                email = initialEmail,
                role = role,
                gradeLevel = gradeLevel,
                branch = teacherBranch
            )
            result.onSuccess { profile ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        needsOnboarding = false,
                        profile = profile,
                        snackMessage = "Hoş geldiniz, ${profile.displayName}."
                    )
                }
                if (role == UserRole.STUDENT && optionalCourseCode.isNotBlank()) {
                    joinCourse(optionalCourseCode)
                }
                if (role == UserRole.PARENT && parentLinkCode.isNotBlank()) {
                    linkStudentByQrOrCode(parentLinkCode)
                }
                if (role == UserRole.TEACHER && teacherJoinCode.isNotBlank()) {
                    joinCourseAsTeacher(teacherJoinCode, teacherBranch)
                }
            }.onFailure { e ->
                _uiState.update {
                    it.copy(isLoading = false, errorMessage = e.localizedMessage ?: "Profil kaydedilemedi.")
                }
            }
        }
    }

    fun updateGradeLevel(@Suppress("UNUSED_PARAMETER") gradeLevel: Int) {
        // Locked by policy & firestore.rules: grades advance automatically each year or via Developer Admin.
        _uiState.update {
            it.copy(snackMessage = "Sınıf seviyesi yıl sonunda otomatik güncellenir. Hatalı bilgi için Destek Merkezi'nden talep oluşturabilirsiniz.")
        }
    }

    fun joinCourse(code: String) {
        val clean = code.trim().uppercase()
        if (clean.length < 4) {
            _uiState.update { it.copy(errorMessage = "Lütfen geçerli bir kurs katılım kodu girin.") }
            return
        }
        val studentName = _uiState.value.profile?.displayName.orEmpty().ifBlank { "Öğrenci" }
        viewModelScope.launch {
            repository.joinCourseByCode(clean, studentName)
                .onSuccess { info ->
                    _uiState.update { it.copy(snackMessage = "Kursa katılındı: $info") }
                }
                .onFailure { e ->
                    _uiState.update { it.copy(errorMessage = e.localizedMessage ?: "Kursa katılınamadı.") }
                }
        }
    }

    fun joinCourseAsTeacher(code: String, branch: String) {
        val clean = code.trim().uppercase()
        if (clean.length < 4) {
            _uiState.update { it.copy(errorMessage = "Lütfen geçerli bir öğretmen katılım kodu girin.") }
            return
        }
        val teacherName = _uiState.value.profile?.displayName.orEmpty().ifBlank { initialDisplayName.ifBlank { "Öğretmen" } }
        val safeBranch = branch.trim().ifBlank { _uiState.value.profile?.branch.orEmpty() }
        viewModelScope.launch {
            repository.joinCourseAsTeacher(clean, teacherName, safeBranch)
                .onSuccess { courseName ->
                    _uiState.update { it.copy(snackMessage = "$courseName kursuna katıldınız. Yönetici sınıf ataması yaptığında öğrencileriniz burada görünecek.") }
                }
                .onFailure { e ->
                    _uiState.update { it.copy(errorMessage = e.localizedMessage ?: "Kursa katılınamadı.") }
                }
        }
    }

    fun leaveCourse() {
        val profile = _uiState.value.profile ?: return
        if (profile.courseId.isBlank()) return
        viewModelScope.launch {
            repository.leaveCourse(profile)
                .onSuccess {
                    _uiState.update { it.copy(snackMessage = "Kurs bağlantısı kaldırıldı.") }
                }
                .onFailure { e ->
                    _uiState.update { it.copy(errorMessage = e.localizedMessage ?: "Kurs bağlantısı kaldırılamadı.") }
                }
        }
    }

    // --- Books ---
    fun addResourceBook(
        title: String,
        publisher: String,
        subject: String,
        totalTests: Int,
        totalQuestions: Int
    ) {
        if (title.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Lütfen kitap adını girin.") }
            return
        }
        viewModelScope.launch {
            repository.addResourceBook(title, publisher, subject, totalTests, totalQuestions)
                .onSuccess { _uiState.update { it.copy(snackMessage = "Kaynak kitap kaydedildi.") } }
                .onFailure { e -> _uiState.update { it.copy(errorMessage = e.localizedMessage ?: "Kitap eklenemedi.") } }
        }
    }

    fun updateBookProgress(book: ResourceBook, completedTests: Int, solvedQuestions: Int) {
        val safeTests = completedTests.coerceIn(0, book.totalTests)
        val safeQuestions = solvedQuestions.coerceIn(0, book.totalQuestions)
        viewModelScope.launch {
            repository.updateBookProgress(book.id, safeTests, book.totalTests, safeQuestions, book.totalQuestions)
                .onSuccess { _uiState.update { it.copy(snackMessage = "İlerleme güncellendi.") } }
                .onFailure { e -> _uiState.update { it.copy(errorMessage = e.localizedMessage ?: "Güncelleme başarısız.") } }
        }
    }

    // --- Exams ---
    fun addExam(
        publisher: String,
        bookletName: String,
        examDate: String,
        examType: String,
        pdfAttachedName: String,
        subjectResults: List<SubjectResult>
    ) {
        if (publisher.isBlank() || bookletName.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Yayın ve kitapçık adı zorunludur.") }
            return
        }
        val totalC = subjectResults.sumOf { it.correct }
        val totalW = subjectResults.sumOf { it.wrong }
        val totalB = subjectResults.sumOf { it.blank }
        val totalNet = (subjectResults.sumOf { it.net } * 100.0).roundToInt() / 100.0
        val profile = _uiState.value.profile
        val liveSummary = ownStudentSummary
        val exam = ExamSummary(
            id = UUID.randomUUID().toString(),
            studentId = profile?.userId ?: currentUserId,
            studentName = profile?.displayName ?: "Öğrenci",
            publisher = publisher.trim(),
            bookletName = bookletName.trim(),
            examDate = examDate.ifBlank {
                SimpleDateFormat("dd.MM.yyyy", Locale.forLanguageTag("tr-TR")).format(Date())
            },
            examType = examType,
            totalNet = totalNet,
            totalCorrect = totalC,
            totalWrong = totalW,
            totalBlank = totalB,
            pdfAttachedName = pdfAttachedName,
            subjectResults = subjectResults,
            courseId = liveSummary?.courseId?.ifBlank { profile?.courseId.orEmpty() } ?: profile?.courseId.orEmpty(),
            classId = liveSummary?.classId?.ifBlank { profile?.classId.orEmpty() } ?: profile?.classId.orEmpty(),
            managerId = liveSummary?.managerId.orEmpty(),
            parentIds = (profile?.parentIds.orEmpty() + liveSummary?.parentIds.orEmpty()).distinct(),
            teacherIds = liveSummary?.teacherIds.orEmpty().distinct()
        )
        val existingExams = _uiState.value.exams
        viewModelScope.launch {
            repository.addExamSummary(exam)
                .onSuccess {
                    val combined = sortExamsChronologically(existingExams + exam)
                    val latest = combined.lastOrNull() ?: exam
                    val avg = ((combined.map { it.totalNet }.average()) * 100.0).roundToInt() / 100.0
                    repository.syncStudentSummaryStats(
                        lastExamNet = latest.totalNet,
                        lastExamName = "${latest.publisher} · ${latest.bookletName}",
                        averageNet = avg
                    )
                    _uiState.update { it.copy(snackMessage = "Deneme kaydedildi (${Curriculum.formatNet(totalNet)} net).") }
                }
                .onFailure { e ->
                    _uiState.update { it.copy(errorMessage = e.localizedMessage ?: "Deneme kaydedilemedi.") }
                }
        }
    }

    // --- Gemini AI Question Analysis ---
    fun analyzeQuestion(
        context: Context,
        subject: String,
        topic: String,
        wrongAnswer: String,
        attachments: List<QuestionAttachment>
    ) {
        val grade = _uiState.value.activeGradeLevel
        viewModelScope.launch {
            _uiState.update { it.copy(aiAnalysisState = UiState.Loading) }
            val result = aiRepository.analyzeQuestion(
                context = context,
                subject = subject,
                topic = topic,
                gradeLevel = grade,
                studentWrongAnswer = wrongAnswer,
                attachments = attachments
            )
            result.onSuccess { analysis ->
                val saved = PrivateQuestion(
                    id = UUID.randomUUID().toString(),
                    userId = _uiState.value.profile?.userId ?: currentUserId,
                    subject = subject,
                    topic = topic.ifBlank { "Genel" },
                    studentWrongAnswer = wrongAnswer,
                    attachmentNames = attachments.map { it.displayName },
                    attachmentCount = attachments.size,
                    correctAnswer = analysis.correctAnswer,
                    errorType = analysis.errorType,
                    solutionSummary = analysis.solutionSummary,
                    explanation = analysis.explanation,
                    studyRecommendations = analysis.studyRecommendations,
                    demoAnalysis = false
                )
                val saveRes = repository.savePrivateQuestionAnalysis(
                    subject = subject,
                    topic = topic.ifBlank { "Genel" },
                    wrongAnswer = wrongAnswer,
                    attachmentNames = attachments.map { it.displayName },
                    analysis = analysis
                )
                saveRes.onSuccess {
                    _uiState.update { s ->
                        s.copy(
                            aiAnalysisState = UiState.Success(saved),
                            snackMessage = "Soru analizi tamamlandı."
                        )
                    }
                }.onFailure { err ->
                    _uiState.update { s ->
                        s.copy(
                            aiAnalysisState = UiState.Success(saved),
                            errorMessage = "Analiz hazırlandı ancak geçmişe kaydedilemedi: ${err.localizedMessage ?: "Bilinmeyen hata"}"
                        )
                    }
                }
            }.onFailure { e ->
                _uiState.update {
                    it.copy(
                        aiAnalysisState = UiState.Error(
                            e.localizedMessage ?: "Soru analizi sırasında bir hata oluştu."
                        )
                    )
                }
            }
        }
    }

    // --- Conversational AI Tutor Chat ---
    private fun nowTimeLabel(): String =
        SimpleDateFormat("HH:mm", Locale.forLanguageTag("tr-TR")).format(Date())

    fun sendChatMessage(
        context: Context,
        subject: String,
        text: String,
        attachments: List<QuestionAttachment>
    ) {
        if (!_uiState.value.globalConfig.aiEnabled && !_uiState.value.isDeveloperAdmin) {
            _uiState.update { it.copy(errorMessage = "AI Koç şu anda geliştirici tarafından geçici olarak durduruldu.") }
            return
        }
        val cleanText = text.trim()
        if (cleanText.isEmpty() && attachments.isEmpty()) return
        if (_uiState.value.isChatSending) return

        val time = nowTimeLabel()
        val historySnapshot = _uiState.value.chatMessages
        val grade = _uiState.value.activeGradeLevel
        val existingThreadId = _uiState.value.activeThreadId
        val attNames = attachments.map { it.displayName }

        val displayUserText = cleanText.ifBlank { "Bu soruyu analiz edip adım adım çözer misin?" }
        val userMsg = ChatMessage(
            id = UUID.randomUUID().toString(),
            isUser = true,
            text = displayUserText,
            attachmentNames = attNames,
            attachmentUris = attachments.map { it.uri.toString() },
            attachmentIsPdf = attachments.map { it.isPdf },
            subject = "",
            timestampLabel = time
        )
        val assistantMsgId = UUID.randomUUID().toString()
        val streamingPlaceholder = ChatMessage(
            id = assistantMsgId,
            isUser = false,
            text = "",
            subject = "",
            isStreaming = true,
            timestampLabel = time
        )

        _uiState.update { s ->
            s.copy(
                chatMessages = s.chatMessages + userMsg + streamingPlaceholder,
                isChatSending = true
            )
        }

        viewModelScope.launch {
            // Ensure a persistent chat thread exists before saving turns
            val threadId = existingThreadId ?: run {
                val title = displayUserText.replace("\n", " ").trim().take(48).ifBlank {
                    attNames.firstOrNull()?.take(48) ?: "Yeni Sohbet"
                }
                repository.createChatThread(title = title, preview = displayUserText).getOrNull()
                    ?.also { newId -> _uiState.update { it.copy(activeThreadId = newId) } }
            }
            if (threadId != null) {
                repository.appendChatMessage(
                    threadId = threadId,
                    sender = "user",
                    text = displayUserText,
                    attachmentNames = attNames,
                    hasError = false,
                    nextMessageCount = historySnapshot.size + 1
                )
            }

            val result = aiRepository.chatWithTutor(
                context = context,
                subject = subject,
                gradeLevel = grade,
                history = historySnapshot,
                userMessage = cleanText,
                attachments = attachments,
                onDelta = { partial ->
                    _uiState.update { s ->
                        s.copy(
                            chatMessages = s.chatMessages.map { msg ->
                                if (msg.id == assistantMsgId) {
                                    msg.copy(text = partial, isStreaming = true)
                                } else msg
                            }
                        )
                    }
                }
            )

            result.onSuccess { reply ->
                _uiState.update { s ->
                    s.copy(
                        isChatSending = false,
                        chatMessages = s.chatMessages.map { msg ->
                            if (msg.id == assistantMsgId) {
                                msg.copy(
                                    text = reply,
                                    isStreaming = false,
                                    isError = false,
                                    timestampLabel = nowTimeLabel()
                                )
                            } else msg
                        }
                    )
                }
                if (threadId != null) {
                    repository.appendChatMessage(
                        threadId = threadId,
                        sender = "model",
                        text = reply,
                        hasError = false,
                        nextMessageCount = historySnapshot.size + 2
                    )
                }
            }.onFailure { err ->
                val errorText = err.localizedMessage ?: "Şu an yanıt veremedim. Lütfen tekrar deneyin."
                _uiState.update { s ->
                    s.copy(
                        isChatSending = false,
                        chatMessages = s.chatMessages.map { msg ->
                            if (msg.id == assistantMsgId) {
                                msg.copy(
                                    text = errorText,
                                    isStreaming = false,
                                    isError = true,
                                    timestampLabel = nowTimeLabel()
                                )
                            } else msg
                        }
                    )
                }
            }
        }
    }

    fun openChatThread(threadId: String) {
        if (_uiState.value.isChatSending) return
        chatMessagesJob?.cancel()
        _uiState.update { it.copy(activeThreadId = threadId, chatMessages = emptyList()) }
        val fmt = SimpleDateFormat("HH:mm", Locale.forLanguageTag("tr-TR"))
        chatMessagesJob = viewModelScope.launch {
            repository.observeThreadMessages(currentUserId, threadId)
                .catch { handleStreamFailure("Sohbet geçmişi açılamadı", it) }
                .collect { docs ->
                    val mapped = docs.map { d ->
                        ChatMessage(
                            id = d.id,
                            isUser = d.sender == "user",
                            text = d.text,
                            attachmentNames = d.attachmentNames,
                            isError = d.hasError,
                            timestampLabel = d.createdAt?.toDate()?.let { fmt.format(it) }.orEmpty()
                        )
                    }
                    _uiState.update { it.copy(chatMessages = mapped) }
                }
        }
    }

    fun deleteChatThread(threadId: String) {
        viewModelScope.launch {
            repository.deleteChatThread(threadId)
                .onSuccess {
                    if (_uiState.value.activeThreadId == threadId) {
                        clearChat()
                    }
                    _uiState.update { it.copy(snackMessage = "Sohbet silindi.") }
                }
                .onFailure { e ->
                    _uiState.update { it.copy(errorMessage = e.localizedMessage ?: "Sohbet silinemedi.") }
                }
        }
    }

    fun clearChat() {
        if (_uiState.value.isChatSending) return
        chatMessagesJob?.cancel()
        _uiState.update { it.copy(activeThreadId = null, chatMessages = emptyList()) }
    }

    fun generatePracticeQuiz(subject: String) {
        if (!_uiState.value.globalConfig.aiEnabled && !_uiState.value.isDeveloperAdmin) {
            _uiState.update { it.copy(errorMessage = "AI Koç şu anda geliştirici tarafından geçici olarak durduruldu.") }
            return
        }
        val grade = _uiState.value.activeGradeLevel
        val recent = _uiState.value.privateQuestions
        viewModelScope.launch {
            _uiState.update { it.copy(quizState = UiState.Loading) }
            aiRepository.generatePracticeQuiz(subject, grade, recent)
                .onSuccess { quiz ->
                    _uiState.update {
                        it.copy(
                            quizState = UiState.Success(quiz),
                            activeQuiz = quiz,
                            snackMessage = "Kişisel alıştırma testi hazır."
                        )
                    }
                }
                .onFailure { e ->
                    _uiState.update {
                        it.copy(quizState = UiState.Error(e.localizedMessage ?: "Test üretilemedi."))
                    }
                }
        }
    }

    fun selectQuizAnswer(questionIndex: Int, optionIndex: Int) {
        val quiz = _uiState.value.activeQuiz ?: return
        if (quiz.submitted) return
        _uiState.update {
            it.copy(activeQuiz = quiz.copy(selectedAnswers = quiz.selectedAnswers + (questionIndex to optionIndex)))
        }
    }

    fun submitQuiz() {
        val quiz = _uiState.value.activeQuiz ?: return
        _uiState.update {
            it.copy(
                activeQuiz = quiz.copy(submitted = true),
                snackMessage = "Test değerlendirildi: ${quiz.score}/${quiz.questions.size} doğru."
            )
        }
    }

    // --- Parent Functions ---
    fun selectChild(studentId: String) {
        _uiState.update { it.copy(selectedChildId = studentId) }
        observeChildExams()
    }

    fun linkStudentByQrOrCode(rawCode: String) {
        if (rawCode.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Lütfen geçerli bir QR veya bağlantı kodu girin.") }
            return
        }
        val parentName = _uiState.value.profile?.displayName.orEmpty().ifBlank { "Veli" }
        viewModelScope.launch {
            repository.linkStudentByCode(rawCode, parentName)
                .onSuccess { studentName ->
                    _uiState.update { it.copy(snackMessage = "$studentName başarıyla bağlandı.") }
                }
                .onFailure { e ->
                    _uiState.update { it.copy(errorMessage = e.localizedMessage ?: "Öğrenci bağlanamadı.") }
                }
        }
    }

    // --- Teacher Functions ---
    fun selectTeacherStudent(studentId: String) {
        _uiState.update {
            it.copy(
                selectedTeacherStudentId = studentId,
                topicInsights = computeTopicInsights(studentId, cachedTeacherExams)
            )
        }
    }

    // --- Course Manager Functions ---
    fun createCourse(name: String) {
        if (name.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Kurs adı boş olamaz.") }
            return
        }
        viewModelScope.launch {
            repository.createCourse(name)
                .onSuccess { course ->
                    _uiState.update {
                        it.copy(
                            managedCourse = course,
                            snackMessage = "${course.name} kursu oluşturuldu."
                        )
                    }
                    observeCourseDetails(course.id)
                }
                .onFailure { e ->
                    _uiState.update { it.copy(errorMessage = e.localizedMessage ?: "Kurs oluşturulamadı.") }
                }
        }
    }

    fun createClass(name: String, gradeLevel: Int) {
        if (name.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Sınıf adı boş olamaz.") }
            return
        }
        val course = _uiState.value.managedCourse
        if (course == null) {
            _uiState.update { it.copy(errorMessage = "Sınıf eklemeden önce bir kurs oluşturun.") }
            return
        }
        viewModelScope.launch {
            repository.createCourseClass(course.id, course.name, name, gradeLevel)
                .onSuccess { cls ->
                    _uiState.update {
                        it.copy(snackMessage = "${cls.name} oluşturuldu (Kod: ${cls.joinCode}).")
                    }
                }
                .onFailure { e ->
                    _uiState.update { it.copy(errorMessage = e.localizedMessage ?: "Sınıf oluşturulamadı.") }
                }
        }
    }

    fun regenerateClassJoinCode(classId: String) {
        val course = _uiState.value.managedCourse ?: return
        val cls = _uiState.value.courseClasses.firstOrNull { it.id == classId } ?: return
        viewModelScope.launch {
            repository.regenerateClassJoinCode(course.id, course.name, cls)
                .onSuccess { code ->
                    _uiState.update { it.copy(snackMessage = "Yeni katılım kodu üretildi: $code") }
                }
                .onFailure { e ->
                    _uiState.update { it.copy(errorMessage = e.localizedMessage ?: "Kod güncellenemedi.") }
                }
        }
    }

    fun regenerateTeacherJoinCode() {
        val course = _uiState.value.managedCourse ?: return
        viewModelScope.launch {
            repository.regenerateTeacherJoinCode(course)
                .onSuccess { code ->
                    _uiState.update { it.copy(snackMessage = "Yeni öğretmen katılım kodu: $code") }
                }
                .onFailure { e ->
                    _uiState.update { it.copy(errorMessage = e.localizedMessage ?: "Öğretmen kodu yenilenemedi.") }
                }
        }
    }

    fun toggleTeacherInClass(classId: String, teacherId: String) {
        val course = _uiState.value.managedCourse ?: return
        val cls = _uiState.value.courseClasses.firstOrNull { it.id == classId } ?: return
        val updated = if (teacherId in cls.teacherIds) cls.teacherIds - teacherId else cls.teacherIds + teacherId
        val managerName = _uiState.value.profile?.displayName.orEmpty().ifBlank { "Kurs Yönetimi" }
        viewModelScope.launch {
            repository.updateClassTeachers(
                courseId = course.id,
                classId = classId,
                className = cls.name,
                previousTeacherIds = cls.teacherIds,
                teacherIds = updated,
                studentIds = cls.studentIds,
                managerName = managerName
            )
                .onSuccess { _uiState.update { it.copy(snackMessage = "Öğretmen ataması güncellendi ve bildirim gönderildi.") } }
                .onFailure { e -> _uiState.update { it.copy(errorMessage = e.localizedMessage ?: "Atama güncellenemedi.") } }
        }
    }

    fun removeStudentFromClass(classId: String, studentId: String) {
        val course = _uiState.value.managedCourse ?: return
        val cls = _uiState.value.courseClasses.firstOrNull { it.id == classId } ?: return
        val updated = cls.studentIds - studentId
        viewModelScope.launch {
            repository.updateClassStudents(course.id, classId, updated, removedStudentId = studentId)
                .onSuccess { _uiState.update { it.copy(snackMessage = "Öğrenci sınıftan çıkarıldı.") } }
                .onFailure { e -> _uiState.update { it.copy(errorMessage = e.localizedMessage ?: "Öğrenci çıkarılamadı.") } }
        }
    }

    fun uploadBulkExam(
        classId: String,
        publisher: String,
        bookletName: String,
        examDate: String,
        examType: String,
        studentNets: Map<String, Double>
    ) {
        val cls = _uiState.value.courseClasses.firstOrNull { it.id == classId } ?: return
        val allStudents = _uiState.value.assignedStudents
        val studentsById = allStudents.associateBy { it.studentId }
        viewModelScope.launch {
            repository.uploadBulkExamRecord(
                cls = cls,
                publisher = publisher,
                bookletName = bookletName,
                examDate = examDate,
                examType = examType,
                resultsCount = studentNets.size
            ).onSuccess {
                val managerName = _uiState.value.profile?.displayName.orEmpty().ifBlank { "Kurs Yönetimi" }
                val applied = repository.applyBulkExamToStudents(
                    cls = cls,
                    publisher = publisher,
                    bookletName = bookletName,
                    examDate = examDate,
                    examType = examType,
                    studentNets = studentNets,
                    studentsById = studentsById,
                    allCourseStudents = allStudents,
                    managerName = managerName
                ).getOrDefault(0)
                _uiState.update {
                    it.copy(
                        snackMessage = if (applied > 0) {
                            "Toplu deneme kaydedildi; $applied öğrenci, veli ve öğretmenlere bildirim gönderildi."
                        } else {
                            "Toplu deneme kaydedildi (${studentNets.size} öğrenci)."
                        }
                    )
                }
            }.onFailure { e ->
                _uiState.update { it.copy(errorMessage = e.localizedMessage ?: "Toplu deneme kaydedilemedi.") }
            }
        }
    }

    fun regenerateLinkCode() {
        val profile = _uiState.value.profile ?: return
        viewModelScope.launch {
            repository.regenerateLinkCode(profile)
                .onSuccess { code ->
                    _uiState.update {
                        it.copy(snackMessage = "Yeni veli bağlantı kodu oluşturuldu: $code")
                    }
                }
                .onFailure { e ->
                    _uiState.update { it.copy(errorMessage = e.localizedMessage ?: "Kod yenilenemedi.") }
                }
        }
    }

    // --- Developer Admin Operations (mehmetilkerbas@gmail.com only) ---
    fun refreshAdminData() {
        val ext = extensionsRepository ?: return
        if (!_uiState.value.isDeveloperAdmin) return
        viewModelScope.launch {
            _uiState.update { it.copy(isAdminLoading = true) }
            ext.loadAdminSnapshot()
                .onSuccess { (stats, users) ->
                    val interval = _uiState.value.globalConfig.promotionIntervalMonths
                    val candidates = GradePromotionEngine.computeCandidates(users, interval)
                    val courses = ecosystemRepository?.loadAllCoursesForAdmin()?.getOrDefault(emptyList()).orEmpty()
                    _uiState.update {
                        it.copy(
                            isAdminLoading = false,
                            platformStats = stats,
                            adminUsers = users,
                            adminCourses = courses,
                            promotionCandidates = candidates
                        )
                    }
                }
                .onFailure { e ->
                    _uiState.update {
                        it.copy(
                            isAdminLoading = false,
                            errorMessage = e.localizedMessage ?: "Yönetici verileri yüklenemedi."
                        )
                    }
                }
        }
    }

    fun updateGlobalConfig(config: GlobalAppConfig) {
        val ext = extensionsRepository ?: return
        if (!_uiState.value.isDeveloperAdmin) return
        viewModelScope.launch {
            ext.saveGlobalConfig(config)
                .onSuccess {
                    _uiState.update {
                        it.copy(
                            globalConfig = config,
                            snackMessage = "Sistem ayarları kaydedildi ve anında uygulandı."
                        )
                    }
                }
                .onFailure { e ->
                    _uiState.update { it.copy(errorMessage = e.localizedMessage ?: "Ayarlar kaydedilemedi.") }
                }
        }
    }

    fun sendAdminBroadcast(recipientIds: List<String>, title: String, body: String) {
        val ext = extensionsRepository ?: return
        if (!_uiState.value.isDeveloperAdmin) return
        if (title.isBlank() || body.isBlank() || recipientIds.isEmpty()) {
            _uiState.update { it.copy(errorMessage = "Alıcı, başlık ve mesaj alanlarını doldurun.") }
            return
        }
        val sender = _uiState.value.profile?.displayName.orEmpty().ifBlank { "Geliştirici" }
        viewModelScope.launch {
            ext.sendAdminBroadcast(recipientIds, sender, title, body)
                .onSuccess { count ->
                    _uiState.update { it.copy(snackMessage = "$count kullanıcıya anlık bildirim gönderildi.") }
                }
                .onFailure { e ->
                    _uiState.update { it.copy(errorMessage = e.localizedMessage ?: "Bildirim gönderilemedi.") }
                }
        }
    }

    // --- Eyotek-Style Modules: Homework, Attendance, Announcements, Scheduled Exams ---
    fun assignHomework(
        classId: String,
        className: String,
        subject: String,
        title: String,
        description: String,
        dueDate: String,
        targetStudents: List<StudentSummary>
    ) {
        val ext = extensionsRepository ?: return
        val s = _uiState.value
        if ((!s.globalConfig.homeworkEnabled || !s.globalConfig.coursePanelEnabled) && !s.isDeveloperAdmin) {
            _uiState.update { it.copy(errorMessage = "Ödev / kurs paneli geçici olarak durduruldu.") }
            return
        }
        if (title.isBlank() || subject.isBlank() || dueDate.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Ders, başlık ve son teslim tarihini girin.") }
            return
        }
        val profile = s.profile ?: return
        val courseId = s.managedCourse?.id ?: profile.courseId
        val managerId = s.managedCourse?.managerId ?: targetStudents.firstOrNull()?.managerId.orEmpty()
        viewModelScope.launch {
            ext.createHomework(
                courseId = courseId,
                classId = classId.ifBlank { "genel" },
                className = className.ifBlank { "Sınıf" },
                managerId = managerId,
                teacherName = profile.displayName.ifBlank { "Öğretmen" },
                subject = subject,
                title = title,
                description = description,
                dueDate = dueDate,
                targetStudents = targetStudents
            ).onSuccess {
                _uiState.update { it.copy(snackMessage = "Ödev verildi ve öğrencilere/velilere bildirim gönderildi.") }
            }.onFailure { e ->
                _uiState.update { it.copy(errorMessage = e.localizedMessage ?: "Ödev kaydedilemedi.") }
            }
        }
    }

    fun toggleHomeworkCompleted(item: HomeworkItem) {
        val ext = extensionsRepository ?: return
        viewModelScope.launch {
            ext.toggleHomeworkCompleted(item)
                .onSuccess { nowDone ->
                    _uiState.update {
                        it.copy(snackMessage = if (nowDone) "Ödev tamamlandı olarak işaretlendi." else "Ödev tekrar bekliyor olarak güncellendi.")
                    }
                }
                .onFailure { e ->
                    _uiState.update { it.copy(errorMessage = e.localizedMessage ?: "Ödev güncellenemedi.") }
                }
        }
    }

    fun deleteHomework(homeworkId: String) {
        val ext = extensionsRepository ?: return
        viewModelScope.launch {
            ext.deleteHomework(homeworkId)
                .onSuccess { _uiState.update { it.copy(snackMessage = "Ödev silindi.") } }
        }
    }

    fun saveAttendanceBatch(
        classId: String,
        className: String,
        date: String,
        statuses: Map<String, AttendanceStatus>,
        note: String = ""
    ) {
        val ext = extensionsRepository ?: return
        val s = _uiState.value
        if (!s.globalConfig.coursePanelEnabled && !s.isDeveloperAdmin) {
            _uiState.update { it.copy(errorMessage = "Kurs paneli geçici olarak durduruldu.") }
            return
        }
        val profile = s.profile ?: return
        val studentsById = s.assignedStudents.associateBy { it.studentId }
        val courseId = s.managedCourse?.id ?: profile.courseId
        val managerId = s.managedCourse?.managerId ?: s.assignedStudents.firstOrNull()?.managerId.orEmpty()
        viewModelScope.launch {
            ext.saveAttendanceBatch(
                courseId = courseId,
                classId = classId.ifBlank { "genel" },
                className = className.ifBlank { "Sınıf" },
                managerId = managerId,
                teacherName = profile.displayName.ifBlank { "Öğretmen" },
                date = date,
                statuses = statuses,
                studentsById = studentsById,
                note = note
            ).onSuccess { count ->
                _uiState.update { it.copy(snackMessage = "$count öğrenci için yoklama kaydedildi.") }
            }.onFailure { e ->
                _uiState.update { it.copy(errorMessage = e.localizedMessage ?: "Yoklama kaydedilemedi.") }
            }
        }
    }

    fun publishAnnouncement(
        classId: String,
        className: String,
        title: String,
        body: String,
        targetStudents: List<StudentSummary>,
        teacherIds: List<String> = emptyList()
    ) {
        val ext = extensionsRepository ?: return
        val s = _uiState.value
        if (!s.globalConfig.coursePanelEnabled && !s.isDeveloperAdmin) {
            _uiState.update { it.copy(errorMessage = "Kurs paneli geçici olarak durduruldu.") }
            return
        }
        if (title.isBlank() || body.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Duyuru başlığı ve içeriği boş olamaz.") }
            return
        }
        val profile = s.profile ?: return
        val courseId = s.managedCourse?.id ?: profile.courseId
        val managerId = s.managedCourse?.managerId ?: targetStudents.firstOrNull()?.managerId.orEmpty()
        viewModelScope.launch {
            ext.createAnnouncement(
                courseId = courseId,
                classId = classId,
                className = className,
                managerId = managerId,
                authorName = profile.displayName.ifBlank { "Kurs Yönetimi" },
                title = title,
                body = body,
                studentIds = targetStudents.map { it.studentId },
                parentIds = targetStudents.flatMap { it.parentIds },
                teacherIds = teacherIds
            ).onSuccess {
                _uiState.update { it.copy(snackMessage = "Duyuru yayınlandı ve anlık bildirim gönderildi.") }
            }.onFailure { e ->
                _uiState.update { it.copy(errorMessage = e.localizedMessage ?: "Duyuru yayınlanamadı.") }
            }
        }
    }

    fun deleteAnnouncement(id: String) {
        val ext = extensionsRepository ?: return
        viewModelScope.launch {
            ext.deleteAnnouncement(id)
                .onSuccess { _uiState.update { it.copy(snackMessage = "Duyuru silindi.") } }
        }
    }

    fun scheduleMockExam(
        classId: String,
        className: String,
        publisher: String,
        bookletName: String,
        examType: String,
        examDate: String,
        examTime: String,
        targetStudents: List<StudentSummary>,
        teacherIds: List<String> = emptyList()
    ) {
        val ext = extensionsRepository ?: return
        val s = _uiState.value
        val profile = s.profile ?: return
        if (publisher.isBlank() || bookletName.isBlank() || examDate.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Yayın, deneme adı ve tarih girin.") }
            return
        }
        val isSelfStudent = profile.parsedRole == UserRole.STUDENT
        val students = if (isSelfStudent) listOf(currentUserId) else targetStudents.map { it.studentId }
        val parents = if (isSelfStudent) profile.parentIds else targetStudents.flatMap { it.parentIds }
        val courseId = s.managedCourse?.id ?: profile.courseId
        val managerId = if (isSelfStudent) "" else (s.managedCourse?.managerId ?: targetStudents.firstOrNull()?.managerId.orEmpty())
        viewModelScope.launch {
            ext.createScheduledExam(
                courseId = courseId,
                classId = classId,
                className = className,
                managerId = managerId,
                creatorName = profile.displayName.ifBlank { "Kurs Yönetimi" },
                publisher = publisher,
                bookletName = bookletName,
                examType = examType,
                examDate = examDate,
                examTime = examTime,
                studentIds = students,
                parentIds = parents,
                teacherIds = teacherIds
            ).onSuccess {
                _uiState.update { it.copy(snackMessage = "Deneme takvime eklendi; yaklaşırken hatırlatma bildirimi gelecek.") }
            }.onFailure { e ->
                _uiState.update { it.copy(errorMessage = e.localizedMessage ?: "Deneme takvime eklenemedi.") }
            }
        }
    }

    fun deleteScheduledExam(id: String) {
        val ext = extensionsRepository ?: return
        viewModelScope.launch {
            ext.deleteScheduledExam(id)
                .onSuccess { _uiState.update { it.copy(snackMessage = "Planlı deneme kaldırıldı.") } }
        }
    }

    // --- Ecosystem: Developer Admin Governance ---
    fun updateUserRoleByAdmin(user: UserProfile, newRole: UserRole) {
        val eco = ecosystemRepository ?: return
        if (!_uiState.value.isDeveloperAdmin) return
        viewModelScope.launch {
            eco.updateUserRole(user, newRole)
                .onSuccess {
                    _uiState.update { it.copy(snackMessage = "${user.displayName} rolü güncellendi: ${newRole.label}") }
                    refreshAdminData()
                }
                .onFailure { e ->
                    _uiState.update { it.copy(errorMessage = e.localizedMessage ?: "Rol güncellenemedi.") }
                }
        }
    }

    fun setUserSuspendedByAdmin(user: UserProfile, suspended: Boolean, reason: String) {
        val eco = ecosystemRepository ?: return
        if (!_uiState.value.isDeveloperAdmin) return
        viewModelScope.launch {
            eco.setUserSuspended(user, suspended, reason)
                .onSuccess {
                    _uiState.update {
                        it.copy(snackMessage = if (suspended) "${user.displayName} askıya alındı." else "${user.displayName} erişimi açıldı.")
                    }
                    refreshAdminData()
                }
                .onFailure { e ->
                    _uiState.update { it.copy(errorMessage = e.localizedMessage ?: "İşlem başarısız.") }
                }
        }
    }

    fun setCourseDisabledByAdmin(course: Course, disabled: Boolean) {
        val eco = ecosystemRepository ?: return
        if (!_uiState.value.isDeveloperAdmin) return
        viewModelScope.launch {
            eco.setCourseDisabled(course, disabled)
                .onSuccess {
                    _uiState.update {
                        it.copy(snackMessage = if (disabled) "${course.name} devre dışı bırakıldı." else "${course.name} tekrar aktif edildi.")
                    }
                    refreshAdminData()
                }
                .onFailure { e ->
                    _uiState.update { it.copy(errorMessage = e.localizedMessage ?: "Kurs durumu güncellenemedi.") }
                }
        }
    }

    fun createCourseByAdmin(name: String, managerId: String, branchName: String) {
        val eco = ecosystemRepository ?: return
        if (!_uiState.value.isDeveloperAdmin || name.isBlank()) return
        viewModelScope.launch {
            eco.createCourseByAdmin(name, managerId, branchName)
                .onSuccess { c ->
                    _uiState.update { it.copy(snackMessage = "${c.name} oluşturuldu (Kod: ${c.joinCode}).") }
                    refreshAdminData()
                }
                .onFailure { e ->
                    _uiState.update { it.copy(errorMessage = e.localizedMessage ?: "Kurs oluşturulamadı.") }
                }
        }
    }

    fun runGradePromotions() {
        val eco = ecosystemRepository ?: return
        if (!_uiState.value.isDeveloperAdmin) return
        val candidates = _uiState.value.promotionCandidates
        if (candidates.isEmpty()) {
            _uiState.update { it.copy(snackMessage = "Bugün yükseltme zamanı gelen öğrenci bulunmuyor.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isPromotionRunning = true) }
            eco.executeGradePromotions(candidates)
                .onSuccess { count ->
                    _uiState.update {
                        it.copy(
                            isPromotionRunning = false,
                            snackMessage = "$count öğrenci için dönemlik sınıf yükseltme/mezuniyet işlemi tamamlandı."
                        )
                    }
                    refreshAdminData()
                }
                .onFailure { e ->
                    _uiState.update {
                        it.copy(
                            isPromotionRunning = false,
                            errorMessage = e.localizedMessage ?: "Sınıf yükseltme çalıştırılamadı."
                        )
                    }
                }
        }
    }

    fun resolveSystemError(errorId: String) {
        val eco = ecosystemRepository ?: return
        if (!_uiState.value.isDeveloperAdmin) return
        viewModelScope.launch {
            eco.resolveSystemError(errorId)
                .onSuccess { _uiState.update { it.copy(snackMessage = "Hata çözüldü olarak işaretlendi.") } }
        }
    }

    // --- Ecosystem: Course Branches, Counselor & Teacher Subject Assignment ---
    fun addCourseBranch(branchName: String) {
        val eco = ecosystemRepository ?: return
        val course = _uiState.value.managedCourse ?: return
        val clean = branchName.trim()
        if (clean.isBlank()) return
        val updated = (course.branches + clean).distinct()
        viewModelScope.launch {
            eco.updateCourseBranches(course.id, updated)
                .onSuccess { _uiState.update { it.copy(snackMessage = "$clean şubesi eklendi.") } }
                .onFailure { e -> _uiState.update { it.copy(errorMessage = e.localizedMessage ?: "Şube eklenemedi.") } }
        }
    }

    fun assignCounselorToClass(classId: String, counselorId: String, counselorName: String) {
        val eco = ecosystemRepository ?: return
        val course = _uiState.value.managedCourse ?: return
        val managerName = _uiState.value.profile?.displayName.orEmpty().ifBlank { "Kurs Yönetimi" }
        viewModelScope.launch {
            eco.assignCounselorToClass(course.id, classId, counselorId, counselorName, managerName)
                .onSuccess { _uiState.update { it.copy(snackMessage = "Rehber öğretmen atandı: $counselorName") } }
                .onFailure { e -> _uiState.update { it.copy(errorMessage = e.localizedMessage ?: "Rehber atanamadı.") } }
        }
    }

    fun assignTeacherSubjectToClass(classId: String, teacherId: String, subject: String) {
        val eco = ecosystemRepository ?: return
        val course = _uiState.value.managedCourse ?: return
        val cls = _uiState.value.courseClasses.firstOrNull { it.id == classId } ?: return
        viewModelScope.launch {
            eco.assignTeacherSubjectToClass(course.id, classId, teacherId, subject, cls.teacherSubjects)
                .onSuccess { _uiState.update { it.copy(snackMessage = "Branş güncellendi: $subject") } }
                .onFailure { e -> _uiState.update { it.copy(errorMessage = e.localizedMessage ?: "Branş kaydedilemedi.") } }
        }
    }

    // --- Ecosystem: Counselor Availability, Appointments & Private Records ---
    fun saveCounselorAvailability(availableSlots: List<String>, closedDates: List<String>, weeklySchedule: Map<String, String>) {
        val eco = ecosystemRepository ?: return
        val p = _uiState.value.profile ?: return
        viewModelScope.launch {
            val managerId = _uiState.value.courseClasses.firstOrNull()?.managerId.orEmpty()
            eco.saveCounselorAvailability(
                CounselorAvailability(
                    counselorId = currentUserId,
                    counselorName = p.displayName.ifBlank { "Rehber Öğretmen" },
                    courseId = p.courseId,
                    managerId = managerId,
                    branch = p.branch,
                    weeklySchedule = weeklySchedule,
                    availableSlots = availableSlots,
                    closedDates = closedDates
                )
            ).onSuccess {
                _uiState.update { it.copy(snackMessage = "Uygunluk takviminiz kaydedildi.") }
            }.onFailure { e ->
                _uiState.update { it.copy(errorMessage = e.localizedMessage ?: "Kaydedilemedi.") }
            }
        }
    }

    fun requestCounselingAppointment(
        counselorId: String,
        counselorName: String,
        date: String,
        timeSlot: String,
        topic: String,
        description: String
    ) {
        val eco = ecosystemRepository ?: return
        val s = _uiState.value
        if (!s.globalConfig.counselingEnabled && !s.isDeveloperAdmin) {
            _uiState.update { it.copy(errorMessage = "Rehberlik randevu modülü geçici olarak durduruldu.") }
            return
        }
        if (date.isBlank() || timeSlot.isBlank() || topic.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Tarih, saat ve görüşme konusunu seçin.") }
            return
        }
        val p = s.profile ?: return
        val cls = s.courseClasses.firstOrNull { it.counselorId == counselorId } ?: s.courseClasses.firstOrNull()
        val managerId = cls?.managerId ?: ownStudentSummary?.managerId.orEmpty()
        viewModelScope.launch {
            eco.requestAppointment(
                courseId = p.courseId,
                classId = cls?.id ?: p.classId,
                className = cls?.name ?: p.className,
                managerId = managerId,
                counselorId = counselorId,
                counselorName = counselorName,
                studentName = p.displayName.ifBlank { "Öğrenci" },
                parentIds = (p.parentIds + ownStudentSummary?.parentIds.orEmpty()).distinct(),
                date = date,
                timeSlot = timeSlot,
                topic = topic,
                description = description
            ).onSuccess {
                _uiState.update { it.copy(snackMessage = "Randevu talebiniz rehber öğretmene iletildi.") }
            }.onFailure { e ->
                _uiState.update { it.copy(errorMessage = e.localizedMessage ?: "Randevu oluşturulamadı.") }
            }
        }
    }

    fun updateAppointmentStatus(item: AppointmentItem, newStatus: AppointmentStatus, suggestedSlot: String = "") {
        val eco = ecosystemRepository ?: return
        viewModelScope.launch {
            eco.updateAppointmentStatus(item, newStatus, suggestedSlot)
                .onSuccess { _uiState.update { it.copy(snackMessage = "Randevu durumu: ${newStatus.label}") } }
                .onFailure { e -> _uiState.update { it.copy(errorMessage = e.localizedMessage ?: "Durum güncellenemedi.") } }
        }
    }

    fun verifyAppointmentByManager(itemId: String, verified: Boolean) {
        val eco = ecosystemRepository ?: return
        viewModelScope.launch {
            eco.verifyAppointmentByManager(itemId, verified)
                .onSuccess { _uiState.update { it.copy(snackMessage = if (verified) "Görüşme doğrulandı." else "Doğrulama kaldırıldı.") } }
        }
    }

    fun saveCounselingRecord(
        studentId: String,
        studentName: String,
        classId: String,
        meetingDate: String,
        privateNotes: String,
        nextSteps: String,
        shareableSummary: String
    ) {
        val eco = ecosystemRepository ?: return
        val p = _uiState.value.profile ?: return
        if (studentId.isBlank() || privateNotes.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Öğrenci ve görüşme notu zorunludur.") }
            return
        }
        viewModelScope.launch {
            eco.saveCounselingRecord(
                courseId = p.courseId,
                classId = classId,
                counselorName = p.displayName.ifBlank { "Rehber Öğretmen" },
                studentId = studentId,
                studentName = studentName,
                meetingDate = meetingDate,
                privateNotes = privateNotes,
                nextSteps = nextSteps,
                shareableSummary = shareableSummary
            ).onSuccess {
                _uiState.update { it.copy(snackMessage = "Gizli görüşme kaydı güvenle saklandı.") }
            }.onFailure { e ->
                _uiState.update { it.copy(errorMessage = e.localizedMessage ?: "Not kaydedilemedi.") }
            }
        }
    }

    // --- Ecosystem: Timetable & Etüt (Study Sessions) ---
    fun addTimetableEntry(
        classId: String,
        className: String,
        teacherId: String,
        teacherName: String,
        subject: String,
        room: String,
        dayOfWeek: String,
        startTime: String,
        endTime: String,
        studentIds: List<String>
    ) {
        val eco = ecosystemRepository ?: return
        val s = _uiState.value
        if (!s.globalConfig.timetableEnabled && !s.isDeveloperAdmin) {
            _uiState.update { it.copy(errorMessage = "Ders programı modülü geçici olarak durduruldu.") }
            return
        }
        val p = s.profile ?: return
        val courseId = s.managedCourse?.id ?: p.courseId
        val managerId = s.managedCourse?.managerId ?: s.assignedStudents.firstOrNull()?.managerId.orEmpty()
        viewModelScope.launch {
            eco.addTimetableEntry(
                entry = TimetableEntry(
                    courseId = courseId,
                    classId = classId,
                    className = className,
                    managerId = managerId,
                    teacherId = teacherId.ifBlank { currentUserId },
                    teacherName = teacherName.ifBlank { p.displayName },
                    subject = subject,
                    room = room,
                    dayOfWeek = dayOfWeek,
                    startTime = startTime,
                    endTime = endTime,
                    studentIds = studentIds
                ),
                existingEntries = s.timetables,
                actorName = p.displayName.ifBlank { "Kurs Yönetimi" }
            ).onSuccess {
                _uiState.update { it.copy(snackMessage = "Ders programına eklendi.") }
            }.onFailure { e ->
                _uiState.update { it.copy(errorMessage = e.localizedMessage ?: "Program eklenemedi.") }
            }
        }
    }

    fun deleteTimetableEntry(id: String) {
        val eco = ecosystemRepository ?: return
        viewModelScope.launch {
            eco.deleteTimetableEntry(id).onSuccess {
                _uiState.update { it.copy(snackMessage = "Ders programı kaydı silindi.") }
            }
        }
    }

    fun createStudySession(
        classId: String,
        className: String,
        subject: String,
        topic: String,
        date: String,
        time: String,
        capacity: Int,
        targets: List<StudentSummary>
    ) {
        val eco = ecosystemRepository ?: return
        val s = _uiState.value
        if (!s.globalConfig.studySessionsEnabled && !s.isDeveloperAdmin) {
            _uiState.update { it.copy(errorMessage = "Etüt modülü geçici olarak durduruldu.") }
            return
        }
        val p = s.profile ?: return
        val courseId = s.managedCourse?.id ?: p.courseId
        val managerId = s.managedCourse?.managerId ?: targets.firstOrNull()?.managerId.orEmpty()
        viewModelScope.launch {
            eco.createStudySession(
                item = StudySessionItem(
                    courseId = courseId,
                    classId = classId,
                    className = className,
                    managerId = managerId,
                    teacherName = p.displayName.ifBlank { "Öğretmen" },
                    subject = subject,
                    topic = topic,
                    date = date,
                    time = time,
                    capacity = capacity
                ),
                targets = targets
            ).onSuccess {
                _uiState.update { it.copy(snackMessage = "Etüt oluşturuldu ve bildirim gönderildi.") }
            }.onFailure { e ->
                _uiState.update { it.copy(errorMessage = e.localizedMessage ?: "Etüt oluşturulamadı.") }
            }
        }
    }

    fun toggleStudySessionEnroll(item: StudySessionItem) {
        val eco = ecosystemRepository ?: return
        viewModelScope.launch {
            eco.toggleStudySessionEnroll(item)
                .onSuccess { joined ->
                    _uiState.update {
                        it.copy(snackMessage = if (joined) "Etüde katıldınız." else "Etüt kaydınız iptal edildi.")
                    }
                }
                .onFailure { e ->
                    _uiState.update { it.copy(errorMessage = e.localizedMessage ?: "İşlem başarısız.") }
                }
        }
    }

    fun deleteStudySession(id: String) {
        val eco = ecosystemRepository ?: return
        viewModelScope.launch {
            eco.deleteStudySession(id).onSuccess {
                _uiState.update { it.copy(snackMessage = "Etüt kaldırıldı.") }
            }
        }
    }

    // --- Ecosystem: In-App Support Center ---
    fun openSupportTicket(ticketId: String?) {
        supportMessagesJob?.cancel()
        _uiState.update { it.copy(activeSupportTicketId = ticketId, supportMessages = emptyList()) }
        val eco = ecosystemRepository ?: return
        if (!ticketId.isNullOrBlank()) {
            supportMessagesJob = viewModelScope.launch {
                eco.observeTicketMessages(ticketId).collect { msgs ->
                    _uiState.update { it.copy(supportMessages = msgs) }
                }
            }
        }
    }

    fun createSupportTicket(category: String, title: String, description: String) {
        val eco = ecosystemRepository ?: return
        val s = _uiState.value
        if (!s.globalConfig.supportEnabled && !s.isDeveloperAdmin) {
            _uiState.update { it.copy(errorMessage = "Destek sistemi geçici olarak kapalıdır.") }
            return
        }
        val p = s.profile ?: return
        if (title.isBlank() || description.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Başlık ve açıklama alanlarını doldurun.") }
            return
        }
        viewModelScope.launch {
            eco.createSupportTicket(
                userName = p.displayName.ifBlank { "Kullanıcı" },
                userEmail = p.email.ifBlank { initialEmail },
                userRole = p.parsedRole,
                category = category,
                title = title,
                description = description
            ).onSuccess { t ->
                _uiState.update { it.copy(snackMessage = "Destek talebiniz oluşturuldu (${t.ticketCode}).") }
                openSupportTicket(t.id)
            }.onFailure { e ->
                _uiState.update { it.copy(errorMessage = e.localizedMessage ?: "Talep oluşturulamadı.") }
            }
        }
    }

    fun sendSupportMessage(ticket: SupportTicket, text: String) {
        val eco = ecosystemRepository ?: return
        val clean = text.trim()
        if (clean.isEmpty()) return
        val s = _uiState.value
        val sender = if (s.isDeveloperAdmin) AdminConfig.DEVELOPER_ADMIN_NAME else s.profile?.displayName.orEmpty().ifBlank { "Kullanıcı" }
        viewModelScope.launch {
            eco.sendSupportMessage(ticket, sender, s.isDeveloperAdmin, clean)
                .onFailure { e -> _uiState.update { it.copy(errorMessage = e.localizedMessage ?: "Mesaj gönderilemedi.") } }
        }
    }

    fun updateSupportTicketStatus(ticket: SupportTicket, status: SupportStatus, priority: SupportPriority) {
        val eco = ecosystemRepository ?: return
        if (!_uiState.value.isDeveloperAdmin) return
        viewModelScope.launch {
            eco.updateTicketStatus(ticket, status, priority)
                .onSuccess { _uiState.update { it.copy(snackMessage = "Talep durumu: ${status.label}") } }
                .onFailure { e -> _uiState.update { it.copy(errorMessage = e.localizedMessage ?: "Güncellenemedi.") } }
        }
    }

    companion object {
        private const val TAG = "FikirdenVM"
    }
}
