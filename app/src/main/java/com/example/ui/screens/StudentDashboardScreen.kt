package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.outlined.Assignment
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.ExamReminderScheduler
import com.example.data.Curriculum
import com.example.ui.FikirdenUiState
import com.example.ui.components.NotificationBellButton
import com.example.ui.theme.IceBlue
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.NavyMid
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.SemanticColors
import com.example.ui.theme.TealAccent
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun StudentDashboardScreen(
    state: FikirdenUiState,
    onOpenAiCoach: () -> Unit,
    onOpenSubjects: () -> Unit,
    onOpenCourseHub: () -> Unit,
    onOpenResources: () -> Unit,
    onOpenStats: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenNotifications: () -> Unit
) {
    val profile = state.profile
    val firstName = profile?.displayName?.trim()?.substringBefore(" ").orEmpty().ifBlank { "Öğrenci" }
    val todayText = remember {
        SimpleDateFormat("d MMMM EEEE", Locale.forLanguageTag("tr-TR")).format(Date())
    }

    val totalSolved = remember(state.books) { state.books.sumOf { it.solvedQuestions } }
    val totalBookQuestions = remember(state.books) { state.books.sumOf { it.totalQuestions } }
    val avgNet = remember(state.exams) {
        if (state.exams.isEmpty()) 0.0 else state.exams.map { it.totalNet }.average()
    }
    val successRate = remember(state.exams) {
        if (state.exams.isEmpty()) 0 else {
            val correct = state.exams.sumOf { it.totalCorrect }
            val wrong = state.exams.sumOf { it.totalWrong }
            val blank = state.exams.sumOf { it.totalBlank }
            val total = correct + wrong + blank
            if (total == 0) 0 else ((correct * 100f) / total).toInt().coerceIn(0, 100)
        }
    }

    val strongSubject = remember(state.exams) {
        state.exams.flatMap { it.subjectResults }
            .groupBy { it.subject }
            .mapValues { (_, list) -> list.map { it.net }.average() }
            .maxByOrNull { it.value }
            ?.key ?: "—"
    }

    val weakSubject = remember(state.exams, state.privateQuestions) {
        val fromQuestions = state.privateQuestions
            .groupingBy { it.subject }
            .eachCount()
            .maxByOrNull { it.value }
            ?.key
        fromQuestions ?: state.exams.flatMap { it.subjectResults }
            .groupBy { it.subject }
            .mapValues { (_, list) -> list.map { it.net }.average() }
            .minByOrNull { it.value }
            ?.key ?: "—"
    }

    val pendingHomeworkCount = remember(state.homeworks, profile?.userId) {
        val uid = profile?.userId.orEmpty()
        state.homeworks.count { uid !in it.completedStudentIds }
    }
    val completedHomeworkCount = remember(state.homeworks, profile?.userId) {
        val uid = profile?.userId.orEmpty()
        state.homeworks.count { uid in it.completedStudentIds }
    }
    val totalDailyGoal = (state.homeworks.size + 2).coerceAtLeast(3)
    val completedDailyCount = (completedHomeworkCount + state.privateQuestions.take(2).size).coerceAtMost(totalDailyGoal)
    val dailyFraction = (completedDailyCount.toFloat() / totalDailyGoal.toFloat()).coerceIn(0f, 1f)

    val latestAnalysis = state.privateQuestions.firstOrNull()
    val upcomingExam = remember(state.scheduledExams) {
        state.scheduledExams.firstOrNull { (ExamReminderScheduler.daysUntilExam(it.examDate, it.examTime) ?: -1) >= 0 }
    }
    val myRank = remember(state.rankings, profile?.userId) {
        state.rankings.firstOrNull { it.studentId == profile?.userId }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(IceBlue)
            .testTag("student_dashboard_screen"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Greeting Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(NavyDeep)
                            .clickable { onOpenProfile() },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = firstName.take(1).uppercase(),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = PureWhite
                        )
                    }
                    Column {
                        Text(
                            text = "Merhaba, $firstName",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = todayText.replaceFirstChar { it.uppercase() },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                NotificationBellButton(
                    unreadCount = state.unreadNotificationCount,
                    onClick = onOpenNotifications
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Bugün gelişimin için yeni bir fırsat!",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Upcoming Exam Countdown (if scheduled)
        if (upcomingExam != null) {
            item {
                val daysLeft = ExamReminderScheduler.daysUntilExam(upcomingExam.examDate, upcomingExam.examTime) ?: 0L
                val badge = when (daysLeft) {
                    0L -> "Bugün"
                    1L -> "Yarın"
                    else -> "$daysLeft gün kaldı"
                }
                Surface(
                    onClick = onOpenStats,
                    shape = RoundedCornerShape(16.dp),
                    color = SemanticColors.warningContainer(),
                    border = BorderStroke(1.dp, SemanticColors.warningContent().copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(PureWhite),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Outlined.CalendarMonth,
                                contentDescription = null,
                                tint = SemanticColors.warningContent()
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Yaklaşan Deneme: ${upcomingExam.publisher} ${upcomingExam.bookletName}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = SemanticColors.onWarningContainer(),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${upcomingExam.examType} • ${upcomingExam.examDate} ${upcomingExam.examTime}",
                                style = MaterialTheme.typography.bodySmall,
                                color = SemanticColors.onWarningContainer().copy(alpha = 0.85f)
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = SemanticColors.warningContent()
                        ) {
                            Text(
                                text = badge,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = PureWhite,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }
        }

        // 2. Daily Progress Card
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
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Günlük Gelişim",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "$completedDailyCount / $totalDailyGoal çalışma tamamlandı",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.tertiaryContainer
                        ) {
                            Text(
                                text = "%${(dailyFraction * 100).toInt()}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }

                    LinearProgressIndicator(
                        progress = { dailyFraction },
                        color = TealAccent,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(999.dp))
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Hedefe kalan: ${(totalDailyGoal - completedDailyCount).coerceAtLeast(0)} görev",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (pendingHomeworkCount > 0) {
                            Text(
                                text = "$pendingHomeworkCount bekleyen ödev",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = SemanticColors.warningContent()
                            )
                        }
                    }
                }
            }
        }

        // 3. AI Guide Hero Card
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("dashboard_ai_card"),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(listOf(NavyDeep, NavyMid))
                        )
                        .padding(18.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(TealAccent.copy(alpha = 0.22f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Outlined.AutoAwesome,
                                    contentDescription = null,
                                    tint = TealAccent,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                            Text(
                                text = "Yapay Zekâ Rehberin",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = PureWhite
                            )
                        }

                        if (!state.globalConfig.aiEnabled && !state.isDeveloperAdmin) {
                            Text(
                                text = "AI Koç şu anda geliştirici tarafından geçici olarak durduruldu.",
                                style = MaterialTheme.typography.bodySmall,
                                color = PureWhite.copy(alpha = 0.8f)
                            )
                        } else if (latestAnalysis != null) {
                            Text(
                                text = "${latestAnalysis.subject} • ${latestAnalysis.errorType.ifBlank { "Hata Analizi" }}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = TealAccent
                            )
                            Text(
                                text = latestAnalysis.studyRecommendations.firstOrNull()
                                    ?: latestAnalysis.solutionSummary.ifBlank { "Son çözdüğün sorunun detaylı analizine göz atabilirsin." },
                                style = MaterialTheme.typography.bodySmall,
                                color = PureWhite.copy(alpha = 0.90f),
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                        } else {
                            Text(
                                text = "Sorunu fotoğraf olarak yükle veya yaz; neden yanlış yaptığını, gözden kaçan ifadeleri ve sana özel çözümü hemen analiz edelim.",
                                style = MaterialTheme.typography.bodySmall,
                                color = PureWhite.copy(alpha = 0.88f)
                            )
                        }

                        Button(
                            onClick = onOpenAiCoach,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = PureWhite,
                                contentColor = NavyDeep
                            ),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("open_ai_analysis_button")
                        ) {
                            Text(
                                text = if (latestAnalysis != null) "Analizi Görüntüle" else "AI Koç'u Başlat",
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.width(4.dp))
                            Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null)
                        }
                    }
                }
            }
        }

        // 4. Academic Status 2x2 Grid
        item {
            Text(
                text = "Akademik Durum",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                DashboardMetricTile(
                    title = "Genel Başarı",
                    value = if (state.exams.isEmpty()) "—" else "%$successRate",
                    subtitle = if (state.exams.isEmpty()) "Deneme ekleyin" else "Ort. ${Curriculum.formatNet(avgNet)} net",
                    icon = Icons.Outlined.TrendingUp,
                    iconTint = SemanticColors.successContent(),
                    iconBg = SemanticColors.successContainer(),
                    onClick = onOpenStats,
                    modifier = Modifier.weight(1f)
                )
                DashboardMetricTile(
                    title = "Çözülen Soru",
                    value = "$totalSolved",
                    subtitle = if (totalBookQuestions > 0) "$totalBookQuestions sorudan" else "Kaynak ekleyin",
                    icon = Icons.AutoMirrored.Outlined.MenuBook,
                    iconTint = RoyalBlue,
                    iconBg = MaterialTheme.colorScheme.primaryContainer,
                    onClick = onOpenResources,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                DashboardMetricTile(
                    title = "Güçlü Ders",
                    value = strongSubject,
                    subtitle = if (myRank != null) "Kurs sırası: #${myRank.courseRank}" else "En yüksek net",
                    icon = Icons.Outlined.EmojiEvents,
                    iconTint = TealAccent,
                    iconBg = MaterialTheme.colorScheme.tertiaryContainer,
                    onClick = onOpenStats,
                    modifier = Modifier.weight(1f)
                )
                DashboardMetricTile(
                    title = "Geliştirilecek",
                    value = weakSubject,
                    subtitle = "Öncelikli tekrar",
                    icon = Icons.Outlined.WarningAmber,
                    iconTint = SemanticColors.warningContent(),
                    iconBg = SemanticColors.warningContainer(),
                    onClick = onOpenSubjects,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // 5. Bugün Senin İçin (Actionable Suggestions)
        item {
            Text(
                text = "Bugün Senin İçin",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ActionSuggestionRow(
                    icon = Icons.AutoMirrored.Outlined.Assignment,
                    iconTint = NavyDeep,
                    title = if (pendingHomeworkCount > 0) "$pendingHomeworkCount Bekleyen Ödevin Var" else "Kurs Ödevleri & Duyurular",
                    subtitle = "Öğretmen ödevlerini, yoklama ve duyuruları takip et",
                    onClick = onOpenCourseHub
                )
                ActionSuggestionRow(
                    icon = Icons.Outlined.Psychology,
                    iconTint = RoyalBlue,
                    title = "Dikkat Analizli Soru Çözümü",
                    subtitle = "“değildir”, “kesinlikle” gibi kritik ifadeleri kaçırma",
                    onClick = onOpenAiCoach
                )
                ActionSuggestionRow(
                    icon = Icons.Outlined.Assessment,
                    iconTint = TealAccent,
                    title = "Deneme Sonuçlarını İncele",
                    subtitle = "Sınıf içi ve kurs geneli sıralamanı gör",
                    onClick = onOpenStats
                )
            }
        }

        // 6. Recent Activities
        item {
            Text(
                text = "Son Aktiviteler",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(8.dp))
            val hasRecent = state.exams.isNotEmpty() || state.privateQuestions.isNotEmpty() || state.homeworks.isNotEmpty()
            if (!hasRecent) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = PureWhite),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Text(
                        text = "Henüz bir aktivite yok. İlk deneme sonucunu eklediğinde veya AI Koç ile soru çözdüğünde burada listelenir.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            } else {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = PureWhite),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        state.exams.takeLast(2).reversed().forEach { exam ->
                            ActivityRow(
                                title = "${exam.publisher} • ${exam.bookletName}",
                                meta = "${exam.examType} • ${Curriculum.formatNet(exam.totalNet)} net",
                                tint = RoyalBlue
                            )
                        }
                        state.privateQuestions.take(2).forEach { q ->
                            ActivityRow(
                                title = "AI Soru Analizi • ${q.subject}",
                                meta = q.errorType.ifBlank { q.topic.ifBlank { "Analiz edildi" } },
                                tint = TealAccent
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun DashboardMetricTile(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    iconTint: Color,
    iconBg: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = PureWhite),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(18.dp))
            }
            Column {
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = iconTint,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun ActionSuggestionRow(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = PureWhite,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(iconTint.copy(alpha = 0.10f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(20.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun ActivityRow(title: String, meta: String, tint: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(meta, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
