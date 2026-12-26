package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.School
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.example.data.Curriculum
import com.example.model.AttendanceStatus
import com.example.model.StudentSummary
import com.example.ui.FikirdenUiState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.NotificationBellButton
import com.example.ui.theme.IceBlue
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SemanticColors

@Composable
fun TeacherScreen(
    state: FikirdenUiState,
    showAnalysisTab: Boolean,
    onSelectStudent: (String) -> Unit,
    onJoinCourseAsTeacher: (code: String, branch: String) -> Unit,
    onOpenNotifications: () -> Unit,
    onAssignHomework: (classId: String, className: String, subject: String, title: String, desc: String, dueDate: String, targets: List<StudentSummary>) -> Unit = { _, _, _, _, _, _, _ -> },
    onDeleteHomework: (String) -> Unit = {},
    onSaveAttendance: (classId: String, className: String, date: String, statuses: Map<String, AttendanceStatus>, note: String) -> Unit = { _, _, _, _, _ -> },
    onPublishAnnouncement: (classId: String, className: String, title: String, body: String, targets: List<StudentSummary>, teachers: List<String>) -> Unit = { _, _, _, _, _, _ -> },
    onDeleteAnnouncement: (String) -> Unit = {},
    onScheduleExam: (classId: String, className: String, publisher: String, booklet: String, type: String, date: String, time: String, targets: List<StudentSummary>, teachers: List<String>) -> Unit = { _, _, _, _, _, _, _, _, _ -> },
    onDeleteScheduledExam: (String) -> Unit = {},
    onCreateStudySession: (classId: String, className: String, subject: String, topic: String, date: String, time: String, capacity: Int, targets: List<StudentSummary>) -> Unit = { _, _, _, _, _, _, _, _ -> },
    onDeleteStudySession: (String) -> Unit = {}
) {
    val profile = state.profile
    var joinCode by remember { mutableStateOf("") }
    var branch by remember(profile?.branch) { mutableStateOf(profile?.branch.orEmpty()) }
    var subTab by remember { mutableIntStateOf(0) } // 0 = Öğrenciler, 1 = Ödevler, 2 = Yoklama, 3 = Duyuru
    val coursePaused = !state.globalConfig.coursePanelEnabled && !state.isDeveloperAdmin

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
                        text = if (showAnalysisTab) "Konu Analizi" else "Öğrencilerim",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (!profile?.courseName.isNullOrBlank()) {
                            profile?.courseName.orEmpty()
                        } else {
                            "Kursunuza bağlanarak sınıflarınızı yönetin"
                        },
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

        if (coursePaused) {
            item { CoursePausedNoticeCard() }
        }

        if (!showAnalysisTab) {
            if (profile?.courseId.isNullOrBlank()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = PureWhite),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                androidx.compose.material3.Icon(
                                    imageVector = Icons.Outlined.School,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "Kursa Öğretmen Koduyla Katıl",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Text(
                                text = "Kurs yöneticisinden aldığınız öğretmen katılım kodunu girin. Yönetici sizi sınıfa atadığında öğrenciler burada otomatik görünür.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            OutlinedTextField(
                                value = branch,
                                onValueChange = { branch = it },
                                label = { Text("Branş (örn. Matematik)") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = joinCode,
                                onValueChange = { joinCode = it.uppercase() },
                                label = { Text("Öğretmen Katılım Kodu") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("teacher_join_code_input")
                            )
                            Button(
                                onClick = {
                                    onJoinCourseAsTeacher(joinCode, branch)
                                    joinCode = ""
                                },
                                enabled = joinCode.trim().length >= 4,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = PureWhite
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("teacher_join_course_button")
                            ) {
                                Text("Kursa Katıl", fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            } else {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("Öğrenciler", "Ödev", "Yoklama", "Program", "Duyuru").forEachIndexed { idx, label ->
                            val selected = subTab == idx
                            Surface(
                                onClick = { subTab = idx },
                                shape = RoundedCornerShape(999.dp),
                                color = if (selected) NavyDeep else PureWhite,
                                border = BorderStroke(1.dp, if (selected) NavyDeep else MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) PureWhite else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 10.dp),
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                )
                            }
                        }
                    }
                }

                when (subTab) {
                    0 -> if (state.assignedStudents.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Outlined.Groups,
                                title = "Sınıf ataması bekleniyor",
                                description = "${profile?.courseName.orEmpty()} kursuna bağlısınız. Yöneticiniz sizi bir sınıfa atadığında anlık bildirim alacaksınız ve öğrenciler burada görünecek."
                            )
                        }
                    } else {
                        items(state.assignedStudents, key = { it.studentId }) { stu ->
                            val selected = stu.studentId == state.selectedTeacherStudent?.studentId
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSelectStudent(stu.studentId) },
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                                    else PureWhite
                                ),
                                border = BorderStroke(1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
                                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(stu.displayName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                                            Text(
                                                "${stu.className.ifBlank { "${stu.gradeLevel}. Sınıf" }} • Sınıf #${stu.classRank} • Kurs #${stu.courseRank}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = MaterialTheme.colorScheme.primaryContainer
                                        ) {
                                            Text(
                                                text = "${Curriculum.formatNet(stu.lastExamNet)} net",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = MaterialTheme.colorScheme.primary,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                            )
                                        }
                                    }
                                    if (stu.generalEvaluation.isNotBlank()) {
                                        Text(
                                            text = stu.generalEvaluation,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                    1 -> item {
                        TeacherHomeworkSection(
                            homeworks = state.homeworks,
                            students = state.assignedStudents,
                            homeworkEnabled = (state.globalConfig.homeworkEnabled && !coursePaused) || state.isDeveloperAdmin,
                            onAssignHomework = onAssignHomework,
                            onDeleteHomework = onDeleteHomework
                        )
                    }
                    2 -> item {
                        TeacherAttendanceSection(
                            students = state.assignedStudents,
                            onSaveAttendance = onSaveAttendance
                        )
                    }
                    3 -> item {
                        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            TimetableSection(entries = state.timetables, canEdit = false)
                            StudySessionsSection(
                                sessions = state.studySessions,
                                currentUserId = profile?.userId.orEmpty(),
                                canCreate = !coursePaused && state.globalConfig.studySessionsEnabled,
                                targets = state.assignedStudents,
                                onCreateSession = onCreateStudySession,
                                onDeleteSession = onDeleteStudySession
                            )
                        }
                    }
                    else -> item {
                        CourseAnnouncementsAndCalendarSection(
                            announcements = state.announcements,
                            scheduledExams = state.scheduledExams,
                            students = state.assignedStudents,
                            teacherIds = listOfNotNull(profile?.userId?.takeIf { it.isNotBlank() }),
                            onPublishAnnouncement = onPublishAnnouncement,
                            onDeleteAnnouncement = onDeleteAnnouncement,
                            onScheduleExam = onScheduleExam,
                            onDeleteScheduledExam = onDeleteScheduledExam
                        )
                    }
                }
            }
        } else {
            val selectedStudent = state.selectedTeacherStudent
            if (selectedStudent == null) {
                item {
                    EmptyStateCard(
                        icon = Icons.Outlined.Analytics,
                        title = "Öğrenci seçilmedi",
                        description = "Konu bazlı analiz için Öğrencilerim sekmesinden bir öğrenci seçin."
                    )
                }
            } else {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = selectedStudent.displayName,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Ortalama: ${Curriculum.formatNet(selectedStudent.averageNet)} net • Son: ${Curriculum.formatNet(selectedStudent.lastExamNet)} net",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                if (state.topicInsights.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Outlined.Analytics,
                            title = "Henüz konu analizi verisi yok",
                            description = "Öğrencinin deneme sonuçları işlendiğinde ders hakimiyeti burada görüntülenecektir."
                        )
                    }
                } else {
                    val advice = com.example.model.TopicAdviceEngine.buildSuggestion(state.topicInsights)
                    if (!advice.isNullOrBlank()) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = SemanticColors.warningContainer(),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Veri Tabanlı Öneri: $advice",
                                    modifier = Modifier.padding(14.dp),
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium,
                                    color = SemanticColors.onWarningContainer()
                                )
                            }
                        }
                    }
                    items(state.topicInsights) { insight ->
                        val barColor = when {
                            insight.masteryPercent >= 80 -> SemanticColors.successContent()
                            insight.masteryPercent >= 65 -> SemanticColors.warningContent()
                            else -> MaterialTheme.colorScheme.error
                        }
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = PureWhite),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(insight.subject, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                        Text(insight.topic, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                                    }
                                    Text(
                                        text = "%${insight.masteryPercent}",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = barColor,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { (insight.masteryPercent / 100f).coerceIn(0f, 1f) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(4.dp)),
                                    color = barColor,
                                    trackColor = MaterialTheme.colorScheme.primaryContainer
                                )
                                Text(
                                    text = "${insight.dominantErrorType} • ${insight.errorCount} yanlış/boş",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}
