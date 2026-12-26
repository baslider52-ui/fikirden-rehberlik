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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Assignment
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import com.example.model.HomeworkItem
import com.example.ui.FikirdenUiState
import com.example.ui.components.NotificationBellButton
import com.example.ui.theme.IceBlue
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.SemanticColors
import com.example.ui.theme.TealAccent

@Composable
fun StudentSubjectsScreen(
    state: FikirdenUiState,
    initialSubTab: Int = 0, // 0 = Dersler, 1 = Ödevler, 2 = Yoklama & Duyuru
    onToggleHomework: (HomeworkItem) -> Unit,
    onOpenAiCoach: () -> Unit,
    onOpenResources: () -> Unit,
    onOpenNotifications: () -> Unit,
    onRequestAppointment: (counselorId: String, counselorName: String, date: String, timeSlot: String, topic: String, description: String) -> Unit = { _, _, _, _, _, _ -> },
    onCancelAppointment: (com.example.model.AppointmentItem) -> Unit = {},
    onToggleStudySessionEnroll: (com.example.model.StudySessionItem) -> Unit = {}
) {
    val grade = state.activeGradeLevel
    val subjects = remember(grade) { Curriculum.subjectsForGrade(grade).map { it.name } }
    var activeSubTab by remember(initialSubTab) { mutableIntStateOf(initialSubTab) }
    var selectedSubject by remember { mutableStateOf<String?>(null) }

    if (selectedSubject != null) {
        val subj = selectedSubject!!
        BackHandler { selectedSubject = null }
        SubjectDetailView(
            subject = subj,
            state = state,
            onBack = { selectedSubject = null },
            onToggleHomework = onToggleHomework,
            onOpenAiCoach = onOpenAiCoach,
            onOpenResources = onOpenResources
        )
        return
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(IceBlue)
            .testTag("student_subjects_screen"),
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
                        text = "Konular & Kurs",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "$grade. Sınıf • ${state.activeStage.examLabel} müfredatı",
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

        // Sleek Pill Tab Switcher
        item {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(androidx.compose.foundation.rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("Dersler", "Ödevler (${state.homeworks.size})", "Yoklama & Duyuru", "Program & Rehber").forEachIndexed { idx, label ->
                    val selected = activeSubTab == idx
                    Surface(
                        onClick = { activeSubTab = idx },
                        shape = RoundedCornerShape(999.dp),
                        color = if (selected) NavyDeep else PureWhite,
                        border = BorderStroke(1.dp, if (selected) NavyDeep else MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) PureWhite else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        )
                    }
                }
            }
        }

        when (activeSubTab) {
            0 -> {
                items(subjects, key = { it }) { subject ->
                    val booksForSubject = state.books.filter { it.subject.equals(subject, ignoreCase = true) }
                    val completedTests = booksForSubject.sumOf { it.completedTests }
                    val totalTests = booksForSubject.sumOf { it.totalTests }
                    val progress = if (totalTests <= 0) 0f else (completedTests.toFloat() / totalTests).coerceIn(0f, 1f)
                    val wrongCount = state.privateQuestions.count { it.subject.equals(subject, ignoreCase = true) }
                    val avgNet = state.exams.flatMap { it.subjectResults }
                        .filter { it.subject.equals(subject, ignoreCase = true) }
                        .map { it.net }
                        .takeIf { it.isNotEmpty() }
                        ?.average()

                    Card(
                        onClick = { selectedSubject = subject },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = PureWhite),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(MaterialTheme.colorScheme.primaryContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Outlined.MenuBook,
                                        contentDescription = null,
                                        tint = RoyalBlue,
                                        modifier = Modifier.size(21.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(subject, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Text(
                                        text = buildString {
                                            append(if (totalTests > 0) "$completedTests / $totalTests test" else "Henüz kaynak eklenmedi")
                                            if (avgNet != null) append(" • Ort. ${Curriculum.formatNet(avgNet)} net")
                                            if (wrongCount > 0) append(" • $wrongCount yanlış")
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = "%${(progress * 100).toInt()}",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = if (progress >= 0.6f) SemanticColors.successContent() else NavyDeep
                                )
                                Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            LinearProgressIndicator(
                                progress = { progress },
                                color = if (progress >= 0.6f) SemanticColors.successContent() else RoyalBlue,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(999.dp))
                            )
                        }
                    }
                }
            }

            1 -> {
                if (state.homeworks.isEmpty()) {
                    item {
                        CleanInfoCard(
                            icon = Icons.AutoMirrored.Outlined.Assignment,
                            title = "Henüz ödev yok",
                            body = "Kurs öğretmeniniz ödev verdiğinde burada listelenecek ve anlık bildirim alacaksınız."
                        )
                    }
                } else {
                    val myUid = state.profile?.userId.orEmpty()
                    items(state.homeworks, key = { it.id }) { hw ->
                        val isDone = myUid in hw.completedStudentIds
                        Card(
                            onClick = { onToggleHomework(hw) },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = PureWhite),
                            border = BorderStroke(
                                1.dp,
                                if (isDone) SemanticColors.successContent().copy(alpha = 0.4f) else MaterialTheme.colorScheme.outlineVariant
                            ),
                            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = if (isDone) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                                    contentDescription = if (isDone) "Tamamlandı" else "Tamamla",
                                    tint = if (isDone) SemanticColors.successContent() else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(24.dp)
                                )
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = "${hw.subject} • ${hw.title}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    if (hw.description.isNotBlank()) {
                                        Text(hw.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = if (isDone) SemanticColors.successContainer() else SemanticColors.warningContainer()
                                        ) {
                                            Text(
                                                text = if (isDone) "Tamamlandı" else "Son: ${hw.dueDate}",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isDone) SemanticColors.onSuccessContainer() else SemanticColors.onWarningContainer(),
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                        if (hw.teacherName.isNotBlank()) {
                                            Text(hw.teacherName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            2 -> {
                // Attendance Summary
                item {
                    val present = state.attendanceRecords.count { it.parsedStatus == AttendanceStatus.PRESENT }
                    val absent = state.attendanceRecords.count { it.parsedStatus == AttendanceStatus.ABSENT }
                    val late = state.attendanceRecords.count { it.parsedStatus == AttendanceStatus.LATE }
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = PureWhite),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Outlined.EventAvailable, contentDescription = null, tint = TealAccent)
                                Text("Yoklama Özeti", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                SmallCountChip("Var", "$present", SemanticColors.successContainer(), SemanticColors.onSuccessContainer(), Modifier.weight(1f))
                                SmallCountChip("Yok", "$absent", MaterialTheme.colorScheme.errorContainer, MaterialTheme.colorScheme.onErrorContainer, Modifier.weight(1f))
                                SmallCountChip("Geç", "$late", SemanticColors.warningContainer(), SemanticColors.onWarningContainer(), Modifier.weight(1f))
                            }
                        }
                    }
                }

                // Announcements
                item {
                    Text("Kurs Duyuruları", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                if (state.announcements.isEmpty()) {
                    item {
                        CleanInfoCard(
                            icon = Icons.Outlined.Campaign,
                            title = "Henüz duyuru yok",
                            body = "Kurs yönetiminiz veya öğretmenleriniz duyuru paylaştığında burada görünür."
                        )
                    }
                } else {
                    items(state.announcements, key = { it.id }) { a ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = PureWhite),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(a.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(a.body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    text = listOfNotNull(a.authorName.takeIf { it.isNotBlank() }, a.className.takeIf { it.isNotBlank() }).joinToString(" • "),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = RoyalBlue
                                )
                            }
                        }
                    }
                }
            }

            else -> {
                item {
                    StudentCounselorBookingCard(
                        state = state,
                        onRequestAppointment = onRequestAppointment,
                        onCancelAppointment = onCancelAppointment
                    )
                }
                item {
                    TimetableSection(
                        entries = state.timetables,
                        canEdit = false
                    )
                }
                item {
                    StudySessionsSection(
                        sessions = state.studySessions,
                        currentUserId = state.profile?.userId.orEmpty(),
                        canCreate = false,
                        onToggleEnroll = onToggleStudySessionEnroll
                    )
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun SubjectDetailView(
    subject: String,
    state: FikirdenUiState,
    onBack: () -> Unit,
    onToggleHomework: (HomeworkItem) -> Unit,
    onOpenAiCoach: () -> Unit,
    onOpenResources: () -> Unit
) {
    val wrongQuestions = state.privateQuestions.filter { it.subject.equals(subject, ignoreCase = true) }
    val subjectHomeworks = state.homeworks.filter { it.subject.equals(subject, ignoreCase = true) }
    val subjectResults = state.exams.flatMap { it.subjectResults }.filter { it.subject.equals(subject, ignoreCase = true) }
    val avgNet = subjectResults.takeIf { it.isNotEmpty() }?.map { it.net }?.average()
    val myUid = state.profile?.userId.orEmpty()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(IceBlue),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Geri")
                }
                Column {
                    Text(subject, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text(
                        text = if (avgNet != null) "Deneme ortalaması: ${Curriculum.formatNet(avgNet)} net" else "Konu özeti ve analizler",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = onOpenAiCoach,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = NavyDeep, contentColor = PureWhite),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("AI Koç")
                }
                Button(
                    onClick = onOpenResources,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue, contentColor = PureWhite),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Icon(Icons.AutoMirrored.Outlined.MenuBook, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Kaynaklar")
                }
            }
        }

        if (subjectHomeworks.isNotEmpty()) {
            item { Text("Bu Dersten Ödevler", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
            items(subjectHomeworks, key = { it.id }) { hw ->
                val done = myUid in hw.completedStudentIds
                Card(
                    onClick = { onToggleHomework(hw) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = PureWhite),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(if (done) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked, contentDescription = null, tint = if (done) SemanticColors.successContent() else MaterialTheme.colorScheme.onSurfaceVariant)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(hw.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text("Son teslim: ${hw.dueDate}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }

        item { Text("Yanlış Yapılan Sorular (${wrongQuestions.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
        if (wrongQuestions.isEmpty()) {
            item {
                CleanInfoCard(
                    icon = Icons.Outlined.WarningAmber,
                    title = "Kayıtlı yanlış soru yok",
                    body = "AI Koç ile bu dersten çözdüğün soruları analiz ettiğinde yanlış nedenlerin burada listelenir."
                )
            }
        } else {
            items(wrongQuestions, key = { it.id }) { q ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = PureWhite),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(q.topic.ifBlank { subject }, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text("Hata türü: ${q.errorType.ifBlank { "Belirlenmedi" }}", style = MaterialTheme.typography.labelSmall, color = SemanticColors.warningContent())
                        Text(q.solutionSummary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun SmallCountChip(
    label: String,
    value: String,
    bg: androidx.compose.ui.graphics.Color,
    fg: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Surface(modifier = modifier, shape = RoundedCornerShape(12.dp), color = bg) {
        Column(modifier = Modifier.padding(vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = fg)
            Text(label, style = MaterialTheme.typography.labelSmall, color = fg)
        }
    }
}

@Composable
private fun CleanInfoCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    body: String
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = PureWhite),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier.padding(20.dp).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = RoyalBlue)
            }
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Text(body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
