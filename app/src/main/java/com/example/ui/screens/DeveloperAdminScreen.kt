package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.GlobalAppConfig
import com.example.model.UserProfile
import com.example.model.UserRole
import com.example.ui.FikirdenUiState
import com.example.ui.theme.PureWhite

@Composable
fun DeveloperAdminScreen(
    state: FikirdenUiState,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onSaveConfig: (GlobalAppConfig) -> Unit,
    onBroadcast: (recipientIds: List<String>, title: String, body: String) -> Unit
) {
    BackHandler { onBack() }

    LaunchedEffect(Unit) {
        onRefresh()
    }

    var maintenanceMode by remember(state.globalConfig.maintenanceMode) {
        mutableStateOf(state.globalConfig.maintenanceMode)
    }
    var maintenanceMessage by remember(state.globalConfig.maintenanceMessage) {
        mutableStateOf(state.globalConfig.maintenanceMessage)
    }
    var aiEnabled by remember(state.globalConfig.aiEnabled) {
        mutableStateOf(state.globalConfig.aiEnabled)
    }
    var coursePanelEnabled by remember(state.globalConfig.coursePanelEnabled) {
        mutableStateOf(state.globalConfig.coursePanelEnabled)
    }
    var homeworkEnabled by remember(state.globalConfig.homeworkEnabled) {
        mutableStateOf(state.globalConfig.homeworkEnabled)
    }

    var roleFilter by remember { mutableStateOf<UserRole?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var showBroadcastDialog by remember { mutableStateOf(false) }
    var targetSingleUser by remember { mutableStateOf<UserProfile?>(null) }

    val filteredUsers = remember(state.adminUsers, roleFilter, searchQuery) {
        val q = searchQuery.trim().lowercase()
        state.adminUsers.filter { u ->
            val roleOk = roleFilter == null || u.parsedRole == roleFilter
            val searchOk = q.isBlank() || u.displayName.lowercase().contains(q) || u.email.lowercase().contains(q)
            roleOk && searchOk
        }
    }

    val stats = state.platformStats

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(PureWhite)
            .testTag("developer_admin_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("dev_admin_back")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Geri")
                    }
                    Column {
                        Text(
                            text = "Geliştirici Paneli",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${state.profile?.displayName.orEmpty().ifBlank { "Geliştirici" }} • ${state.profile?.email.orEmpty()}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(onClick = onRefresh, modifier = Modifier.testTag("dev_admin_refresh")) {
                    Icon(Icons.Outlined.Refresh, contentDescription = "Yenile", tint = MaterialTheme.colorScheme.primary)
                }
            }
        }

        // KPI Overview Grid
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = PureWhite),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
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
                            Icon(Icons.Outlined.AdminPanelSettings, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text("Canlı Sistem Özeti", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        if (state.isAdminLoading) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AdminStatPill("Kullanıcı", "${stats.totalUsers}", Modifier.weight(1f))
                        AdminStatPill("Öğrenci", "${stats.studentCount}", Modifier.weight(1f))
                        AdminStatPill("Veli", "${stats.parentCount}", Modifier.weight(1f))
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AdminStatPill("Öğretmen", "${stats.teacherCount}", Modifier.weight(1f))
                        AdminStatPill("Kurs Yön.", "${stats.managerCount}", Modifier.weight(1f))
                        AdminStatPill("Kurs", "${stats.courseCount}", Modifier.weight(1f))
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AdminStatPill("Deneme", "${stats.examCount}", Modifier.weight(1f))
                        AdminStatPill("Ödev", "${stats.homeworkCount}", Modifier.weight(1f))
                        AdminStatPill("Duyuru", "${stats.announcementCount}", Modifier.weight(1f))
                    }
                }
            }
        }

        // System Kill-Switches
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = PureWhite),
                border = BorderStroke(
                    1.dp,
                    if (maintenanceMode) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.outlineVariant
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Sistem Kontrolleri",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )

                    ControlSwitchRow(
                        title = "Genel Bakım Molası",
                        subtitle = "Geliştirici dışındaki tüm hesaplarda bakım ekranı açılır",
                        checked = maintenanceMode,
                        onCheckedChange = { maintenanceMode = it },
                        testTag = "switch_maintenance"
                    )
                    if (maintenanceMode) {
                        OutlinedTextField(
                            value = maintenanceMessage,
                            onValueChange = { maintenanceMessage = it },
                            label = { Text("Bakım Ekranı Mesajı") },
                            minLines = 2,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    ControlSwitchRow(
                        title = "AI Koç Kullanımı",
                        subtitle = "Kapalıyken öğrenciler AI sohbet ve test üretemez",
                        checked = aiEnabled,
                        onCheckedChange = { aiEnabled = it },
                        testTag = "switch_ai_enabled"
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    ControlSwitchRow(
                        title = "Kurs Panelleri",
                        subtitle = "Kurs yöneticisi ve öğretmen panellerini durdur/aç",
                        checked = coursePanelEnabled,
                        onCheckedChange = { coursePanelEnabled = it },
                        testTag = "switch_course_panel"
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    ControlSwitchRow(
                        title = "Ödev Sistemi",
                        subtitle = "Yeni ödev vermeyi ve düzenlemeyi durdur/aç",
                        checked = homeworkEnabled,
                        onCheckedChange = { homeworkEnabled = it },
                        testTag = "switch_homework_enabled"
                    )

                    Spacer(Modifier.height(4.dp))
                    Button(
                        onClick = {
                            onSaveConfig(
                                GlobalAppConfig(
                                    maintenanceMode = maintenanceMode,
                                    maintenanceMessage = maintenanceMessage,
                                    aiEnabled = aiEnabled,
                                    coursePanelEnabled = coursePanelEnabled,
                                    homeworkEnabled = homeworkEnabled
                                )
                            )
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("save_global_config_button")
                    ) {
                        Text("Değişiklikleri Anında Uygula", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Broadcast Button
        item {
            OutlinedButton(
                onClick = {
                    targetSingleUser = null
                    showBroadcastDialog = true
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("dev_broadcast_button")
            ) {
                Icon(Icons.Outlined.Campaign, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Seçili / Tüm Kullanıcılara Bildirim Gönder")
            }
        }

        // User Directory Header & Filters
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Kullanıcılar (${filteredUsers.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    label = { Text("Ad veya e-posta ara") },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = roleFilter == null,
                        onClick = { roleFilter = null },
                        label = { Text("Tümü") }
                    )
                    FilterChip(
                        selected = roleFilter == UserRole.STUDENT,
                        onClick = { roleFilter = UserRole.STUDENT },
                        label = { Text("Öğrenci") }
                    )
                    FilterChip(
                        selected = roleFilter == UserRole.PARENT,
                        onClick = { roleFilter = UserRole.PARENT },
                        label = { Text("Veli") }
                    )
                    FilterChip(
                        selected = roleFilter == UserRole.TEACHER,
                        onClick = { roleFilter = UserRole.TEACHER },
                        label = { Text("Öğrt.") }
                    )
                }
            }
        }

        items(filteredUsers, key = { it.userId.ifBlank { it.id } }) { u ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = PureWhite),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = u.displayName.take(1).uppercase().ifBlank { "?" },
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(u.displayName.ifBlank { "İsimsiz" }, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(u.email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            text = buildString {
                                append(u.parsedRole.label)
                                if (u.courseName.isNotBlank()) append(" • ${u.courseName}")
                                if (u.branch.isNotBlank()) append(" • ${u.branch}")
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(
                        onClick = {
                            targetSingleUser = u
                            showBroadcastDialog = true
                        }
                    ) {
                        Icon(
                            Icons.Outlined.NotificationsActive,
                            contentDescription = "Bildirim gönder",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }

    if (showBroadcastDialog) {
        var title by remember { mutableStateOf("") }
        var body by remember { mutableStateOf("") }
        val targetList = targetSingleUser?.let { listOf(it.userId.ifBlank { it.id }) }
            ?: filteredUsers.map { it.userId.ifBlank { it.id } }
        val targetLabel = targetSingleUser?.displayName ?: "${targetList.size} kullanıcı"

        AlertDialog(
            onDismissRequest = { showBroadcastDialog = false },
            title = { Text("Bildirim Gönder ($targetLabel)") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Başlık") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = body,
                        onValueChange = { body = it },
                        label = { Text("Mesaj") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onBroadcast(targetList, title, body)
                        showBroadcastDialog = false
                    },
                    enabled = title.isNotBlank() && body.isNotBlank() && targetList.isNotEmpty()
                ) { Text("Gönder") }
            },
            dismissButton = {
                TextButton(onClick = { showBroadcastDialog = false }) { Text("İptal") }
            }
        )
    }
}

@Composable
private fun AdminStatPill(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.secondaryContainer
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun ControlSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}
