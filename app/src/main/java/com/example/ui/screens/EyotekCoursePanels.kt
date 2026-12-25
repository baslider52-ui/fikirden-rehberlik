package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.Curriculum
import com.example.model.AnnouncementItem
import com.example.model.AttendanceStatus
import com.example.model.HomeworkItem
import com.example.model.ScheduledExam
import com.example.model.StudentSummary
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.SemanticColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun CoursePausedNoticeCard(modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SemanticColors.warningContainer()),
        border = BorderStroke(1.dp, SemanticColors.warningContent().copy(alpha = 0.25f))
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "Kurs paneli geçici olarak durduruldu",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = SemanticColors.onWarningContainer()
            )
            Text(
                text = "Yönetici bakımı tamamlandığında kurs işlemleri tekrar açılacaktır.",
                style = MaterialTheme.typography.bodySmall,
                color = SemanticColors.onWarningContainer()
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TeacherHomeworkSection(
    homeworks: List<HomeworkItem>,
    students: List<StudentSummary>,
    homeworkEnabled: Boolean,
    onAssignHomework: (classId: String, className: String, subject: String, title: String, desc: String, dueDate: String, targets: List<StudentSummary>) -> Unit,
    onDeleteHomework: (String) -> Unit
) {
    var showDialog by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Button(
            onClick = { showDialog = true },
            enabled = homeworkEnabled && students.isNotEmpty(),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = NavyDeep, contentColor = PureWhite),
            modifier = Modifier.fillMaxWidth().height(48.dp)
        ) {
            Icon(Icons.Outlined.Add, contentDescription = null)
            Spacer(Modifier.width(6.dp))
            Text("Yeni Ödev Ver")
        }

        if (homeworks.isEmpty()) {
            Text(
                text = "Henüz verilen ödev yok.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            homeworks.forEach { hw ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = PureWhite),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text("${hw.subject} • ${hw.title}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            if (hw.description.isNotBlank()) {
                                Text(hw.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text(
                                text = "Son: ${hw.dueDate} • ${hw.completedStudentIds.size}/${hw.studentIds.size} tamamladı",
                                style = MaterialTheme.typography.labelSmall,
                                color = RoyalBlue
                            )
                        }
                        IconButton(onClick = { onDeleteHomework(hw.id) }) {
                            Icon(Icons.Outlined.Delete, contentDescription = "Ödevi sil", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }

    if (showDialog) {
        val grade = students.firstOrNull()?.gradeLevel ?: 12
        val subjects = remember(grade) { Curriculum.subjectsForGrade(grade).map { it.name } }
        var selectedSubject by remember { mutableStateOf(subjects.firstOrNull().orEmpty()) }
        var title by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        var dueDate by remember {
            mutableStateOf(
                SimpleDateFormat("dd.MM.yyyy", Locale.forLanguageTag("tr-TR")).format(Date(System.currentTimeMillis() + 86400000L * 2))
            )
        }
        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text("Öğrencilere Ödev Ver (${students.size})") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        subjects.take(6).forEach { s ->
                            FilterChip(
                                selected = selectedSubject == s,
                                onClick = { selectedSubject = s },
                                label = { Text(s) }
                            )
                        }
                    }
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Ödev Başlığı") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Sayfa / Açıklama") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = dueDate, onValueChange = { dueDate = it }, label = { Text("Son Teslim (GG.AA.YYYY)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val first = students.firstOrNull()
                        onAssignHomework(
                            first?.classId.orEmpty(),
                            first?.className.orEmpty(),
                            selectedSubject,
                            title,
                            desc,
                            dueDate,
                            students
                        )
                        showDialog = false
                    },
                    enabled = title.isNotBlank() && dueDate.isNotBlank()
                ) { Text("Ödevi Gönder") }
            },
            dismissButton = { TextButton(onClick = { showDialog = false }) { Text("İptal") } }
        )
    }
}

@Composable
fun TeacherAttendanceSection(
    students: List<StudentSummary>,
    onSaveAttendance: (classId: String, className: String, date: String, statuses: Map<String, AttendanceStatus>, note: String) -> Unit
) {
    val today = remember { SimpleDateFormat("dd.MM.yyyy", Locale.forLanguageTag("tr-TR")).format(Date()) }
    var date by remember { mutableStateOf(today) }
    val selections = remember(students) {
        mutableStateMapOf<String, AttendanceStatus>().apply {
            students.forEach { put(it.studentId, AttendanceStatus.PRESENT) }
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = PureWhite),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Outlined.EventAvailable, contentDescription = null, tint = RoyalBlue)
                Text("Günlük Yoklama", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            OutlinedTextField(value = date, onValueChange = { date = it }, label = { Text("Tarih (GG.AA.YYYY)") }, singleLine = true, modifier = Modifier.fillMaxWidth())

            if (students.isEmpty()) {
                Text("Yoklama almak için sınıfa atanmış öğrenci bulunmuyor.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                students.forEach { stu ->
                    val current = selections[stu.studentId] ?: AttendanceStatus.PRESENT
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(stu.displayName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            AttendanceStatus.entries.forEach { st ->
                                val selected = current == st
                                FilterChip(
                                    selected = selected,
                                    onClick = { selections[stu.studentId] = st },
                                    label = { Text(st.label) }
                                )
                            }
                        }
                    }
                }
                Button(
                    onClick = {
                        val first = students.firstOrNull()
                        onSaveAttendance(
                            first?.classId.orEmpty(),
                            first?.className.orEmpty(),
                            date,
                            selections.toMap(),
                            ""
                        )
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = NavyDeep, contentColor = PureWhite),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text("Yoklamayı Kaydet ve Bildir")
                }
            }
        }
    }
}

