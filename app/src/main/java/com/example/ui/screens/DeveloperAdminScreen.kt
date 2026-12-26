package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SupportAgent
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.Course
import com.example.model.GlobalAppConfig
import com.example.model.SupportPriority
import com.example.model.SupportStatus
import com.example.model.SupportTicket
import com.example.model.UserProfile
import com.example.model.UserRole
import com.example.ui.FikirdenUiState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.NotificationBellButton
import com.example.ui.theme.ErrorContainer
import com.example.ui.theme.ErrorCrimson
import com.example.ui.theme.IceBlue
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.OnErrorContainer
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.SuccessContainer
import com.example.ui.theme.OnSuccessContainer
import com.example.ui.theme.TealAccent
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun DeveloperAdminScreen(
    state: FikirdenUiState,
    onBack: (() -> Unit)? = null,
    onRefresh: () -> Unit,
    onSaveConfig: (GlobalAppConfig) -> Unit,
    onBroadcast: (recipientIds: List<String>, title: String, body: String) -> Unit,
    onUpdateUserRole: (UserProfile, UserRole) -> Unit = { _, _ -> },
    onSetUserSuspended: (UserProfile, Boolean, String) -> Unit = { _, _, _ -> },
    onCreateCourse: (name: String, managerId: String, branch: String) -> Unit = { _, _, _ -> },
    onSetCourseDisabled: (Course, Boolean) -> Unit = { _, _ -> },
    onRunGradePromotions: () -> Unit = {},
    onResolveError: (String) -> Unit = {},
    onOpenSupportTicket: (String?) -> Unit = {},
    onSendSupportMessage: (SupportTicket, String) -> Unit = { _, _ -> },
    onUpdateSupportStatus: (SupportTicket, SupportStatus, SupportPriority) -> Unit = { _, _, _ -> },
    onSignOut: (() -> Unit)? = null,
    onOpenNotifications: (() -> Unit)? = null
) {
    val activeTicket = state.activeSupportTicket
    if (activeTicket != null) {
        BackHandler { onOpenSupportTicket(null) }
        Column(modifier = Modifier.fillMaxSize().background(IceBlue)) {
            Surface(color = PureWhite, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { onOpenSupportTicket(null) }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Geri")
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(activeTicket.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = NavyDeep)
                        Text("${activeTicket.ticketCode} • ${activeTicket.userName}", style = MaterialTheme.typography.bodySmall, color = InkSecondary)
                    }
                }
            }
            SupportTicketChatPanel(
                ticket = activeTicket,
                messages = state.supportMessages,
                isAdmin = true,
                onSend = { onSendSupportMessage(activeTicket, it) },
                onUpdateStatus = { st, pr -> onUpdateSupportStatus(activeTicket, st, pr) },
                modifier = Modifier.weight(1f)
            )
        }
        return
    }

    if (onBack != null) BackHandler { onBack() }
    LaunchedEffect(Unit) { onRefresh() }

    var selectedTab by remember { mutableIntStateOf(0) } // 0=Genel, 1=Kullanıcılar, 2=Kurslar, 3=Özellikler, 4=Destek, 5=Kayıtlar
    val tabs = listOf(
        "Genel",
        "Kullanıcılar",
        "Kurslar",
        "Özellikler",
        if (state.unreadSupportCountForAdmin > 0) "Destek (${state.unreadSupportCountForAdmin})" else "Destek",
        "Kayıtlar"
    )

    var maintenanceMode by remember(state.globalConfig.maintenanceMode) { mutableStateOf(state.globalConfig.maintenanceMode) }
    var maintenanceMessage by remember(state.globalConfig.maintenanceMessage) { mutableStateOf(state.globalConfig.maintenanceMessage) }
    var emergencyShutdown by remember(state.globalConfig.emergencyShutdown) { mutableStateOf(state.globalConfig.emergencyShutdown) }
    var aiEnabled by remember(state.globalConfig.aiEnabled) { mutableStateOf(state.globalConfig.aiEnabled) }
    var coursePanelEnabled by remember(state.globalConfig.coursePanelEnabled) { mutableStateOf(state.globalConfig.coursePanelEnabled) }
    var homeworkEnabled by remember(state.globalConfig.homeworkEnabled) { mutableStateOf(state.globalConfig.homeworkEnabled) }
    var counselingEnabled by remember(state.globalConfig.counselingEnabled) { mutableStateOf(state.globalConfig.counselingEnabled) }
    var timetableEnabled by remember(state.globalConfig.timetableEnabled) { mutableStateOf(state.globalConfig.timetableEnabled) }
    var studySessionsEnabled by remember(state.globalConfig.studySessionsEnabled) { mutableStateOf(state.globalConfig.studySessionsEnabled) }
    var supportEnabled by remember(state.globalConfig.supportEnabled) { mutableStateOf(state.globalConfig.supportEnabled) }
    var promotionMonths by remember(state.globalConfig.promotionIntervalMonths) { mutableStateOf(state.globalConfig.promotionIntervalMonths.toString()) }
    var globalAnnouncement by remember(state.globalConfig.globalAnnouncement) { mutableStateOf(state.globalConfig.globalAnnouncement) }
    var minSupportedVersion by remember(state.globalConfig.minSupportedVersion) { mutableStateOf(state.globalConfig.minSupportedVersion) }
    var mandatoryUpdateMessage by remember(state.globalConfig.mandatoryUpdateMessage) { mutableStateOf(state.globalConfig.mandatoryUpdateMessage) }

    var roleFilter by remember { mutableStateOf<UserRole?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var showBroadcastDialog by remember { mutableStateOf(false) }
    var targetSingleUser by remember { mutableStateOf<UserProfile?>(null) }
    var roleDialogUser by remember { mutableStateOf<UserProfile?>(null) }
    var suspendDialogUser by remember { mutableStateOf<UserProfile?>(null) }
    var showCreateCourseDialog by remember { mutableStateOf(false) }
    var showLogsErrors by remember { mutableStateOf(false) }

    val filteredUsers = remember(state.adminUsers, roleFilter, searchQuery) {
        val q = searchQuery.trim().lowercase()
        state.adminUsers.filter { u ->
            (roleFilter == null || u.parsedRole == roleFilter) &&
                (q.isBlank() || u.displayName.lowercase().contains(q) || u.email.lowercase().contains(q))
        }
    }
    val stats = state.platformStats
    val dateFmt = remember { SimpleDateFormat("dd MMM · HH:mm", Locale.forLanguageTag("tr-TR")) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(IceBlue)
            .testTag("developer_admin_screen")
    ) {
        // Header + Horizontal Pill Tabs
        Surface(color = PureWhite, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                        if (onBack != null) {
                            IconButton(onClick = onBack, modifier = Modifier.testTag("dev_admin_back")) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Geri")
                            }
                        } else {
                            Box(
                                modifier = Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(NavyDeep),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Outlined.AdminPanelSettings, contentDescription = null, tint = PureWhite, modifier = Modifier.size(22.dp))
                            }
                        }
                        Column {
                            Text("Geliştirici Paneli", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = NavyDeep)
                            Text("${state.profile?.displayName.orEmpty().ifBlank { "Geliştirici" }} • ${state.profile?.email.orEmpty()}", style = MaterialTheme.typography.bodySmall, color = InkSecondary)
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (onOpenNotifications != null) {
                            NotificationBellButton(unreadCount = state.unreadNotificationCount, onClick = onOpenNotifications)
                        }
                        IconButton(onClick = onRefresh, modifier = Modifier.testTag("dev_admin_refresh")) {
                            Icon(Icons.Outlined.Refresh, contentDescription = "Yenile", tint = RoyalBlue)
                        }
                        if (onSignOut != null) {
                            IconButton(onClick = onSignOut, modifier = Modifier.testTag("dev_admin_signout")) {
                                Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = "Çıkış", tint = ErrorCrimson)
                            }
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    tabs.forEachIndexed { idx, label ->
                        val sel = selectedTab == idx
                        Surface(
                            onClick = { selectedTab = idx },
                            shape = RoundedCornerShape(999.dp),
                            color = if (sel) NavyDeep else IceBlue,
                            border = BorderStroke(1.dp, if (sel) NavyDeep else MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Text(
                                label,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                                color = if (sel) PureWhite else NavyDeep
                            )
                        }
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (selectedTab) {
                0 -> {
                    item {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = PureWhite),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text("Canlı Platform Özeti", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = NavyDeep)
                                    if (state.isAdminLoading) CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    AdminStatPill("Kullanıcı", "${stats.totalUsers}", Modifier.weight(1f))
                                    AdminStatPill("Öğrenci", "${stats.studentCount}", Modifier.weight(1f))
                                    AdminStatPill("Veli", "${stats.parentCount}", Modifier.weight(1f))
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    AdminStatPill("Öğretmen", "${stats.teacherCount}", Modifier.weight(1f))
                                    AdminStatPill("Rehber", "${stats.counselorCount}", Modifier.weight(1f))
                                    AdminStatPill("Kurs Yön.", "${stats.managerCount}", Modifier.weight(1f))
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    AdminStatPill("Kurs", "${stats.courseCount}", Modifier.weight(1f))
                                    AdminStatPill("Destek", "${stats.openSupportCount}", Modifier.weight(1f))
                                    AdminStatPill("Hata", "${stats.unresolvedErrorCount}", Modifier.weight(1f))
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    AdminStatPill("Randevu", "${stats.pendingAppointmentCount}", Modifier.weight(1f))
                                    AdminStatPill("Mezun", "${stats.graduatedStudentCount}", Modifier.weight(1f))
                                    AdminStatPill("Askıda", "${stats.suspendedUserCount}", Modifier.weight(1f))
                                }
                            }
                        }
                    }

                    // Grade Promotion Engine Preview & Manual Trigger
                    item {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = PureWhite),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Outlined.School, contentDescription = null, tint = TealAccent)
                                    Text("Yıllık Sınıf Yükseltme Motoru", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = NavyDeep)
                                }
                                Text(
                                    "Öğrenciler yıl sonunda bir üst sınıfa geçer, 12. sınıflar 'Mezun' olur. Aynı dönem içinde mükerrer yükseltme yapılmaz.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InkSecondary
                                )
                                Text(
                                    "Yükseltme zamanı gelen aday: ${state.promotionCandidates.size} öğrenci",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = if (state.promotionCandidates.isNotEmpty()) RoyalBlue else TealAccent
                                )
                                Button(
                                    onClick = onRunGradePromotions,
                                    enabled = state.promotionCandidates.isNotEmpty() && !state.isPromotionRunning,
                                    modifier = Modifier.fillMaxWidth().height(48.dp)
                                ) {
                                    Text(if (state.isPromotionRunning) "Çalıştırılıyor..." else "Adayları Yükselt / Mezun Et")
                                }
                            }
                        }
                    }

                    item {
                        OutlinedButton(
                            onClick = { targetSingleUser = null; showBroadcastDialog = true },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("dev_broadcast_button")
                        ) {
                            Icon(Icons.Outlined.Campaign, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Tüm / Seçili Kullanıcılara Bildirim Gönder")
                        }
                    }
                }

                1 -> {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                label = { Text("Ad veya e-posta ara") },
                                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                FilterChip(selected = roleFilter == null, onClick = { roleFilter = null }, label = { Text("Tümü") })
                                UserRole.entries.forEach { r ->
                                    FilterChip(selected = roleFilter == r, onClick = { roleFilter = r }, label = { Text(r.shortLabel) })
                                }
                            }
                        }
                    }
                    items(filteredUsers, key = { it.userId.ifBlank { it.id } }) { u ->
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = if (u.suspended) ErrorContainer.copy(alpha = 0.45f) else PureWhite),
                            border = BorderStroke(1.dp, if (u.suspended) ErrorCrimson.copy(alpha = 0.4f) else MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Box(
                                        modifier = Modifier.size(38.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(u.displayName.take(1).uppercase().ifBlank { "?" }, fontWeight = FontWeight.Bold, color = RoyalBlue)
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(u.displayName.ifBlank { "İsimsiz" }, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = NavyDeep)
                                        Text(u.email, style = MaterialTheme.typography.bodySmall, color = InkSecondary)
                                        Text(
                                            buildString {
                                                append(u.parsedRole.label)
                                                if (u.parsedRole == UserRole.STUDENT) append(" • ${u.gradeLabel}")
                                                if (u.suspended) append(" • ASKIDA")
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (u.suspended) ErrorCrimson else RoyalBlue
                                        )
                                    }
                                    IconButton(onClick = { targetSingleUser = u; showBroadcastDialog = true }) {
                                        Icon(Icons.Outlined.NotificationsActive, contentDescription = "Bildirim gönder", tint = RoyalBlue)
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(onClick = { roleDialogUser = u }, modifier = Modifier.weight(1f)) {
                                        Text("Rol Değiştir")
                                    }
                                    OutlinedButton(
                                        onClick = { suspendDialogUser = u },
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = if (u.suspended) TealAccent else ErrorCrimson),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(if (u.suspended) Icons.Outlined.CheckCircle else Icons.Outlined.Block, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(if (u.suspended) "Erişimi Aç" else "Askıya Al")
                                    }
                                }
                            }
                        }
                    }
                }

                2 -> {
                    item {
                        Button(onClick = { showCreateCourseDialog = true }, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                            Icon(Icons.Outlined.Add, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Yeni Kurs Oluştur")
                        }
                    }
                    if (state.adminCourses.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Outlined.School,
                                title = "Kayıtlı kurs bulunamadı",
                                description = "Yukarıdaki butondan yeni bir kurum/kurs tanımlayabilirsiniz."
                            )
                        }
                    } else {
                        items(state.adminCourses, key = { it.id }) { c ->
                            Card(
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = PureWhite),
                                border = BorderStroke(1.dp, if (c.disabled) ErrorCrimson.copy(alpha = 0.4f) else MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(c.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = NavyDeep)
                                        Text(
                                            "Kod: ${c.joinCode} • Şubeler: ${c.branches.joinToString(", ").ifBlank { "Merkez" }}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = InkSecondary
                                        )
                                        Text(
                                            if (c.disabled) "Devre Dışı" else "Aktif",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (c.disabled) ErrorCrimson else TealAccent
                                        )
                                    }
                                    Switch(checked = !c.disabled, onCheckedChange = { onSetCourseDisabled(c, !it) })
                                }
                            }
                        }
                    }
                }

                3 -> {
                    item {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = PureWhite),
                            border = BorderStroke(1.dp, if (maintenanceMode || emergencyShutdown) ErrorCrimson else MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("Modül & Acil Durum Kontrolleri", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = NavyDeep)
                                ControlSwitchRow("Genel Bakım Molası", "Geliştirici dışındaki hesaplarda bakım ekranı açılır", maintenanceMode, { maintenanceMode = it }, "switch_maintenance")
                                if (maintenanceMode) {
                                    OutlinedTextField(value = maintenanceMessage, onValueChange = { maintenanceMessage = it }, label = { Text("Bakım Mesajı") }, modifier = Modifier.fillMaxWidth())
                                }
                                ControlSwitchRow("Acil Kısıtlama Modu", "Üst bantta acil uyarı gösterir ve kritik akışları yavaşlatır", emergencyShutdown, { emergencyShutdown = it }, "switch_emergency")
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                ControlSwitchRow("AI Koç", "Sohbet, analiz ve test üretimini aç/kapat", aiEnabled, { aiEnabled = it }, "switch_ai_enabled")
                                ControlSwitchRow("Kurs Panelleri", "Kurs yöneticisi ve öğretmen panelleri", coursePanelEnabled, { coursePanelEnabled = it }, "switch_course_panel")
                                ControlSwitchRow("Ödev Sistemi", "Ödev oluşturma ve güncelleme", homeworkEnabled, { homeworkEnabled = it }, "switch_homework_enabled")
                                ControlSwitchRow("Rehberlik & Randevu", "Rehber öğretmen randevu modülü", counselingEnabled, { counselingEnabled = it }, "switch_counseling_enabled")
                                ControlSwitchRow("Ders Programı", "Haftalık ders programı düzenleme", timetableEnabled, { timetableEnabled = it }, "switch_timetable_enabled")
                                ControlSwitchRow("Etüt / Ek Çalışma", "Etüt oturumu açma ve kayıt", studySessionsEnabled, { studySessionsEnabled = it }, "switch_etut_enabled")
                                ControlSwitchRow("Destek Merkezi", "Yeni destek talebi açma", supportEnabled, { supportEnabled = it }, "switch_support_enabled")
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                OutlinedTextField(
                                    value = promotionMonths,
                                    onValueChange = { promotionMonths = it.filter { ch -> ch.isDigit() } },
                                    label = { Text("Sınıf Yükseltme Aralığı (Ay, varsayılan 12)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = globalAnnouncement,
                                    onValueChange = { globalAnnouncement = it },
                                    label = { Text("Genel Duyuru Bandı (Tüm kullanıcılara görünür)") },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                Text(
                                    text = "Güncelleme Politikası (Merkezi Kritik/Normal Kararı)",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = NavyDeep
                                )
                                OutlinedTextField(
                                    value = minSupportedVersion,
                                    onValueChange = { minSupportedVersion = it.trim() },
                                    label = { Text("Minimum Desteklenen Sürüm (örn: v1.2.0)") },
                                    supportingText = {
                                        Text("Bu sürümden eski uygulamalar yeni sürümü 'Kritik' olarak görür.")
                                    },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = mandatoryUpdateMessage,
                                    onValueChange = { mandatoryUpdateMessage = it },
                                    label = { Text("Kritik Güncelleme Açıklaması") },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Button(
                                    onClick = {
                                        onSaveConfig(
                                            GlobalAppConfig(
                                                maintenanceMode = maintenanceMode,
                                                maintenanceMessage = maintenanceMessage,
                                                emergencyShutdown = emergencyShutdown,
                                                aiEnabled = aiEnabled,
                                                coursePanelEnabled = coursePanelEnabled,
                                                homeworkEnabled = homeworkEnabled,
                                                counselingEnabled = counselingEnabled,
                                                timetableEnabled = timetableEnabled,
                                                studySessionsEnabled = studySessionsEnabled,
                                                supportEnabled = supportEnabled,
                                                promotionIntervalMonths = (promotionMonths.toIntOrNull() ?: 12).coerceIn(1, 24),
                                                globalAnnouncement = globalAnnouncement.trim(),
                                                minSupportedVersion = minSupportedVersion.trim(),
                                                mandatoryUpdateMessage = mandatoryUpdateMessage.trim(),
                                                lastNotifiedReleaseTag = state.globalConfig.lastNotifiedReleaseTag
                                            )
                                        )
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("save_global_config_button")
                                ) { Text("Değişiklikleri Anında Uygula", fontWeight = FontWeight.Bold) }
                            }
                        }
                    }
                }

                4 -> {
                    if (state.supportTickets.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Outlined.SupportAgent,
                                title = "Açık destek talebi yok",
                                description = "Kullanıcılar destek talebi oluşturduğunda burada listelenir."
                            )
                        }
                    } else {
                        items(state.supportTickets, key = { it.id }) { t ->
                            SupportTicketRowCard(ticket = t, isAdmin = true, onClick = { onOpenSupportTicket(t.id) })
                        }
                    }
                }

                else -> {
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(selected = !showLogsErrors, onClick = { showLogsErrors = false }, label = { Text("İşlem Kayıtları (${state.auditLogs.size})") })
                            FilterChip(selected = showLogsErrors, onClick = { showLogsErrors = true }, label = { Text("Hata Kayıtları (${state.systemErrors.size})") })
                        }
                    }
                    if (!showLogsErrors) {
                        items(state.auditLogs, key = { it.id.ifBlank { "${it.action}_${it.targetId}" } }) { log ->
                            val tStr = log.createdAt?.toDate()?.let { dateFmt.format(it) }.orEmpty()
                            Card(shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = PureWhite), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(log.action, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = NavyDeep)
                                        Text(tStr, style = MaterialTheme.typography.labelSmall, color = InkSecondary)
                                    }
                                    Text("${log.actorName} (${log.actorRole}) • ${log.details}", style = MaterialTheme.typography.bodySmall, color = InkSecondary)
                                }
                            }
                        }
                    } else {
                        items(state.systemErrors, key = { it.id }) { err ->
                            val tStr = err.createdAt?.toDate()?.let { dateFmt.format(it) }.orEmpty()
                            Card(shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = if (err.resolved) PureWhite else ErrorContainer.copy(alpha = 0.4f)), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
                                Row(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${err.screen} • ${err.code}", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = if (err.resolved) NavyDeep else OnErrorContainer)
                                        Text(err.message, style = MaterialTheme.typography.bodySmall, color = InkSecondary)
                                        if (tStr.isNotBlank()) Text(tStr, style = MaterialTheme.typography.labelSmall, color = InkSecondary)
                                    }
                                    if (!err.resolved) {
                                        TextButton(onClick = { onResolveError(err.id) }) { Text("Çözüldü") }
                                    } else {
                                        Surface(color = SuccessContainer, shape = RoundedCornerShape(999.dp)) {
                                            Text("Kapalı", modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp), style = MaterialTheme.typography.labelSmall, color = OnSuccessContainer)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }

    if (showBroadcastDialog) {
        var title by remember { mutableStateOf("") }
        var body by remember { mutableStateOf("") }
        val targetList = targetSingleUser?.let { listOf(it.userId.ifBlank { it.id }) } ?: filteredUsers.map { it.userId.ifBlank { it.id } }
        AlertDialog(
            onDismissRequest = { showBroadcastDialog = false },
            title = { Text("Bildirim Gönder (${targetSingleUser?.displayName ?: "${targetList.size} kullanıcı"})") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Başlık") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text("Mesaj") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = { Button(onClick = { onBroadcast(targetList, title, body); showBroadcastDialog = false }, enabled = title.isNotBlank() && body.isNotBlank() && targetList.isNotEmpty()) { Text("Gönder") } },
            dismissButton = { TextButton(onClick = { showBroadcastDialog = false }) { Text("İptal") } }
        )
    }

    if (roleDialogUser != null) {
        val target = roleDialogUser!!
        AlertDialog(
            onDismissRequest = { roleDialogUser = null },
            title = { Text("Rol Değiştir (${target.displayName})") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    UserRole.entries.forEach { r ->
                        OutlinedButton(onClick = { onUpdateUserRole(target, r); roleDialogUser = null }, modifier = Modifier.fillMaxWidth()) {
                            Text(if (target.parsedRole == r) "✓ ${r.label}" else r.label)
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { roleDialogUser = null }) { Text("Kapat") } }
        )
    }

    if (suspendDialogUser != null) {
        val target = suspendDialogUser!!
        var reason by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { suspendDialogUser = null },
            title = { Text(if (target.suspended) "Erişimi Aç" else "Hesabı Askıya Al") },
            text = {
                if (target.suspended) {
                    Text("${target.displayName} hesabının erişimi tekrar açılacaktır.")
                } else {
                    OutlinedTextField(value = reason, onValueChange = { reason = it }, label = { Text("Gerekçe (İsteğe bağlı)") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = { onSetUserSuspended(target, !target.suspended, reason); suspendDialogUser = null }) {
                    Text(if (target.suspended) "Aç" else "Askıya Al")
                }
            },
            dismissButton = { TextButton(onClick = { suspendDialogUser = null }) { Text("İptal") } }
        )
    }

    if (showCreateCourseDialog) {
        var name by remember { mutableStateOf("") }
        var branch by remember { mutableStateOf("Merkez") }
        AlertDialog(
            onDismissRequest = { showCreateCourseDialog = false },
            title = { Text("Yeni Kurs Oluştur") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Kurs Adı") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = branch, onValueChange = { branch = it }, label = { Text("İlk Şube") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = { onCreateCourse(name, "", branch); showCreateCourseDialog = false }, enabled = name.isNotBlank()) { Text("Oluştur") }
            },
            dismissButton = { TextButton(onClick = { showCreateCourseDialog = false }) { Text("İptal") } }
        )
    }
}

@Composable
private fun AdminStatPill(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(modifier = modifier, shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.secondaryContainer) {
        Column(modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = NavyDeep)
            Text(label, style = MaterialTheme.typography.labelSmall, color = InkSecondary)
        }
    }
}

@Composable
private fun ControlSwitchRow(title: String, subtitle: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit, testTag: String) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = NavyDeep)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = InkSecondary)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange, modifier = Modifier.testTag(testTag))
    }
}
