package com.example.ui.screens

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
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.Curriculum
import com.example.model.AppointmentItem
import com.example.model.AppointmentStatus
import com.example.model.CounselorAvailability
import com.example.model.CounselorPerformance
import com.example.model.StudentSummary
import com.example.ui.FikirdenUiState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.NotificationBellButton
import com.example.ui.components.PrivacyNoticeCard
import com.example.ui.theme.IceBlue
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.OnSuccessContainer
import com.example.ui.theme.OnWarningContainer
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.SkyBlueSoft
import com.example.ui.theme.SuccessContainer
import com.example.ui.theme.TealAccent
import com.example.ui.theme.TealSoft
import com.example.ui.theme.WarningContainer
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val DEFAULT_TIME_SLOTS = listOf("09:00", "10:00", "11:00", "13:30", "14:30", "15:30", "16:30")
private val WEEKDAYS_SHORT = listOf("Pazartesi", "Salı", "Çarşamba", "Perşembe", "Cuma", "Cumartesi")

@Composable
fun CounselorScreen(
    state: FikirdenUiState,
    tabIndex: Int, // 0=Öğrenciler, 1=Programım, 2=Randevular, 3=Gizli Notlar
    onJoinCourseAsTeacher: (code: String, branch: String) -> Unit,
    onSaveAvailability: (slots: List<String>, closedDates: List<String>, schedule: Map<String, String>) -> Unit,
    onUpdateAppointmentStatus: (AppointmentItem, AppointmentStatus, String) -> Unit,
    onSaveCounselingRecord: (studentId: String, studentName: String, classId: String, date: String, privateNotes: String, nextSteps: String, shareableSummary: String) -> Unit,
    onOpenNotifications: () -> Unit
) {
    var showNoteDialog by remember { mutableStateOf(false) }
    var noteTargetStudent by remember { mutableStateOf<StudentSummary?>(null) }
    var joinCode by remember { mutableStateOf("") }
    var rescheduleTarget by remember { mutableStateOf<AppointmentItem?>(null) }

    val hasCourse = state.profile?.courseId?.isNotBlank() == true

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(IceBlue)
            .testTag("counselor_screen")
    ) {
        Surface(color = PureWhite, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = when (tabIndex) {
                            0 -> "Rehberlik Öğrencileri"
                            1 -> "Uygunluk Programım"
                            2 -> "Randevu Talepleri"
                            else -> "Gizli Görüşme Notları"
                        },
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = NavyDeep
                    )
                    Text(
                        text = state.profile?.courseName?.ifBlank { "Kurs bağlantısı bekleniyor" } ?: "Rehber Öğretmen",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSecondary
                    )
                }
                NotificationBellButton(
                    unreadCount = state.unreadNotificationCount,
                    onClick = onOpenNotifications
                )
            }
        }

        if (!hasCourse) {
            Box(modifier = Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = PureWhite),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Kursa Bağlan", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = NavyDeep)
                        Text(
                            "Kurs yöneticinizden aldığınız öğretmen/rehber katılım kodunu girerek kurumunuza bağlanın.",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkSecondary
                        )
                        OutlinedTextField(
                            value = joinCode,
                            onValueChange = { joinCode = it.uppercase() },
                            label = { Text("Katılım Kodu") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(
                            onClick = { onJoinCourseAsTeacher(joinCode, "Rehberlik") },
                            enabled = joinCode.length >= 4,
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) { Text("Kursa Katıl") }
                    }
                }
            }
            return@Column
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (tabIndex) {
                0 -> {
                    item {
                        PrivacyNoticeCard(
                            text = "Rehberlik görüşme kayıtlarınız yalnızca size özeldir; branş öğretmenleri, öğrenciler ve veliler göremez."
                        )
                    }
                    if (state.courseClasses.isNotEmpty()) {
                        item {
                            Text("Sorumlu Olduğum Sınıflar (${state.courseClasses.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = NavyDeep)
                        }
                        items(state.courseClasses, key = { it.id }) { cls ->
                            Card(
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = PureWhite),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(cls.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = NavyDeep)
                                        Text("${cls.gradeLevel}. Sınıf • ${cls.studentCount} öğrenci" + if (cls.branchName.isNotBlank()) " • ${cls.branchName}" else "", style = MaterialTheme.typography.bodySmall, color = InkSecondary)
                                    }
                                    Surface(color = TealSoft, shape = RoundedCornerShape(999.dp)) {
                                        Text("Rehber", modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = TealAccent)
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Text("Kurstaki Öğrenciler (${state.assignedStudents.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = NavyDeep)
                    }
                    if (state.assignedStudents.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Outlined.Psychology,
                                title = "Henüz öğrenci görünmüyor",
                                description = "Kurs yöneticiniz sınıfa öğrenci eklediğinde burada listelenecektir."
                            )
                        }
                    } else {
                        items(state.assignedStudents, key = { it.studentId }) { st ->
                            Card(
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = PureWhite),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier.size(40.dp).clip(CircleShape).background(SkyBlueSoft),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(st.displayName.take(1).uppercase(), fontWeight = FontWeight.Bold, color = RoyalBlue)
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(st.displayName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = NavyDeep)
                                        Text("${st.className.ifBlank { "${st.gradeLevel}. Sınıf" }} • Ort: ${Curriculum.formatNet(st.averageNet)} net", style = MaterialTheme.typography.bodySmall, color = InkSecondary)
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            noteTargetStudent = st
                                            showNoteDialog = true
                                        },
                                        shape = RoundedCornerShape(10.dp)
                                    ) { Text("Not Ekle") }
                                }
                            }
                        }
                    }
                }

                1 -> {
                    item {
                        val existing = state.counselorAvailabilities.firstOrNull { it.counselorId == state.profile?.userId }
                        AvailabilityEditorCard(
                            existing = existing,
                            onSave = onSaveAvailability
                        )
                    }
                }

                2 -> {
                    if (state.appointments.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Outlined.CalendarMonth,
                                title = "Randevu talebi yok",
                                description = "Öğrenciler uygun saatlerinizden randevu talep ettiğinde anlık olarak burada görünür."
                            )
                        }
                    } else {
                        items(state.appointments, key = { it.id }) { item ->
                            AppointmentCard(
                                item = item,
                                isCounselor = true,
                                onApprove = { onUpdateAppointmentStatus(item, AppointmentStatus.APPROVED, "") },
                                onReject = { onUpdateAppointmentStatus(item, AppointmentStatus.REJECTED, "") },
                                onReschedule = { rescheduleTarget = item },
                                onComplete = { onUpdateAppointmentStatus(item, AppointmentStatus.COMPLETED, "") }
                            )
                        }
                    }
                }

                else -> {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            PrivacyNoticeCard(
                                text = "Bu kayıtlar şahsi rehberlik dosyasıdır. Öğretmen ve veli erişimi veritabanı kurallarıyla engellenmiştir.",
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(8.dp))
                            Button(
                                onClick = {
                                    noteTargetStudent = state.assignedStudents.firstOrNull()
                                    showNoteDialog = true
                                },
                                enabled = state.assignedStudents.isNotEmpty(),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Kayıt")
                            }
                        }
                    }
                    if (state.counselingRecords.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Outlined.Lock,
                                title = "Gizli görüşme kaydı yok",
                                description = "Görüşme sonrası aldığınız özel notları ve sonraki adımları buraya kaydedebilirsiniz."
                            )
                        }
                    } else {
                        items(state.counselingRecords, key = { it.id }) { rec ->
                            Card(
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = PureWhite),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(rec.studentName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = NavyDeep)
                                        Text(rec.meetingDate, style = MaterialTheme.typography.labelSmall, color = InkSecondary)
                                    }
                                    Text(rec.privateNotes, style = MaterialTheme.typography.bodySmall, color = NavyDeep)
                                    if (rec.nextSteps.isNotBlank()) {
                                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                        Text("Sonraki adımlar: ${rec.nextSteps}", style = MaterialTheme.typography.bodySmall, color = RoyalBlue)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showNoteDialog && noteTargetStudent != null) {
        val target = noteTargetStudent!!
        var meetingDate by remember {
            mutableStateOf(SimpleDateFormat("dd.MM.yyyy", Locale.forLanguageTag("tr-TR")).format(Date()))
        }
        var privateNotes by remember { mutableStateOf("") }
        var nextSteps by remember { mutableStateOf("") }
        var shareableSummary by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showNoteDialog = false },
            title = { Text("Gizli Görüşme Notu (${target.displayName})") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = meetingDate,
                        onValueChange = { meetingDate = it },
                        label = { Text("Görüşme Tarihi") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = privateNotes,
                        onValueChange = { privateNotes = it },
                        label = { Text("Gizli Notlar (Sadece siz görürsünüz)") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = nextSteps,
                        onValueChange = { nextSteps = it },
                        label = { Text("Sonraki Adımlar") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = shareableSummary,
                        onValueChange = { shareableSummary = it },
                        label = { Text("İsteğe bağlı özet") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveCounselingRecord(target.studentId, target.displayName, target.classId, meetingDate, privateNotes, nextSteps, shareableSummary)
                        showNoteDialog = false
                    },
                    enabled = privateNotes.isNotBlank()
                ) { Text("Kaydet") }
            },
            dismissButton = { TextButton(onClick = { showNoteDialog = false }) { Text("İptal") } }
        )
    }

    if (rescheduleTarget != null) {
        val target = rescheduleTarget!!
        var suggested by remember { mutableStateOf(target.timeSlot) }
        AlertDialog(
            onDismissRequest = { rescheduleTarget = null },
            title = { Text("Alternatif Saat Öner") },
            text = {
                OutlinedTextField(
                    value = suggested,
                    onValueChange = { suggested = it },
                    label = { Text("Önerilen tarih/saat (örn. 29.12 14:30)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    onUpdateAppointmentStatus(target, AppointmentStatus.RESCHEDULED, suggested)
                    rescheduleTarget = null
                }, enabled = suggested.isNotBlank()) { Text("Gönder") }
            },
            dismissButton = { TextButton(onClick = { rescheduleTarget = null }) { Text("İptal") } }
        )
    }
}

@Composable
private fun AvailabilityEditorCard(
    existing: CounselorAvailability?,
    onSave: (slots: List<String>, closedDates: List<String>, schedule: Map<String, String>) -> Unit
) {
    var selectedSlots by remember(existing) {
        mutableStateOf((existing?.availableSlots?.takeIf { it.isNotEmpty() } ?: DEFAULT_TIME_SLOTS).toSet())
    }
    var closedDatesText by remember(existing) {
        mutableStateOf(existing?.closedDates?.joinToString(", ").orEmpty())
    }
    var workingHours by remember(existing) {
        mutableStateOf(existing?.weeklySchedule?.values?.firstOrNull() ?: "09:00-17:00")
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = PureWhite),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Randevu Saatleriniz", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = NavyDeep)
            OutlinedTextField(
                value = workingHours,
                onValueChange = { workingHours = it },
                label = { Text("Çalışma Saat Aralığı") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Text("Uygun Saat Dilimleri", style = MaterialTheme.typography.labelMedium, color = InkSecondary)
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                DEFAULT_TIME_SLOTS.forEach { slot ->
                    FilterChip(
                        selected = slot in selectedSlots,
                        onClick = {
                            selectedSlots = if (slot in selectedSlots) selectedSlots - slot else selectedSlots + slot
                        },
                        label = { Text(slot) }
                    )
                }
            }
            OutlinedTextField(
                value = closedDatesText,
                onValueChange = { closedDatesText = it },
                label = { Text("Kapalı Günler (virgülle: 01.01.2027, 05.01.2027)") },
                modifier = Modifier.fillMaxWidth()
            )
            Button(
                onClick = {
                    val closed = closedDatesText.split(",").map { it.trim() }.filter { it.isNotBlank() }
                    val schedule = WEEKDAYS_SHORT.associateWith { workingHours.trim().ifBlank { "09:00-17:00" } }
                    onSave(selectedSlots.sorted(), closed, schedule)
                },
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) { Text("Uygunluğu Kaydet", fontWeight = FontWeight.Bold) }
        }
    }
}

