package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.ApkDownloadState
import com.example.core.AppUpdateManager
import com.example.core.FcmTokenManager
import com.example.core.GitHubReleaseInfo
import com.example.core.UpdateCheckResult
import com.example.core.UpdateSeverity
import com.example.ui.theme.SemanticColors
import kotlinx.coroutines.launch

@Composable
fun AppUpdateScreen(
    updateResult: UpdateCheckResult,
    downloadState: ApkDownloadState,
    canEditRepo: Boolean,
    onCheckUpdate: (String?) -> Unit,
    onDownloadAndVerify: (GitHubReleaseInfo, String) -> Unit,
    onOpenReleasePage: (String, String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val notificationsEnabled by remember(context) {
        AppUpdateManager.observeUpdateNotificationsEnabled(context)
    }.collectAsStateWithLifecycle(initialValue = true)

    var configuredRepo by remember { mutableStateOf("") }
    var lastCheckMs by remember { mutableLongStateOf(0L) }
    var showRepoDialog by remember { mutableStateOf(false) }
    var repoInput by remember { mutableStateOf("") }
    var repoError by remember { mutableStateOf<String?>(null) }

    val currentVersionLabel = remember { AppUpdateManager.currentVersionLabel() }

    LaunchedEffect(Unit) {
        configuredRepo = AppUpdateManager.getConfiguredRepo(context)
        lastCheckMs = AppUpdateManager.getLastCheckMillis(context)
    }

    LaunchedEffect(updateResult) {
        lastCheckMs = when (updateResult) {
            is UpdateCheckResult.UpToDate -> updateResult.checkedAtMillis
            is UpdateCheckResult.UpdateAvailable -> updateResult.checkedAtMillis
            else -> AppUpdateManager.getLastCheckMillis(context)
        }
    }

    val available = updateResult as? UpdateCheckResult.UpdateAvailable
    val isChecking = updateResult is UpdateCheckResult.Checking
    val isDownloading = downloadState is ApkDownloadState.Downloading || downloadState is ApkDownloadState.Verifying

    val latestVersionLabel = when (updateResult) {
        is UpdateCheckResult.UpdateAvailable -> updateResult.release.tagName
        is UpdateCheckResult.UpToDate -> updateResult.currentVersion
        is UpdateCheckResult.Checking -> "Kontrol ediliyor..."
        is UpdateCheckResult.RepoNotConfigured -> "Depo ayarlanmadı"
        else -> "Bilinmiyor"
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("app_update_screen")
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("app_update_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = "Geri",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Uygulama Güncelleme",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "GitHub Sürümleri üzerinden doğrulamalı güncelleme",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Version overview hero card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(
                        width = if (available?.severity == UpdateSeverity.CRITICAL) 1.5.dp else 1.dp,
                        color = if (available?.severity == UpdateSeverity.CRITICAL) {
                            MaterialTheme.colorScheme.error.copy(alpha = 0.6f)
                        } else {
                            MaterialTheme.colorScheme.outlineVariant
                        }
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        when {
                                            available?.severity == UpdateSeverity.CRITICAL -> MaterialTheme.colorScheme.errorContainer
                                            available != null -> MaterialTheme.colorScheme.primaryContainer
                                            updateResult is UpdateCheckResult.UpToDate -> SemanticColors.successContainer()
                                            else -> MaterialTheme.colorScheme.secondaryContainer
                                        }
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = when {
                                        available?.severity == UpdateSeverity.CRITICAL -> Icons.Outlined.WarningAmber
                                        available != null -> Icons.Outlined.SystemUpdate
                                        updateResult is UpdateCheckResult.UpToDate -> Icons.Outlined.Verified
                                        else -> Icons.Outlined.SystemUpdate
                                    },
                                    contentDescription = null,
                                    tint = when {
                                        available?.severity == UpdateSeverity.CRITICAL -> MaterialTheme.colorScheme.error
                                        available != null -> MaterialTheme.colorScheme.primary
                                        updateResult is UpdateCheckResult.UpToDate -> SemanticColors.successContent()
                                        else -> MaterialTheme.colorScheme.primary
                                    },
                                    modifier = Modifier.size(26.dp)
                                )
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = when {
                                        available?.severity == UpdateSeverity.CRITICAL -> "Kritik Güncelleme Gerekli"
                                        available != null -> "Yeni sürüm hazır!"
                                        updateResult is UpdateCheckResult.UpToDate -> "Uygulamanız güncel"
                                        updateResult is UpdateCheckResult.Checking -> "Sürümler kontrol ediliyor..."
                                        updateResult is UpdateCheckResult.RepoNotConfigured -> "GitHub deposu tanımlı değil"
                                        updateResult is UpdateCheckResult.RateLimited -> "İstek sınırı aşıldı"
                                        updateResult is UpdateCheckResult.Error -> "Kontrol tamamlanamadı"
                                        else -> "Fikirden Rehberlik"
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (available != null) {
                                        "${available.currentVersion} → ${available.release.tagName}"
                                    } else {
                                        "Kararlı sürüm kanalı"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            if (available != null) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (available.severity == UpdateSeverity.CRITICAL) {
                                        MaterialTheme.colorScheme.errorContainer
                                    } else {
                                        MaterialTheme.colorScheme.primaryContainer
                                    }
                                ) {
                                    Text(
                                        text = if (available.severity == UpdateSeverity.CRITICAL) "Kritik" else "Normal",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (available.severity == UpdateSeverity.CRITICAL) {
                                            MaterialTheme.colorScheme.onErrorContainer
                                        } else {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        },
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            VersionMetricTile(
                                label = "Mevcut Sürüm",
                                value = currentVersionLabel,
                                modifier = Modifier.weight(1f)
                            )
                            VersionMetricTile(
                                label = "Son Sürüm",
                                value = latestVersionLabel,
                                highlight = available != null,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Schedule,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Son kontrol: ${AppUpdateManager.formatTimestamp(lastCheckMs)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        if (available?.severity == UpdateSeverity.CRITICAL && available.mandatoryMessage.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = available.mandatoryMessage,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }

                        if (updateResult is UpdateCheckResult.Error) {
                            StatusMessageRow(
                                text = updateResult.message,
                                isError = true
                            )
                        } else if (updateResult is UpdateCheckResult.RateLimited) {
                            StatusMessageRow(
                                text = updateResult.message,
                                isError = true
                            )
                        } else if (updateResult is UpdateCheckResult.RepoNotConfigured) {
                            StatusMessageRow(
                                text = if (canEditRepo) {
                                    "Otomatik kontrol için aşağıdan GitHub deposunu (owner/repo) kaydedin."
                                } else {
                                    "Güncelleme kaynağı bu derlemede henüz yapılandırılmadı."
                                },
                                isError = false
                            )
                        }

                        Button(
                            onClick = { onCheckUpdate(configuredRepo.takeIf { it.isNotBlank() }) },
                            enabled = !isChecking && !isDownloading,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("update_check_now_button")
                        ) {
                            if (isChecking) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    strokeWidth = 2.dp
                                )
                                Spacer(Modifier.width(8.dp))
                                Text("Kontrol Ediliyor...")
                            } else {
                                Icon(
                                    imageVector = Icons.Outlined.Refresh,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text("Güncellemeleri Kontrol Et")
                            }
                        }
                    }
                }
            }

            // Release notes & Download card (shown when an update is available)
            if (available != null) {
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
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Sürüm Notları (${available.release.tagName})",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                if (available.release.apkSizeBytes > 0L) {
                                    Text(
                                        text = AppUpdateManager.formatBytes(available.release.apkSizeBytes),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }

                            Text(
                                text = available.release.releaseNotes.ifBlank {
                                    "Performans iyileştirmeleri, güvenlik güncellemeleri ve hata düzeltmeleri içerir."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            if (!available.release.expectedSha256.isNullOrBlank() ||
                                !available.release.sha256AssetUrl.isNullOrBlank()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Security,
                                        contentDescription = null,
                                        tint = SemanticColors.successContent(),
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "SHA-256 bütünlük doğrulaması destekleniyor",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SemanticColors.successContent(),
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }

                            // Download progress / verification / completion section
                            AnimatedVisibility(visible = downloadState !is ApkDownloadState.Idle) {
                                DownloadStatusBlock(state = downloadState)
                            }

                            if (!available.release.apkDownloadUrl.isNullOrBlank() && configuredRepo.isNotBlank()) {
                                Button(
                                    onClick = { onDownloadAndVerify(available.release, configuredRepo) },
                                    enabled = !isDownloading,
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("update_download_apk_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.CloudDownload,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        when (downloadState) {
                                            is ApkDownloadState.Downloading -> "İndiriliyor..."
                                            is ApkDownloadState.Verifying -> "Doğrulanıyor..."
                                            is ApkDownloadState.Verified -> "Yeniden İndir ve Doğrula"
                                            else -> "APK İndir ve Doğrula"
                                        }
                                    )
                                }
                            }

                            OutlinedButton(
                                onClick = { onOpenReleasePage(available.release.htmlUrl, configuredRepo) },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("update_open_release_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text("GitHub Sürüm Sayfasını Aç")
                            }

                            Text(
                                text = "Güvenlik ve mağaza uyumluluğu gereği uygulama doğrudan kendi içinden paket yüklemez. İndirilen APK dosyasının bütünlüğü doğrulandıktan sonra resmi GitHub sürüm sayfası üzerinden standart kurulum yapabilirsiniz.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Notification preference card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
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
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.NotificationsActive,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Güncelleme Bildirimleri",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Yeni sürüm yayınlandığında bildirim al",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = notificationsEnabled,
                            onCheckedChange = { enabled ->
                                scope.launch {
                                    AppUpdateManager.setUpdateNotificationsEnabled(context, enabled)
                                    FcmTokenManager.syncUpdatesTopic(enabled)
                                }
                            },
                            modifier = Modifier.testTag("update_notifications_switch")
                        )
                    }
                }
            }

            // Central GitHub repository info card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Güncelleme Kaynağı",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = configuredRepo.ifBlank { "Henüz yapılandırılmadı" },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontFamily = FontFamily.Monospace,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (canEditRepo || configuredRepo.isBlank()) {
                            IconButton(
                                onClick = {
                                    repoInput = configuredRepo
                                    repoError = null
                                    showRepoDialog = true
                                },
                                modifier = Modifier.testTag("update_edit_repo_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Edit,
                                    contentDescription = "Depoyu düzenle",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(12.dp)) }
        }
    }

    if (showRepoDialog) {
        AlertDialog(
            onDismissRequest = { showRepoDialog = false },
            title = { Text("GitHub Deposunu Ayarla") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Yalnızca HTTPS GitHub Releases kaynaklarına izin verilir. Örnek: kullaniciadi/fikirden-rehberlik",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = repoInput,
                        onValueChange = {
                            repoInput = it
                            repoError = null
                        },
                        label = { Text("owner/repo") },
                        singleLine = true,
                        isError = repoError != null,
                        supportingText = repoError?.let { err -> { Text(err) } },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        scope.launch {
                            val result = AppUpdateManager.saveConfiguredRepo(context, repoInput)
                            result.onSuccess { saved ->
                                configuredRepo = saved
                                showRepoDialog = false
                                if (saved.isNotBlank()) onCheckUpdate(saved)
                            }.onFailure { err ->
                                repoError = err.message ?: "Geçersiz depo adı."
                            }
                        }
                    }
                ) {
                    Text("Kaydet")
                }
            },
            dismissButton = {
                TextButton(onClick = { showRepoDialog = false }) {
                    Text("İptal")
                }
            }
        )
    }
}

