package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.ManageAccounts
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.core.AppPreferences
import com.example.core.AppThemeMode
import com.example.core.AppVersion
import com.example.core.QrHelper
import com.example.core.UpdateCheckResult
import com.example.data.AccountDeletionResult
import com.example.data.PrivacyRequestItem
import com.example.data.PrivacyRequestType
import com.example.model.UserRole
import com.example.ui.FikirdenUiState
import com.example.ui.components.QrCodeImage

private sealed interface SettingsSubRoute {
    data object None : SettingsSubRoute
    data object Account : SettingsSubRoute
    data object Privacy : SettingsSubRoute
    data object Notifications : SettingsSubRoute
    data object Preferences : SettingsSubRoute
    data object Plans : SettingsSubRoute
    data object About : SettingsSubRoute
    data class Legal(val docType: LegalDocType) : SettingsSubRoute
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(
    state: FikirdenUiState,
    onUpdateGrade: (Int) -> Unit,
    onJoinCourse: (String) -> Unit,
    onLeaveCourse: () -> Unit,
    onRegenerateLinkCode: () -> Unit,
    onSignOut: () -> Unit,
    updateResult: UpdateCheckResult = UpdateCheckResult.Idle,
    onOpenUpdates: (() -> Unit)? = null,
    onOpenDeveloperAdmin: (() -> Unit)? = null,
    onOpenSupport: (() -> Unit)? = null,
    appPrefs: AppPreferences = AppPreferences(),
    privacyRequests: List<PrivacyRequestItem> = emptyList(),
    isLoadingPrivacyRequests: Boolean = false,
    isDeletingAccount: Boolean = false,
    onSelectTheme: ((AppThemeMode) -> Unit)? = null,
    onToggleExamReminders: ((Boolean) -> Unit)? = null,
    onSaveConsents: ((Boolean, Boolean, Boolean) -> Unit)? = null,
    onSubmitPrivacyRequest: ((PrivacyRequestType, String, (Result<Unit>) -> Unit) -> Unit)? = null,
    onLoadPrivacyRequests: (() -> Unit)? = null,
    onDeleteAccount: (((Result<AccountDeletionResult>) -> Unit) -> Unit)? = null
) {
    val profile = state.profile ?: return
    val clipboard = LocalClipboardManager.current
    var courseCodeInput by remember { mutableStateOf("") }
    var subRoute by remember { mutableStateOf<SettingsSubRoute>(SettingsSubRoute.None) }

    val currentVersionLabel = remember {
        runCatching { AppVersion.parse("v${BuildConfig.VERSION_NAME}") }
            .getOrDefault(AppVersion.CURRENT)
            .formatted()
    }

    when (val route = subRoute) {
        SettingsSubRoute.Account -> {
            AccountSettingsScreen(
                profile = profile,
                isDeleting = isDeletingAccount,
                onDeleteAccount = { onFinished ->
                    val handler = onDeleteAccount
                    if (handler != null) {
                        handler(onFinished)
                    } else {
                        onFinished(Result.failure(IllegalStateException("Hesap silme servisi şu an kullanılamıyor.")))
                    }
                },
                onSignOut = onSignOut,
                onBack = { subRoute = SettingsSubRoute.None }
            )
            return
        }
        SettingsSubRoute.Privacy -> {
            PrivacySecurityScreen(
                prefs = appPrefs,
                requests = privacyRequests,
                isLoadingRequests = isLoadingPrivacyRequests,
                onSaveConsents = { ai, diag, guardian ->
                    onSaveConsents?.invoke(ai, diag, guardian)
                },
                onSubmitRequest = { type, note, onFinished ->
                    val handler = onSubmitPrivacyRequest
                    if (handler != null) {
                        handler(type, note, onFinished)
                    } else {
                        onFinished(Result.failure(IllegalStateException("Talep servisi şu an kullanılamıyor.")))
                    }
                },
                onLoadRequests = { onLoadPrivacyRequests?.invoke() },
                onOpenLegalDoc = { doc -> subRoute = SettingsSubRoute.Legal(doc) },
                onSignOut = onSignOut,
                onBack = { subRoute = SettingsSubRoute.None }
            )
            return
        }
        SettingsSubRoute.Notifications -> {
            NotificationSettingsScreen(
                prefs = appPrefs,
                onToggleExamReminders = { enabled -> onToggleExamReminders?.invoke(enabled) },
                onBack = { subRoute = SettingsSubRoute.None }
            )
            return
        }
        SettingsSubRoute.Preferences -> {
            AppPreferencesScreen(
                prefs = appPrefs,
                updateResult = updateResult,
                unreadSupportCount = state.unreadSupportCountForUser,
                onSelectTheme = { mode -> onSelectTheme?.invoke(mode) },
                onOpenSupport = {
                    subRoute = SettingsSubRoute.None
                    onOpenSupport?.invoke()
                },
                onOpenUpdates = {
                    subRoute = SettingsSubRoute.None
                    onOpenUpdates?.invoke()
                },
                onOpenPlans = { subRoute = SettingsSubRoute.Plans },
                onOpenAbout = { subRoute = SettingsSubRoute.About },
                onBack = { subRoute = SettingsSubRoute.None }
            )
            return
        }
        SettingsSubRoute.Plans -> {
            InstitutionPlansScreen(onBack = { subRoute = SettingsSubRoute.Preferences })
            return
        }
        SettingsSubRoute.About -> {
            AboutScreen(
                onBack = { subRoute = SettingsSubRoute.Preferences },
                updateResult = updateResult,
                onOpenUpdates = onOpenUpdates?.let { open ->
                    {
                        subRoute = SettingsSubRoute.None
                        open()
                    }
                }
            )
            return
        }
        is SettingsSubRoute.Legal -> {
            LegalDocViewerScreen(
                docType = route.docType,
                onBack = { subRoute = SettingsSubRoute.Privacy }
            )
            return
        }
        SettingsSubRoute.None -> Unit
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // User Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = profile.displayName.take(1).uppercase().ifBlank { "?" },
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = profile.displayName,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = profile.email,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(4.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = profile.parsedRole.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                            if (state.isDeveloperAdmin) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.tertiaryContainer
                                ) {
                                    Text(
                                        text = "Geliştirici",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Student-specific: Velimi Bağla QR + Grade level + Course join
        if (profile.parsedRole == UserRole.STUDENT) {
            item {
                val linkCode = profile.linkCode
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .padding(18.dp)
                            .fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Outlined.QrCode2, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Text("Velimi Bağla", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                            }
                            IconButton(
                                onClick = onRegenerateLinkCode,
                                modifier = Modifier.testTag("regenerate_link_code_button")
                            ) {
                                Icon(Icons.Outlined.Refresh, contentDescription = "Yeni QR kod üret", tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                        Text(
                            text = "Veliniz bu QR kodu tarayarak yalnızca genel deneme sonuçlarınızı ve ders gelişiminizi görebilir.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (linkCode.isNotBlank()) {
                            val qrPayload = QrHelper.buildLinkPayload(profile.userId, linkCode)
                            QrCodeImage(payload = qrPayload, modifier = Modifier.size(186.dp))
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = linkCode,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                    IconButton(
                                        onClick = { clipboard.setText(AnnotatedString(linkCode)) }
                                    ) {
                                        Icon(
                                            Icons.Outlined.ContentCopy,
                                            contentDescription = "Kodu kopyala",
                                            modifier = Modifier.size(18.dp),
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        } else {
                            OutlinedButton(
                                onClick = onRegenerateLinkCode,
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Veli Bağlantı Kodu Oluştur")
                            }
                        }
                    }
                }
            }

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Sınıf & Dönem Bilgisi",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = profile.gradeLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                        Text(
                            text = "Sınıf seviyesi güvenlik ve sıralama bütünlüğü için yılda bir kez otomatik yükseltilir (12. sınıf → Mezun).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (profile.initialGradeLevel in 5..12) {
                            Text(
                                text = "Başlangıç sınıfı: ${profile.initialGradeLevel}. Sınıf" +
                                    if (profile.gradeStartDate.isNotBlank()) " (${profile.gradeStartDate})" else "",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (!profile.graduated && profile.nextPromotionDate.isNotBlank()) {
                            Text(
                                text = "Sonraki otomatik geçiş: ${profile.nextPromotionDate}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        if (profile.gradeHistory.isNotEmpty()) {
                            Text(
                                text = "Sınıf Geçmişi: ${profile.gradeHistory.joinToString(" • ")}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (onOpenSupport != null) {
                            OutlinedButton(
                                onClick = onOpenSupport,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Yanlış sınıf bilgisi? Destek talebi aç")
                            }
                        }
                    }
                }
            }

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Kurs Bağlantısı (İsteğe Bağlı)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (profile.courseId.isNotBlank()) {
                            Text(
                                text = "${profile.courseName} · ${profile.className}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                            OutlinedButton(
                                onClick = onLeaveCourse,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Kurstan Ayrıl")
                            }
                        } else {
                            OutlinedTextField(
                                value = courseCodeInput,
                                onValueChange = { courseCodeInput = it.uppercase() },
                                label = { Text("Kurs Katılım Kodu") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Button(
                                onClick = {
                                    onJoinCourse(courseCodeInput)
                                    courseCodeInput = ""
                                },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                            ) {
                                Text("Kursa Katıl")
                            }
                        }
                    }
                }
            }
        }

        // Developer Admin Entry (ONLY visible to mehmetilkerbas@gmail.com)
        if (state.isDeveloperAdmin && onOpenDeveloperAdmin != null) {
            item {
                Card(
                    onClick = onOpenDeveloperAdmin,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("open_developer_admin_card"),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.primary),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AdminPanelSettings,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Geliştirici Yönetim Paneli",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Kullanıcı sayısı, bakım molası, AI ve kurs kontrolleri",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        // Ayarlar: 4 sade kategori
        item {
            val availableUpdate = updateResult as? UpdateCheckResult.UpdateAvailable
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Column(modifier = Modifier.padding(top = 14.dp, bottom = 6.dp)) {
                    Text(
                        text = stringResource(R.string.settings_section_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                    )
                    SettingsMenuRow(
                        icon = Icons.Outlined.ManageAccounts,
                        title = "Hesap",
                        subtitle = "Profil bilgileri, e-posta, şifre ve hesap silme",
                        iconTint = MaterialTheme.colorScheme.primary,
                        iconBg = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.testTag("settings_account_row"),
                        onClick = { subRoute = SettingsSubRoute.Account }
                    )
                    SettingsMenuRow(
                        icon = Icons.Outlined.PrivacyTip,
                        title = "Gizlilik ve Güvenlik",
                        subtitle = "Açık rıza, oturum güvenliği, KVKK ve yasal metinler",
                        iconTint = MaterialTheme.colorScheme.primary,
                        iconBg = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier.testTag("settings_privacy_row"),
                        onClick = { subRoute = SettingsSubRoute.Privacy }
                    )
                    SettingsMenuRow(
                        icon = Icons.Outlined.NotificationsActive,
                        title = "Bildirimler",
                        subtitle = "Sürüm uyarıları ve sınav hatırlatıcıları",
                        iconTint = MaterialTheme.colorScheme.primary,
                        iconBg = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier.testTag("settings_notifications_row"),
                        onClick = { subRoute = SettingsSubRoute.Notifications }
                    )
                    SettingsMenuRow(
                        icon = Icons.Outlined.Tune,
                        title = "Uygulama Tercihleri",
                        subtitle = "Tema (${appPrefs.themeMode.label}), dil, destek, güncelleme ($currentVersionLabel)",
                        iconTint = MaterialTheme.colorScheme.onPrimaryContainer,
                        iconBg = MaterialTheme.colorScheme.primaryContainer,
                        badgeText = when {
                            availableUpdate != null -> "Yeni"
                            state.unreadSupportCountForUser > 0 -> "${state.unreadSupportCountForUser}"
                            else -> null
                        },
                        modifier = Modifier.testTag("settings_preferences_row"),
                        onClick = { subRoute = SettingsSubRoute.Preferences }
                    )
                }
            }
        }

        // Sign Out
        item {
            OutlinedButton(
                onClick = onSignOut,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("sign_out_button")
            ) {
                Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Çıkış Yap")
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}
