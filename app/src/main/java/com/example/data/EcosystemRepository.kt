package com.example.data

import android.util.Log
import com.example.model.AdminConfig
import com.example.model.AppointmentItem
import com.example.model.AppointmentStatus
import com.example.model.AuditLogEntry
import com.example.model.CounselingRecord
import com.example.model.CounselorAvailability
import com.example.model.Course
import com.example.model.GradePromotionEngine
import com.example.model.GradeStage
import com.example.model.PromotionCandidate
import com.example.model.StudentSummary
import com.example.model.StudySessionItem
import com.example.model.SupportMessage
import com.example.model.SupportPriority
import com.example.model.SupportStatus
import com.example.model.SupportTicket
import com.example.model.SystemErrorLog
import com.example.model.TimetableConflictChecker
import com.example.model.TimetableEntry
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
import java.util.UUID

/**
 * Modular Firestore repository for the expanded ecosystem:
 * - Developer Admin governance (role management, suspension, course control, audit logs, error logs, idempotent grade promotion)
 * - Counselor availability, appointments (conflict-checked), private counseling records
 * - Shared weekly timetables (conflict-checked) & study sessions (etüt)
 * - In-app Support Center (tickets & real-time messages)
 * - Course branch & subject-mapped teacher / counselor class assignments
 */
class EcosystemRepository(private val db: FirebaseFirestore) {

    private val auth get() = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("Oturum bulunamadı.")