@Composable
fun AppointmentCard(
    item: AppointmentItem,
    isCounselor: Boolean,
    onApprove: (() -> Unit)? = null,
    onReject: (() -> Unit)? = null,
    onReschedule: (() -> Unit)? = null,
    onComplete: (() -> Unit)? = null,
    onCancel: (() -> Unit)? = null
) {
    val st = item.parsedStatus
    val bg = when (st) {
        AppointmentStatus.APPROVED, AppointmentStatus.COMPLETED -> SuccessContainer
        AppointmentStatus.REJECTED, AppointmentStatus.CANCELLED -> WarningContainer
        else -> SkyBlueSoft
    }
    val fg = when (st) {
        AppointmentStatus.APPROVED, AppointmentStatus.COMPLETED -> OnSuccessContainer
        AppointmentStatus.REJECTED, AppointmentStatus.CANCELLED -> OnWarningContainer
        else -> RoyalBlue
    }
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = PureWhite),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    if (isCounselor) item.studentName else item.counselorName.ifBlank { "Rehber Öğretmen" },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = NavyDeep
                )
                Surface(color = bg, shape = RoundedCornerShape(999.dp)) {
                    Text(st.label, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, color = fg)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Schedule, contentDescription = null, tint = InkSecondary, modifier = Modifier.size(16.dp))
                Text("${item.date} • ${item.timeSlot} (${item.topic})", style = MaterialTheme.typography.bodySmall, color = InkSecondary)
            }
            if (item.suggestedSlot.isNotBlank()) {
                Text("Önerilen saat: ${item.suggestedSlot}", style = MaterialTheme.typography.labelSmall, color = RoyalBlue)
            }
            if (item.verifiedByManager) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(Icons.Outlined.Verified, contentDescription = null, tint = TealAccent, modifier = Modifier.size(14.dp))
                    Text("Kurs yönetimi tarafından doğrulandı", style = MaterialTheme.typography.labelSmall, color = TealAccent)
                }
            }
            if (isCounselor && st == AppointmentStatus.PENDING) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (onApprove != null) Button(onClick = onApprove, modifier = Modifier.weight(1f)) { Text("Onayla") }
                    if (onReschedule != null) OutlinedButton(onClick = onReschedule, modifier = Modifier.weight(1f)) { Text("Saat Öner") }
                    if (onReject != null) TextButton(onClick = onReject) { Text("Reddet") }
                }
            }
            if (isCounselor && (st == AppointmentStatus.APPROVED || st == AppointmentStatus.RESCHEDULED) && onComplete != null) {
                OutlinedButton(onClick = onComplete, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Outlined.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Görüşmeyi Tamamla")
                }
            }
            if (!isCounselor && st == AppointmentStatus.PENDING && onCancel != null) {
                TextButton(onClick = onCancel) { Text("Talebi İptal Et", color = MaterialTheme.colorScheme.error) }
            }
        }
    }
}

