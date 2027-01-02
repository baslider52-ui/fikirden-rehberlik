package com.example.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.LibraryBooks
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.outlined.LibraryBooks
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Class
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Class
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.core.ApkDownloadState
import com.example.core.ApkInstallLaunchResult
import com.example.core.AppNotificationHelper
import com.example.core.AppPreferences
import com.example.core.AppPreferencesManager
import com.example.core.AppThemeMode
import com.example.core.AppUpdateManager
import com.example.core.ExamReminderScheduler
import com.example.core.FcmTokenManager
import com.example.core.GitHubReleaseInfo
import com.example.core.NotificationSyncWorker
import com.example.core.UpdateCheckResult
import com.example.core.UpdateCheckWorker
import com.example.core.UpdateSeverity
import com.example.data.AccountDeletionResult
import com.example.data.AuthHelper
import com.example.data.EcosystemRepository
import com.example.data.FikirdenExtensionsRepository
import com.example.data.FikirdenRepository
import com.example.data.PrivacyRepository
import com.example.data.PrivacyRequestItem
import com.example.data.PrivacyRequestType
import com.example.model.AppointmentStatus
import com.example.model.UserRole
import com.example.ui.components.NotificationsBottomSheet
import com.example.ui.components.UpdateAvailableBanner
import com.example.ui.components.UpdateAvailableDialog
import com.example.ui.screens.AnimatedLogoSplashScreen
import com.example.ui.screens.AppUpdateScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CounselorScreen
import com.example.ui.screens.CourseManagerScreen
import com.example.ui.screens.DeveloperAdminScreen
import com.example.ui.screens.GlobalAnnouncementBanner
import com.example.ui.screens.MaintenanceScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.ParentScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.StudentDashboardScreen
import com.example.ui.screens.StudentExamsScreen
import com.example.ui.screens.StudentQuestionsScreen
import com.example.ui.screens.StudentResourcesScreen
import com.example.ui.screens.StudentSubjectsScreen
import com.example.ui.screens.SupportCenterScreen
import com.example.ui.screens.SuspendedAccountScreen
import com.example.ui.screens.TeacherScreen
import com.example.ui.theme.IceBlue
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.SemanticColors
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

private data class NavTabItem(
    val label: String,
    val icon: ImageVector,
    val selectedIcon: ImageVector,
    val testTag: String,
    val isCenterHighlight: Boolean = false
)

@Composable
fun FikirdenApp(openUpdatesSignal: Int = 0) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val auth = remember(context) {
        runCatching {
            if (FirebaseApp.getApps(context).isEmpty()) {
                FirebaseApp.initializeApp(context)
            }
            if (FirebaseApp.getApps(context).isNotEmpty()) Firebase.auth else null
        }.getOrNull()
    }
    var currentUser by remember(auth) { mutableStateOf(auth?.currentUser) }
    val credentialManager = remember(context) {
        runCatching { CredentialManager.create(context) }.getOrNull()
    }

    DisposableEffect(auth) {
        if (auth == null) {
            onDispose { }
        } else {
            val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
                currentUser = firebaseAuth.currentUser
            }
            auth.addAuthStateListener(listener)
            onDispose { auth.removeAuthStateListener(listener) }
        }
    }

    LaunchedEffect(auth, credentialManager) {
        if (auth != null && credentialManager != null && currentUser == null) {
            AuthHelper.attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                scope = scope,
                onAuthSuccess = { currentUser = auth.currentUser },
                onUnauthenticated = { /* Stay on AuthScreen */ }
            )
        }
    }

    var showSplash by rememberSaveable { mutableStateOf(true) }
    var pendingRegisteredName by rememberSaveable { mutableStateOf("") }
    val user = currentUser

    Box(modifier = Modifier.fillMaxSize()) {
        if (user != null) {
            val uid = user.uid
            val resolvedDisplayName = pendingRegisteredName.ifBlank { user.displayName.orEmpty() }
            key(uid) {
                val vm: FikirdenViewModel = viewModel(
                    key = "auth_$uid",
                    factory = viewModelFactory {
                        initializer {
                            val app = checkNotNull(this[APPLICATION_KEY])
                            val dbId = app.getString(R.string.firestore_database_id)
                            val db = FirebaseFirestore.getInstance(dbId)
                            FikirdenViewModel(
                                repository = FikirdenRepository(db),
                                extensionsRepository = FikirdenExtensionsRepository(db),
                                ecosystemRepository = EcosystemRepository(db),
                                currentUserId = uid,
                                initialEmail = user.email.orEmpty(),
                                initialDisplayName = resolvedDisplayName
                            )
                        }
                    }
                )
                AuthenticatedShell(
                    viewModel = vm,
                    fallbackDisplayName = resolvedDisplayName,
                    openUpdatesSignal = openUpdatesSignal,
                    onSignOut = {
                        pendingRegisteredName = ""
                        NotificationSyncWorker.cancel(context)
                        scope.launch {
                            withTimeoutOrNull(3_000L) {
                                FcmTokenManager.unregisterCurrentToken(context)
                            }
                            val cm = credentialManager
                            if (cm != null) {
                                AuthHelper.signOut(cm, scope) {
                                    currentUser = null
                                }
                            } else {
                                runCatching { auth?.signOut() }
                                currentUser = null
                            }
                        }
                    }
                )
            }
        } else {
            AuthScreen(
                onGoogleAuthSuccess = { currentUser = auth?.currentUser },
                onRegisteredWithName = { savedName -> pendingRegisteredName = savedName.trim() },
                configurationWarning = if (auth == null) {
                    "Uygulama bağlantı yapılandırması eksik olduğu için giriş şu an kullanılamıyor. Lütfen yöneticinizle iletişime geçin."
                } else {
                    null
                }
            )
        }

        AnimatedVisibility(
            visible = showSplash,
            exit = fadeOut(animationSpec = tween(durationMillis = 340))
        ) {
            AnimatedLogoSplashScreen(
                onAnimationFinished = { showSplash = false }
            )
        }
    }
}

