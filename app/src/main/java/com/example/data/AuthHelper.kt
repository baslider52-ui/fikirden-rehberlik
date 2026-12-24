package com.example.data

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialProviderConfigurationException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

object AuthHelper {
    private const val TAG = "Auth"
    private const val DEFAULT_WEB_CLIENT_ID_RES = "default_web_client_id"

    private fun resolveWebClientId(context: Context): String? {
        val resId = context.resources.getIdentifier(
            DEFAULT_WEB_CLIENT_ID_RES,
            "string",
            context.packageName
        )
        if (resId == 0) return null
        return runCatching { context.getString(resId).trim() }
            .getOrNull()
            ?.takeIf { it.isNotBlank() }
    }

    fun isFirebaseInitialized(context: Context): Boolean =
        runCatching { FirebaseApp.getApps(context).isNotEmpty() }.getOrDefault(false)

    fun attemptAutoSignIn(
        context: Context,
        credentialManager: CredentialManager,
        scope: CoroutineScope,
        onAuthSuccess: () -> Unit,
        onUnauthenticated: () -> Unit
    ) {
        if (!isFirebaseInitialized(context)) {
            onUnauthenticated()
            return
        }
        val currentUser = runCatching { Firebase.auth.currentUser }.getOrNull()
        if (currentUser != null) {
            onAuthSuccess()
            return
        }
        val activity = context.findActivity() ?: run {
            onUnauthenticated()
            return
        }
        val clientId = resolveWebClientId(context) ?: run {
            onUnauthenticated()
            return
        }
        val googleIdOption = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(true)
            .setServerClientId(clientId)
            .setAutoSelectEnabled(true)
            .build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(googleIdOption)
            .build()

        scope.launch {
            try {
                val cred = credentialManager.getCredential(activity, request).credential
                if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                    val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                    Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                    onAuthSuccess()
                } else {
                    onUnauthenticated()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                onUnauthenticated()
            }
        }
    }

    fun signInWithGoogle(
        context: Context,
        credentialManager: CredentialManager,
        scope: CoroutineScope,
        onAuthSuccess: () -> Unit,
        onAuthError: (String) -> Unit,
        onAuthCancelled: () -> Unit = {}
    ) {
        if (!isFirebaseInitialized(context)) {
            onAuthError("Firebase yapılandırması eksik (google-services.json bulunamadı). GitHub Secrets'a GOOGLE_SERVICES_JSON_BASE64 ekleyip yeni APK oluşturun.")
            return
        }
        val activity = context.findActivity() ?: run {
            onAuthError("Activity bağlamı bulunamadığı için Google ile giriş başlatılamadı.")
            return
        }
        val clientId = resolveWebClientId(context) ?: run {
            onAuthError("Google ile giriş yapılandırması eksik (google-services.json dosyası bulunamadı).")
            return
        }
        val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(signInOption)
            .build()

        scope.launch {
            try {
                val cred = credentialManager.getCredential(activity, request).credential
                if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                    val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                    Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                    onAuthSuccess()
                } else {
                    onAuthError("Beklenmeyen kimlik bilgisi türü alındı.")
                }
            } catch (e: NoCredentialException) {
                Log.w(TAG, "Uygun Google hesabı veya SHA-1 eşleşmesi bulunamadı", e)
                onAuthError("Bu cihazda uygun Google hesabı bulunamadı veya APK SHA-1 parmak izi Firebase Console'a eklenmemiş.")
            } catch (e: GetCredentialProviderConfigurationException) {
                Log.w(TAG, "Google Play Hizmetleri yapılandırması eksik", e)
                onAuthError("Cihazda Google Play Hizmetleri eksik veya güncel değil.")
            } catch (e: GetCredentialCancellationException) {
                Log.w(TAG, "Google ile giriş iptal edildi veya kapatıldı: ${e.message}", e)
                onAuthCancelled()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Google ile giriş başarısız", e)
                val msg = e.localizedMessage.orEmpty()
                val friendly = when {
                    "DEVELOPER_ERROR" in msg || msg.startsWith("10:") ->
                        "Google giriş yapılandırması eşleşmedi (SHA-1 parmak izini Firebase Console'a ekleyip google-services.json dosyasını güncelleyin)."
                    "network" in msg.lowercase() ->
                        "İnternet bağlantısı kurulamadı. Lütfen bağlantınızı kontrol edin."
                    msg.isNotBlank() -> msg
                    else -> "Google ile giriş başarısız oldu."
                }
                onAuthError(friendly)
            }
        }
    }

    fun signOut(
        credentialManager: CredentialManager,
        scope: CoroutineScope,
        onComplete: () -> Unit
    ) {
        scope.launch {
            withContext(NonCancellable) {
                try {
                    credentialManager.clearCredentialState(ClearCredentialStateRequest())
                } catch (e: Exception) {
                    Log.w(TAG, "Credential state temizlenemedi: ${e.message}")
                } finally {
                    runCatching { Firebase.auth.signOut() }
                    onComplete()
                }
            }
        }
    }
}