@Composable
fun StudentCounselorBookingCard(
    state: FikirdenUiState,
    onRequestAppointment: (counselorId: String, counselorName: String, date: String, timeSlot: String, topic: String, description: String) -> Unit,
    onCancelAppointment: (AppointmentItem) -> Unit
) {
    val assignedClass = state.courseClasses.firstOrNull { it.counselorId.isNotBlank() }
    val avail = state.counselorAvailabilities.firstOrNull { it.counselorId == assignedClass?.counselorId }
        ?: state.counselorAvailabilities.firstOrNull()
    val counselorId = assignedClass?.counselorId?.ifBlank { avail?.counselorId.orEmpty() } ?: avail?.counselorId.orEmpty()
    val counselorName = assignedClass?.counselorName?.ifBlank { avail?.counselorName.orEmpty() } ?: avail?.counselorName.orEmpty()

    var showDialog by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = PureWhite),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Outlined.Psychology, contentDescription = null, tint = TealAccent)
                    Column {
                        Text("Rehber Öğretmenim", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = NavyDeep)
                        Text(
                            if (counselorName.isNotBlank()) counselorName else "Henüz sınıfınıza atanmadı",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkSecondary
                        )
                    }
                }
                if (counselorId.isNotBlank() && state.globalConfig.counselingEnabled) {
                    Button(onClick = { showDialog = true }, shape = RoundedCornerShape(10.dp)) {
                        Text("Randevu Al")
                    }
                }
            }

            if (state.appointments.isNotEmpty()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                state.appointments.take(3).forEach { ap ->
                    AppointmentCard(
                        item = ap,
                        isCounselor = false,
                        onCancel = { onCancelAppointment(ap) }
                    )
                }
            }
        }
    }

    if (showDialog && counselorId.isNotBlank()) {
        val slots = avail?.availableSlots?.takeIf { it.isNotEmpty() } ?: DEFAULT_TIME_SLOTS
        var date by remember {
            mutableStateOf(SimpleDateFormat("dd.MM.yyyy", Locale.forLanguageTag("tr-TR")).format(Date()))
        }
        var selectedSlot by remember { mutableStateOf(slots.first()) }
        var topic by remember { mutableStateOf("Çalışma Programı") }
        var description by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text("Randevu Talebi ($counselorName)") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = date, onValueChange = { date = it }, label = { Text("Tarih (GG.AA.YYYY)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Text("Saat Seçin", style = MaterialTheme.typography.labelMedium, color = InkSecondary)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        slots.forEach { s ->
                            FilterChip(selected = selectedSlot == s, onClick = { selectedSlot = s }, label = { Text(s) })
                        }
                    }
                    OutlinedTextField(value = topic, onValueChange = { topic = it }, label = { Text("Konu") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Kısa Not (İsteğe bağlı)") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    onRequestAppointment(counselorId, counselorName, date, selectedSlot, topic, description)
                    showDialog = false
                }, enabled = date.isNotBlank() && topic.isNotBlank()) { Text("Talep Gönder") }
            },
            dismissButton = { TextButton(onClick = { showDialog = false }) { Text("İptal") } }
        )
    }
}

