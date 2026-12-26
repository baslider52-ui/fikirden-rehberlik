package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.EventNote
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.model.CourseClass
import com.example.model.StudentSummary
import com.example.model.StudySessionItem
import com.example.model.TeacherPerson
import com.example.model.TimetableEntry
import com.example.ui.components.EmptyStateCard
import com.example.ui.theme.ErrorContainer
import com.example.ui.theme.ErrorCrimson
import com.example.ui.theme.IceBlue
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.OnErrorContainer
import com.example.ui.theme.OnSuccessContainer
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.SkyBlueSoft
import com.example.ui.theme.SuccessContainer
import com.example.ui.theme.TealAccent
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val DAYS_OF_WEEK = listOf("Pazartesi", "Salı", "Çarşamba", "Perşembe", "Cuma", "Cumartesi", "Pazar")

@Composable
fun TimetableSection(
    entries: List<TimetableEntry>,
    canEdit: Boolean,
    classes: List<CourseClass> = emptyList(),
    teachers: List<TeacherPerson> = emptyList(),
    onAddEntry: ((classId: String, className: String, teacherId: String, teacherName: String, subject: String, room: String, day: String, start: String, end: String, studentIds: List<String>) -> Unit)? = null,
    onDeleteEntry: ((String) -> Unit)? = null
) {
    var showAddDialog by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Haftalık Ders Programı", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = NavyDeep)
            if (canEdit && onAddEntry != null) {
                Button(onClick = { showAddDialog = true }, shape = RoundedCornerShape(10.dp)) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Ders Ekle")
                }
            }
        }

        if (entries.isEmpty()) {
            EmptyStateCard(
                icon = Icons.Outlined.EventNote,
                title = "Ders programı henüz girilmedi",
                description = "Ders saatleri eklendiğinde çakışma kontrolü otomatik yapılır ve ilgili öğrenci/öğretmenlere bildirim gider."
            )
        } else {
            val grouped = entries.groupBy { it.dayOfWeek }
            DAYS_OF_WEEK.forEach { day ->
                val dayItems = grouped[day]?.sortedBy { it.startTime }.orEmpty()
                if (dayItems.isNotEmpty()) {
                    Text(day, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = RoyalBlue)
                    dayItems.forEach { e ->
                        Card(
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = PureWhite),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${e.startTime}-${e.endTime} • ${e.subject}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = NavyDeep)
                                    Text(
                                        buildString {
                                            if (e.className.isNotBlank()) append(e.className)
                                            if (e.teacherName.isNotBlank()) append(" • ${e.teacherName}")
                                            if (e.room.isNotBlank()) append(" • ${e.room}")
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = InkSecondary
                                    )
                                }
                                if (canEdit && onDeleteEntry != null) {
                                    IconButton(onClick = { onDeleteEntry(e.id) }) {
                                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Sil", tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog && onAddEntry != null) {
        var selectedClass by remember { mutableStateOf(classes.firstOrNull()) }
        var selectedTeacher by remember { mutableStateOf(teachers.firstOrNull()) }
        var selectedDay by remember { mutableStateOf(DAYS_OF_WEEK.first()) }
        var subject by remember { mutableStateOf("Matematik") }
        var room by remember { mutableStateOf("Derslik 1") }
        var start by remember { mutableStateOf("09:00") }
        var end by remember { mutableStateOf("09:40") }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("Ders Programına Ekle") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (classes.isNotEmpty()) {
                        Text("Sınıf", style = MaterialTheme.typography.labelMedium, color = InkSecondary)
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            classes.forEach { c ->
                                FilterChip(selected = selectedClass?.id == c.id, onClick = { selectedClass = c }, label = { Text(c.name) })
                            }
                        }
                    }
                    if (teachers.isNotEmpty()) {
                        Text("Öğretmen", style = MaterialTheme.typography.labelMedium, color = InkSecondary)
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            teachers.forEach { t ->
                                FilterChip(selected = selectedTeacher?.id == t.id, onClick = { selectedTeacher = t }, label = { Text(t.name) })
                            }
                        }
                    }
                    Text("Gün", style = MaterialTheme.typography.labelMedium, color = InkSecondary)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        DAYS_OF_WEEK.forEach { d ->
                            FilterChip(selected = selectedDay == d, onClick = { selectedDay = d }, label = { Text(d) })
                        }
                    }
                    OutlinedTextField(value = subject, onValueChange = { subject = it }, label = { Text("Ders") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = room, onValueChange = { room = it }, label = { Text("Sınıf / Derslik") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = start, onValueChange = { start = it }, label = { Text("Başlangıç") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = end, onValueChange = { end = it }, label = { Text("Bitiş") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onAddEntry(
                        selectedClass?.id.orEmpty(),
                        selectedClass?.name.orEmpty(),
                        selectedTeacher?.id.orEmpty(),
                        selectedTeacher?.name.orEmpty(),
                        subject,
                        room,
                        selectedDay,
                        start,
                        end,
                        selectedClass?.studentIds.orEmpty()
                    )
                    showAddDialog = false
                }, enabled = subject.isNotBlank() && start.isNotBlank() && end.isNotBlank()) { Text("Kaydet") }
            },
            dismissButton = { TextButton(onClick = { showAddDialog = false }) { Text("İptal") } }
        )
    }
}

@Composable
fun StudySessionsSection(
    sessions: List<StudySessionItem>,
    currentUserId: String,
    canCreate: Boolean,
    targets: List<StudentSummary> = emptyList(),
    defaultClassId: String = "",
    defaultClassName: String = "",
    onCreateSession: ((classId: String, className: String, subject: String, topic: String, date: String, time: String, capacity: Int, targets: List<StudentSummary>) -> Unit)? = null,
    onToggleEnroll: ((StudySessionItem) -> Unit)? = null,
    onDeleteSession: ((String) -> Unit)? = null
) {
    var showCreateDialog by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Etüt & Ek Çalışmalar", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = NavyDeep)
            if (canCreate && onCreateSession != null) {
                Button(onClick = { showCreateDialog = true }, shape = RoundedCornerShape(10.dp)) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Etüt Aç")
                }
            }
        }

        if (sessions.isEmpty()) {
            EmptyStateCard(
                icon = Icons.Outlined.Groups,
                title = "Planlı etüt bulunmuyor",
                description = "Açılan etüt ve soru çözüm oturumları burada listelenir."
            )
        } else {
            sessions.forEach { s ->
                val isJoined = currentUserId in s.enrolledStudentIds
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
                            Text("${s.subject} • ${s.topic}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = NavyDeep, modifier = Modifier.weight(1f))
                            Surface(color = if (isJoined) SuccessContainer else SkyBlueSoft, shape = RoundedCornerShape(999.dp)) {
                                Text(
                                    "${s.enrolledStudentIds.size}/${s.capacity}",
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isJoined) OnSuccessContainer else RoyalBlue
                                )
                            }
                        }
                        Text("${s.date} ${s.time} • ${s.teacherName}", style = MaterialTheme.typography.bodySmall, color = InkSecondary)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (!canCreate && onToggleEnroll != null) {
                                if (isJoined) {
                                    OutlinedButton(onClick = { onToggleEnroll(s) }) { Text("Katılımı İptal Et") }
                                } else {
                                    Button(onClick = { onToggleEnroll(s) }, enabled = s.enrolledStudentIds.size < s.capacity) {
                                        Text(if (s.enrolledStudentIds.size < s.capacity) "Etüde Katıl" else "Kontenjan Dolu")
                                    }
                                }
                            }
                            if (canCreate && onDeleteSession != null) {
                                TextButton(onClick = { onDeleteSession(s.id) }) {
                                    Text("Sil", color = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog && onCreateSession != null) {
        var subject by remember { mutableStateOf("Matematik") }
        var topic by remember { mutableStateOf("") }
        var date by remember { mutableStateOf(SimpleDateFormat("dd.MM.yyyy", Locale.forLanguageTag("tr-TR")).format(Date())) }
        var time by remember { mutableStateOf("16:00") }
        var capStr by remember { mutableStateOf("10") }

        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text("Yeni Etüt Oluştur") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = subject, onValueChange = { subject = it }, label = { Text("Ders") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = topic, onValueChange = { topic = it }, label = { Text("Konu") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = date, onValueChange = { date = it }, label = { Text("Tarih") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = time, onValueChange = { time = it }, label = { Text("Saat") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(value = capStr, onValueChange = { capStr = it.filter { ch -> ch.isDigit() } }, label = { Text("Kontenjan") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    onCreateSession(defaultClassId, defaultClassName, subject, topic, date, time, capStr.toIntOrNull() ?: 10, targets)
                    showCreateDialog = false
                }, enabled = subject.isNotBlank() && topic.isNotBlank() && date.isNotBlank()) { Text("Oluştur") }
            },
            dismissButton = { TextButton(onClick = { showCreateDialog = false }) { Text("İptal") } }
        )
    }
}

@Composable
fun GlobalAnnouncementBanner(
    text: String,
    isEmergency: Boolean = false
) {
    if (text.isBlank() && !isEmergency) return
    Surface(
        color = if (isEmergency) ErrorContainer else SkyBlueSoft,
        border = BorderStroke(1.dp, if (isEmergency) ErrorCrimson.copy(alpha = 0.4f) else RoyalBlue.copy(alpha = 0.3f)),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                Icons.Outlined.Campaign,
                contentDescription = null,
                tint = if (isEmergency) ErrorCrimson else RoyalBlue,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = if (isEmergency && text.isBlank()) "Sistem acil durum kısıtlaması aktif. Bazı işlemler geçici olarak durduruldu." else text,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                color = if (isEmergency) OnErrorContainer else NavyDeep
            )
        }
    }
}

@Composable
fun SuspendedAccountScreen(
    reason: String,
    onSignOut: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(IceBlue)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = PureWhite),
            border = BorderStroke(1.dp, ErrorCrimson.copy(alpha = 0.4f))
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(Icons.Outlined.Block, contentDescription = null, tint = ErrorCrimson, modifier = Modifier.size(48.dp))
                Text("Hesabınız Askıya Alındı", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = NavyDeep, textAlign = TextAlign.Center)
                Text(
                    reason.ifBlank { "Erişiminiz yönetici tarafından geçici olarak durduruldu." },
                    style = MaterialTheme.typography.bodyMedium,
                    color = InkSecondary,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(4.dp))
                Button(onClick = onSignOut, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                    Text("Çıkış Yap")
                }
            }
        }
    }
}