@Composable
private fun AuthenticatedShell(
    viewModel: FikirdenViewModel,
    fallbackDisplayName: String,
    openUpdatesSignal: Int,
    onSignOut: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val dbId = remember(context) { context.getString(R.string.firestore_database_id) }
    val privacyRepo = remember(dbId) { PrivacyRepository(FirebaseFirestore.getInstance(dbId)) }
    val appPrefs by AppPreferencesManager.observe(context)
        .collectAsStateWithLifecycle(initialValue = AppPreferences())

    var privacyRequests by remember { mutableStateOf<List<PrivacyRequestItem>>(emptyList()) }
    var isLoadingPrivacyRequests by remember { mutableStateOf(false) }
    var isDeletingAccount by remember { mutableStateOf(false) }

    var updateResult by remember { mutableStateOf<UpdateCheckResult>(UpdateCheckResult.Idle) }
    var downloadState by remember { mutableStateOf<ApkDownloadState>(ApkDownloadState.Idle) }
    var bannerDismissedForTag by remember { mutableStateOf<String?>(null) }
    var autoPromptedUpdateTag by rememberSaveable { mutableStateOf("") }
    var pendingInstallApkPath by rememberSaveable { mutableStateOf("") }
    var showUpdateDialog by remember { mutableStateOf(false) }
    var showUpdatesOverlay by remember { mutableStateOf(false) }
    var lastHandledUpdatesSignal by rememberSaveable { mutableIntStateOf(0) }
    var showNotificationsSheet by remember { mutableStateOf(false) }
    var showAiCoachOverlay by remember { mutableStateOf(false) }
    var showSupportOverlay by remember { mutableStateOf(false) }
    var subjectsInitialTab by remember { mutableIntStateOf(0) }

    val handleSelectTheme: (AppThemeMode) -> Unit = { mode ->
        scope.launch { AppPreferencesManager.setThemeMode(context, mode) }
    }
    val handleToggleExamReminders: (Boolean) -> Unit = { enabled ->
        scope.launch {
            AppPreferencesManager.setExamRemindersEnabled(context, enabled)
            if (enabled && !state.isDeveloperAdmin) {
                ExamReminderScheduler.syncReminders(context, state.scheduledExams)
            }
        }
    }
    val handleSaveConsents: (Boolean, Boolean, Boolean) -> Unit = { aiConsent, diagnostics, guardian ->
        scope.launch {
            AppPreferencesManager.setAiConsentGranted(context, aiConsent)
            AppPreferencesManager.setDiagnosticLogsEnabled(context, diagnostics)
            privacyRepo.saveConsentRecord(
                aiConsentGranted = aiConsent,
                diagnosticLogsEnabled = diagnostics,
                kvkkNoticeAcknowledged = aiConsent || guardian,
                guardianConfirmed = guardian
            ).onFailure {
                snackbarHostState.showSnackbar("Rıza kaydı sunucuya yazılamadı; yerel tercihler kaydedildi.")
            }
        }
    }
    val handleLoadPrivacyRequests: () -> Unit = {
        scope.launch {
            isLoadingPrivacyRequests = true
            privacyRepo.loadMyPrivacyRequests().onSuccess { privacyRequests = it }
            isLoadingPrivacyRequests = false
        }
    }
    val handleSubmitPrivacyRequest: (PrivacyRequestType, String, (Result<Unit>) -> Unit) -> Unit = { type, note, onFinished ->
        scope.launch {
            val res = privacyRepo.submitPrivacyRequest(type, note).map { Unit }
            if (res.isSuccess) {
                privacyRepo.loadMyPrivacyRequests().onSuccess { privacyRequests = it }
            }
            onFinished(res)
        }
    }
    val handleDeleteAccount: (((Result<AccountDeletionResult>) -> Unit) -> Unit) = { onFinished ->
        scope.launch {
            isDeletingAccount = true
            val res = privacyRepo.deleteAccountAndData(context)
            isDeletingAccount = false
            onFinished(res)
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* Permission result handled gracefully in AppNotificationHelper */ }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !AppNotificationHelper.hasPermission(context)
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        AppNotificationHelper.ensureChannel(context)
        NotificationSyncWorker.schedule(context)
        UpdateCheckWorker.schedule(context)
        FcmTokenManager.syncCurrentToken(context)
    }

    LaunchedEffect(state.notifications, state.latestIncomingNotification) {
        val activeUid = Firebase.auth.currentUser?.uid.orEmpty()
        if (activeUid.isBlank()) return@LaunchedEffect

        val incoming = state.latestIncomingNotification
        val seen = AppNotificationHelper.getSeenIds(context, activeUid)
        if (incoming != null) {
            if (incoming.id !in seen) {
                AppNotificationHelper.showNotification(
                    context = context,
                    idSeed = incoming.id,
                    title = incoming.title,
                    body = incoming.body
                )
            }
            viewModel.consumeIncomingNotification()
        }

        if (state.notifications.isNotEmpty()) {
            AppNotificationHelper.markSeen(
                context = context,
                userId = activeUid,
                ids = state.notifications.map { it.id },
                markPrimed = true
            )
        }
    }

    LaunchedEffect(state.scheduledExams, state.isDeveloperAdmin, appPrefs.examRemindersEnabled) {
        if (!state.isDeveloperAdmin && appPrefs.examRemindersEnabled) {
            ExamReminderScheduler.syncReminders(context, state.scheduledExams)
        }
    }

    fun triggerUpdateCheck(repoOverride: String? = null) {
        if (updateResult is UpdateCheckResult.Checking) return
        scope.launch {
            updateResult = UpdateCheckResult.Checking
            val result = AppUpdateManager.checkForUpdate(
                context = context,
                repoOverride = repoOverride,
                minSupportedVersion = state.globalConfig.minSupportedVersion,
                mandatoryMessage = state.globalConfig.mandatoryUpdateMessage
            )
            updateResult = result
            if (result is UpdateCheckResult.UpdateAvailable) {
                val tag = result.release.tagName
                if (result.severity == UpdateSeverity.CRITICAL || autoPromptedUpdateTag != tag) {
                    autoPromptedUpdateTag = tag
                    showUpdateDialog = true
                }
            }
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(Unit) {
        val configuredRepo = AppUpdateManager.getConfiguredRepo(context)
        if (configuredRepo.isNotBlank() && !AppUpdateManager.shouldSkipForegroundAutoCheck(context)) {
            triggerUpdateCheck(configuredRepo)
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                if (pendingInstallApkPath.isNotBlank() && AppUpdateManager.canInstallPackages(context)) {
                    val path = pendingInstallApkPath
                    pendingInstallApkPath = ""
                    val (installRes, msg) = AppUpdateManager.launchApkInstaller(context, path)
                    if (installRes == ApkInstallLaunchResult.FAILED && !msg.isNullOrBlank()) {
                        scope.launch { snackbarHostState.showSnackbar(msg) }
                    }
                }
                scope.launch {
                    val configuredRepo = AppUpdateManager.getConfiguredRepo(context)
                    if (configuredRepo.isNotBlank() && !AppUpdateManager.shouldSkipForegroundAutoCheck(context)) {
                        triggerUpdateCheck(configuredRepo)
                    }
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(openUpdatesSignal) {
        if (openUpdatesSignal > 0 && openUpdatesSignal != lastHandledUpdatesSignal) {
            lastHandledUpdatesSignal = openUpdatesSignal
            showUpdatesOverlay = true
            if (updateResult !is UpdateCheckResult.Checking) {
                triggerUpdateCheck()
            }
        }
    }

    LaunchedEffect(state.snackMessage, state.errorMessage) {
        val msg = state.snackMessage ?: state.errorMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearMessage()
        }
    }

    if (state.isLoading && state.profile == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
        }
        return
    }

    // Full-screen Maintenance Mode gate for non-admin accounts
    if (state.globalConfig.maintenanceMode && !state.isDeveloperAdmin) {
        MaintenanceScreen(
            message = state.globalConfig.maintenanceMessage,
            onSignOut = onSignOut
        )
        return
    }

    // Suspended account gate for non-admin accounts
    if (state.profile?.suspended == true && !state.isDeveloperAdmin) {
        SuspendedAccountScreen(
            reason = state.profile?.suspensionReason.orEmpty(),
            onSignOut = onSignOut
        )
        return
    }

    if ((state.needsOnboarding || state.profile == null) && !state.isDeveloperAdmin) {
        OnboardingScreen(
            initialName = state.profile?.displayName?.takeIf { it.isNotBlank() } ?: fallbackDisplayName,
            isLoading = state.isLoading,
            errorMessage = state.errorMessage,
            onComplete = { name, role, grade, courseCode, parentCode, teacherBranch, teacherCode ->
                viewModel.completeOnboarding(
                    displayName = name,
                    role = role,
                    gradeLevel = grade,
                    optionalCourseCode = courseCode,
                    parentLinkCode = parentCode,
                    teacherBranch = teacherBranch,
                    teacherJoinCode = teacherCode
                )
            }
        )
        return
    }

    val availableUpdate = updateResult as? UpdateCheckResult.UpdateAvailable
    val handleInstallApk: (String) -> Unit = { filePath ->
        val (status, msg) = AppUpdateManager.launchApkInstaller(context, filePath)
        when (status) {
            ApkInstallLaunchResult.LAUNCHED -> {
                pendingInstallApkPath = ""
            }
            ApkInstallLaunchResult.PERMISSION_REQUIRED -> {
                pendingInstallApkPath = filePath
                if (!msg.isNullOrBlank()) {
                    scope.launch { snackbarHostState.showSnackbar(msg) }
                }
            }
            ApkInstallLaunchResult.FAILED -> {
                pendingInstallApkPath = ""
                if (!msg.isNullOrBlank()) {
                    scope.launch { snackbarHostState.showSnackbar(msg) }
                }
            }
        }
    }
    val handleDownloadAndVerify: (GitHubReleaseInfo, String) -> Unit = { release, repo ->
        if (downloadState !is ApkDownloadState.Downloading && downloadState !is ApkDownloadState.Verifying) {
            scope.launch {
                downloadState = ApkDownloadState.Downloading(0f, 0L, release.apkSizeBytes)
                val result = AppUpdateManager.downloadAndVerifyApk(
                    context = context,
                    release = release,
                    expectedRepo = repo,
                    onState = { st -> downloadState = st }
                )
                when (result) {
                    is ApkDownloadState.Verified -> handleInstallApk(result.filePath)
                    is ApkDownloadState.Failed -> snackbarHostState.showSnackbar(result.message)
                    else -> Unit
                }
            }
        }
    }
    val handleOpenReleaseUrl: (String, String) -> Unit = { url, repo ->
        val res = AppUpdateManager.openInBrowser(context, url, repo)
        res.onFailure { err ->
            scope.launch {
                snackbarHostState.showSnackbar(err.localizedMessage ?: "Tarayıcı açılamadı.")
            }
        }
    }
    val handleStartInAppUpdate: (GitHubReleaseInfo) -> Unit = { release ->
        showUpdateDialog = false
        showUpdatesOverlay = true
        val currentVerified = downloadState as? ApkDownloadState.Verified
        if (currentVerified != null) {
            handleInstallApk(currentVerified.filePath)
        } else {
            scope.launch {
                val repo = AppUpdateManager.getConfiguredRepo(context)
                if (!release.apkDownloadUrl.isNullOrBlank()) {
                    handleDownloadAndVerify(release, repo)
                } else {
                    handleOpenReleaseUrl(release.htmlUrl, repo)
                }
            }
        }
    }

    if (showUpdatesOverlay) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.systemBars,
            snackbarHost = { SnackbarHost(snackbarHostState) }
        ) { pad ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(pad)
            ) {
                AppUpdateScreen(
                    updateResult = updateResult,
                    downloadState = downloadState,
                    canEditRepo = state.isDeveloperAdmin,
                    onCheckUpdate = { repo -> triggerUpdateCheck(repo) },
                    onDownloadAndVerify = handleDownloadAndVerify,
                    onInstallVerifiedApk = handleInstallApk,
                    onOpenReleasePage = handleOpenReleaseUrl,
                    onBack = { showUpdatesOverlay = false }
                )
            }
        }
        return
    }

    // Exclusive developer-only experience: no student, parent, teacher, or course manager features
    if (state.isDeveloperAdmin) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.systemBars,
            snackbarHost = { SnackbarHost(snackbarHostState) }
        ) { pad ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(pad)
            ) {
                if (availableUpdate != null &&
                    (availableUpdate.severity == UpdateSeverity.CRITICAL || bannerDismissedForTag != availableUpdate.release.tagName)
                ) {
                    UpdateAvailableBanner(
                        release = availableUpdate.release,
                        currentVersion = availableUpdate.currentVersion,
                        severity = availableUpdate.severity,
                        onOpenDetails = { handleStartInAppUpdate(availableUpdate.release) },
                        onInspectDetails = { showUpdatesOverlay = true },
                        onDismiss = { bannerDismissedForTag = availableUpdate.release.tagName }
                    )
                }
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    DeveloperAdminScreen(
                        state = state,
                        onBack = null,
                        onRefresh = viewModel::refreshAdminData,
                        onSaveConfig = viewModel::updateGlobalConfig,
                        onBroadcast = viewModel::sendAdminBroadcast,
                        onUpdateUserRole = viewModel::updateUserRoleByAdmin,
                        onSetUserSuspended = viewModel::setUserSuspendedByAdmin,
                        onCreateCourse = viewModel::createCourseByAdmin,
                        onSetCourseDisabled = viewModel::setCourseDisabledByAdmin,
                        onRunGradePromotions = viewModel::runGradePromotions,
                        onResolveError = viewModel::resolveSystemError,
                        onOpenSupportTicket = viewModel::openSupportTicket,
                        onSendSupportMessage = viewModel::sendSupportMessage,
                        onUpdateSupportStatus = viewModel::updateSupportTicketStatus,
                        onSignOut = onSignOut,
                        onOpenNotifications = { showNotificationsSheet = true }
                    )
                }
            }
        }
        if (showNotificationsSheet) {
            NotificationsBottomSheet(
                notifications = state.notifications,
                onMarkRead = viewModel::markNotificationRead,
                onMarkAllRead = viewModel::markAllNotificationsRead,
                onDismiss = { showNotificationsSheet = false }
            )
        }
        return
    }

    if (showAiCoachOverlay) {
        BackHandler { showAiCoachOverlay = false }
        Scaffold(
            containerColor = MaterialTheme.colorScheme.surface,
            contentWindowInsets = WindowInsets.systemBars,
            snackbarHost = { SnackbarHost(snackbarHostState) }
        ) { pad ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(pad)
            ) {
                StudentQuestionsScreen(
                    state = state,
                    onSendChatMessage = { subject, text, atts ->
                        if (appPrefs.aiConsentGranted) {
                            viewModel.sendChatMessage(context, subject, text, atts)
                        } else {
                            scope.launch {
                                snackbarHostState.showSnackbar("Lütfen önce yapay zekâ veri işleme iznini onaylayın.")
                            }
                        }
                    },
                    onOpenThread = viewModel::openChatThread,
                    onDeleteThread = viewModel::deleteChatThread,
                    onClearChat = viewModel::clearChat,
                    onGenerateQuiz = { subject ->
                        if (appPrefs.aiConsentGranted) {
                            viewModel.generatePracticeQuiz(subject)
                        } else {
                            scope.launch {
                                snackbarHostState.showSnackbar("Lütfen önce yapay zekâ veri işleme iznini onaylayın.")
                            }
                        }
                    },
                    onSelectQuizAnswer = viewModel::selectQuizAnswer,
                    onSubmitQuiz = viewModel::submitQuiz,
                    onOpenNotifications = { showNotificationsSheet = true },
                    onBack = { showAiCoachOverlay = false },
                    aiConsentGranted = appPrefs.aiConsentGranted,
                    onGrantAiConsent = {
                        handleSaveConsents(true, appPrefs.diagnosticLogsEnabled, false)
                    }
                )
            }
        }
        if (showNotificationsSheet) {
            NotificationsBottomSheet(
                notifications = state.notifications,
                onMarkRead = viewModel::markNotificationRead,
                onMarkAllRead = viewModel::markAllNotificationsRead,
                onDismiss = { showNotificationsSheet = false }
            )
        }
        return
    }

    if (showSupportOverlay) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.systemBars,
            snackbarHost = { SnackbarHost(snackbarHostState) }
        ) { pad ->
            Box(modifier = Modifier.fillMaxSize().padding(pad)) {
                SupportCenterScreen(
                    state = state,
                    onOpenTicket = viewModel::openSupportTicket,
                    onCreateTicket = viewModel::createSupportTicket,
                    onSendMessage = viewModel::sendSupportMessage,
                    onBack = {
                        viewModel.openSupportTicket(null)
                        showSupportOverlay = false
                    }
                )
            }
        }
        return
    }

    val role = state.activeRole
    val defaultTab = if (role == UserRole.STUDENT) 2 else 0
    var selectedTab by remember(role) { mutableIntStateOf(defaultTab) }

    BackHandler(enabled = selectedTab != defaultTab) {
        selectedTab = defaultTab
    }

    val navItems = remember(role) {
        when (role) {
            UserRole.STUDENT -> listOf(
                NavTabItem("Konular", Icons.AutoMirrored.Outlined.MenuBook, Icons.AutoMirrored.Filled.MenuBook, "nav_student_subjects"),
                NavTabItem("Kaynaklar", Icons.AutoMirrored.Outlined.LibraryBooks, Icons.AutoMirrored.Filled.LibraryBooks, "nav_student_resources"),
                NavTabItem("Ana Sayfa", Icons.Outlined.Home, Icons.Filled.Home, "nav_student_home", isCenterHighlight = true),
                NavTabItem("İstatistikler", Icons.Outlined.Insights, Icons.Filled.Insights, "nav_student_stats"),
                NavTabItem("Profil", Icons.Outlined.Person, Icons.Filled.Person, "nav_profile")
            )
            UserRole.PARENT -> listOf(
                NavTabItem("Genel", Icons.Outlined.Home, Icons.Filled.Home, "nav_parent_home"),
                NavTabItem("Denemeler", Icons.Outlined.Assessment, Icons.Filled.Assessment, "nav_parent_exams"),
                NavTabItem("Profil", Icons.Outlined.Person, Icons.Filled.Person, "nav_profile")
            )
            UserRole.TEACHER -> listOf(
                NavTabItem("Sınıflarım", Icons.Outlined.Groups, Icons.Filled.Groups, "nav_teacher_classes"),
                NavTabItem("Analiz", Icons.Outlined.Analytics, Icons.Filled.Analytics, "nav_teacher_analysis"),
                NavTabItem("Profil", Icons.Outlined.Person, Icons.Filled.Person, "nav_profile")
            )
            UserRole.COUNSELOR -> listOf(
                NavTabItem("Öğrenciler", Icons.Outlined.Groups, Icons.Filled.Groups, "nav_counselor_students"),
                NavTabItem("Program", Icons.Outlined.Dashboard, Icons.Filled.Dashboard, "nav_counselor_schedule"),
                NavTabItem("Randevu", Icons.Outlined.Class, Icons.Filled.Class, "nav_counselor_appointments"),
                NavTabItem("Notlar", Icons.Outlined.Assessment, Icons.Filled.Assessment, "nav_counselor_notes"),
                NavTabItem("Profil", Icons.Outlined.Person, Icons.Filled.Person, "nav_profile")
            )
            UserRole.COURSE_MANAGER -> listOf(
                NavTabItem("Genel", Icons.Outlined.Dashboard, Icons.Filled.Dashboard, "nav_manager_home"),
                NavTabItem("Sınıflar", Icons.Outlined.Class, Icons.Filled.Class, "nav_manager_classes"),
                NavTabItem("Toplu Deneme", Icons.Outlined.UploadFile, Icons.Filled.UploadFile, "nav_manager_bulk"),
                NavTabItem("Profil", Icons.Outlined.Person, Icons.Filled.Person, "nav_profile")
            )
        }
    }

    val handleOpenRelease: () -> Unit = {
        availableUpdate?.let { info ->
            handleStartInAppUpdate(info.release)
        }
    }

    val density = LocalDensity.current
    val isImeVisible = WindowInsets.ime.getBottom(density) > 0

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.systemBars,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!useRail && !isImeVisible) {
                    if (role == UserRole.STUDENT) {
                        StudentCenterElevatedBottomBar(
                            items = navItems,
                            selectedIndex = selectedTab,
                            onSelect = { idx ->
                                if (idx == 0) subjectsInitialTab = 0
                                selectedTab = idx
                            }
                        )
                    } else {
                        Column {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surface,
                                tonalElevation = 0.dp
                            ) {
                                navItems.forEachIndexed { idx, item ->
                                    val isSelected = selectedTab == idx
                                    NavigationBarItem(
                                        selected = isSelected,
                                        onClick = { selectedTab = idx },
                                        icon = {
                                            Icon(
                                                imageVector = if (isSelected) item.selectedIcon else item.icon,
                                                contentDescription = item.label
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = item.label,
                                                maxLines = 1,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                            )
                                        },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                            selectedTextColor = MaterialTheme.colorScheme.primary,
                                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                        ),
                                        modifier = Modifier.testTag(item.testTag)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                        navItems.forEachIndexed { idx, item ->
                            val isSelected = selectedTab == idx
                            NavigationRailItem(
                                selected = isSelected,
                                onClick = { selectedTab = idx },
                                icon = {
                                    Icon(
                                        imageVector = if (isSelected) item.selectedIcon else item.icon,
                                        contentDescription = item.label
                                    )
                                },
                                label = {
                                    Text(
                                        text = item.label,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                    )
                                },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                )
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                ) {
                    if (availableUpdate != null &&
                        (availableUpdate.severity == UpdateSeverity.CRITICAL || bannerDismissedForTag != availableUpdate.release.tagName)
                    ) {
                        UpdateAvailableBanner(
                            release = availableUpdate.release,
                            currentVersion = availableUpdate.currentVersion,
                            severity = availableUpdate.severity,
                            onOpenDetails = { handleStartInAppUpdate(availableUpdate.release) },
                            onInspectDetails = { showUpdatesOverlay = true },
                            onDismiss = { bannerDismissedForTag = availableUpdate.release.tagName }
                        )
                    }
                    GlobalAnnouncementBanner(
                        text = state.globalConfig.globalAnnouncement,
                        isEmergency = state.globalConfig.emergencyShutdown
                    )

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize()
                    ) {
                        when (role) {
                            UserRole.STUDENT -> when (selectedTab) {
                                0 -> StudentSubjectsScreen(
                                    state = state,
                                    initialSubTab = subjectsInitialTab,
                                    onToggleHomework = viewModel::toggleHomeworkCompleted,
                                    onOpenAiCoach = { showAiCoachOverlay = true },
                                    onOpenResources = { selectedTab = 1 },
                                    onOpenNotifications = { showNotificationsSheet = true },
                                    onRequestAppointment = viewModel::requestCounselingAppointment,
                                    onCancelAppointment = { ap -> viewModel.updateAppointmentStatus(ap, AppointmentStatus.CANCELLED) },
                                    onToggleStudySessionEnroll = viewModel::toggleStudySessionEnroll
                                )
                                1 -> StudentResourcesScreen(
                                    state = state,
                                    onAddBook = viewModel::addResourceBook,
                                    onUpdateProgress = viewModel::updateBookProgress,
                                    onOpenAiCoach = { showAiCoachOverlay = true },
                                    onOpenNotifications = { showNotificationsSheet = true }
                                )
                                2 -> StudentDashboardScreen(
                                    state = state,
                                    onOpenAiCoach = { showAiCoachOverlay = true },
                                    onOpenSubjects = {
                                        subjectsInitialTab = 0
                                        selectedTab = 0
                                    },
                                    onOpenCourseHub = {
                                        subjectsInitialTab = 1
                                        selectedTab = 0
                                    },
                                    onOpenResources = { selectedTab = 1 },
                                    onOpenStats = { selectedTab = 3 },
                                    onOpenProfile = { selectedTab = 4 },
                                    onOpenNotifications = { showNotificationsSheet = true }
                                )
                                3 -> StudentExamsScreen(
                                    state = state,
                                    onAddExam = viewModel::addExam,
                                    onOpenNotifications = { showNotificationsSheet = true }
                                )
                                else -> ProfileScreen(
                                    state = state,
                                    onUpdateGrade = viewModel::updateGradeLevel,
                                    onJoinCourse = viewModel::joinCourse,
                                    onLeaveCourse = viewModel::leaveCourse,
                                    onRegenerateLinkCode = viewModel::regenerateLinkCode,
                                    onSignOut = onSignOut,
                                    updateResult = updateResult,
                                    onOpenUpdates = { showUpdatesOverlay = true },
                                    onOpenSupport = { showSupportOverlay = true },
                                    appPrefs = appPrefs,
                                    privacyRequests = privacyRequests,
                                    isLoadingPrivacyRequests = isLoadingPrivacyRequests,
                                    isDeletingAccount = isDeletingAccount,
                                    onSelectTheme = handleSelectTheme,
                                    onToggleExamReminders = handleToggleExamReminders,
                                    onSaveConsents = handleSaveConsents,
                                    onSubmitPrivacyRequest = handleSubmitPrivacyRequest,
                                    onLoadPrivacyRequests = handleLoadPrivacyRequests,
                                    onDeleteAccount = handleDeleteAccount
                                )
                            }

                            UserRole.PARENT -> when (selectedTab) {
                                0 -> ParentScreen(
                                    state = state,
                                    showExamsOnly = false,
                                    onSelectChild = viewModel::selectChild,
                                    onLinkStudentCode = viewModel::linkStudentByQrOrCode,
                                    onOpenNotifications = { showNotificationsSheet = true }
                                )
                                1 -> ParentScreen(
                                    state = state,
                                    showExamsOnly = true,
                                    onSelectChild = viewModel::selectChild,
                                    onLinkStudentCode = viewModel::linkStudentByQrOrCode,
                                    onOpenNotifications = { showNotificationsSheet = true }
                                )
                                else -> ProfileScreen(
                                    state = state,
                                    onUpdateGrade = viewModel::updateGradeLevel,
                                    onJoinCourse = viewModel::joinCourse,
                                    onLeaveCourse = viewModel::leaveCourse,
                                    onRegenerateLinkCode = viewModel::regenerateLinkCode,
                                    onSignOut = onSignOut,
                                    updateResult = updateResult,
                                    onOpenUpdates = { showUpdatesOverlay = true },
                                    onOpenSupport = { showSupportOverlay = true },
                                    appPrefs = appPrefs,
                                    privacyRequests = privacyRequests,
                                    isLoadingPrivacyRequests = isLoadingPrivacyRequests,
                                    isDeletingAccount = isDeletingAccount,
                                    onSelectTheme = handleSelectTheme,
                                    onToggleExamReminders = handleToggleExamReminders,
                                    onSaveConsents = handleSaveConsents,
                                    onSubmitPrivacyRequest = handleSubmitPrivacyRequest,
                                    onLoadPrivacyRequests = handleLoadPrivacyRequests,
                                    onDeleteAccount = handleDeleteAccount
                                )
                            }

                            UserRole.TEACHER -> when (selectedTab) {
                                0 -> TeacherScreen(
                                    state = state,
                                    showAnalysisTab = false,
                                    onSelectStudent = { id ->
                                        viewModel.selectTeacherStudent(id)
                                        selectedTab = 1
                                    },
                                    onJoinCourseAsTeacher = viewModel::joinCourseAsTeacher,
                                    onOpenNotifications = { showNotificationsSheet = true },
                                    onAssignHomework = viewModel::assignHomework,
                                    onDeleteHomework = viewModel::deleteHomework,
                                    onSaveAttendance = viewModel::saveAttendanceBatch,
                                    onPublishAnnouncement = viewModel::publishAnnouncement,
                                    onDeleteAnnouncement = viewModel::deleteAnnouncement,
                                    onScheduleExam = viewModel::scheduleMockExam,
                                    onDeleteScheduledExam = viewModel::deleteScheduledExam,
                                    onCreateStudySession = viewModel::createStudySession,
                                    onDeleteStudySession = viewModel::deleteStudySession
                                )
                                1 -> TeacherScreen(
                                    state = state,
                                    showAnalysisTab = true,
                                    onSelectStudent = viewModel::selectTeacherStudent,
                                    onJoinCourseAsTeacher = viewModel::joinCourseAsTeacher,
                                    onOpenNotifications = { showNotificationsSheet = true },
                                    onAssignHomework = viewModel::assignHomework,
                                    onDeleteHomework = viewModel::deleteHomework,
                                    onSaveAttendance = viewModel::saveAttendanceBatch,
                                    onPublishAnnouncement = viewModel::publishAnnouncement,
                                    onDeleteAnnouncement = viewModel::deleteAnnouncement,
                                    onScheduleExam = viewModel::scheduleMockExam,
                                    onDeleteScheduledExam = viewModel::deleteScheduledExam,
                                    onCreateStudySession = viewModel::createStudySession,
                                    onDeleteStudySession = viewModel::deleteStudySession
                                )
                                else -> ProfileScreen(
                                    state = state,
                                    onUpdateGrade = viewModel::updateGradeLevel,
                                    onJoinCourse = viewModel::joinCourse,
                                    onLeaveCourse = viewModel::leaveCourse,
                                    onRegenerateLinkCode = viewModel::regenerateLinkCode,
                                    onSignOut = onSignOut,
                                    updateResult = updateResult,
                                    onOpenUpdates = { showUpdatesOverlay = true },
                                    onOpenSupport = { showSupportOverlay = true },
                                    appPrefs = appPrefs,
                                    privacyRequests = privacyRequests,
                                    isLoadingPrivacyRequests = isLoadingPrivacyRequests,
                                    isDeletingAccount = isDeletingAccount,
                                    onSelectTheme = handleSelectTheme,
                                    onToggleExamReminders = handleToggleExamReminders,
                                    onSaveConsents = handleSaveConsents,
                                    onSubmitPrivacyRequest = handleSubmitPrivacyRequest,
                                    onLoadPrivacyRequests = handleLoadPrivacyRequests,
                                    onDeleteAccount = handleDeleteAccount
                                )
                            }

                            UserRole.COUNSELOR -> when (selectedTab) {
                                0, 1, 2, 3 -> CounselorScreen(
                                    state = state,
                                    tabIndex = selectedTab,
                                    onJoinCourseAsTeacher = viewModel::joinCourseAsTeacher,
                                    onSaveAvailability = viewModel::saveCounselorAvailability,
                                    onUpdateAppointmentStatus = viewModel::updateAppointmentStatus,
                                    onSaveCounselingRecord = viewModel::saveCounselingRecord,
                                    onOpenNotifications = { showNotificationsSheet = true }
                                )
                                else -> ProfileScreen(
                                    state = state,
                                    onUpdateGrade = viewModel::updateGradeLevel,
                                    onJoinCourse = viewModel::joinCourse,
                                    onLeaveCourse = viewModel::leaveCourse,
                                    onRegenerateLinkCode = viewModel::regenerateLinkCode,
                                    onSignOut = onSignOut,
                                    updateResult = updateResult,
                                    onOpenUpdates = { showUpdatesOverlay = true },
                                    onOpenSupport = { showSupportOverlay = true },
                                    appPrefs = appPrefs,
                                    privacyRequests = privacyRequests,
                                    isLoadingPrivacyRequests = isLoadingPrivacyRequests,
                                    isDeletingAccount = isDeletingAccount,
                                    onSelectTheme = handleSelectTheme,
                                    onToggleExamReminders = handleToggleExamReminders,
                                    onSaveConsents = handleSaveConsents,
                                    onSubmitPrivacyRequest = handleSubmitPrivacyRequest,
                                    onLoadPrivacyRequests = handleLoadPrivacyRequests,
                                    onDeleteAccount = handleDeleteAccount
                                )
                            }

                            UserRole.COURSE_MANAGER -> when (selectedTab) {
                                0, 1, 2 -> CourseManagerScreen(
                                    state = state,
                                    tabIndex = selectedTab,
                                    onCreateCourse = viewModel::createCourse,
                                    onCreateClass = viewModel::createClass,
                                    onRegenerateJoinCode = viewModel::regenerateClassJoinCode,
                                    onRegenerateTeacherCode = viewModel::regenerateTeacherJoinCode,
                                    onToggleTeacher = viewModel::toggleTeacherInClass,
                                    onRemoveStudent = viewModel::removeStudentFromClass,
                                    onUploadBulkExam = viewModel::uploadBulkExam,
                                    onOpenNotifications = { showNotificationsSheet = true },
                                    onPublishAnnouncement = viewModel::publishAnnouncement,
                                    onDeleteAnnouncement = viewModel::deleteAnnouncement,
                                    onScheduleExam = viewModel::scheduleMockExam,
                                    onDeleteScheduledExam = viewModel::deleteScheduledExam,
                                    onAddBranch = viewModel::addCourseBranch,
                                    onAssignCounselor = viewModel::assignCounselorToClass,
                                    onVerifyAppointment = viewModel::verifyAppointmentByManager,
                                    onAddTimetableEntry = viewModel::addTimetableEntry,
                                    onDeleteTimetableEntry = viewModel::deleteTimetableEntry,
                                    onCreateStudySession = viewModel::createStudySession,
                                    onDeleteStudySession = viewModel::deleteStudySession
                                )
                                else -> ProfileScreen(
                                    state = state,
                                    onUpdateGrade = viewModel::updateGradeLevel,
                                    onJoinCourse = viewModel::joinCourse,
                                    onLeaveCourse = viewModel::leaveCourse,
                                    onRegenerateLinkCode = viewModel::regenerateLinkCode,
                                    onSignOut = onSignOut,
                                    updateResult = updateResult,
                                    onOpenUpdates = { showUpdatesOverlay = true },
                                    onOpenSupport = { showSupportOverlay = true },
                                    appPrefs = appPrefs,
                                    privacyRequests = privacyRequests,
                                    isLoadingPrivacyRequests = isLoadingPrivacyRequests,
                                    isDeletingAccount = isDeletingAccount,
                                    onSelectTheme = handleSelectTheme,
                                    onToggleExamReminders = handleToggleExamReminders,
                                    onSaveConsents = handleSaveConsents,
                                    onSubmitPrivacyRequest = handleSubmitPrivacyRequest,
                                    onLoadPrivacyRequests = handleLoadPrivacyRequests,
                                    onDeleteAccount = handleDeleteAccount
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showUpdateDialog && availableUpdate != null) {
        UpdateAvailableDialog(
            release = availableUpdate.release,
            currentVersion = availableUpdate.currentVersion,
            severity = availableUpdate.severity,
            mandatoryMessage = availableUpdate.mandatoryMessage,
            onOpenUpdates = {
                showUpdateDialog = false
                showUpdatesOverlay = true
            },
            onOpenBrowser = handleOpenRelease,
            onDismiss = { showUpdateDialog = false }
        )
    }

    if (showNotificationsSheet) {
        NotificationsBottomSheet(
            notifications = state.notifications,
            onMarkRead = viewModel::markNotificationRead,
            onMarkAllRead = viewModel::markAllNotificationsRead,
            onDismiss = { showNotificationsSheet = false }
        )
    }
}

@Composable
private fun StudentCenterElevatedBottomBar(
    items: List<NavTabItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 6.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.navigationBarsPadding()) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(68.dp)
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                items.forEachIndexed { idx, item ->
                    val isSelected = selectedIndex == idx
                    if (item.isCenterHighlight) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .weight(1.1f)
                                .fillMaxHeight()
                                .clickable { onSelect(idx) }
                                .testTag(item.testTag)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary,
                                border = BorderStroke(3.dp, MaterialTheme.colorScheme.surface),
                                modifier = Modifier
                                    .offset(y = (-8).dp)
                                    .size(48.dp)
                                    .shadow(6.dp, CircleShape)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (isSelected) item.selectedIcon else item.icon,
                                        contentDescription = item.label,
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }
                            Text(
                                text = item.label,
                                fontSize = 10.sp,
                                lineHeight = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.offset(y = (-6).dp)
                            )
                        }
                    } else {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clickable { onSelect(idx) }
                                .testTag(item.testTag)
                        ) {
                            Box(
                                modifier = Modifier
                                    .background(
                                        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                                        shape = RoundedCornerShape(999.dp)
                                    )
                                    .padding(horizontal = 12.dp, vertical = 4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isSelected) item.selectedIcon else item.icon,
                                    contentDescription = item.label,
                                    tint = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Text(
                                text = item.label,
                                fontSize = 10.sp,
                                lineHeight = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}
