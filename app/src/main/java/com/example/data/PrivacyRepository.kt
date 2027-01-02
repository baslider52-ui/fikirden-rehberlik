package com.example.data

import android.content.Context
import com.example.core.AppPreferencesManager
import com.example.core.AppRateLimiters
import com.example.core.FcmTokenManager
import com.example.core.OperationType
import com.example.core.RateLimitDecision
import com.example.core.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull

enum class PrivacyRequestType(val label: String, val description: String) {
    DATA_ACCESS("Veri Erişim Talebi", "Hakkımda işlenen kişisel verilerin özetini talep et"),
    DATA_CORRECTION("Düzeltme Talebi", "Eksik veya hatalı kişisel/sınıf bilgilerimi düzelt"),
    DATA_DELETION("Veri Silme / İmha Talebi", "İlgili kayıtların kalıcı olarak silinmesini talep et"),
    OBJECTION("İşlemeye İtiraz", "KVKK m.11 kapsamında veri işleme itirazı ilet");

    companion object {
        fun fromRaw(raw: String?): PrivacyRequestType =
            entries.firstOrNull { it.name == raw } ?: DATA_ACCESS
    }
}

data class PrivacyRequestItem(
    val id: String = "",
    val userId: String = "",
    val type: PrivacyRequestType = PrivacyRequestType.DATA_ACCESS,
    val note: String = "",
    val status: String = "RECEIVED",
    val createdAt: Timestamp? = null
)

data class AccountDeletionResult(
    val deletedAuthAccount: Boolean,
    val requiresRecentLogin: Boolean,
    val deletedCollectionsSummary: String
)

/**
 * KVKK consent persistence, personal data request creation (KVKK m.11), and
 * real owner-scoped account deletion cascade.
 */
class PrivacyRepository(private val db: FirebaseFirestore) {

    private fun requireUid(): String =
        Firebase.auth.currentUser?.uid
            ?: throw IllegalStateException("Bu işlem için giriş yapmanız gerekiyor.")

    suspend fun saveConsentRecord(
        aiConsentGranted: Boolean,
        diagnosticLogsEnabled: Boolean,
        kvkkNoticeAcknowledged: Boolean,
        guardianConfirmed: Boolean,
        policyVersion: String = CURRENT_POLICY_VERSION
    ): Result<Unit> {
        return try {
            val uid = requireUid()
            val payload = mapOf(
                "userId" to uid,
                "aiConsentGranted" to aiConsentGranted,
                "diagnosticLogsEnabled" to diagnosticLogsEnabled,
                "kvkkNoticeAcknowledged" to kvkkNoticeAcknowledged,
                "guardianConfirmed" to guardianConfirmed,
                "policyVersion" to policyVersion.take(32),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("users")
                .document(uid)
                .collection("privacyPreferences")
                .document("current")
                .set(payload, SetOptions.merge())
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/{uid}/privacyPreferences/current")
            Result.failure(e)
        }
    }

    suspend fun loadMyPrivacyRequests(): Result<List<PrivacyRequestItem>> {
        return try {
            val uid = requireUid()
            val snap = db.collection("privacyRequests")
                .whereEqualTo("userId", uid)
                .get()
                .await()
            val items = snap.documents.map { doc ->
                PrivacyRequestItem(
                    id = doc.id,
                    userId = doc.getString("userId").orEmpty(),
                    type = PrivacyRequestType.fromRaw(doc.getString("type")),
                    note = doc.getString("note").orEmpty(),
                    status = doc.getString("status").orEmpty().ifBlank { "RECEIVED" },
                    createdAt = doc.getTimestamp("createdAt")
                )
            }.sortedByDescending { it.createdAt?.seconds ?: 0L }
            Result.success(items)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, "privacyRequests")
            Result.failure(e)
        }
    }

