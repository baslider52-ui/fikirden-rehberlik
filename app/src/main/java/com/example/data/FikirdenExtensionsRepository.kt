package com.example.data

import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.example.model.AnnouncementItem
import com.example.model.AttendanceRecord
import com.example.model.AttendanceStatus
import com.example.model.GlobalAppConfig
import com.example.model.HomeworkItem
import com.example.model.PlatformStats
import com.example.model.ScheduledExam
import com.example.model.StudentSummary
import com.example.model.UserProfile
import com.example.model.UserRole
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class FikirdenExtensionsRepository(private val db: FirebaseFirestore) {

    private val auth = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Bu işlem için Google ile giriş yapmalısınız.")

    private fun requireUserEmail(): String =
        auth.currentUser?.email.orEmpty()

    private suspend fun sendTypedNotification(
        recipientId: String,
        senderName: String,
        title: String,
        body: String,
        type: String
    ) {
        val senderId = auth.currentUser?.uid ?: return
        if (recipientId.isBlank() || recipientId == senderId) return
        runCatching {
            db.collection("users").document(recipientId)
                .collection("notifications")
                .document()
                .set(
                    mapOf(
                        "recipientId" to recipientId,
                        "senderId" to senderId,
                        "senderName" to senderName.trim().take(100),
                        "title" to title.trim().take(120).ifBlank { "Bildirim" },
                        "body" to body.trim().take(320).ifBlank { title.trim().take(320) },
                        "type" to type,
                        "read" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
        }
    }

    // --- Global App Config (Developer Admin Control + Maintenance Mode) ---
    fun observeGlobalConfig(): Flow<GlobalAppConfig> = flow {
        emitAll(
            db.collection("appConfig").document("global")
                .snapshots()
                .map { snap ->
                    snap.toObject(GlobalAppConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        ?: GlobalAppConfig()
                }
                .catch { emit(GlobalAppConfig()) }
        )
    }

    suspend fun saveGlobalConfig(config: GlobalAppConfig): Result<Unit> {
        val path = "appConfig/global"
        return try {
            requireUserId()
            db.collection("appConfig").document("global").set(
                mapOf(
                    "maintenanceMode" to config.maintenanceMode,
                    "maintenanceMessage" to config.maintenanceMessage.trim().take(400)
                        .ifBlank { "Uygulamamız şu anda bakım molasında. Kısa süre içinde tekrar hizmetinizdeyiz." },
                    "emergencyShutdown" to config.emergencyShutdown,
                    "aiEnabled" to config.aiEnabled,
                    "coursePanelEnabled" to config.coursePanelEnabled,
                    "homeworkEnabled" to config.homeworkEnabled,
                    "counselingEnabled" to config.counselingEnabled,
                    "timetableEnabled" to config.timetableEnabled,
                    "studySessionsEnabled" to config.studySessionsEnabled,
                    "supportEnabled" to config.supportEnabled,
                    "promotionIntervalMonths" to config.promotionIntervalMonths.coerceIn(1, 24),
                    "globalAnnouncement" to config.globalAnnouncement.trim().take(400),
                    "disabledCourseIds" to config.disabledCourseIds.take(200),
                    "minSupportedVersion" to config.minSupportedVersion.trim().take(32),
                    "mandatoryUpdateMessage" to config.mandatoryUpdateMessage.trim().take(300),
                    "lastNotifiedReleaseTag" to config.lastNotifiedReleaseTag.trim().take(32),
                    "updatedBy" to requireUserEmail().take(150),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- Developer Admin Stats & User Directory ---
    suspend fun loadAdminSnapshot(): Result<Pair<PlatformStats, List<UserProfile>>> {
        return try {
            requireUserId()
            val usersSnap = db.collection("users").get().await()
            val users = usersSnap.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedByDescending { it.createdAt?.seconds ?: 0L }
            val coursesCount = runCatching { db.collection("courses").get().await().size() }.getOrDefault(0)
            val examsCount = runCatching { db.collection("examSummaries").get().await().size() }.getOrDefault(0)
            val homeworksCount = runCatching { db.collection("homeworks").get().await().size() }.getOrDefault(0)
            val announcementsCount = runCatching { db.collection("announcements").get().await().size() }.getOrDefault(0)
            val openSupportCount = runCatching {
                db.collection("supportTickets").get().await().documents.count {
                    val st = it.getString("status").orEmpty()
                    st != "RESOLVED" && st != "CLOSED"
                }
            }.getOrDefault(0)
            val unresolvedErrorCount = runCatching {
                db.collection("systemErrors").get().await().documents.count {
                    it.getBoolean("resolved") != true
                }
            }.getOrDefault(0)
            val pendingAppointmentCount = runCatching {
                db.collection("appointments").get().await().documents.count {
                    it.getString("status") == "PENDING"
                }
            }.getOrDefault(0)

            val stats = PlatformStats(
                totalUsers = users.size,
                studentCount = users.count { it.parsedRole == UserRole.STUDENT },
                parentCount = users.count { it.parsedRole == UserRole.PARENT },
                teacherCount = users.count { it.parsedRole == UserRole.TEACHER },
                counselorCount = users.count { it.parsedRole == UserRole.COUNSELOR },
                managerCount = users.count { it.parsedRole == UserRole.COURSE_MANAGER },
                courseCount = coursesCount,
                examCount = examsCount,
                homeworkCount = homeworksCount,
                announcementCount = announcementsCount,
                openSupportCount = openSupportCount,
                unresolvedErrorCount = unresolvedErrorCount,
                pendingAppointmentCount = pendingAppointmentCount,
                graduatedStudentCount = users.count { it.graduated },
                suspendedUserCount = users.count { it.suspended }
            )
            Result.success(stats to users)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, "users")
            Result.failure(e)
        }
    }

    suspend fun sendAdminBroadcast(
        recipientIds: List<String>,
        senderName: String,
        title: String,
        body: String
    ): Result<Int> {
        return try {
            requireUserId()
            var count = 0
            recipientIds.distinct().forEach { uid ->
                sendTypedNotification(
                    recipientId = uid,
                    senderName = senderName.ifBlank { "Geliştirici Ekibi" },
                    title = title,
                    body = body,
                    type = "ANNOUNCEMENT"
                )
                count++
            }
            Result.success(count)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // --- Homeworks (Ödev Takibi) ---
    fun observeHomeworks(uid: String, role: UserRole): Flow<List<HomeworkItem>> = flow {
        val query = when (role) {
            UserRole.STUDENT -> db.collection("homeworks").whereArrayContains("studentIds", uid)
            UserRole.PARENT -> db.collection("homeworks").whereArrayContains("parentIds", uid)
            UserRole.TEACHER -> db.collection("homeworks").whereEqualTo("teacherId", uid)
            UserRole.COURSE_MANAGER -> db.collection("homeworks").whereEqualTo("managerId", uid)
            UserRole.COUNSELOR -> {
                emit(emptyList())
                return@flow
            }
        }
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(HomeworkItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { emit(emptyList()) }
        )
    }

    suspend fun createHomework(
        courseId: String,
        classId: String,
        className: String,
        managerId: String,
        teacherName: String,
        subject: String,
        title: String,
        description: String,
        dueDate: String,
        targetStudents: List<StudentSummary>
    ): Result<Unit> {
        val path = "homeworks"
        return try {
            val uid = requireUserId()
            val studentIds = targetStudents.map { it.studentId }.filter { it.isNotBlank() }.distinct().take(200)
            val parentIds = targetStudents.flatMap { it.parentIds }.filter { it.isNotBlank() }.distinct().take(200)
            val safeTitle = title.trim().take(140)
            val safeSubject = subject.trim().take(60)
            val safeDue = dueDate.trim().take(30)
            db.collection(path).document().set(
                mapOf(
                    "courseId" to courseId.take(128),
                    "classId" to classId.take(128),
                    "className" to className.take(80),
                    "managerId" to managerId.take(128),
                    "teacherId" to uid,
                    "teacherName" to teacherName.trim().take(100),
                    "subject" to safeSubject,
                    "title" to safeTitle,
                    "description" to description.trim().take(1000),
                    "dueDate" to safeDue,
                    "studentIds" to studentIds,
                    "completedStudentIds" to emptyList<String>(),
                    "parentIds" to parentIds,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            studentIds.forEach { sid ->
                sendTypedNotification(
                    recipientId = sid,
                    senderName = teacherName,
                    title = "Yeni Ödev: $safeSubject",
                    body = "$safeTitle (Son teslim: $safeDue)",
                    type = "HOMEWORK"
                )
            }
            parentIds.forEach { pid ->
                sendTypedNotification(
                    recipientId = pid,
                    senderName = teacherName,
                    title = "Öğrenciye Ödev Verildi",
                    body = "$safeSubject • $safeTitle (Son teslim: $safeDue)",
                    type = "HOMEWORK"
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleHomeworkCompleted(item: HomeworkItem): Result<Boolean> {
        val path = "homeworks/${item.id}"
        return try {
            val uid = requireUserId()
            val alreadyDone = uid in item.completedStudentIds
            val updatedList = if (alreadyDone) {
                item.completedStudentIds - uid
            } else {
                (item.completedStudentIds + uid).distinct()
            }
            db.collection("homeworks").document(item.id).update(
                mapOf(
                    "completedStudentIds" to updatedList,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(!alreadyDone)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteHomework(homeworkId: String): Result<Unit> {
        return try {
            requireUserId()
            db.collection("homeworks").document(homeworkId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // --- Attendance (Yoklama / Devamsızlık) ---
    fun observeAttendance(uid: String, role: UserRole): Flow<List<AttendanceRecord>> = flow {
        val query = when (role) {
            UserRole.STUDENT -> db.collection("attendance").whereEqualTo("studentId", uid)
            UserRole.PARENT -> db.collection("attendance").whereArrayContains("parentIds", uid)
            UserRole.TEACHER -> db.collection("attendance").whereEqualTo("teacherId", uid)
            UserRole.COURSE_MANAGER -> db.collection("attendance").whereEqualTo("managerId", uid)
            UserRole.COUNSELOR -> {
                emit(emptyList())
                return@flow
            }
        }
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(AttendanceRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { emit(emptyList()) }
        )
    }

    suspend fun saveAttendanceBatch(
        courseId: String,
        classId: String,
        className: String,
        managerId: String,
        teacherName: String,
        date: String,
        statuses: Map<String, AttendanceStatus>,
        studentsById: Map<String, StudentSummary>,
        note: String = ""
    ): Result<Int> {
        val path = "attendance"
        return try {
            val uid = requireUserId()
            var saved = 0
            statuses.forEach { (studentId, status) ->
                val student = studentsById[studentId] ?: return@forEach
                val safeDate = date.trim().take(30)
                val safeParentIds = student.parentIds.filter { it.isNotBlank() }.distinct().take(10)
                db.collection(path).document().set(
                    mapOf(
                        "courseId" to courseId.take(128),
                        "classId" to classId.take(128),
                        "className" to className.take(80),
                        "managerId" to managerId.take(128),
                        "teacherId" to uid,
                        "teacherName" to teacherName.trim().take(100),
                        "studentId" to studentId,
                        "studentName" to student.displayName.take(100),
                        "parentIds" to safeParentIds,
                        "date" to safeDate,
                        "status" to status.name,
                        "note" to note.trim().take(240),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                saved++

                if (status == AttendanceStatus.ABSENT || status == AttendanceStatus.LATE) {
                    val statusText = if (status == AttendanceStatus.ABSENT) "devamsızlık (Yok)" else "geç kalma (Geç)"
                    sendTypedNotification(
                        recipientId = studentId,
                        senderName = teacherName,
                        title = "Yoklama Kaydı: ${status.label}",
                        body = "$safeDate tarihinde $className sınıfında $statusText olarak işlendiniz.",
                        type = "ATTENDANCE"
                    )
                    safeParentIds.forEach { pid ->
                        sendTypedNotification(
                            recipientId = pid,
                            senderName = teacherName,
                            title = "Yoklama Bildirimi: ${student.displayName}",
                            body = "$safeDate tarihinde ${status.label} olarak işaretlendi.",
                            type = "ATTENDANCE"
                        )
                    }
                }
            }
            Result.success(saved)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- Announcements (Duyurular) ---
    fun observeAnnouncements(uid: String, role: UserRole): Flow<List<AnnouncementItem>> = flow {
        val query = when (role) {
            UserRole.STUDENT -> db.collection("announcements").whereArrayContains("studentIds", uid)
            UserRole.PARENT -> db.collection("announcements").whereArrayContains("parentIds", uid)
            UserRole.TEACHER, UserRole.COUNSELOR -> db.collection("announcements").whereArrayContains("teacherIds", uid)
            UserRole.COURSE_MANAGER -> db.collection("announcements").whereEqualTo("managerId", uid)
        }
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(AnnouncementItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { emit(emptyList()) }
        )
    }

    suspend fun createAnnouncement(
        courseId: String,
        classId: String,
        className: String,
        managerId: String,
        authorName: String,
        title: String,
        body: String,
        studentIds: List<String>,
        parentIds: List<String>,
        teacherIds: List<String>
    ): Result<Unit> {
        val path = "announcements"
        return try {
            val uid = requireUserId()
            val sIds = studentIds.filter { it.isNotBlank() }.distinct().take(200)
            val pIds = parentIds.filter { it.isNotBlank() }.distinct().take(200)
            val tIds = (teacherIds + uid).filter { it.isNotBlank() }.distinct().take(50)
            val safeTitle = title.trim().take(140)
            val safeBody = body.trim().take(1200)
            db.collection(path).document().set(
                mapOf(
                    "courseId" to courseId.take(128),
                    "classId" to classId.take(128),
                    "className" to className.take(80),
                    "managerId" to managerId.take(128),
                    "authorId" to uid,
                    "authorName" to authorName.trim().take(100),
                    "title" to safeTitle,
                    "body" to safeBody,
                    "studentIds" to sIds,
                    "parentIds" to pIds,
                    "teacherIds" to tIds,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            (sIds + pIds + tIds).distinct().forEach { rid ->
                sendTypedNotification(
                    recipientId = rid,
                    senderName = authorName,
                    title = "Duyuru: $safeTitle",
                    body = safeBody.take(180),
                    type = "ANNOUNCEMENT"
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteAnnouncement(announcementId: String): Result<Unit> {
        return try {
            requireUserId()
            db.collection("announcements").document(announcementId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // --- Scheduled Mock Exams (Yaklaşan Denemeler & Hatırlatıcı) ---
    fun observeScheduledExams(uid: String, role: UserRole): Flow<List<ScheduledExam>> = flow {
        val query = when (role) {
            UserRole.STUDENT -> db.collection("scheduledExams").whereArrayContains("studentIds", uid)
            UserRole.PARENT -> db.collection("scheduledExams").whereArrayContains("parentIds", uid)
            UserRole.TEACHER, UserRole.COUNSELOR -> db.collection("scheduledExams").whereArrayContains("teacherIds", uid)
            UserRole.COURSE_MANAGER -> db.collection("scheduledExams").whereEqualTo("managerId", uid)
        }
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(ScheduledExam::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.examDate }
                }
                .catch { emit(emptyList()) }
        )
    }

    suspend fun createScheduledExam(
        courseId: String,
        classId: String,
        className: String,
        managerId: String,
        creatorName: String,
        publisher: String,
        bookletName: String,
        examType: String,
        examDate: String,
        examTime: String,
        studentIds: List<String>,
        parentIds: List<String>,
        teacherIds: List<String>
    ): Result<Unit> {
        val path = "scheduledExams"
        return try {
            val uid = requireUserId()
            val sIds = studentIds.filter { it.isNotBlank() }.distinct().take(200)
            val pIds = parentIds.filter { it.isNotBlank() }.distinct().take(200)
            val tIds = (teacherIds + uid).filter { it.isNotBlank() }.distinct().take(50)
            val safePub = publisher.trim().take(100)
            val safeBooklet = bookletName.trim().take(120)
            val safeDate = examDate.trim().take(30)
            val safeTime = examTime.trim().take(16).ifBlank { "10:00" }
            val safeType = examType.trim().take(40).ifBlank { "TYT" }

            db.collection(path).document().set(
                mapOf(
                    "courseId" to courseId.take(128),
                    "classId" to classId.take(128),
                    "className" to className.take(80),
                    "managerId" to managerId.take(128),
                    "creatorId" to uid,
                    "publisher" to safePub,
                    "bookletName" to safeBooklet,
                    "examType" to safeType,
                    "examDate" to safeDate,
                    "examTime" to safeTime,
                    "studentIds" to sIds,
                    "parentIds" to pIds,
                    "teacherIds" to tIds,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            (sIds + pIds + tIds).distinct().forEach { rid ->
                sendTypedNotification(
                    recipientId = rid,
                    senderName = creatorName,
                    title = "Yaklaşan Deneme: $safePub $safeBooklet",
                    body = "$safeDate saat $safeTime tarihinde $safeType denemesi planlandı.",
                    type = "EXAM_REMINDER"
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteScheduledExam(examId: String): Result<Unit> {
        return try {
            requireUserId()
            db.collection("scheduledExams").document(examId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