@Composable
fun CourseAnnouncementsAndCalendarSection(
    announcements: List<AnnouncementItem>,
    scheduledExams: List<ScheduledExam>,
    students: List<StudentSummary>,
    teacherIds: List<String>,
    onPublishAnnouncement: (classId: String, className: String, title: String, body: String, targets: List<StudentSummary>, teachers: List<String>) -> Unit,
    onDeleteAnnouncement: (String) -> Unit,
    onScheduleExam: (classId: String, className: String, publisher: String, booklet: String, type: String, date: String, time: String, targets: List<StudentSummary>, teachers: List<String>) -> Unit,
    onDeleteScheduledExam: (String) -> Unit
) {
    var showAnnouncementDialog by remember { mutableStateOf(false) }
    var showExamDialog by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = { showAnnouncementDialog = true },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f).height(48.dp)
            ) {
                Icon(Icons.Outlined.Campaign, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("Duyuru")
            }
            Button(
                onClick = { showExamDialog = true },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue, contentColor = PureWhite),
                modifier = Modifier.weight(1f).height(48.dp)
            ) {
                Icon(Icons.Outlined.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("Deneme Planla")
            }
        }

        if (scheduledExams.isNotEmpty()) {
            Text("Planlı Denemeler", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            scheduledExams.forEach { ex ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = PureWhite,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${ex.publisher} • ${ex.bookletName}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text("${ex.examType} • ${ex.examDate} ${ex.examTime}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = { onDeleteScheduledExam(ex.id) }) {
                            Icon(Icons.Outlined.Delete, contentDescription = "Sil", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }

        if (announcements.isNotEmpty()) {
            Text("Duyurular", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            announcements.forEach { a ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = PureWhite,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(a.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(a.body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = { onDeleteAnnouncement(a.id) }) {
                            Icon(Icons.Outlined.Delete, contentDescription = "Sil", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }

    if (showAnnouncementDialog) {
        var title by remember { mutableStateOf("") }
        var body by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAnnouncementDialog = false },
            title = { Text("Yeni Duyuru Yayınla") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Başlık") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text("Duyuru Mesajı") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val first = students.firstOrNull()
                        onPublishAnnouncement(first?.classId.orEmpty(), first?.className.orEmpty(), title, body, students, teacherIds)
                        showAnnouncementDialog = false
                    },
                    enabled = title.isNotBlank() && body.isNotBlank()
                ) { Text("Yayınla") }
            },
            dismissButton = { TextButton(onClick = { showAnnouncementDialog = false }) { Text("İptal") } }
        )
    }

    if (showExamDialog) {
        var publisher by remember { mutableStateOf("") }
        var booklet by remember { mutableStateOf("") }
        var examType by remember { mutableStateOf("TYT") }
        var examDate by remember {
            mutableStateOf(
                SimpleDateFormat("dd.MM.yyyy", Locale.forLanguageTag("tr-TR")).format(Date(System.currentTimeMillis() + 86400000L * 3))
            )
        }
        var examTime by remember { mutableStateOf("10:00") }
        AlertDialog(
            onDismissRequest = { showExamDialog = false },
            title = { Text("Yaklaşan Deneme Planla") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = publisher, onValueChange = { publisher = it }, label = { Text("Yayın (örn. Özdebir)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = booklet, onValueChange = { booklet = it }, label = { Text("Deneme Adı (örn. TG-3)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = examType, onValueChange = { examType = it.uppercase() }, label = { Text("Tür (TYT/AYT/LGS)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = examDate, onValueChange = { examDate = it }, label = { Text("Tarih") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = examTime, onValueChange = { examTime = it }, label = { Text("Saat") }, singleLine = true, modifier = Modifier.weight(0.7f))
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val first = students.firstOrNull()
                        onScheduleExam(first?.classId.orEmpty(), first?.className.orEmpty(), publisher, booklet, examType, examDate, examTime, students, teacherIds)
                        showExamDialog = false
                    },
                    enabled = publisher.isNotBlank() && booklet.isNotBlank() && examDate.isNotBlank()
                ) { Text("Takvime Ekle") }
            },
            dismissButton = { TextButton(onClick = { showExamDialog = false }) { Text("İptal") } }
        )
    }
}