    suspend fun submitPrivacyRequest(
        type: PrivacyRequestType,
        note: String
    ): Result<PrivacyRequestItem> {
        val decision = AppRateLimiters.privacyRequests.tryAcquire()
        if (decision is RateLimitDecision.Rejected) {
            return Result.failure(
                IllegalStateException("Çok sık talep gönderildi. Lütfen ${decision.retryAfterSeconds} saniye sonra tekrar deneyin.")
            )
        }
        return try {
            val uid = requireUid()
            val cleanNote = note.trim().take(600)
            val docRef = db.collection("privacyRequests").document()
            val payload = mapOf(
                "userId" to uid,
                "type" to type.name,
                "note" to cleanNote,
                "status" to "RECEIVED",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(
                PrivacyRequestItem(
                    id = docRef.id,
                    userId = uid,
                    type = type,
                    note = cleanNote,
                    status = "RECEIVED",
                    createdAt = Timestamp.now()
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "privacyRequests")
            Result.failure(e)
        }
    }

    /**
     * Deletes owner-scoped Firestore records and then removes the Firebase Auth account.
     * If Firebase requires recent re-authentication, data cleanup still runs and the caller
     * is informed clearly so the user can re-sign-in and finalize Auth account removal.
     */
    suspend fun deleteAccountAndData(context: Context): Result<AccountDeletionResult> {
        return try {
            val user = Firebase.auth.currentUser
                ?: return Result.failure(IllegalStateException("Aktif oturum bulunamadı."))
            val uid = user.uid
            val userRef = db.collection("users").document(uid)

            // 1. Clear FCM device tokens
            withTimeoutOrNull(3_000L) {
                FcmTokenManager.unregisterCurrentToken(context)
            }

            // 2. Delete owner subcollections (bounded passes to respect client memory & batch limits)
            var deletedCount = 0
            val subcollections = listOf(
                "privateQuestions",
                "practiceQuizzes",
                "resourceBooks",
                "notifications"
            )
            for (sub in subcollections) {
                deletedCount += deleteCollectionDocs(userRef.collection(sub))
            }
            runCatching {
                userRef.collection("privacyPreferences").document("current").delete().await()
            }.onSuccess { deletedCount += 1 }

            // Delete chatThreads and nested messages
            val threadsSnap = runCatching { userRef.collection("chatThreads").get().await() }.getOrNull()
            threadsSnap?.documents?.forEach { threadDoc ->
                deletedCount += deleteCollectionDocs(threadDoc.reference.collection("messages"))
                runCatching { threadDoc.reference.delete().await() }.onSuccess { deletedCount += 1 }
            }

            // 3. Delete owner summary, link codes, and own profile document
            runCatching { db.collection("studentSummaries").document(uid).delete().await() }
                .onSuccess { deletedCount += 1 }
            val profileLinkCode = runCatching { userRef.get().await().getString("linkCode").orEmpty() }
                .getOrDefault("")
            if (profileLinkCode.isNotBlank()) {
                runCatching { db.collection("linkCodes").document(profileLinkCode).delete().await() }
                    .onSuccess { deletedCount += 1 }
            }
            val ownExams = runCatching {
                db.collection("examSummaries").whereEqualTo("studentId", uid).get().await()
            }.getOrNull()
            ownExams?.documents?.forEach { doc ->
                runCatching { doc.reference.delete().await() }.onSuccess { deletedCount += 1 }
            }

            // 4. Delete user profile document
            runCatching { userRef.delete().await() }.onSuccess { deletedCount += 1 }

            // 5. Clear local app preferences
            AppPreferencesManager.clearAll(context)

            // 6. Delete Firebase Auth account
            var requiresReauth = false
            val authDeleted = try {
                user.delete().await()
                true
            } catch (_: FirebaseAuthRecentLoginRequiredException) {
                requiresReauth = true
                false
            } catch (_: Exception) {
                false
            }

            Result.success(
                AccountDeletionResult(
                    deletedAuthAccount = authDeleted,
                    requiresRecentLogin = requiresReauth,
                    deletedCollectionsSummary = "$deletedCount kayıt temizlendi."
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "users/{uid}")
            Result.failure(e)
        }
    }

    private suspend fun deleteCollectionDocs(
        ref: com.google.firebase.firestore.CollectionReference
    ): Int {
        var count = 0
        val snap = runCatching { ref.get().await() }.getOrNull() ?: return 0
        for (doc in snap.documents) {
            runCatching { doc.reference.delete().await() }.onSuccess { count += 1 }
        }
        return count
    }

    companion object {
        const val CURRENT_POLICY_VERSION = "2027-01-v1"
    }
}