    private suspend fun sendNotification(
        recipientId: String,
        senderName: String,
        title: String,
        body: String,
        type: String = "GENERAL"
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

    // --- Audit Logs & System Errors ---
    suspend fun logAudit(
        actorName: String,
        actorRole: String,
        action: String,
        targetType: String,
        targetId: String,
        details: String,
        result: String = "SUCCESS"
    ) {
        val uid = auth.currentUser?.uid ?: return
        runCatching {
            db.collection("auditLogs").document().set(
                mapOf(
                    "actorId" to uid,
                    "actorName" to actorName.take(100),
                    "actorRole" to actorRole.take(40),
                    "action" to action.take(80),
                    "targetType" to targetType.take(40),
                    "targetId" to targetId.take(128),
                    "details" to details.take(400),
                    "result" to result.take(20),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    suspend fun logSystemError(screen: String, code: String, message: String) {
        val uid = auth.currentUser?.uid.orEmpty()
        runCatching {
            db.collection("systemErrors").document().set(
                mapOf(
                    "userId" to uid,
                    "screen" to screen.take(80),
                    "code" to code.take(40),
                    "message" to message.take(400),
                    "resolved" to false,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    fun observeAuditLogs(): Flow<List<AuditLogEntry>> = flow {
        emitAll(
            db.collection("auditLogs").snapshots()
                .map { snap ->
                    snap.toObjects(AuditLogEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                        .take(100)
                }
                .catch { emit(emptyList()) }
        )
    }

    fun observeSystemErrors(): Flow<List<SystemErrorLog>> = flow {
        emitAll(
            db.collection("systemErrors").snapshots()
                .map { snap ->
                    snap.toObjects(SystemErrorLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                        .take(100)
                }
                .catch { emit(emptyList()) }
        )
    }

    suspend fun resolveSystemError(errorId: String): Result<Unit> = runCatching {
        db.collection("systemErrors").document(errorId).update("resolved", true).await()
    }

    // --- Developer Admin: Users, Courses, Grade Promotion ---
    suspend fun updateUserRole(targetUser: UserProfile, newRole: UserRole): Result<Unit> = try {
        requireUserId()
        val uid = targetUser.userId.ifBlank { targetUser.id }
        val stage = if (newRole == UserRole.STUDENT) GradeStage.fromGrade(targetUser.gradeLevel.takeIf { it in 5..12 } ?: 9) else GradeStage.NONE
        val grade = if (newRole == UserRole.STUDENT) targetUser.gradeLevel.takeIf { it in 5..12 } ?: 9 else 0
        db.collection("users").document(uid).update(
            mapOf(
                "role" to newRole.name,
                "gradeLevel" to grade,
                "gradeStage" to stage.name,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        logAudit(
            actorName = AdminConfig.DEVELOPER_ADMIN_NAME,
            actorRole = "DEVELOPER",
            action = "ROLE_CHANGE",
            targetType = "user",
            targetId = uid,
            details = "${targetUser.displayName}: ${targetUser.parsedRole.label} -> ${newRole.label}"
        )
        sendNotification(uid, AdminConfig.DEVELOPER_ADMIN_NAME, "Hesap rolünüz güncellendi", "Yeni rolünüz: ${newRole.label}", "GENERAL")
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.e(TAG, "updateUserRole failed", e)
        Result.failure(e)
    }

    suspend fun setUserSuspended(targetUser: UserProfile, suspended: Boolean, reason: String): Result<Unit> = try {
        requireUserId()
        val uid = targetUser.userId.ifBlank { targetUser.id }
        db.collection("users").document(uid).update(
            mapOf(
                "suspended" to suspended,
                "suspensionReason" to if (suspended) reason.trim().take(300) else "",
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        logAudit(
            actorName = AdminConfig.DEVELOPER_ADMIN_NAME,
            actorRole = "DEVELOPER",
            action = if (suspended) "USER_SUSPEND" else "USER_RESTORE",
            targetType = "user",
            targetId = uid,
            details = "${targetUser.displayName} (${if (suspended) reason.ifBlank { "Askıya alındı" } else "Erişim açıldı"})"
        )
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun loadAllCoursesForAdmin(): Result<List<Course>> = try {
        requireUserId()
        val list = db.collection("courses").get().await()
            .toObjects(Course::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedBy { it.name.lowercase() }
        Result.success(list)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun setCourseDisabled(course: Course, disabled: Boolean): Result<Unit> = try {
        requireUserId()
        db.collection("courses").document(course.id).update(
            mapOf(
                "disabled" to disabled,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        logAudit(
            actorName = AdminConfig.DEVELOPER_ADMIN_NAME,
            actorRole = "DEVELOPER",
            action = if (disabled) "COURSE_DISABLE" else "COURSE_ENABLE",
            targetType = "course",
            targetId = course.id,
            details = course.name
        )
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun createCourseByAdmin(name: String, managerId: String, branchName: String): Result<Course> = try {
        val adminUid = requireUserId()
        val targetManager = managerId.ifBlank { adminUid }
        val joinCode = Curriculum.generateCode("KRS")
        val ref = db.collection("courses").document()
        val branches = if (branchName.isNotBlank()) listOf(branchName.trim()) else listOf("Merkez")
        ref.set(
            mapOf(
                "name" to name.trim().take(120),
                "managerId" to targetManager,
                "joinCode" to joinCode,
                "branches" to branches,
                "disabled" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        logAudit(AdminConfig.DEVELOPER_ADMIN_NAME, "DEVELOPER", "COURSE_CREATE", "course", ref.id, "$name ($joinCode)")
        Result.success(Course(id = ref.id, name = name.trim(), managerId = targetManager, joinCode = joinCode, branches = branches))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun executeGradePromotions(candidates: List<PromotionCandidate>): Result<Int> = try {
        requireUserId()
        val today = GradePromotionEngine.todayDate()
        var promoted = 0
        for (c in candidates) {
            val userRef = db.collection("users").document(c.userId)
            val snap = userRef.get().await()
            val existingPeriod = snap.getString("lastPromotionPeriod").orEmpty()
            if (existingPeriod == c.periodKey) continue // Idempotent safeguard!
            @Suppress("UNCHECKED_CAST")
            val oldHistory = (snap.get("gradeHistory") as? List<String>).orEmpty()
            val entry = if (c.willGraduate) {
                "${c.currentGrade}. Sınıf -> Mezun ($today)"
            } else {
                "${c.currentGrade}. Sınıf -> ${c.nextGrade}. Sınıf ($today)"
            }
            userRef.update(
                mapOf(
                    "gradeLevel" to c.nextGrade,
                    "gradeStage" to if (c.willGraduate) GradeStage.NONE.name else GradeStage.fromGrade(c.nextGrade).name,
                    "graduated" to c.willGraduate,
                    "lastPromotedAt" to today,
                    "nextPromotionDate" to c.nextPromotionDate,
                    "lastPromotionPeriod" to c.periodKey,
                    "gradeHistory" to (oldHistory + entry).takeLast(25),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            if (!c.willGraduate && c.nextGrade in 5..12) {
                runCatching {
                    val sumRef = db.collection("studentSummaries").document(c.userId)
                    if (sumRef.get().await().exists()) {
                        sumRef.update(
                            mapOf(
                                "gradeLevel" to c.nextGrade,
                                "gradeStage" to GradeStage.fromGrade(c.nextGrade).name,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    }
                }
            }
            sendNotification(
                recipientId = c.userId,
                senderName = AdminConfig.DEVELOPER_ADMIN_NAME,
                title = if (c.willGraduate) "Mezuniyet durumunuz güncellendi" else "Sınıfınız yükseltildi",
                body = if (c.willGraduate) "12. sınıfı tamamladığınız için durumunuz Mezun olarak güncellendi." else "Yeni sınıf seviyeniz: ${c.nextGrade}. Sınıf",
                type = "GENERAL"
            )
            promoted++
        }
        logAudit(
            actorName = AdminConfig.DEVELOPER_ADMIN_NAME,
            actorRole = "DEVELOPER",
            action = "GRADE_PROMOTION_BATCH",
            targetType = "system",
            targetId = GradePromotionEngine.buildPeriodKey(),
            details = "$promoted öğrenci yükseltildi/mezun edildi."
        )
        Result.success(promoted)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        logSystemError("DeveloperAdmin", "PROMO_FAIL", e.localizedMessage ?: "Sınıf yükseltme hatası")
        Result.failure(e)
    }

    // --- Course Branch, Counselor & Subject-Teacher Assignment ---
    suspend fun updateCourseBranches(courseId: String, branches: List<String>): Result<Unit> = runCatching {
        db.collection("courses").document(courseId).update(
            mapOf(
                "branches" to branches.map { it.trim() }.filter { it.isNotBlank() }.distinct().take(50),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    suspend fun assignCounselorToClass(
        courseId: String,
        classId: String,
        counselorId: String,
        counselorName: String,
        managerName: String
    ): Result<Unit> = try {
        db.collection("courses").document(courseId).collection("classes").document(classId).update(
            mapOf(
                "counselorId" to counselorId,
                "counselorName" to counselorName,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        logAudit(managerName, "COURSE_MANAGER", "ASSIGN_COUNSELOR", "class", classId, "Rehber: $counselorName")
        if (counselorId.isNotBlank()) {
            sendNotification(counselorId, managerName, "Rehber öğretmen ataması", "Bir sınıfa rehber öğretmen olarak atandınız.", "TEACHER_ASSIGN")
        }
        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun assignTeacherSubjectToClass(
        courseId: String,
        classId: String,
        teacherId: String,
        subject: String,
        currentSubjects: Map<String, String>
    ): Result<Unit> = runCatching {
        val updated = currentSubjects.toMutableMap().apply { put(teacherId, subject.trim().take(50)) }
        db.collection("courses").document(courseId).collection("classes").document(classId).update(
            mapOf(
                "teacherSubjects" to updated,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    fun observeCounselorClasses(courseId: String, counselorId: String): Flow<List<com.example.model.CourseClass>> = flow {
        if (courseId.isBlank() || counselorId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            db.collection("courses").document(courseId).collection("classes")
                .whereEqualTo("counselorId", counselorId)
                .snapshots()
                .map { snap -> snap.toObjects(com.example.model.CourseClass::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { emit(emptyList()) }
        )
    }

    fun observeCourseClassesForStudent(courseId: String, studentId: String): Flow<List<com.example.model.CourseClass>> = flow {
        if (courseId.isBlank() || studentId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            db.collection("courses").document(courseId).collection("classes")
                .whereArrayContains("studentIds", studentId)
                .snapshots()
                .map { snap -> snap.toObjects(com.example.model.CourseClass::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { emit(emptyList()) }
        )
    }

    fun observeCounselorStudents(courseId: String): Flow<List<StudentSummary>> = flow {
        if (courseId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            db.collection("studentSummaries")
                .whereEqualTo("courseId", courseId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(StudentSummary::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.displayName.lowercase() }
                }
                .catch { emit(emptyList()) }
        )
    }

    // --- Counselor Availability, Appointments (conflict-checked!) & Private Records ---
    fun observeAvailabilityForCourse(courseId: String): Flow<List<CounselorAvailability>> = flow {
        if (courseId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            db.collection("counselorAvailability")
                .whereEqualTo("courseId", courseId)
                .snapshots()
                .map { snap -> snap.toObjects(CounselorAvailability::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { emit(emptyList()) }
        )
    }

    suspend fun saveCounselorAvailability(avail: CounselorAvailability): Result<Unit> = try {
        val uid = requireUserId()
        val cid = avail.counselorId.ifBlank { uid }
        db.collection("counselorAvailability").document(cid).set(
            mapOf(
                "counselorId" to cid,
                "counselorName" to avail.counselorName.take(100),
                "courseId" to avail.courseId,
                "managerId" to avail.managerId,
                "branch" to avail.branch.take(60),
                "weeklySchedule" to avail.weeklySchedule,
                "availableSlots" to avail.availableSlots,
                "closedDates" to avail.closedDates,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }

    fun observeAppointments(uid: String, role: UserRole): Flow<List<AppointmentItem>> = flow {
        val query = when (role) {
            UserRole.STUDENT -> db.collection("appointments").whereEqualTo("studentId", uid)
            UserRole.PARENT -> db.collection("appointments").whereArrayContains("parentIds", uid)
            UserRole.COUNSELOR -> db.collection("appointments").whereEqualTo("counselorId", uid)
            UserRole.COURSE_MANAGER -> db.collection("appointments").whereEqualTo("managerId", uid)
            UserRole.TEACHER -> {
                // Branch teachers CANNOT access counselor appointments!
                emit(emptyList())
                return@flow
            }
        }
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(AppointmentItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { emit(emptyList()) }
        )
    }

    suspend fun requestAppointment(
        courseId: String,
        classId: String,
        className: String,
        managerId: String,
        counselorId: String,
        counselorName: String,
        studentName: String,
        parentIds: List<String>,
        date: String,
        timeSlot: String,
        topic: String,
        description: String
    ): Result<Unit> = try {
        val uid = requireUserId()
        val slotKey = "${counselorId}_${date.trim()}_${timeSlot.trim()}"
        // Conflict check: prevent double booking for same counselor/date/timeSlot
        val existing = db.collection("appointments")
            .whereEqualTo("counselorId", counselorId)
            .whereEqualTo("slotKey", slotKey)
            .get().await()
        val clash = existing.documents.any {
            val st = it.getString("status").orEmpty()
            st == "PENDING" || st == "APPROVED" || st == "RESCHEDULED"
        }
        if (clash) {
            return Result.failure(IllegalStateException("Bu tarih ve saatte rehber öğretmenin başka bir randevusu bulunuyor."))
        }
        val ref = db.collection("appointments").document(UUID.randomUUID().toString())
        ref.set(
            mapOf(
                "courseId" to courseId,
                "classId" to classId,
                "className" to className,
                "managerId" to managerId,
                "counselorId" to counselorId,
                "counselorName" to counselorName,
                "studentId" to uid,
                "studentName" to studentName,
                "parentIds" to parentIds.distinct(),
                "date" to date.trim(),
                "timeSlot" to timeSlot.trim(),
                "slotKey" to slotKey,
                "topic" to topic.trim().take(120),
                "description" to description.trim().take(400),
                "status" to AppointmentStatus.PENDING.name,
                "suggestedSlot" to "",
                "verifiedByManager" to false,
                "studentFeedback" to "",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        sendNotification(counselorId, studentName, "Yeni randevu talebi", "$studentName • $date $timeSlot ($topic)", "GENERAL")
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun updateAppointmentStatus(
        item: AppointmentItem,
        newStatus: AppointmentStatus,
        suggestedSlot: String = ""
    ): Result<Unit> = try {
        val uid = requireUserId()
        db.collection("appointments").document(item.id).update(
            mapOf(
                "status" to newStatus.name,
                "suggestedSlot" to suggestedSlot.trim().take(60),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        val msg = "$uid • ${item.date} ${item.timeSlot} durumu: ${newStatus.label}" +
            if (suggestedSlot.isNotBlank()) " (Önerilen: $suggestedSlot)" else ""
        if (uid == item.counselorId) {
            sendNotification(item.studentId, item.counselorName, "Randevu güncellendi: ${newStatus.label}", "${item.date} ${item.timeSlot}", "GENERAL")
            item.parentIds.forEach { pid ->
                sendNotification(pid, item.counselorName, "Rehberlik randevusu: ${newStatus.label}", "${item.studentName} • ${item.date} ${item.timeSlot}", "GENERAL")
            }
        } else {
            sendNotification(item.counselorId, item.studentName, "Randevu: ${newStatus.label}", msg, "GENERAL")
        }
        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun verifyAppointmentByManager(itemId: String, verified: Boolean): Result<Unit> = runCatching {
        db.collection("appointments").document(itemId).update(
            mapOf("verifiedByManager" to verified, "updatedAt" to FieldValue.serverTimestamp())
        ).await()
    }

    // Strictly PRIVATE counseling notes — counselor owner only!
    fun observeCounselingRecords(counselorId: String): Flow<List<CounselingRecord>> = flow {
        if (counselorId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            db.collection("counselingRecords")
                .whereEqualTo("counselorId", counselorId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(CounselingRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { emit(emptyList()) }
        )
    }

    suspend fun saveCounselingRecord(
        courseId: String,
        classId: String,
        counselorName: String,
        studentId: String,
        studentName: String,
        meetingDate: String,
        privateNotes: String,
        nextSteps: String,
        shareableSummary: String
    ): Result<Unit> = try {
        val uid = requireUserId()
        val ref = db.collection("counselingRecords").document()
        ref.set(
            mapOf(
                "courseId" to courseId,
                "classId" to classId,
                "counselorId" to uid,
                "counselorName" to counselorName,
                "studentId" to studentId,
                "studentName" to studentName,
                "meetingDate" to meetingDate.trim(),
                "privateNotes" to privateNotes.trim().take(2000),
                "nextSteps" to nextSteps.trim().take(500),
                "shareableSummary" to shareableSummary.trim().take(500),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        logAudit(counselorName, "COUNSELOR", "COUNSELING_RECORD_CREATE", "student", studentId, "Gizli görüşme kaydı oluşturuldu.")
        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }

    // --- Shared Weekly Timetable (conflict-checked!) ---
    fun observeTimetable(uid: String, role: UserRole): Flow<List<TimetableEntry>> = flow {
        val query = when (role) {
            UserRole.STUDENT -> db.collection("timetables").whereArrayContains("studentIds", uid)
            UserRole.PARENT -> {
                emit(emptyList())
                return@flow
            }
            UserRole.TEACHER, UserRole.COUNSELOR -> db.collection("timetables").whereEqualTo("teacherId", uid)
            UserRole.COURSE_MANAGER -> db.collection("timetables").whereEqualTo("managerId", uid)
        }
        emitAll(
            query.snapshots()
                .map { snap -> snap.toObjects(TimetableEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { emit(emptyList()) }
        )
    }

    suspend fun addTimetableEntry(
        entry: TimetableEntry,
        existingEntries: List<TimetableEntry>,
        actorName: String
    ): Result<Unit> = try {
        val conflict = TimetableConflictChecker.findConflict(entry, existingEntries)
        if (conflict != null) {
            return Result.failure(
                IllegalStateException("Çakışma tespit edildi: ${conflict.dayOfWeek} ${conflict.startTime}-${conflict.endTime} (${conflict.className} - ${conflict.subject})")
            )
        }
        val ref = db.collection("timetables").document()
        ref.set(
            mapOf(
                "courseId" to entry.courseId,
                "classId" to entry.classId,
                "className" to entry.className,
                "managerId" to entry.managerId,
                "teacherId" to entry.teacherId,
                "teacherName" to entry.teacherName,
                "subject" to entry.subject.trim(),
                "room" to entry.room.trim(),
                "dayOfWeek" to entry.dayOfWeek,
                "startTime" to entry.startTime.trim(),
                "endTime" to entry.endTime.trim(),
                "studentIds" to entry.studentIds.distinct(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        val body = "${entry.dayOfWeek} ${entry.startTime}-${entry.endTime} • ${entry.subject} (${entry.room})"
        entry.studentIds.forEach { sid -> sendNotification(sid, actorName, "Ders programı güncellendi", body, "COURSE") }
        if (entry.teacherId.isNotBlank()) sendNotification(entry.teacherId, actorName, "Ders programı güncellendi", body, "COURSE")
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun deleteTimetableEntry(id: String): Result<Unit> = runCatching {
        db.collection("timetables").document(id).delete().await()
    }

    // --- Etüt / Study Sessions ---
    fun observeStudySessions(uid: String, role: UserRole): Flow<List<StudySessionItem>> = flow {
        val query = when (role) {
            UserRole.STUDENT -> db.collection("studySessions").whereArrayContains("studentIds", uid)
            UserRole.PARENT -> {
                emit(emptyList())
                return@flow
            }
            UserRole.TEACHER, UserRole.COUNSELOR -> db.collection("studySessions").whereEqualTo("teacherId", uid)
            UserRole.COURSE_MANAGER -> db.collection("studySessions").whereEqualTo("managerId", uid)
        }
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(StudySessionItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.date }
                }
                .catch { emit(emptyList()) }
        )
    }

    suspend fun createStudySession(
        item: StudySessionItem,
        targets: List<StudentSummary>
    ): Result<Unit> = try {
        val uid = requireUserId()
        val ref = db.collection("studySessions").document()
        val studentIds = targets.map { it.studentId }.distinct()
        ref.set(
            mapOf(
                "courseId" to item.courseId,
                "classId" to item.classId,
                "className" to item.className,
                "managerId" to item.managerId,
                "teacherId" to uid,
                "teacherName" to item.teacherName,
                "subject" to item.subject,
                "topic" to item.topic,
                "date" to item.date,
                "time" to item.time,
                "capacity" to item.capacity.coerceIn(1, 100),
                "studentIds" to studentIds,
                "enrolledStudentIds" to emptyList<String>(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        studentIds.forEach { sid ->
            sendNotification(sid, item.teacherName, "Yeni etüt: ${item.subject}", "${item.topic} • ${item.date} ${item.time}", "COURSE")
        }
        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun toggleStudySessionEnroll(item: StudySessionItem): Result<Boolean> = try {
        val uid = requireUserId()
        val current = item.enrolledStudentIds.toMutableList()
        val joined: Boolean
        if (uid in current) {
            current.remove(uid)
            joined = false
        } else {
            if (current.size >= item.capacity) {
                return Result.failure(IllegalStateException("Etüt kontenjanı dolmuştur."))
            }
            current.add(uid)
            joined = true
        }
        db.collection("studySessions").document(item.id).update(
            mapOf("enrolledStudentIds" to current, "updatedAt" to FieldValue.serverTimestamp())
        ).await()
        Result.success(joined)
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun deleteStudySession(id: String): Result<Unit> = runCatching {
        db.collection("studySessions").document(id).delete().await()
    }

    // --- In-App Support Center ---
    fun observeSupportTickets(uid: String, isAdmin: Boolean): Flow<List<SupportTicket>> = flow {
        val query = if (isAdmin) {
            db.collection("supportTickets")
        } else {
            db.collection("supportTickets").whereEqualTo("userId", uid)
        }
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(SupportTicket::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: it.createdAt?.seconds ?: 0L }
                }
                .catch { emit(emptyList()) }
        )
    }

    fun observeTicketMessages(ticketId: String): Flow<List<SupportMessage>> = flow {
        if (ticketId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            db.collection("supportTickets").document(ticketId).collection("messages").snapshots()
                .map { snap ->
                    snap.toObjects(SupportMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt?.seconds ?: Long.MAX_VALUE }
                }
                .catch { emit(emptyList()) }
        )
    }

    suspend fun createSupportTicket(
        userName: String,
        userEmail: String,
        userRole: UserRole,
        category: String,
        title: String,
        description: String
    ): Result<SupportTicket> = try {
        val uid = requireUserId()
        val code = Curriculum.generateCode("FRD")
        val ref = db.collection("supportTickets").document()
        ref.set(
            mapOf(
                "ticketCode" to code,
                "userId" to uid,
                "userName" to userName.trim().take(100),
                "userEmail" to userEmail.trim().take(150),
                "userRole" to userRole.name,
                "category" to category.trim().take(60),
                "title" to title.trim().take(120),
                "description" to description.trim().take(1500),
                "status" to SupportStatus.NEW.name,
                "priority" to SupportPriority.NORMAL.name,
                "unreadForAdmin" to true,
                "unreadForUser" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        ref.collection("messages").document().set(
            mapOf(
                "ticketId" to ref.id,
                "senderId" to uid,
                "senderName" to userName.trim().take(100),
                "isFromAdmin" to false,
                "text" to description.trim().take(1500),
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(
            SupportTicket(
                id = ref.id,
                ticketCode = code,
                userId = uid,
                userName = userName,
                userEmail = userEmail,
                userRole = userRole.name,
                category = category,
                title = title,
                description = description
            )
        )
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun sendSupportMessage(
        ticket: SupportTicket,
        senderName: String,
        isFromAdmin: Boolean,
        text: String
    ): Result<Unit> = try {
        val uid = requireUserId()
        val ref = db.collection("supportTickets").document(ticket.id)
        ref.collection("messages").document().set(
            mapOf(
                "ticketId" to ticket.id,
                "senderId" to uid,
                "senderName" to senderName.trim().take(100),
                "isFromAdmin" to isFromAdmin,
                "text" to text.trim().take(1500),
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()
        ref.update(
            mapOf(
                "unreadForAdmin" to !isFromAdmin,
                "unreadForUser" to isFromAdmin,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        if (isFromAdmin) {
            sendNotification(
                recipientId = ticket.userId,
                senderName = AdminConfig.DEVELOPER_ADMIN_NAME,
                title = "Destek yanıtı (${ticket.ticketCode})",
                body = text.trim().take(180),
                type = "GENERAL"
            )
        }
        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun updateTicketStatus(
        ticket: SupportTicket,
        status: SupportStatus,
        priority: SupportPriority
    ): Result<Unit> = try {
        db.collection("supportTickets").document(ticket.id).update(
            mapOf(
                "status" to status.name,
                "priority" to priority.name,
                "unreadForAdmin" to false,
                "unreadForUser" to true,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        sendNotification(
            recipientId = ticket.userId,
            senderName = AdminConfig.DEVELOPER_ADMIN_NAME,
            title = "Destek talebi: ${status.label}",
            body = "${ticket.ticketCode} • ${ticket.title}",
            type = "GENERAL"
        )
        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }

    companion object {
        private const val TAG = "EcosystemRepo"
    }
}