@Composable
private fun VersionMetricTile(
    label: String,
    value: String,
    highlight: Boolean = false,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = if (highlight) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
        },
        border = BorderStroke(
            1.dp,
            if (highlight) MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
            else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = if (highlight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun StatusMessageRow(
    text: String,
    isError: Boolean
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (isError) {
            MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f)
        } else {
            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
        },
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.ErrorOutline,
                contentDescription = null,
                tint = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                color = if (isError) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSecondaryContainer
            )
        }
    }
}

@Composable
private fun DownloadStatusBlock(state: ApkDownloadState) {
    when (state) {
        is ApkDownloadState.Idle -> Unit
        is ApkDownloadState.Downloading -> {
            val animProgress by animateFloatAsState(
                targetValue = state.progress.coerceIn(0f, 1f),
                animationSpec = tween(durationMillis = 180),
                label = "apk_download_progress"
            )
            val pct = (animProgress * 100f).toInt().coerceIn(0, 100)
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "APK indiriliyor...",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (state.totalBytes > 0L) "%$pct" else "",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    if (state.totalBytes > 0L) {
                        LinearProgressIndicator(
                            progress = { animProgress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(CircleShape)
                        )
                    } else {
                        LinearProgressIndicator(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(CircleShape)
                        )
                    }
                    Text(
                        text = if (state.totalBytes > 0L) {
                            "${AppUpdateManager.formatBytes(state.downloadedBytes)} / ${AppUpdateManager.formatBytes(state.totalBytes)}"
                        } else {
                            AppUpdateManager.formatBytes(state.downloadedBytes)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        is ApkDownloadState.Verifying -> {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp
                    )
                    Text(
                        text = "SHA-256 ve APK paket bütünlüğü doğrulanıyor...",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }
        }
        is ApkDownloadState.Verified -> {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = SemanticColors.successContainer(),
                border = BorderStroke(1.dp, SemanticColors.successContent().copy(alpha = 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("update_verified_card")
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CheckCircle,
                            contentDescription = null,
                            tint = SemanticColors.successContent(),
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "İndirme tamamlandı ve doğrulandı",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = SemanticColors.successContent()
                        )
                    }
                    Text(
                        text = "${state.fileName} (${AppUpdateManager.formatBytes(state.fileSizeBytes)}) • Paket sürümü: ${state.archiveVersionName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (state.checksumMatched) {
                            "SHA-256 eşleşti: ${state.sha256Hex.take(16)}…"
                        } else {
                            "Hesaplanan SHA-256: ${state.sha256Hex.take(16)}… (Release özeti bulunamadı)"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        is ApkDownloadState.Failed -> {
            StatusMessageRow(text = state.message, isError = true)
        }
    }
}
