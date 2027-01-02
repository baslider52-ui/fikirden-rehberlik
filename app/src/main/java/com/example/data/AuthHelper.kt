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
import com.example.core.AppRateLimiters
import com.example.core.RateLimitDecision
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.UserProfileChangeRequest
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

enum class AuthFlow {
    SIGN_IN,
    REGISTER,
    PASSWORD_RESET
}

object AuthHelper {
    private const val TAG = "Auth"
    private const val DEFAULT_WEB_CLIENT_ID_RES = "default_web_client_id"
    const val MIN_NAME_LENGTH = 2
    const val MAX_NAME_LENGTH = 60
    const val MIN_PASSWORD_LENGTH = 8
    const val MAX_PASSWORD_LENGTH = 128

    private val EMAIL_REGEX = Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")

    fun validateDisplayName(rawName: String): String? {
        val trimmed = rawName.trim()
        return when {
            trimmed.isEmpty() -> "Lütfen adınızı ve soyadınızı girin."
            trimmed.length < MIN_NAME_LENGTH -> "Ad soyad en az $MIN_NAME_LENGTH karakter olmalıdır."
            trimmed.length > MAX_NAME_LENGTH -> "Ad soyad en fazla $MAX_NAME_LENGTH karakter olabilir."
            else -> null
        }
    }

    fun validateEmail(rawEmail: String): Boolean {
        val trimmed = rawEmail.trim()
        return trimmed.isNotEmpty() && trimmed.length <= 254 && EMAIL_REGEX.matches(trimmed)
    }

    fun validatePassword(password: String): String? = when {
        password.isEmpty() -> "Lütfen şifrenizi girin."
        password.length < MIN_PASSWORD_LENGTH -> "Şifre en az $MIN_PASSWORD_LENGTH karakter olmalıdır."
        password.length > MAX_PASSWORD_LENGTH -> "Şifre en fazla $MAX_PASSWORD_LENGTH karakter olabilir."
        else -> null
    }

    fun validateConfirmPassword(password: String, confirmPassword: String): String? = when {
        confirmPassword.isEmpty() -> "Lütfen şifrenizi tekrar girin."
        password != confirmPassword -> "Girilen şifreler birbiriyle eşleşmiyor."
        else -> null
    }

    internal fun mapAuthErrorMessage(throwable: Throwable, flow: AuthFlow): String {
        if (throwable is FirebaseNetworkException) {
            return "İnternet bağlantısı kurulamadı. Lütfen bağlantınızı kontrol edin."
        }
        val code = (throwable as? FirebaseAuthException)?.errorCode.orEmpty()
        return when (code) {
            "ERROR_INVALID_EMAIL" -> "Lütfen geçerli bir e-posta adresi girin."
            "ERROR_WRONG_PASSWORD",
            "ERROR_INVALID_CREDENTIAL",
            "ERROR_USER_NOT_FOUND" -> {
                if (flow == AuthFlow.PASSWORD_RESET) {
                    "E-posta adresi kayıtlıysa şifre sıfırlama bağlantısı gönderildi."
                } else {
                    "E-posta adresi veya şifre hatalı."
                }
            }
            "ERROR_USER_DISABLED" -> "Bu hesap devre dışı bırakılmış. Lütfen yöneticinizle iletişime geçin."
            "ERROR_EMAIL_ALREADY_IN_USE" -> "Bu e-posta adresi ile kayıtlı bir hesap zaten bulunuyor. Giriş yapmayı deneyin."
            "ERROR_WEAK_PASSWORD" -> "Şifreniz yeterince güçlü değil. En az $MIN_PASSWORD_LENGTH karakterli bir şifre seçin."
            "ERROR_TOO_MANY_REQUESTS" -> "Çok fazla deneme yapıldı. Lütfen biraz bekleyip tekrar deneyin."
            "ERROR_OPERATION_NOT_ALLOWED" -> "E-posta ile giriş şu an etkin değil. Lütfen Google ile giriş yapın veya yöneticinizle iletişime geçin."
            else -> {
                val lower = throwable.localizedMessage.orEmpty().lowercase()
                when {
                    "network" in lower -> "İnternet bağlantısı kurulamadı. Lütfen bağlantınızı kontrol edin."
                    flow == AuthFlow.REGISTER -> "Kayıt işlemi tamamlanamadı. Lütfen bilgilerinizi kontrol edip tekrar deneyin."
                    flow == AuthFlow.PASSWORD_RESET -> "Şifre sıfırlama isteği gönderilemedi. Lütfen daha sonra tekrar deneyin."
                    else -> "Giriş yapılamadı. Lütfen bilgilerinizi kontrol edip tekrar deneyin."
                }
            }
        }
    }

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