@Composable
fun CounselorPerformanceSection(
    appointments: List<AppointmentItem>,
    onVerify: (itemId: String, verified: Boolean) -> Unit
) {
    val grouped = remember(appointments) {
        appointments.groupBy { it.counselorId to it.counselorName.ifBlank { "Rehber Öğretmen" } }
            .map { (key, list) ->
                CounselorPerformance(
                    counselorId = key.first,
                    counselorName = key.second,
                    totalScheduled = list.size,
                    completed = list.count { it.parsedStatus == AppointmentStatus.COMPLETED },
                    cancelled = list.count { it.parsedStatus == AppointmentStatus.CANCELLED },
                    rejected = list.count { it.parsedStatus == AppointmentStatus.REJECTED },
                    rescheduled = list.count { it.parsedStatus == AppointmentStatus.RESCHEDULED },
                    pending = list.count { it.parsedStatus == AppointmentStatus.PENDING },
                    managerVerified = list.count { it.verifiedByManager }
                )
            }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Rehberlik Görüşme Raporu", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = NavyDeep)
        Text("Yalnızca sayısal randevu metrikleri gösterilir; gizli görüşme notları yöneticilere de kapalıdır.", style = MaterialTheme.typography.bodySmall, color = InkSecondary)
        if (grouped.isEmpty()) {
            EmptyStateCard(
                icon = Icons.Outlined.CalendarMonth,
                title = "Rehberlik randevusu kaydı yok",
                description = "Sınıflara rehber öğretmen atandığında randevu istatistikleri burada oluşur."
            )
        } else {
            grouped.forEach { p ->
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = PureWhite),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(p.counselorName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = NavyDeep)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Toplam: ${p.totalScheduled}", style = MaterialTheme.typography.bodySmall)
                            Text("Tamamlanan: ${p.completed} (%${p.completionRatePercent})", style = MaterialTheme.typography.bodySmall, color = TealAccent, fontWeight = FontWeight.SemiBold)
                            Text("Bekleyen: ${p.pending}", style = MaterialTheme.typography.bodySmall, color = InkSecondary)
                        }
                        Text("İptal: ${p.cancelled} • Reddedilen: ${p.rejected} • Yönetici Onaylı: ${p.managerVerified}", style = MaterialTheme.typography.labelSmall, color = InkSecondary)
                    }
                }
            }
            appointments.filter { it.parsedStatus == AppointmentStatus.COMPLETED && !it.verifiedByManager }.forEach { ap ->
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = SkyBlueSoft)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${ap.studentName} • ${ap.counselorName}", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = NavyDeep)
                            Text("${ap.date} ${ap.timeSlot}", style = MaterialTheme.typography.labelSmall, color = InkSecondary)
                        }
                        Button(onClick = { onVerify(ap.id, true) }, shape = RoundedCornerShape(10.dp)) {
                            Text("Doğrula")
                        }
                    }
                }
            }
        }
    }
}
