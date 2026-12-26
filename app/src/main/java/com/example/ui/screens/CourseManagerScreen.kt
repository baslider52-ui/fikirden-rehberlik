package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Class
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Domain
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.Curriculum
import com.example.ui.FikirdenUiState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.MetricStatCard
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import com.example.model.StudentSummary
import com.example.ui.components.NotificationBellButton
import com.example.ui.theme.IceBlue
import com.example.ui.theme.PureWhite
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CourseManagerScreen(
    state: FikirdenUiState,
    tabIndex: Int, // 0 = Genel, 1 = Sınıflar, 2 = Toplu Deneme
    onCreateCourse: (name: String) -> Unit,
    onCreateClass: (name: String, gradeLevel: Int) -> Unit,
    onRegenerateJoinCode: (classId: String) -> Unit,
    onRegenerateTeacherCode: () -> Unit,
    onToggleTeacher: (classId: String, teacherId: String) -> Unit,
    onRemoveStudent: (classId: String, studentId: String) -> Unit,
    onUploadBulkExam: (classId: String, publisher: String, booklet: String, date: String, type: String, nets: Map<String, Double>) -> Unit,
    onOpenNotifications: () -> Unit,
    onPublishAnnouncement: (classId: String, className: String, title: String, body: String, targets: List<StudentSummary>, teachers: List<String>) -> Unit = { _, _, _, _, _, _ -> },
    onDeleteAnnouncement: (String) -> Unit = {},
    onScheduleExam: (classId: String, className: String, publisher: String, booklet: String, type: String, date: String, time: String, targets: List<StudentSummary>, teachers: List<String>) -> Unit = { _, _, _, _, _, _, _, _, _ -> },
    onDeleteScheduledExam: (String) -> Unit = {},
    onAddBranch: (String) -> Unit = {},
    onAssignCounselor: (classId: String, counselorId: String, counselorName: String) -> Unit = { _, _, _ -> },
    onVerifyAppointment: (itemId: String, verified: Boolean) -> Unit = { _, _ -> },
    onAddTimetableEntry: (classId: String, className: String, teacherId: String, teacherName: String, subject: String, room: String, day: String, start: String, end: String, studentIds: List<String>) -> Unit = { _, _, _, _, _, _, _, _, _, _ -> },
    onDeleteTimetableEntry: (String) -> Unit = {},
    onCreateStudySession: (classId: String, className: String, subject: String, topic: String, date: String, time: String, capacity: Int, targets: List<StudentSummary>) -> Unit = { _, _, _, _, _, _, _, _ -> },
    onDeleteStudySession: (String) -> Unit = {}
) {
    val clipboard = LocalClipboardManager.current
    var showCreateCourseDialog by remember { mutableStateOf(false) }
    var showCreateClassDialog by remember { mutableStateOf(false) }
    var showAddBranchDialog by remember { mutableStateOf(false) }
    val coursePaused = !state.globalConfig.coursePanelEnabled && !state.isDeveloperAdmin

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(IceBlue),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (coursePaused) {
            item { CoursePausedNoticeCard() }
        }
        when (tabIndex) {
            0 -> {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = state.managedCourse?.name ?: "Kurs Yönetimi",
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${state.courseTeachers.size} öğretmen • ${state.assignedStudents.size} öğrenci",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        NotificationBellButton(
                            unreadCount = state.unreadNotificationCount,
                            onClick = onOpenNotifications
                        )
                    }
                }

                if (state.managedCourse == null) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Outlined.Domain,
                            title = "Henüz kurs oluşturulmadı",
                            description = "Sınıf, öğretmen ve sıralama yönetimi için kurumunuzu oluşturun.",
                            action = {
                                Button(
                                    onClick = { showCreateCourseDialog = true },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = PureWhite),
                                    modifier = Modifier.testTag("create_course_button")
                                ) {
                                    Text("Kurs Oluştur")
                                }
                            }
                        )
                    }
                } else {
                    val activeCourse = state.managedCourse
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            MetricStatCard(
                                title = "Sınıflar",
                                value = "${state.courseClasses.size}",
                                subtitle = "Aktif sınıf",
                                icon = Icons.Outlined.Class,
                                modifier = Modifier.weight(1f)
                            )
                            MetricStatCard(
                                title = "Öğrenciler",
                                value = "${state.assignedStudents.size}",
                                subtitle = "Kayıtlı öğrenci",
                                icon = Icons.Outlined.EmojiEvents,
                                accentColor = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    // Teacher Join Code Card
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)),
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
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(Icons.Outlined.PersonAdd, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                        Column {
                                            Text(
                                                text = "Öğretmen Katılım Kodu",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = "Öğretmenler bu kodla kursunuza katılır.",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    IconButton(onClick = onRegenerateTeacherCode) {
                                        Icon(Icons.Outlined.Refresh, contentDescription = "Öğretmen kodunu yenile", tint = MaterialTheme.colorScheme.primary)
                                    }
                                }
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = PureWhite,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 4.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = activeCourse.joinCode,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        IconButton(onClick = { clipboard.setText(AnnotatedString(activeCourse.joinCode)) }) {
                                            Icon(Icons.Outlined.ContentCopy, contentDescription = "Kodu kopyala", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(19.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Branch Management
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = PureWhite),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text("Şubeler", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    TextButton(onClick = { showAddBranchDialog = true }) { Text("+ Şube Ekle") }
                                }
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    (activeCourse.branches.ifEmpty { listOf("Merkez") }).forEach { br ->
                                        Surface(shape = RoundedCornerShape(999.dp), color = MaterialTheme.colorScheme.secondaryContainer) {
                                            Text(br, modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp), style = MaterialTheme.typography.labelMedium)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Eyotek Announcements & Exam Calendar
                    item {
                        CourseAnnouncementsAndCalendarSection(
                            announcements = state.announcements,
                            scheduledExams = state.scheduledExams,
                            students = state.assignedStudents,
                            teacherIds = state.teachers.map { it.id },
                            onPublishAnnouncement = onPublishAnnouncement,
                            onDeleteAnnouncement = onDeleteAnnouncement,
                            onScheduleExam = onScheduleExam,
                            onDeleteScheduledExam = onDeleteScheduledExam
                        )
                    }

                    // Weekly Timetable & Etüt Management
                    item {
                        TimetableSection(
                            entries = state.timetables,
                            canEdit = !coursePaused && state.globalConfig.timetableEnabled,
                            classes = state.courseClasses,
                            teachers = state.teachers,
                            onAddEntry = onAddTimetableEntry,
                            onDeleteEntry = onDeleteTimetableEntry
                        )
                    }

                    // Counselor Performance Metrics (NO private notes!)
                    item {
                        CounselorPerformanceSection(
                            appointments = state.appointments,
                            onVerify = onVerifyAppointment
                        )
                    }

                    // Complete Course-Wide Student Leaderboard
                    if (state.rankings.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Outlined.Groups,
                                title = "Henüz sıralanacak öğrenci yok",
                                description = "Öğrenciler sınıflara katıldığında tüm öğrencilerin net sıralaması burada listelenir."
                            )
                        }
                    } else {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Tüm Öğrenciler Sıralaması",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${state.rankings.size} öğrenci",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        items(state.rankings, key = { it.studentId }) { ranked ->
                            val isTop3 = ranked.courseRank in 1..3
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isTop3) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f) else PureWhite
                                ),
                                border = BorderStroke(
                                    1.dp,
                                    if (isTop3) MaterialTheme.colorScheme.primary.copy(alpha = 0.28f) else MaterialTheme.colorScheme.outlineVariant
                                ),
                                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Surface(
                                        modifier = Modifier.size(34.dp).clip(CircleShape),
                                        color = if (isTop3) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                                    ) {
                                        androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = "${ranked.courseRank}",
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isTop3) PureWhite else MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(ranked.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                                        Text(
                                            text = "${ranked.className} • Sınıf #${ranked.classRank}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = "${Curriculum.formatNet(ranked.averageNet)} ort",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "Son: ${Curriculum.formatNet(ranked.lastNet)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            1 -> {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Sınıflar ve Kodlar",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (state.managedCourse != null) {
                            Button(
                                onClick = { showCreateClassDialog = true },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary),
                                modifier = Modifier.testTag("create_class_button")
                            ) {
                                Icon(Icons.Outlined.Add, contentDescription = null)
                                Spacer(Modifier.width(4.dp))
                                Text("Sınıf")
                            }
                        }
                    }
                }

                if (state.managedCourse == null) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Outlined.Domain,
                            title = "Önce kurs oluşturun",
                            description = "Sınıf ve katılım kodu yönetebilmek için önce bir kurs tanımlayın.",
                            action = {
                                Button(
                                    onClick = { showCreateCourseDialog = true },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary)
                                ) {
                                    Text("Kurs Oluştur")
                                }
                            }
                        )
                    }
                } else if (state.courseClasses.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Outlined.Class,
                            title = "Henüz sınıf eklenmedi",
                            description = "İlk sınıfınızı oluşturarak öğrencilerin katılabileceği benzersiz bir katılım kodu üretin.",
                            action = {
                                Button(
                                    onClick = { showCreateClassDialog = true },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary)
                                ) {
                                    Text("İlk Sınıfı Oluştur")
                                }
                            }
                        )
                    }
                } else {
                    items(state.courseClasses, key = { it.id }) { cls ->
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
                                        Text(cls.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                                        Text("${cls.gradeLevel}. Sınıf • ${cls.studentCount} öğrenci", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                                        Row(
                                            modifier = Modifier.padding(start = 10.dp, end = 2.dp, top = 2.dp, bottom = 2.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(Icons.Outlined.Key, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(cls.joinCode, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
                                            IconButton(onClick = { onRegenerateJoinCode(cls.id) }) {
                                                Icon(Icons.Outlined.Refresh, contentDescription = "Yeni kod üret", modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
                                            }
                                        }
                                    }
                                }

                                Text("Atanan Öğretmenler", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                                if (state.teachers.isEmpty()) {
                                    Text(
                                        text = "Henüz kursa öğretmen katılmadı. Genel sekmesindeki öğretmen kodunu (${state.managedCourse?.joinCode.orEmpty()}) öğretmenlerinizle paylaşın.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                } else {
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        state.teachers.forEach { t ->
                                            val assigned = t.id in cls.teacherIds
                                            FilterChip(
                                                selected = assigned,
                                                onClick = { onToggleTeacher(cls.id, t.id) },
                                                label = { Text("${t.name} (${t.branch})") }
                                            )
                                        }
                                    }
                                }

                                Text("Sınıf Rehber Öğretmeni", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                                val counselorOptions = state.teachers.filter { it.branch.contains("rehber", ignoreCase = true) }.ifEmpty { state.teachers }
                                if (counselorOptions.isEmpty()) {
                                    Text("Rehber öğretmen atamak için öğretmenin kursa katılması gerekir.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                } else {
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        counselorOptions.forEach { c ->
                                            val isSelected = cls.counselorId == c.id
                                            FilterChip(
                                                selected = isSelected,
                                                onClick = { onAssignCounselor(cls.id, if (isSelected) "" else c.id, if (isSelected) "" else c.name) },
                                                label = { Text(c.name) }
                                            )
                                        }
                                    }
                                }

                                Text("Kayıtlı Öğrenciler", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                if (cls.studentIds.isEmpty()) {
                                    Text(
                                        text = "Öğrenciler yukarıdaki katılım kodu (${cls.joinCode}) ile bu sınıfa katılabilir.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                } else {
                                    cls.studentIds.forEach { stuId ->
                                        val stuName = state.assignedStudents.firstOrNull { it.studentId == stuId }?.displayName ?: stuId
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text("• $stuName", style = MaterialTheme.typography.bodySmall)
                                            IconButton(onClick = { onRemoveStudent(cls.id, stuId) }) {
                                                Icon(
                                                    Icons.Outlined.Delete,
                                                    contentDescription = "Öğrenciyi çıkar",
                                                    tint = MaterialTheme.colorScheme.error,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            2 -> {
                item {
                    Text(
                        text = "Toplu Deneme Sonucu Yükle",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                if (state.courseClasses.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Outlined.UploadFile,
                            title = "Önce sınıf oluşturun",
                            description = "Toplu deneme sonuçları yüklemek için aktif en az bir sınıfınız olmalıdır."
                        )
                    }
                } else {
                    item {
                        var selectedClassId by remember(state.courseClasses) {
                            mutableStateOf(state.courseClasses.firstOrNull()?.id.orEmpty())
                        }
                        var publisher by remember { mutableStateOf("") }
                        var booklet by remember { mutableStateOf("") }
                        var examDate by remember {
                            mutableStateOf(SimpleDateFormat("dd.MM.yyyy", Locale.forLanguageTag("tr-TR")).format(Date()))
                        }
                        val netInputs = remember { mutableStateMapOf<String, String>() }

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
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    state.courseClasses.forEach { cls ->
                                        FilterChip(
                                            selected = selectedClassId == cls.id,
                                            onClick = { selectedClassId = cls.id },
                                            label = { Text(cls.name) }
                                        )
                                    }
                                }
                                OutlinedTextField(
                                    value = publisher,
                                    onValueChange = { publisher = it },
                                    label = { Text("Yayın") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = booklet,
                                    onValueChange = { booklet = it },
                                    label = { Text("Kitapçık Adı") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )

                                val targetClass = state.courseClasses.firstOrNull { it.id == selectedClassId }
                                if (targetClass != null && targetClass.studentIds.isEmpty()) {
                                    Text(
                                        text = "Bu sınıfta henüz kayıtlı öğrenci bulunmuyor.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                } else {
                                    targetClass?.studentIds?.forEach { stuId ->
                                        val stuName = state.assignedStudents.firstOrNull { it.studentId == stuId }?.displayName ?: stuId
                                        OutlinedTextField(
                                            value = netInputs[stuId].orEmpty(),
                                            onValueChange = { netInputs[stuId] = it },
                                            label = { Text("$stuName Toplam Net") },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                            singleLine = true,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                }

                                val activeStudentIds = targetClass?.studentIds?.toSet().orEmpty()
                                val parsedNets = netInputs.mapNotNull { (k, v) ->
                                    if (k !in activeStudentIds) null
                                    else v.trim().replace(',', '.').toDoubleOrNull()?.let { k to it }
                                }.toMap()
                                if (targetClass != null && targetClass.studentIds.isNotEmpty() && parsedNets.isEmpty()) {
                                    Text(
                                        text = "Kaydetmek için en az bir öğrencinin net sonucunu girin.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                Button(
                                    onClick = {
                                        if (selectedClassId.isNotBlank() && publisher.isNotBlank() && booklet.isNotBlank() && parsedNets.isNotEmpty()) {
                                            onUploadBulkExam(selectedClassId, publisher, booklet, examDate, "Kurumsal", parsedNets)
                                            netInputs.clear()
                                            publisher = ""
                                            booklet = ""
                                        }
                                    },
                                    enabled = publisher.isNotBlank() && booklet.isNotBlank() && parsedNets.isNotEmpty(),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                        .testTag("upload_bulk_exam_button")
                                ) {
                                    Icon(Icons.Outlined.UploadFile, contentDescription = null)
                                    Spacer(Modifier.width(8.dp))
                                    Text("Sonuçları Yükle")
                                }
                            }
                        }
                    }
                }

                if (state.bulkExams.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Outlined.UploadFile,
                            title = "Henüz toplu deneme yüklenmedi",
                            description = "Sınıflarınız için yüklediğiniz kurumsal deneme kayıtları burada listelenecektir."
                        )
                    }
                } else {
                    item { Text("Yüklenen Toplu Denemeler", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface) }
                    items(state.bulkExams, key = { it.id }) { be ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("${be.publisher} · ${be.bookletName}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                                Text("${be.examType} • ${be.examDate} • ${be.resultsCount} öğrenci", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }

    if (showCreateCourseDialog) {
        var name by remember { mutableStateOf("") }
        var nameError by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { showCreateCourseDialog = false },
            title = { Text("Yeni Kurs Oluştur") },
            text = {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        if (nameError != null) nameError = null
                    },
                    label = { Text("Kurs / Kurum Adı") },
                    isError = nameError != null,
                    supportingText = nameError?.let { msg -> { Text(msg) } },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    if (name.isBlank()) {
                        nameError = "Kurs adı boş olamaz."
                    } else {
                        onCreateCourse(name.trim())
                        showCreateCourseDialog = false
                    }
                }) { Text("Oluştur") }
            },
            dismissButton = { TextButton(onClick = { showCreateCourseDialog = false }) { Text("İptal") } }
        )
    }

    if (showCreateClassDialog) {
        var name by remember { mutableStateOf("") }
        var grade by remember { mutableIntStateOf(12) }
        var nameError by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { showCreateClassDialog = false },
            title = { Text("Yeni Sınıf Oluştur") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = {
                            name = it
                            if (nameError != null) nameError = null
                        },
                        label = { Text("Sınıf Adı") },
                        isError = nameError != null,
                        supportingText = nameError?.let { msg -> { Text(msg) } },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("Sınıf Seviyesi", style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(5, 6, 7, 8, 9, 10, 11, 12).forEach { g ->
                            FilterChip(selected = grade == g, onClick = { grade = g }, label = { Text("$g") })
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (name.isBlank()) {
                        nameError = "Sınıf adı boş olamaz."
                    } else {
                        onCreateClass(name.trim(), grade)
                        showCreateClassDialog = false
                    }
                }) { Text("Oluştur") }
            },
            dismissButton = { TextButton(onClick = { showCreateClassDialog = false }) { Text("İptal") } }
        )
    }

    if (showAddBranchDialog) {
        var branchName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddBranchDialog = false },
            title = { Text("Yeni Şube Ekle") },
            text = {
                OutlinedTextField(
                    value = branchName,
                    onValueChange = { branchName = it },
                    label = { Text("Şube Adı (örn. Kadıköy Şube)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    if (branchName.isNotBlank()) {
                        onAddBranch(branchName.trim())
                        showAddBranchDialog = false
                    }
                }) { Text("Ekle") }
            },
            dismissButton = { TextButton(onClick = { showAddBranchDialog = false }) { Text("İptal") } }
        )
    }
}