    fun signInWithEmail(
        context: Context,
        email: String,
        password: String,
        scope: CoroutineScope,
        onAuthSuccess: () -> Unit,
        onAuthError: (String) -> Unit
    ) {
        if (!isFirebaseInitialized(context)) {
            onAuthError("Uygulama bağlantı yapılandırması eksik olduğu için giriş şu an kullanılamıyor.")
            return
        }
        val cleanEmail = email.trim()
        if (!validateEmail(cleanEmail)) {
            onAuthError("Lütfen geçerli bir e-posta adresi girin.")
            return
        }
        if (password.isEmpty()) {
            onAuthError("Lütfen şifrenizi girin.")
            return
        }
        val decision = AppRateLimiters.authRequests.tryAcquire()
        if (decision is RateLimitDecision.Rejected) {
            onAuthError("Çok sık deneme yapıldı. Lütfen ${decision.retryAfterSeconds} saniye bekleyin.")
            return
        }

        scope.launch {
            try {
                Firebase.auth.signInWithEmailAndPassword(cleanEmail, password).await()
                onAuthSuccess()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "E-posta ile giriş başarısız: ${(e as? FirebaseAuthException)?.errorCode ?: e.javaClass.simpleName}")
                onAuthError(mapAuthErrorMessage(e, AuthFlow.SIGN_IN))
            }
        }
    }

    fun registerWithEmail(
        context: Context,
        displayName: String,
        email: String,
        password: String,
        confirmPassword: String,
        scope: CoroutineScope,
        onAuthSuccess: (String) -> Unit,
        onAuthError: (String) -> Unit
    ) {
        if (!isFirebaseInitialized(context)) {
            onAuthError("Uygulama bağlantı yapılandırması eksik olduğu için kayıt şu an kullanılamıyor.")
            return
        }
        validateDisplayName(displayName)?.let {
            onAuthError(it)
            return
        }
        val cleanEmail = email.trim()
        if (!validateEmail(cleanEmail)) {
            onAuthError("Lütfen geçerli bir e-posta adresi girin.")
            return
        }
        validatePassword(password)?.let {
            onAuthError(it)
            return
        }
        validateConfirmPassword(password, confirmPassword)?.let {
            onAuthError(it)
            return
        }
        val decision = AppRateLimiters.authRequests.tryAcquire()
        if (decision is RateLimitDecision.Rejected) {
            onAuthError("Çok sık deneme yapıldı. Lütfen ${decision.retryAfterSeconds} saniye bekleyin.")
            return
        }

        val safeDisplayName = displayName.trim().take(MAX_NAME_LENGTH)
        scope.launch {
            try {
                val result = Firebase.auth.createUserWithEmailAndPassword(cleanEmail, password).await()
                runCatching {
                    val update = UserProfileChangeRequest.Builder()
                        .setDisplayName(safeDisplayName)
                        .build()
                    result.user?.updateProfile(update)?.await()
                }
                onAuthSuccess(safeDisplayName)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "E-posta ile kayıt başarısız: ${(e as? FirebaseAuthException)?.errorCode ?: e.javaClass.simpleName}")
                onAuthError(mapAuthErrorMessage(e, AuthFlow.REGISTER))
            }
        }
    }

    fun sendPasswordReset(
        context: Context,
        email: String,
        scope: CoroutineScope,
        onSuccess: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        if (!isFirebaseInitialized(context)) {
            onError("Uygulama bağlantı yapılandırması eksik olduğu için işlem şu an kullanılamıyor.")
            return
        }
        val cleanEmail = email.trim()
        if (!validateEmail(cleanEmail)) {
            onError("Şifre sıfırlama bağlantısı için geçerli bir e-posta adresi girin.")
            return
        }
        val decision = AppRateLimiters.authRequests.tryAcquire()
        if (decision is RateLimitDecision.Rejected) {
            onError("Çok sık deneme yapıldı. Lütfen ${decision.retryAfterSeconds} saniye bekleyin.")
            return
        }

        val genericConfirmation = "E-posta adresi kayıtlıysa şifre sıfırlama bağlantısı gönderildi. Gelen kutunuzu ve gereksiz klasörünü kontrol edin."
        scope.launch {
            try {
                Firebase.auth.sendPasswordResetEmail(cleanEmail).await()
                onSuccess(genericConfirmation)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val code = (e as? FirebaseAuthException)?.errorCode.orEmpty()
                if (code == "ERROR_USER_NOT_FOUND") {
                    // Prevent account enumeration
                    onSuccess(genericConfirmation)
                } else {
                    Log.w(TAG, "Şifre sıfırlama başarısız: ${code.ifBlank { e.javaClass.simpleName }}")
                    onError(mapAuthErrorMessage(e, AuthFlow.PASSWORD_RESET))
                }
            }
        }
    }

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
            onAuthError("Uygulama bağlantı yapılandırması eksik olduğu için Google ile giriş şu an kullanılamıyor. Lütfen yöneticinizle iletişime geçin.")
            return
        }
        val activity = context.findActivity() ?: run {
            onAuthError("Google ile giriş başlatılamadı. Lütfen uygulamayı yeniden açıp tekrar deneyin.")
            return
        }
        val clientId = resolveWebClientId(context) ?: run {
            onAuthError("Google ile giriş yapılandırması şu an eksik. Lütfen yöneticinizle iletişime geçin.")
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
                Log.w(TAG, "Uygun Google hesabı veya imza eşleşmesi bulunamadı", e)
                onAuthError("Bu cihazda uygun Google hesabı bulunamadı. E-posta ile giriş yapmayı deneyebilir veya cihazınıza bir Google hesabı ekleyebilirsiniz.")
            } catch (e: GetCredentialProviderConfigurationException) {
                Log.w(TAG, "Google Play Hizmetleri yapılandırması eksik", e)
                onAuthError("Cihazda Google Play Hizmetleri eksik veya güncel değil.")
            } catch (e: GetCredentialCancellationException) {
                Log.w(TAG, "Google ile giriş iptal edildi veya kapatıldı")
                onAuthCancelled()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Google ile giriş başarısız: ${e.javaClass.simpleName}")
                val msg = e.localizedMessage.orEmpty()
                val friendly = when {
                    "DEVELOPER_ERROR" in msg || msg.startsWith("10:") ->
                        "Google ile giriş yapılandırması doğrulanamadı. Lütfen yöneticinizle iletişime geçin veya e-posta ile giriş yapın."
                    "network" in msg.lowercase() ->
                        "İnternet bağlantısı kurulamadı. Lütfen bağlantınızı kontrol edin."
                    else -> "Google ile giriş başarısız oldu. Lütfen tekrar deneyin."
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
                    Log.w(TAG, "Credential state temizlenemedi: ${e.javaClass.simpleName}")
                } finally {
                    runCatching { Firebase.auth.signOut() }
                    onComplete()
                }
            }
        }
    }
}
