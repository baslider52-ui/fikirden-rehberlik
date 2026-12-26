package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.core.QrHelper
import com.example.data.Curriculum
import com.example.model.AttendanceStatus
import com.example.ui.FikirdenUiState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.MetricStatCard
import com.example.ui.components.NetTrendChart
import com.example.ui.components.NotificationBellButton
import com.example.ui.components.SubjectBarChart
import com.example.ui.theme.IceBlue
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.SemanticColors
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning
import kotlinx.coroutines.launch

@Composable
fun ParentScreen(
    state: FikirdenUiState,
    showExamsOnly: Boolean,
    onSelectChild: (String) -> Unit,
    onLinkStudentCode: (String) -> Unit,
    onOpenNotifications: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var dropdownExpanded by remember { mutableStateOf(false) }
    var showLinkDialog by remember { mutableStateOf(false) }
    var manualCode by remember { mutableStateOf("") }
    var scanError by remember { mutableStateOf<String?>(null) }
    val selectedChild = state.selectedChild
    val activeChildExams = remember(state.childExams, selectedChild?.studentId) {
        selectedChild?.let { state.childExams[it.studentId].orEmpty() }.orEmpty()
    }
    val reversedChildExams = remember(activeChildExams) { activeChildExams.reversed() }

    val galleryQrLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val decoded = QrHelper.decodeQrFromUri(context, uri)
                if (!decoded.isNullOrBlank()) {
                    onLinkStudentCode(decoded)
                    showLinkDialog = false
                } else {
                    scanError = "Seçilen görselde geçerli bir QR kod bulunamadı."
                }
            }
        }
    }

    fun startZeroPermissionQrScan() {
        scanError = null
        try {
            val scanner = GmsBarcodeScanning.getClient(context)
            scanner.startScan()
                .addOnSuccessListener { barcode ->
                    val raw = barcode.rawValue
                    if (!raw.isNullOrBlank()) {
                        onLinkStudentCode(raw)
                        showLinkDialog = false
                    }
                }
                .addOnFailureListener {
                    scanError = "Kamera QR tarayıcısı bu cihazda kullanılamıyor. Galeriden QR seçin veya kodu manuel girin."
                    showLinkDialog = true
                }
        } catch (_: Exception) {
            scanError = "QR tarayıcı başlatılamadı. Kodu manuel girebilirsiniz."
            showLinkDialog = true
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(IceBlue),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (showExamsOnly) "Deneme Sonuçları" else "Veli Paneli",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = state.selectedChild?.let { "${it.displayName} • ${it.gradeLevel}. Sınıf" } ?: "Öğrenci gelişim takibi",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (state.linkedStudents.isNotEmpty()) {
                    Box {
                        Surface(
                            onClick = { dropdownExpanded = true },
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.testTag("parent_child_switcher")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = state.selectedChild?.displayName?.substringBefore(" ") ?: "Öğrenci",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.Bold
                                )
                                Icon(
                                    imageVector = Icons.Outlined.ArrowDropDown,
                                    contentDescription = "Öğrenci değiştir",
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        DropdownMenu(
                            expanded = dropdownExpanded,
                            onDismissRequest = { dropdownExpanded = false }
                        ) {
                            state.linkedStudents.forEach { student ->
                                DropdownMenuItem(
                                    text = { Text("${student.displayName} (${student.gradeLevel}. Sınıf)") },
                                    onClick = {
                                        onSelectChild(student.studentId)
                                        dropdownExpanded = false
                                    }
                                )
                            }
                            DropdownMenuItem(
                                text = { Text("+ Başka Öğrenci Bağla", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold) },
                                onClick = {
                                    dropdownExpanded = false
                                    scanError = null
                                    showLinkDialog = true
                                }
                            )
                        }
                    }
                    }

                    NotificationBellButton(
                        unreadCount = state.unreadNotificationCount,
                        onClick = onOpenNotifications
                    )
                }
            }
        }

        if (state.linkedStudents.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.QrCodeScanner,
                                contentDescription = "QR Kod ile bağlan",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                        Text(
                            text = "Öğrencimi Bağla",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Öğrencinizin Profil > Velimi Bağla ekranındaki QR kodu tarayarak veya bağlantı kodunu girerek gelişimini takip edin.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(4.dp))
                        Button(
                            onClick = { startZeroPermissionQrScan() },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("parent_scan_qr_button")
                        ) {
                            Icon(Icons.Outlined.QrCodeScanner, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("QR Kod Tara")
                        }
                        OutlinedButton(
                            onClick = {
                                scanError = null
                                showLinkDialog = true
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            Text("Kod ile veya Galeriden Bağla")
                        }
                    }
                }
            }
        } else {
            val child = state.selectedChild ?: return@LazyColumn
            val childExams = state.childExams[child.studentId].orEmpty()

            if (!showExamsOnly) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        MetricStatCard(
                            title = "Son Deneme",
                            value = "${Curriculum.formatNet(child.lastExamNet)} net",
                            subtitle = child.lastExamName.ifBlank { "Henüz kayıt yok" },
                            icon = Icons.Outlined.TrendingUp,
                            modifier = Modifier.weight(1f)
                        )
                        MetricStatCard(
                            title = "Genel Ort.",
                            value = Curriculum.formatNet(child.averageNet),
                            subtitle = "${child.gradeLevel}. Sınıf",
                            icon = Icons.Outlined.Assessment,
                            accentColor = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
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
                            Text("Deneme Net Gelişimi", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                            val chartLabels = remember(childExams) { childExams.map { it.examDate.take(5) } }
                            val chartValues = remember(childExams) { childExams.map { it.totalNet } }
                            NetTrendChart(
                                labels = chartLabels,
                                values = chartValues
                            )
                        }
                    }
                }

                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text("Genel Değerlendirme", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                            Text(
                                text = child.generalEvaluation.ifBlank { "Henüz genel değerlendirme bulunmuyor." },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Eyotek Summary Card for linked student
                item {
                    val childHomeworks = remember(state.homeworks, child.studentId) {
                        state.homeworks.filter { child.studentId in it.studentIds }
                    }
                    val doneHw = remember(childHomeworks, child.studentId) {
                        childHomeworks.count { child.studentId in it.completedStudentIds }
                    }
                    val pendingHw = (childHomeworks.size - doneHw).coerceAtLeast(0)
                    val childAttendance = remember(state.attendanceRecords, child.studentId) {
                        state.attendanceRecords.filter { it.studentId == child.studentId }
                    }
                    val presentCount = childAttendance.count { it.status == AttendanceStatus.PRESENT.name }
                    val absentCount = childAttendance.count { it.status == AttendanceStatus.ABSENT.name }
                    val lateCount = childAttendance.count { it.status == AttendanceStatus.LATE.name }
                    val nextExam = remember(state.scheduledExams, child.studentId) {
                        state.scheduledExams.firstOrNull { it.studentIds.isEmpty() || child.studentId in it.studentIds }
                    }
                    val latestAnnouncement = state.announcements.firstOrNull()

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = PureWhite),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Kurs Takip Özeti",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = NavyDeep
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = SemanticColors.successContainer(),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Text("Ödev", style = MaterialTheme.typography.labelSmall, color = SemanticColors.onSuccessContainer())
                                        Text(
                                            text = "$doneHw Yapıldı",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = SemanticColors.onSuccessContainer()
                                        )
                                        Text(
                                            text = "$pendingHw bekliyor",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = SemanticColors.onSuccessContainer()
                                        )
                                    }
                                }
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Text("Yoklama", style = MaterialTheme.typography.labelSmall, color = NavyDeep)
                                        Text(
                                            text = "$presentCount Var • $absentCount Yok",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = NavyDeep
                                        )
                                        Text(
                                            text = "$lateCount geç kalma",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                            if (nextExam != null) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = SemanticColors.warningContainer(),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Text("Yaklaşan Deneme", style = MaterialTheme.typography.labelSmall, color = SemanticColors.onWarningContainer())
                                        Text(
                                            text = "${nextExam.publisher} • ${nextExam.bookletName}",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = SemanticColors.onWarningContainer()
                                        )
                                        Text(
                                            text = "${nextExam.examType} • ${nextExam.examDate} ${nextExam.examTime}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = SemanticColors.onWarningContainer()
                                        )
                                    }
                                }
                            }
                            if (latestAnnouncement != null) {
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text("Son Duyuru", style = MaterialTheme.typography.labelSmall, color = RoyalBlue, fontWeight = FontWeight.SemiBold)
                                    Text(latestAnnouncement.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                                    Text(latestAnnouncement.body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            val childAppointments = state.appointments.filter { it.studentId == child.studentId }
                            if (childAppointments.isNotEmpty()) {
                                val latestAp = childAppointments.first()
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Text("Rehberlik Randevusu (${latestAp.parsedStatus.label})", style = MaterialTheme.typography.labelSmall, color = NavyDeep, fontWeight = FontWeight.Bold)
                                        Text("${latestAp.date} ${latestAp.timeSlot} • ${latestAp.counselorName}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (childExams.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Outlined.Assessment,
                        title = "Henüz deneme kaydı yok",
                        description = "Öğrenciniz ilk deneme sonucunu eklediğinde özet sonuçlar burada görünecektir."
                    )
                }
            } else {
                item { Text("Deneme Kayıtları", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface) }
                items(reversedChildExams, key = { it.id }) { exam ->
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
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${exam.publisher} · ${exam.bookletName}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                                    Text("${exam.examType} • ${exam.examDate}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Text(
                                        text = "${Curriculum.formatNet(exam.totalNet)} net",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                            if (showExamsOnly || exam == childExams.last()) {
                                SubjectBarChart(items = exam.subjectResults.map { it.subject to it.net })
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }

    if (showLinkDialog) {
        AlertDialog(
            onDismissRequest = {
                scanError = null
                showLinkDialog = false
            },
            title = { Text("Öğrenci Bağla") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Öğrencinizin QR kodunu galeriden seçin veya 8 haneli bağlantı kodunu girin.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedButton(
                        onClick = {
                            galleryQrLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Outlined.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Galeriden QR Görseli Seç")
                    }
                    OutlinedTextField(
                        value = manualCode,
                        onValueChange = {
                            manualCode = it.uppercase()
                            if (scanError != null) scanError = null
                        },
                        label = { Text("Bağlantı Kodu") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (!scanError.isNullOrBlank()) {
                        Text(scanError.orEmpty(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val trimmed = manualCode.trim()
                    if (trimmed.length < 4) {
                        scanError = "Lütfen en az 4 karakterli geçerli bir bağlantı kodu girin."
                    } else {
                        onLinkStudentCode(trimmed)
                        manualCode = ""
                        scanError = null
                        showLinkDialog = false
                    }
                }) { Text("Bağla") }
            },
            dismissButton = {
                TextButton(onClick = {
                    scanError = null
                    showLinkDialog = false
                }) { Text("Kapat") }
            }
        )
    }
}
