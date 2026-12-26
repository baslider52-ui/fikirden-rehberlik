package com.example.data

import android.content.Context
import com.example.R
import com.example.core.OperationType
import com.example.core.QrHelper
import com.example.core.handleFirestoreError
import com.example.model.AppNotification
import com.example.model.BulkExam
import com.example.model.ChatMessageDoc
import com.example.model.ChatThread
import com.example.model.Course
import com.example.model.CourseClass
import com.example.model.CourseTeacher
import com.example.model.ExamSummary
import com.example.model.GradeStage
import com.example.model.PrivateQuestion
import com.example.model.ResourceBook
import com.example.model.StudentSummary
import com.example.model.UserProfile
import com.example.model.UserRole
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class FikirdenRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Firestore işlemi için Google ile giriş yapmalısınız.")

    private fun <T> Flow<T>.handleStreamError(op: OperationType, path: String, expectedUid: String): Flow<T> =
        catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val toLog = firestoreError ?: (error as? Exception)
            if (toLog != null && auth.currentUser?.uid == expectedUid) {
                handleFirestoreError(toLog, op, path)
            }
            throw error
        }

    // --- User Profile ---
    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snap -> snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleStreamError(OperationType.GET, path, userId)
        )
    }

    suspend fun upsertUserProfile(
        displayName: String,
        email: String,
        role: UserRole,
        gradeLevel: Int,
        branch: String = ""
    ): Result<UserProfile> {
        var docPath = "users/unknown"
        return try {
            val uid = requireUserId()
            docPath = "users/$uid"
            val docRef = db.collection("users").document(uid)
            val existing = docRef.get().await()
            val stage = if (role == UserRole.STUDENT) GradeStage.fromGrade(gradeLevel) else GradeStage.NONE
            val safeGrade = if (role == UserRole.STUDENT) gradeLevel.coerceIn(5, 12) else 0
            val safeName = displayName.trim().take(100).ifBlank { "Kullanıcı" }
            val safeEmail = email.trim().take(150)
            val safeBranch = branch.trim().take(80)

            if (existing.exists()) {
                val updates = mutableMapOf<String, Any>(
                    "displayName" to safeName,
                    "lastActiveAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (safeBranch.isNotBlank() || role == UserRole.TEACHER || role == UserRole.COUNSELOR) {
                    updates["branch"] = safeBranch
                }
                docRef.update(updates).await()
            } else {
                val linkCode = if (role == UserRole.STUDENT) Curriculum.generateCode("FR") else ""
                val today = com.example.model.GradePromotionEngine.todayDate()
                val nextPromo = if (role == UserRole.STUDENT) {
                    com.example.model.GradePromotionEngine.computeNextPromotionDate(today, 12)
                } else ""
                val history = if (role == UserRole.STUDENT) {
                    listOf("Başlangıç: $safeGrade. Sınıf ($today)")
                } else emptyList()
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "email" to safeEmail,
                    "role" to role.name,
                    "gradeLevel" to safeGrade,
                    "gradeStage" to stage.name,
                    "linkCode" to linkCode,
                    "branch" to safeBranch,
                    "parentIds" to emptyList<String>(),
                    "linkedStudentIds" to emptyList<String>(),
                    "suspended" to false,
                    "suspensionReason" to "",
                    "initialGradeLevel" to safeGrade,
                    "gradeStartDate" to if (role == UserRole.STUDENT) today else "",
                    "lastPromotedAt" to "",
                    "nextPromotionDate" to nextPromo,
                    "lastPromotionPeriod" to "",
                    "graduated" to false,
                    "gradeHistory" to history,
                    "lastActiveAt" to FieldValue.serverTimestamp(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()

                if (role == UserRole.STUDENT && linkCode.isNotBlank()) {
                    db.collection("linkCodes").document(linkCode).set(
                        mapOf(
                            "studentId" to uid,
                            "studentName" to safeName,
                            "gradeLevel" to safeGrade,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                    ensureStudentSummary(uid, safeName, safeGrade, stage)
                }
            }
            val refreshed = docRef.get().await()
                .toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: UserProfile(
                    userId = uid,
                    displayName = safeName,
                    email = safeEmail,
                    role = role.name,
                    gradeLevel = safeGrade,
                    gradeStage = stage.name,
                    branch = safeBranch
                )
            Result.success(refreshed)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    private suspend fun ensureStudentSummary(uid: String, name: String, gradeLevel: Int, stage: GradeStage) {
        val summaryRef = db.collection("studentSummaries").document(uid)
        val snap = summaryRef.get().await()
        if (!snap.exists()) {
            summaryRef.set(
                mapOf(
                    "studentId" to uid,
                    "displayName" to name,
                    "gradeLevel" to gradeLevel.coerceIn(5, 12),
                    "gradeStage" to if (stage == GradeStage.NONE) GradeStage.HIGH_SCHOOL.name else stage.name,
                    "averageNet" to 0.0,
                    "lastExamNet" to 0.0,
                    "lastExamName" to "",
                    "classRank" to 0,
                    "courseRank" to 0,
                    "generalEvaluation" to "Henüz deneme kaydı girilmedi. İlk denemenizi ekleyerek gelişim takibini başlatın.",
                    "parentIds" to emptyList<String>(),
                    "teacherIds" to emptyList<String>(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    suspend fun syncStudentSummaryStats(
        lastExamNet: Double,
        lastExamName: String,
        averageNet: Double
    ) {
        runCatching {
            val uid = requireUserId()
            db.collection("studentSummaries").document(uid).update(
                mapOf(
                    "lastExamNet" to lastExamNet,
                    "lastExamName" to lastExamName.trim().take(120),
                    "averageNet" to averageNet,
                    "generalEvaluation" to "Son deneme: ${Curriculum.formatNet(lastExamNet)} net • Genel ortalama: ${Curriculum.formatNet(averageNet)} net.",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    suspend fun syncStudentSummaryGrade(gradeLevel: Int) {
        runCatching {
            val uid = requireUserId()
            val safeGrade = gradeLevel.coerceIn(5, 12)
            val stage = GradeStage.fromGrade(safeGrade)
            db.collection("studentSummaries").document(uid).update(
                mapOf(
                    "gradeLevel" to safeGrade,
                    "gradeStage" to stage.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    // --- Resource Books (Owner Only) ---
    fun observeResourceBooks(userId: String): Flow<List<ResourceBook>> = flow {
        val path = "users/$userId/resourceBooks"
        emitAll(
            db.collection("users").document(userId).collection("resourceBooks")
                .snapshots()
                .map { snap -> snap.toObjects(ResourceBook::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleStreamError(OperationType.LIST, path, userId)
        )
    }

    suspend fun addResourceBook(
        title: String,
        publisher: String,
        subject: String,
        totalTests: Int,
        totalQuestions: Int
    ): Result<Unit> {
        var docPath = "users/unknown/resourceBooks"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("resourceBooks").document()
            docPath = ref.path
            val safeTests = totalTests.coerceIn(1, 500)
            val safeQuestions = totalQuestions.coerceIn(1, 20000)
            ref.set(
                mapOf(
                    "userId" to uid,
                    "title" to title.trim().take(120),
                    "publisher" to publisher.trim().take(80),
                    "subject" to subject.trim().take(60),
                    "totalTests" to safeTests,
                    "completedTests" to 0,
                    "totalQuestions" to safeQuestions,
                    "solvedQuestions" to 0,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateBookProgress(
        bookId: String,
        completedTests: Int,
        totalTests: Int,
        solvedQuestions: Int,
        totalQuestions: Int
    ): Result<Unit> {
        var docPath = "users/unknown/resourceBooks/$bookId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("resourceBooks").document(bookId)
            docPath = ref.path
            ref.update(
                mapOf(
                    "completedTests" to completedTests.coerceIn(0, totalTests),
                    "solvedQuestions" to solvedQuestions.coerceIn(0, totalQuestions),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    // --- Private Questions (Strictly Owner Only) ---
    fun observePrivateQuestions(userId: String): Flow<List<PrivateQuestion>> = flow {
        val path = "users/$userId/privateQuestions"
        emitAll(
            db.collection("users").document(userId).collection("privateQuestions")
                .snapshots()
                .map { snap -> snap.toObjects(PrivateQuestion::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleStreamError(OperationType.LIST, path, userId)
        )
    }

    suspend fun savePrivateQuestionAnalysis(
        subject: String,
        topic: String,
        wrongAnswer: String,
        attachmentNames: List<String>,
        analysis: QuestionAnalysisResult
    ): Result<Unit> {
        var docPath = "users/unknown/privateQuestions"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("privateQuestions").document()
            docPath = ref.path
            val safeAttachments = attachmentNames.take(10)
            ref.set(
                mapOf(
                    "userId" to uid,
                    "subject" to subject.take(60),
                    "topic" to topic.take(120),
                    "studentWrongAnswer" to wrongAnswer.take(1000),
                    "attachmentNames" to safeAttachments,
                    "attachmentCount" to safeAttachments.size,
                    "correctAnswer" to analysis.correctAnswer.take(50),
                    "errorType" to analysis.errorType.take(100),
                    "solutionSummary" to analysis.solutionSummary.take(3000),
                    "explanation" to analysis.explanation.take(3000),
                    "studyRecommendations" to analysis.studyRecommendations.take(10),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    // --- Real-Time Notifications ---
    fun observeNotifications(userId: String): Flow<List<AppNotification>> = flow {
        val path = "users/$userId/notifications"
        emitAll(
            db.collection("users").document(userId).collection("notifications")
                .snapshots()
                .map { snap ->
                    snap.toObjects(AppNotification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .handleStreamError(OperationType.LIST, path, userId)
        )
    }

    suspend fun sendNotification(
        recipientId: String,
        senderName: String,
        title: String,
        body: String,
        type: String = "GENERAL"
    ): Result<Unit> {
        val cleanRecipient = recipientId.trim()
        val uid = auth.currentUser?.uid ?: return Result.success(Unit)
        if (cleanRecipient.isBlank() || cleanRecipient == uid) return Result.success(Unit)
        val safeType = if (type in setOf("EXAM", "COURSE", "PARENT_LINK", "TEACHER_ASSIGN", "GENERAL")) type else "GENERAL"
        val safeTitle = title.trim().take(120).ifBlank { "Bildirim" }
        val safeBody = body.trim().take(320).ifBlank { safeTitle }
        return try {
            db.collection("users").document(cleanRecipient).collection("notifications").document()
                .set(
                    mapOf(
                        "recipientId" to cleanRecipient,
                        "senderId" to uid,
                        "senderName" to senderName.trim().take(100),
                        "title" to safeTitle,
                        "body" to safeBody,
                        "type" to safeType,
                        "read" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun markNotificationRead(notificationId: String) {
        val uid = auth.currentUser?.uid ?: return
        if (notificationId.isBlank()) return
        runCatching {
            db.collection("users").document(uid).collection("notifications").document(notificationId)
                .update(
                    mapOf(
                        "read" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
        }
    }

    suspend fun markAllNotificationsRead(notificationIds: List<String>) {
        val uid = auth.currentUser?.uid ?: return
        notificationIds.filter { it.isNotBlank() }.take(100).forEach { id ->
            runCatching {
                db.collection("users").document(uid).collection("notifications").document(id)
                    .update(
                        mapOf(
                            "read" to true,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
            }
        }
    }

    // --- Strictly Private AI Chat History ---
    fun observeChatThreads(userId: String): Flow<List<ChatThread>> = flow {
        val path = "users/$userId/chatThreads"
        emitAll(
            db.collection("users").document(userId).collection("chatThreads")
                .snapshots()
                .map { snap ->
                    snap.toObjects(ChatThread::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.toDate()?.time ?: it.createdAt?.toDate()?.time ?: 0L }
                }
                .handleStreamError(OperationType.LIST, path, userId)
        )
    }

    fun observeThreadMessages(userId: String, threadId: String): Flow<List<ChatMessageDoc>> = flow {
        val path = "users/$userId/chatThreads/$threadId/messages"
        emitAll(
            db.collection("users").document(userId)
                .collection("chatThreads").document(threadId)
                .collection("messages")
                .snapshots()
                .map { snap ->
                    snap.toObjects(ChatMessageDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt?.toDate()?.time ?: Long.MAX_VALUE }
                }
                .handleStreamError(OperationType.LIST, path, userId)
        )
    }

    suspend fun createChatThread(title: String, preview: String): Result<String> {
        var docPath = "users/unknown/chatThreads"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("chatThreads").document()
            docPath = ref.path
            ref.set(
                mapOf(
                    "userId" to uid,
                    "title" to title.trim().take(120).ifBlank { "Yeni Sohbet" },
                    "preview" to preview.trim().take(240),
                    "messageCount" to 0,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun appendChatMessage(
        threadId: String,
        sender: String,
        text: String,
        attachmentNames: List<String> = emptyList(),
        hasError: Boolean = false,
        nextMessageCount: Int? = null
    ): Result<Unit> {
        var docPath = "users/unknown/chatThreads/$threadId/messages"
        return try {
            val uid = requireUserId()
            val safeSender = if (sender == "model") "model" else "user"
            val threadRef = db.collection("users").document(uid).collection("chatThreads").document(threadId)
            val msgRef = threadRef.collection("messages").document()
            docPath = msgRef.path
            val safeText = text.take(12000)
            msgRef.set(
                mapOf(
                    "userId" to uid,
                    "sender" to safeSender,
                    "text" to safeText,
                    "attachmentNames" to attachmentNames.take(10),
                    "hasError" to hasError,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            val threadUpdates = mutableMapOf<String, Any>(
                "preview" to safeText.replace("\n", " ").trim().take(240),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (nextMessageCount != null) {
                threadUpdates["messageCount"] = nextMessageCount.coerceIn(0, 5000)
            }
            runCatching { threadRef.update(threadUpdates).await() }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteChatThread(threadId: String): Result<Unit> {
        var docPath = "users/unknown/chatThreads/$threadId"
        return try {
            val uid = requireUserId()
            val threadRef = db.collection("users").document(uid).collection("chatThreads").document(threadId)
            docPath = threadRef.path
            val msgs = runCatching { threadRef.collection("messages").get().await() }.getOrNull()
            msgs?.documents?.forEach { doc ->
                runCatching { doc.reference.delete().await() }
            }
            threadRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- Shared Exam Summaries ---
    fun observeStudentExams(studentId: String): Flow<List<ExamSummary>> = flow {
        val path = "examSummaries"
        emitAll(
            db.collection(path)
                .whereEqualTo("studentId", studentId)
                .snapshots()
                .map { snap -> snap.toObjects(ExamSummary::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleStreamError(OperationType.LIST, path, auth.currentUser?.uid ?: studentId)
        )
    }

    fun observeExamsForParent(parentUid: String): Flow<List<ExamSummary>> = flow {
        val path = "examSummaries"
        emitAll(
            db.collection(path)
                .whereArrayContains("parentIds", parentUid)
                .snapshots()
                .map { snap -> snap.toObjects(ExamSummary::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleStreamError(OperationType.LIST, path, parentUid)
        )
    }

    suspend fun addExamSummary(exam: ExamSummary): Result<Unit> {
        val path = "examSummaries"
        return try {
            val uid = requireUserId()
            val ref = db.collection(path).document()
            val subjectMaps = exam.subjectResults.take(20).map { sr ->
                mapOf(
                    "subject" to sr.subject,
                    "correct" to sr.correct,
                    "wrong" to sr.wrong,
                    "blank" to sr.blank,
                    "net" to sr.net
                )
            }
            val liveSummary = runCatching {
                db.collection("studentSummaries").document(uid).get().await()
                    .toObject(StudentSummary::class.java)
            }.getOrNull()
            val resolvedCourseId = liveSummary?.courseId?.ifBlank { exam.courseId } ?: exam.courseId
            val resolvedClassId = liveSummary?.classId?.ifBlank { exam.classId } ?: exam.classId
            val resolvedManagerId = liveSummary?.managerId?.ifBlank { exam.managerId } ?: exam.managerId
            val resolvedParentIds = (exam.parentIds + liveSummary?.parentIds.orEmpty()).distinct().take(10)
            val resolvedTeacherIds = (exam.teacherIds + liveSummary?.teacherIds.orEmpty()).distinct().take(20)
            val payload = mapOf(
                "studentId" to uid,
                "studentName" to exam.studentName.ifBlank { "Öğrenci" }.take(100),
                "publisher" to exam.publisher.trim().take(100),
                "bookletName" to exam.bookletName.trim().take(120),
                "examDate" to exam.examDate.trim().take(30),
                "examType" to exam.examType.trim().take(40),
                "totalNet" to exam.totalNet,
                "totalCorrect" to exam.totalCorrect,
                "totalWrong" to exam.totalWrong,
                "totalBlank" to exam.totalBlank,
                "pdfAttachedName" to exam.pdfAttachedName.take(150).ifBlank { null },
                "subjectResults" to subjectMaps,
                "courseId" to resolvedCourseId.take(128).ifBlank { null },
                "classId" to resolvedClassId.take(128).ifBlank { null },
                "managerId" to resolvedManagerId.take(128).ifBlank { null },
                "parentIds" to resolvedParentIds,
                "teacherIds" to resolvedTeacherIds,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            ref.set(payload).await()
            val stuLabel = exam.studentName.ifBlank { "Öğrenci" }
            val examLabel = "${exam.publisher.trim()} · ${exam.bookletName.trim()}".trim(' ', '·')
            val notifBody = "$stuLabel $examLabel denemesinden ${Curriculum.formatNet(exam.totalNet)} net yaptı."
            resolvedParentIds.forEach { pid ->
                sendNotification(pid, stuLabel, "Yeni Deneme Sonucu", notifBody, "EXAM")
            }
            resolvedTeacherIds.forEach { tid ->
                sendNotification(tid, stuLabel, "Öğrenci Deneme Ekledi", notifBody, "EXAM")
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun syncStudentSharingLinksToExams(summary: StudentSummary) {
        val uid = auth.currentUser?.uid ?: return
        if (uid != summary.studentId) return
        val parentIds = summary.parentIds.distinct().take(10)
        val teacherIds = summary.teacherIds.distinct().take(20)
        val courseId = summary.courseId.take(128)
        val classId = summary.classId.take(128)
        val managerId = summary.managerId.take(128)
        runCatching {
            val snaps = db.collection("examSummaries")
                .whereEqualTo("studentId", uid)
                .get()
                .await()
            snaps.documents.forEach { doc ->
                val curParents = (doc.get("parentIds") as? List<*>)?.filterIsInstance<String>().orEmpty()
                val curTeachers = (doc.get("teacherIds") as? List<*>)?.filterIsInstance<String>().orEmpty()
                val curCourse = doc.getString("courseId").orEmpty()
                val curClass = doc.getString("classId").orEmpty()
                val curManager = doc.getString("managerId").orEmpty()
                val needsUpdate = curParents.toSet() != parentIds.toSet() ||
                    curTeachers.toSet() != teacherIds.toSet() ||
                    curCourse != courseId ||
                    curClass != classId ||
                    curManager != managerId
                if (needsUpdate) {
                    val updates = mutableMapOf<String, Any>(
                        "parentIds" to parentIds,
                        "teacherIds" to teacherIds,
                        "courseId" to courseId,
                        "classId" to classId,
                        "managerId" to managerId,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    runCatching { doc.reference.update(updates).await() }
                }
            }
        }
    }

    // --- Parent Link by Code ---
    suspend fun linkStudentByCode(rawCode: String, parentName: String = "Veli"): Result<String> {
        val code = QrHelper.parseLinkCode(rawCode)
        val path = "linkCodes/$code"
        return try {
            val parentUid = requireUserId()
            require(code.length >= 4) { "Geçersiz bağlantı kodu." }
            val codeSnap = db.collection("linkCodes").document(code).get().await()
            if (!codeSnap.exists()) {
                return Result.failure(IllegalArgumentException("Bu QR / bağlantı koduna ait öğrenci bulunamadı."))
            }
            val studentId = codeSnap.getString("studentId")
                ?: return Result.failure(IllegalStateException("Kod kaydı eksik."))
            val studentName = codeSnap.getString("studentName") ?: "Öğrenci"

            db.collection("studentSummaries").document(studentId)
                .update(
                    mapOf(
                        "parentIds" to FieldValue.arrayUnion(parentUid),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()

            db.collection("users").document(parentUid)
                .update(
                    mapOf(
                        "linkedStudentIds" to FieldValue.arrayUnion(studentId),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()

            sendNotification(
                recipientId = studentId,
                senderName = parentName,
                title = "Veli Hesabı Bağlandı",
                body = "${parentName.ifBlank { "Veliniz" }} hesabınızı QR/kod ile takip listesine ekledi.",
                type = "PARENT_LINK"
            )

            Result.success(studentName)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Course Join by Code ---
    suspend fun joinCourseByCode(rawCode: String, studentName: String = "Öğrenci"): Result<String> {
        val code = rawCode.trim().uppercase()
        val path = "joinCodes/$code"
        return try {
            val studentUid = requireUserId()
            require(code.length >= 4) { "Geçersiz kurs kodu." }
            val snap = db.collection("joinCodes").document(code).get().await()
            if (!snap.exists()) {
                return Result.failure(IllegalArgumentException("Bu katılım koduna ait kurs veya sınıf bulunamadı."))
            }
            val courseId = snap.getString("courseId") ?: return Result.failure(IllegalStateException("Kurs bilgisi eksik."))
            val classId = snap.getString("classId") ?: return Result.failure(IllegalStateException("Sınıf bilgisi eksik."))
            val courseName = snap.getString("courseName") ?: "Kurs"
            val className = snap.getString("className") ?: "Sınıf"
            val managerId = snap.getString("managerId") ?: ""

            val classRef = db.collection("courses").document(courseId).collection("classes").document(classId)
            var classTeacherIds: List<String> = emptyList()
            db.runTransaction { tx ->
                val classSnap = tx.get(classRef)
                val currentIds = (classSnap.get("studentIds") as? List<*>)
                    ?.filterIsInstance<String>()
                    ?: emptyList()
                classTeacherIds = (classSnap.get("teacherIds") as? List<*>)
                    ?.filterIsInstance<String>()
                    ?.take(20)
                    ?: emptyList()
                val updatedIds = if (studentUid in currentIds) currentIds else currentIds + studentUid
                tx.update(
                    classRef,
                    mapOf(
                        "studentIds" to updatedIds,
                        "studentCount" to updatedIds.size,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()

            db.collection("users").document(studentUid).update(
                mapOf(
                    "courseId" to courseId,
                    "classId" to classId,
                    "courseName" to courseName,
                    "className" to className,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            db.collection("studentSummaries").document(studentUid).update(
                mapOf(
                    "courseId" to courseId,
                    "classId" to classId,
                    "className" to className.take(80),
                    "managerId" to managerId,
                    "teacherIds" to classTeacherIds,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val safeName = studentName.ifBlank { "Bir öğrenci" }
            if (managerId.isNotBlank()) {
                sendNotification(
                    recipientId = managerId,
                    senderName = safeName,
                    title = "Yeni Öğrenci Katıldı",
                    body = "$safeName, $className sınıfına katılım koduyla eklendi.",
                    type = "COURSE"
                )
            }
            classTeacherIds.forEach { tid ->
                sendNotification(
                    recipientId = tid,
                    senderName = safeName,
                    title = "Sınıfınıza Yeni Öğrenci",
                    body = "$safeName, $className sınıfına katıldı.",
                    type = "COURSE"
                )
            }

            Result.success("$courseName · $className")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Student Leave Course & Regenerate Link Code ---
    suspend fun leaveCourse(profile: UserProfile): Result<Unit> {
        var docPath = "users/unknown"
        return try {
            val uid = requireUserId()
            docPath = "users/$uid"
            db.collection("users").document(uid).update(
                mapOf(
                    "courseId" to "",
                    "classId" to "",
                    "courseName" to "",
                    "className" to "",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            runCatching {
                db.collection("studentSummaries").document(uid).update(
                    mapOf(
                        "courseId" to "",
                        "classId" to "",
                        "className" to "",
                        "managerId" to "",
                        "teacherIds" to emptyList<String>(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun regenerateLinkCode(profile: UserProfile): Result<String> {
        var docPath = "users/unknown"
        return try {
            val uid = requireUserId()
            val newCode = Curriculum.generateCode("FR")
            val oldCode = profile.linkCode.trim().uppercase()
            docPath = "linkCodes/$newCode"
            db.collection("linkCodes").document(newCode).set(
                mapOf(
                    "studentId" to uid,
                    "studentName" to profile.displayName.ifBlank { "Öğrenci" }.take(100),
                    "gradeLevel" to profile.gradeLevel.coerceIn(5, 12),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            db.collection("users").document(uid).update(
                mapOf(
                    "linkCode" to newCode,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            if (oldCode.isNotBlank() && oldCode != newCode) {
                runCatching { db.collection("linkCodes").document(oldCode).delete().await() }
            }
            Result.success(newCode)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    // --- Manager Operations ---
    suspend fun createCourse(name: String): Result<Course> {
        val path = "courses"
        return try {
            val uid = requireUserId()
            val joinCode = Curriculum.generateCode("KR")
            val cleanName = name.trim().take(120)
            val ref = db.collection(path).document()
            ref.set(
                mapOf(
                    "name" to cleanName,
                    "managerId" to uid,
                    "joinCode" to joinCode,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            runCatching {
                db.collection("teacherJoinCodes").document(joinCode).set(
                    mapOf(
                        "courseId" to ref.id,
                        "courseName" to cleanName,
                        "managerId" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Course(id = ref.id, name = cleanName, managerId = uid, joinCode = joinCode))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun ensureTeacherJoinCode(course: Course) {
        val uid = auth.currentUser?.uid ?: return
        if (course.id.isBlank() || course.joinCode.isBlank() || course.managerId != uid) return
        val code = course.joinCode.trim().uppercase()
        runCatching {
            val ref = db.collection("teacherJoinCodes").document(code)
            if (!ref.get().await().exists()) {
                ref.set(
                    mapOf(
                        "courseId" to course.id,
                        "courseName" to course.name.trim().take(120).ifBlank { "Kurs" },
                        "managerId" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
        }
    }

    suspend fun regenerateTeacherJoinCode(course: Course): Result<String> {
        val path = "courses/${course.id}"
        return try {
            val uid = requireUserId()
            val newCode = Curriculum.generateCode("OG")
            db.collection("teacherJoinCodes").document(newCode).set(
                mapOf(
                    "courseId" to course.id,
                    "courseName" to course.name.trim().take(120).ifBlank { "Kurs" },
                    "managerId" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            db.collection("courses").document(course.id).update(
                mapOf(
                    "joinCode" to newCode,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            if (course.joinCode.isNotBlank() && course.joinCode != newCode) {
                runCatching { db.collection("teacherJoinCodes").document(course.joinCode).delete().await() }
            }
            Result.success(newCode)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun joinCourseAsTeacher(
        rawCode: String,
        displayName: String,
        branch: String
    ): Result<String> {
        val code = rawCode.trim().uppercase()
        val path = "teacherJoinCodes/$code"
        return try {
            val uid = requireUserId()
            require(code.length >= 4) { "Geçersiz öğretmen katılım kodu." }
            val codeSnap = db.collection("teacherJoinCodes").document(code).get().await()
            if (!codeSnap.exists()) {
                return Result.failure(IllegalArgumentException("Bu öğretmen katılım koduna ait kurs bulunamadı."))
            }
            val courseId = codeSnap.getString("courseId") ?: return Result.failure(IllegalStateException("Kurs bilgisi eksik."))
            val courseName = codeSnap.getString("courseName") ?: "Kurs"
            val managerId = codeSnap.getString("managerId") ?: return Result.failure(IllegalStateException("Yönetici bilgisi eksik."))
            val safeName = displayName.trim().take(100).ifBlank { "Öğretmen" }
            val safeBranch = branch.trim().take(80)

            val teacherRef = db.collection("courses").document(courseId).collection("teachers").document(uid)
            val existingTeacher = teacherRef.get().await()
            if (existingTeacher.exists()) {
                teacherRef.update(
                    mapOf(
                        "displayName" to safeName,
                        "branch" to safeBranch,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                teacherRef.set(
                    mapOf(
                        "teacherId" to uid,
                        "displayName" to safeName,
                        "branch" to safeBranch,
                        "courseId" to courseId,
                        "managerId" to managerId,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            db.collection("users").document(uid).update(
                mapOf(
                    "courseId" to courseId,
                    "courseName" to courseName.take(120),
                    "branch" to safeBranch,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            sendNotification(
                recipientId = managerId,
                senderName = safeName,
                title = "Yeni Öğretmen Katıldı",
                body = if (safeBranch.isNotBlank()) "$safeName ($safeBranch) kursunuza katıldı. Sınıflara atayabilirsiniz." else "$safeName kursunuza katıldı. Sınıflara atayabilirsiniz.",
                type = "TEACHER_ASSIGN"
            )

            Result.success(courseName)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeCourseTeachers(courseId: String, managerUid: String): Flow<List<CourseTeacher>> = flow {
        val path = "courses/$courseId/teachers"
        emitAll(
            db.collection("courses").document(courseId).collection("teachers")
                .whereEqualTo("managerId", managerUid)
                .snapshots()
                .map { snap -> snap.toObjects(CourseTeacher::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleStreamError(OperationType.LIST, path, managerUid)
        )
    }

    fun observeCourseClasses(courseId: String, managerUid: String): Flow<List<CourseClass>> = flow {
        val path = "courses/$courseId/classes"
        emitAll(
            db.collection("courses").document(courseId).collection("classes")
                .whereEqualTo("managerId", managerUid)
                .snapshots()
                .map { snap -> snap.toObjects(CourseClass::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleStreamError(OperationType.LIST, path, managerUid)
        )
    }

    suspend fun createCourseClass(
        courseId: String,
        courseName: String,
        name: String,
        gradeLevel: Int
    ): Result<CourseClass> {
        val path = "courses/$courseId/classes"
        return try {
            val uid = requireUserId()
            val joinCode = Curriculum.generateCode("FR")
            val cleanName = name.trim().take(80)
            val safeGrade = gradeLevel.coerceIn(5, 12)
            val ref = db.collection("courses").document(courseId).collection("classes").document()
            val payload = mapOf(
                "courseId" to courseId,
                "managerId" to uid,
                "name" to cleanName,
                "gradeLevel" to safeGrade,
                "joinCode" to joinCode,
                "teacherIds" to emptyList<String>(),
                "studentIds" to emptyList<String>(),
                "studentCount" to 0,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            db.collection("joinCodes").document(joinCode).set(
                mapOf(
                    "courseId" to courseId,
                    "classId" to ref.id,
                    "courseName" to courseName.trim().take(120).ifBlank { "Kurs" },
                    "className" to cleanName,
                    "managerId" to uid,
                    "gradeLevel" to safeGrade,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(
                CourseClass(
                    id = ref.id,
                    courseId = courseId,
                    managerId = uid,
                    name = cleanName,
                    gradeLevel = safeGrade,
                    joinCode = joinCode
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun regenerateClassJoinCode(
        courseId: String,
        courseName: String,
        cls: CourseClass
    ): Result<String> {
        val path = "courses/$courseId/classes/${cls.id}"
        return try {
            val uid = requireUserId()
            val newCode = Curriculum.generateCode("FR")
            db.collection("joinCodes").document(newCode).set(
                mapOf(
                    "courseId" to courseId,
                    "classId" to cls.id,
                    "courseName" to courseName.trim().take(120).ifBlank { "Kurs" },
                    "className" to cls.name.trim().take(80),
                    "managerId" to uid,
                    "gradeLevel" to cls.gradeLevel.coerceIn(5, 12),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            db.collection("courses").document(courseId).collection("classes").document(cls.id).update(
                mapOf(
                    "joinCode" to newCode,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            if (cls.joinCode.isNotBlank() && cls.joinCode != newCode) {
                runCatching { db.collection("joinCodes").document(cls.joinCode).delete().await() }
            }
            Result.success(newCode)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateClassTeachers(
        courseId: String,
        classId: String,
        className: String,
        previousTeacherIds: List<String>,
        teacherIds: List<String>,
        studentIds: List<String> = emptyList(),
        managerName: String = "Kurs Yöneticisi"
    ): Result<Unit> {
        val path = "courses/$courseId/classes/$classId"
        return try {
            val uid = requireUserId()
            val boundedTeachers = teacherIds.distinct().take(20)
            db.collection("courses").document(courseId).collection("classes").document(classId).update(
                mapOf(
                    "teacherIds" to boundedTeachers,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            studentIds.take(200).forEach { stuId ->
                runCatching {
                    db.collection("studentSummaries").document(stuId).update(
                        mapOf(
                            "teacherIds" to boundedTeachers,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            // Keep existing examSummaries teacherIds in sync for manager-owned exams of this class
            runCatching {
                val examSnaps = db.collection("examSummaries")
                    .whereEqualTo("managerId", uid)
                    .get()
                    .await()
                examSnaps.documents
                    .filter { it.getString("classId") == classId }
                    .forEach { doc ->
                        runCatching {
                            doc.reference.update(
                                mapOf(
                                    "teacherIds" to boundedTeachers,
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            ).await()
                        }
                    }
            }
            val added = boundedTeachers.toSet() - previousTeacherIds.toSet()
            val removed = previousTeacherIds.toSet() - boundedTeachers.toSet()
            val label = className.ifBlank { "Sınıf" }
            added.forEach { tid ->
                sendNotification(
                    recipientId = tid,
                    senderName = managerName,
                    title = "Yeni Sınıf Ataması",
                    body = "$label sınıfına öğretmen olarak atandınız.",
                    type = "TEACHER_ASSIGN"
                )
            }
            removed.forEach { tid ->
                sendNotification(
                    recipientId = tid,
                    senderName = managerName,
                    title = "Sınıf Ataması Güncellendi",
                    body = "$label sınıfındaki atamanız kaldırıldı.",
                    type = "TEACHER_ASSIGN"
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateClassStudents(
        courseId: String,
        classId: String,
        studentIds: List<String>,
        removedStudentId: String? = null
    ): Result<Unit> {
        val path = "courses/$courseId/classes/$classId"
        return try {
            requireUserId()
            val bounded = studentIds.take(200)
            db.collection("courses").document(courseId).collection("classes").document(classId).update(
                mapOf(
                    "studentIds" to bounded,
                    "studentCount" to bounded.size,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            if (!removedStudentId.isNullOrBlank()) {
                runCatching {
                    db.collection("studentSummaries").document(removedStudentId).update(
                        mapOf(
                            "courseId" to "",
                            "classId" to "",
                            "className" to "",
                            "managerId" to "",
                            "teacherIds" to emptyList<String>(),
                            "classRank" to 0,
                            "courseRank" to 0,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun uploadBulkExamRecord(
        cls: CourseClass,
        publisher: String,
        bookletName: String,
        examDate: String,
        examType: String,
        resultsCount: Int
    ): Result<BulkExam> {
        val path = "courses/${cls.courseId}/bulkExams"
        return try {
            val uid = requireUserId()
            val ref = db.collection("courses").document(cls.courseId).collection("bulkExams").document()
            ref.set(
                mapOf(
                    "courseId" to cls.courseId,
                    "classId" to cls.id,
                    "managerId" to uid,
                    "teacherIds" to cls.teacherIds.take(20),
                    "publisher" to publisher.trim().take(100),
                    "bookletName" to bookletName.trim().take(120),
                    "examDate" to examDate.trim().take(30),
                    "examType" to examType.trim().take(40),
                    "resultsCount" to resultsCount.coerceIn(0, 500),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(
                BulkExam(
                    id = ref.id,
                    courseId = cls.courseId,
                    classId = cls.id,
                    managerId = uid,
                    teacherIds = cls.teacherIds,
                    publisher = publisher.trim(),
                    bookletName = bookletName.trim(),
                    examDate = examDate.trim(),
                    examType = examType.trim(),
                    resultsCount = resultsCount
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- Linked summaries for Parent / Teacher / Manager ---
    fun observeLinkedStudentsForParent(parentUid: String): Flow<List<StudentSummary>> = flow {
        val path = "studentSummaries"
        emitAll(
            db.collection(path)
                .whereArrayContains("parentIds", parentUid)
                .snapshots()
                .map { snap -> snap.toObjects(StudentSummary::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleStreamError(OperationType.LIST, path, parentUid)
        )
    }

    fun observeAssignedStudentsForTeacher(teacherUid: String): Flow<List<StudentSummary>> = flow {
        val path = "studentSummaries"
        emitAll(
            db.collection(path)
                .whereArrayContains("teacherIds", teacherUid)
                .snapshots()
                .map { snap -> snap.toObjects(StudentSummary::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleStreamError(OperationType.LIST, path, teacherUid)
        )
    }

    fun observeManagedCourses(managerUid: String): Flow<List<Course>> = flow {
        val path = "courses"
        emitAll(
            db.collection(path)
                .whereEqualTo("managerId", managerUid)
                .snapshots()
                .map { snap -> snap.toObjects(Course::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleStreamError(OperationType.LIST, path, managerUid)
        )
    }

    fun observeBulkExams(courseId: String, managerUid: String): Flow<List<BulkExam>> = flow {
        val path = "courses/$courseId/bulkExams"
        emitAll(
            db.collection("courses").document(courseId).collection("bulkExams")
                .whereEqualTo("managerId", managerUid)
                .snapshots()
                .map { snap -> snap.toObjects(BulkExam::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleStreamError(OperationType.LIST, path, managerUid)
        )
    }

    fun observeOwnStudentSummary(studentId: String): Flow<StudentSummary?> = flow {
        val path = "studentSummaries/$studentId"
        emitAll(
            db.collection("studentSummaries").document(studentId)
                .snapshots()
                .map { snap -> snap.toObject(StudentSummary::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleStreamError(OperationType.GET, path, studentId)
        )
    }

    fun observeStudentsForManager(managerUid: String): Flow<List<StudentSummary>> = flow {
        val path = "studentSummaries"
        emitAll(
            db.collection(path)
                .whereEqualTo("managerId", managerUid)
                .snapshots()
                .map { snap -> snap.toObjects(StudentSummary::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleStreamError(OperationType.LIST, path, managerUid)
        )
    }

    fun observeCourseRankings(courseId: String): Flow<List<StudentSummary>> = flow {
        val path = "studentSummaries"
        emitAll(
            db.collection(path)
                .whereEqualTo("courseId", courseId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(StudentSummary::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.averageNet }
                }
                .handleStreamError(OperationType.LIST, path, auth.currentUser?.uid ?: courseId)
        )
    }

    fun observeExamsForTeacher(teacherUid: String): Flow<List<ExamSummary>> = flow {
        val path = "examSummaries"
        emitAll(
            db.collection(path)
                .whereArrayContains("teacherIds", teacherUid)
                .snapshots()
                .map { snap -> snap.toObjects(ExamSummary::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleStreamError(OperationType.LIST, path, teacherUid)
        )
    }

    suspend fun applyBulkExamToStudents(
        cls: CourseClass,
        publisher: String,
        bookletName: String,
        examDate: String,
        examType: String,
        studentNets: Map<String, Double>,
        studentsById: Map<String, StudentSummary>,
        allCourseStudents: List<StudentSummary>,
        managerName: String = "Kurs Yönetimi"
    ): Result<Int> {
        val path = "examSummaries"
        return try {
            val uid = requireUserId()
            val safePublisher = publisher.trim().take(100)
            val safeBooklet = bookletName.trim().take(120)
            val safeDate = examDate.trim().take(30)
            val safeType = examType.trim().take(40)
            val examLabel = "$safePublisher · $safeBooklet".take(120)

            // Precompute per-exam ranks within class and course based on this exam's nets
            val classExamSorted = studentNets.entries.sortedByDescending { it.value }
            val examClassRankMap = classExamSorted.mapIndexed { idx, entry -> entry.key to (idx + 1) }.toMap()
            val examClassTotal = classExamSorted.size
            val courseCombined = allCourseStudents.map { stu ->
                val net = studentNets[stu.studentId] ?: stu.lastExamNet
                stu.studentId to net
            }.sortedByDescending { it.second }
            val examCourseRankMap = courseCombined.mapIndexed { idx, entry -> entry.first to (idx + 1) }.toMap()
            val examCourseTotal = courseCombined.size.coerceAtLeast(examClassTotal)

            var appliedCount = 0
            val updatedAverageByStudent = mutableMapOf<String, Double>()

            val existingManagerExams = runCatching {
                db.collection(path)
                    .whereEqualTo("managerId", uid)
                    .get()
                    .await()
                    .toObjects(ExamSummary::class.java)
            }.getOrDefault(emptyList())
                .groupBy { it.studentId }

            studentNets.forEach { (stuId, net) ->
                val summary = studentsById[stuId] ?: return@forEach
                val roundedNet = kotlin.math.round(net * 100.0) / 100.0
                val cRank = examClassRankMap[stuId] ?: 0
                val crRank = examCourseRankMap[stuId] ?: 0
                val payload = mapOf(
                    "studentId" to stuId,
                    "studentName" to summary.displayName.ifBlank { "Öğrenci" }.take(100),
                    "publisher" to safePublisher,
                    "bookletName" to safeBooklet,
                    "examDate" to safeDate,
                    "examType" to safeType,
                    "totalNet" to roundedNet,
                    "totalCorrect" to 0,
                    "totalWrong" to 0,
                    "totalBlank" to 0,
                    "subjectResults" to emptyList<Map<String, Any>>(),
                    "courseId" to cls.courseId,
                    "classId" to cls.id,
                    "managerId" to uid,
                    "classRank" to cRank,
                    "courseRank" to crRank,
                    "classTotal" to examClassTotal,
                    "courseTotal" to examCourseTotal,
                    "parentIds" to summary.parentIds.take(10),
                    "teacherIds" to cls.teacherIds.take(20),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                runCatching {
                    db.collection(path).document().set(payload).await()
                    val allNets = existingManagerExams[stuId].orEmpty().map { it.totalNet } + roundedNet
                    val newAvg = kotlin.math.round(allNets.average() * 100.0) / 100.0
                    updatedAverageByStudent[stuId] = newAvg
                    db.collection("studentSummaries").document(stuId).update(
                        mapOf(
                            "className" to cls.name.take(80),
                            "lastExamNet" to roundedNet,
                            "lastExamName" to examLabel,
                            "averageNet" to newAvg,
                            "classRank" to cRank,
                            "courseRank" to crRank,
                            "generalEvaluation" to "Son deneme: ${Curriculum.formatNet(roundedNet)} net • Sınıf #$cRank • Kurs #$crRank.".take(800),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                    appliedCount++
                    val studentMsg = "$examLabel sonucunuz: ${Curriculum.formatNet(roundedNet)} net (Sınıf #$cRank/$examClassTotal, Kurs #$crRank/$examCourseTotal)."
                    sendNotification(stuId, managerName, "Yeni Deneme Sonucu", studentMsg, "EXAM")
                    summary.parentIds.forEach { pid ->
                        sendNotification(
                            pid,
                            managerName,
                            "Deneme Sonucu Yayınlandı",
                            "${summary.displayName}: $studentMsg",
                            "EXAM"
                        )
                    }
                }
            }

            if (appliedCount > 0) {
                cls.teacherIds.forEach { tid ->
                    sendNotification(
                        tid,
                        managerName,
                        "Toplu Deneme Yüklendi",
                        "${cls.name} için $examLabel ($appliedCount öğrenci) sonuçları yayınlandı.",
                        "EXAM"
                    )
                }
            }

            if (updatedAverageByStudent.isNotEmpty()) {
                val merged = allCourseStudents.map { stu ->
                    val newAvg = updatedAverageByStudent[stu.studentId]
                    if (newAvg != null) stu.copy(averageNet = newAvg) else stu
                }
                val courseSorted = merged.sortedByDescending { it.averageNet }
                val courseRankMap = courseSorted.mapIndexed { idx, s -> s.studentId to (idx + 1) }.toMap()
                val classRankMap = merged.groupBy { it.classId }
                    .flatMap { (_, list) ->
                        list.sortedByDescending { it.averageNet }
                            .mapIndexed { idx, s -> s.studentId to (idx + 1) }
                    }.toMap()
                merged.forEach { stu ->
                    val cRank = courseRankMap[stu.studentId] ?: 0
                    val clsRank = classRankMap[stu.studentId] ?: 0
                    if (cRank > 0 || clsRank > 0) {
                        runCatching {
                            db.collection("studentSummaries").document(stu.studentId).update(
                                mapOf(
                                    "classRank" to clsRank,
                                    "courseRank" to cRank,
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            ).await()
                        }
                    }
                }
            }

            Result.success(appliedCount)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }
}
