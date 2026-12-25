package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.automirrored.outlined.TrendingUp
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.Curriculum
import com.example.ui.FikirdenUiState
import androidx.compose.material.icons.outlined.Assessment
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.MetricStatCard
import com.example.ui.components.NetTrendChart
import com.example.ui.components.NotificationBellButton
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SemanticColors

@Composable
fun StudentHomeScreen(
    state: FikirdenUiState,
    onJoinCourse: (String) -> Unit,
    onOpenQuestions: () -> Unit,
    onOpenExams: () -> Unit,
    onOpenResources: () -> Unit,
    onOpenNotifications: () -> Unit
) {
    val profile = state.profile
    val gradeLevel = state.activeGradeLevel
    val stage = state.activeStage
    val subjects = remember(gradeLevel) { Curriculum.subjectsForGrade(gradeLevel) }

    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Genel Bakış, 1 = Kursum
    var selectedSubjectFilter by remember { mutableStateOf("Tümü") }
    var courseCodeInput by remember { mutableStateOf("") }

    val sortedExams = remember(state.exams) { state.exams }
    val lastExam = sortedExams.lastOrNull()
    val avgNet = remember(sortedExams) {
        if (sortedExams.isEmpty()) 0.0 else sortedExams.map { it.totalNet }.average()
    }
    val deltaNet = remember(sortedExams) {
        if (sortedExams.size >= 2) sortedExams.last().totalNet - sortedExams[sortedExams.size - 2].totalNet else 0.0
    }
    val totalSolved = remember(state.books) { state.books.sumOf { it.solvedQuestions } }
    val totalQuestions = remember(state.books) { state.books.sumOf { it.totalQuestions } }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(PureWhite),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Yemeksepeti-clean Header with Greeting, Bell & Pill Toggle
        item {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Merhaba, ${profile?.displayName?.substringBefore(" ") ?: "Öğrenci"}",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${gradeLevel}. Sınıf · ${stage.examLabel}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = stage.examLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                        NotificationBellButton(
                            unreadCount = state.unreadNotificationCount,
                            onClick = onOpenNotifications
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf("Özet", "Kurs & Sıralama").forEachIndexed { idx, label ->
                            val active = selectedTab == idx
                            Surface(
                                onClick = { selectedTab = idx },
                                shape = RoundedCornerShape(9.dp),
                                color = if (active) PureWhite else Color.Transparent,
                                shadowElevation = if (active) 1.dp else 0.dp,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("student_home_tab_$idx")
                            ) {
                                Box(
                                    modifier = Modifier.padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (selectedTab == 0) {
            // Compact Yemeksepeti-style Quick Actions Grid
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        QuickActionTile(
                            label = "Denemeler",
                            subtitle = if (lastExam != null) "${Curriculum.formatNet(lastExam.totalNet)} net" else "Ekle",
                            icon = Icons.Outlined.Assessment,
                            onClick = onOpenExams,
                            modifier = Modifier.weight(1f)
                        )
                        QuickActionTile(
                            label = "AI Koç",
                            subtitle = "Soru sor",
                            icon = Icons.Rounded.AutoAwesome,
                            highlight = true,
                            onClick = onOpenQuestions,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        QuickActionTile(
                            label = "Kaynaklar",
                            subtitle = "${state.books.size} kitap",
                            icon = Icons.AutoMirrored.Outlined.MenuBook,
                            onClick = onOpenResources,
                            modifier = Modifier.weight(1f)
                        )
                        QuickActionTile(
                            label = "Sıralamam",
                            subtitle = state.rankings.firstOrNull { it.studentId == profile?.userId }?.let { "Kurs #${it.courseRank}" } ?: "Kurs",
                            icon = Icons.Outlined.EmojiEvents,
                            onClick = { selectedTab = 1 },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MetricStatCard(
                        title = "Son Deneme",
                        value = if (lastExam != null) "${Curriculum.formatNet(lastExam.totalNet)} net" else "-",
                        subtitle = if (deltaNet >= 0 && sortedExams.size >= 2) {
                            "+${Curriculum.formatNet(deltaNet)} artış"
                        } else if (sortedExams.size >= 2) {
                            "${Curriculum.formatNet(deltaNet)} değişim"
                        } else {
                            lastExam?.examType ?: "Kayıt yok"
                        },
                        icon = Icons.AutoMirrored.Outlined.TrendingUp,
                        accentColor = if (deltaNet >= 0 && sortedExams.size >= 2) SemanticColors.successContent() else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                    MetricStatCard(
                        title = "Ortalama",
                        value = if (sortedExams.isNotEmpty()) Curriculum.formatNet(avgNet) else "-",
                        subtitle = "${sortedExams.size} deneme",
                        icon = Icons.Outlined.EmojiEvents,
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
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Gelişim Grafiği",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = selectedSubjectFilter,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            item {
                                FilterChip(
                                    selected = selectedSubjectFilter == "Tümü",
                                    onClick = { selectedSubjectFilter = "Tümü" },
                                    label = { Text("Tümü") }
                                )
                            }
                            items(subjects, key = { it.name }) { sub ->
                                FilterChip(
                                    selected = selectedSubjectFilter == sub.shortName,
                                    onClick = { selectedSubjectFilter = sub.shortName },
                                    label = { Text(sub.shortName) }
                                )
                            }
                        }

                        val chartValues = remember(sortedExams, selectedSubjectFilter) {
                            sortedExams.map { exam ->
                                if (selectedSubjectFilter == "Tümü") {
                                    exam.totalNet
                                } else {
                                    exam.subjectResults.firstOrNull {
                                        it.subject.contains(selectedSubjectFilter, ignoreCase = true)
                                    }?.net ?: 0.0
                                }
                            }
                        }
                        val chartLabels = remember(sortedExams) {
                            sortedExams.mapIndexed { idx, exam ->
                                exam.examDate.take(5).ifBlank { "D${idx + 1}" }
                            }
                        }

                        NetTrendChart(labels = chartLabels, values = chartValues)
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Derslerim (${gradeLevel}. Sınıf)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${subjects.size} ders",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(subjects, key = { it.name }) { sub ->
                        val bookMatch = state.books.filter {
                            it.subject.contains(sub.shortName, ignoreCase = true)
                        }
                        val lastSubjectNet = lastExam?.subjectResults?.firstOrNull {
                            it.subject.contains(sub.shortName, ignoreCase = true)
                        }?.net
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                            modifier = Modifier.width(148.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = sub.shortName,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (lastSubjectNet != null) "${Curriculum.formatNet(lastSubjectNet)} / ${sub.maxQuestions}" else "0 / ${sub.maxQuestions} soru",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "${bookMatch.size} kaynak",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            item {
                if (lastExam != null) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                        onClick = onOpenExams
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
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Son Deneme",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = "${lastExam.publisher} · ${lastExam.bookletName}",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${lastExam.examType} • ${lastExam.examDate}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Text(
                                        text = "${Curriculum.formatNet(lastExam.totalNet)} Net",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                    )
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                                Text("Doğru: ${lastExam.totalCorrect}", style = MaterialTheme.typography.bodySmall, color = SemanticColors.successContent())
                                Text("Yanlış: ${lastExam.totalWrong}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                                Text("Boş: ${lastExam.totalBlank}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                } else {
                    EmptyStateCard(
                        icon = Icons.AutoMirrored.Outlined.TrendingUp,
                        title = "Henüz deneme eklenmedi",
                        description = "İlk deneme sonucunuzu girerek netlerinizi ve ders grafiğinizi oluşturun.",
                        action = {
                            Button(
                                onClick = onOpenExams,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary)
                            ) {
                                Text("Deneme Ekle")
                            }
                        }
                    )
                }
            }

            item {
                if (state.books.isEmpty()) {
                    EmptyStateCard(
                        icon = Icons.AutoMirrored.Outlined.MenuBook,
                        title = "Kaynak kitap eklenmedi",
                        description = "Soru bankalarınızı ekleyerek çözdüğünüz test ve soruları takip edin.",
                        action = {
                            Button(
                                onClick = onOpenResources,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary)
                            ) {
                                Text("Kaynak Ekle")
                            }
                        }
                    )
                } else {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                        onClick = onOpenResources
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
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.AutoMirrored.Outlined.MenuBook, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Text("Kaynak Kitap İlerlemesi", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                                }
                                Text(
                                    text = "$totalSolved / $totalQuestions",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            val overall = if (totalQuestions <= 0) 0f else (totalSolved.toFloat() / totalQuestions).coerceIn(0f, 1f)
                            LinearProgressIndicator(
                                progress = { overall },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(6.dp)),
                                color = MaterialTheme.colorScheme.primary,
                                trackColor = MaterialTheme.colorScheme.primaryContainer
                            )
                            state.books.take(2).forEach { b ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = b.title,
                                        style = MaterialTheme.typography.bodySmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = "%${kotlin.math.round(b.progressFraction * 100).toInt()}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(MaterialTheme.colorScheme.surface),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Text(
                                "AI Rehberlik Koçu",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        val weakest = lastExam?.subjectResults?.minByOrNull { it.net }
                        Text(
                            text = if (weakest != null) {
                                "Son denemede öncelikli gelişim alanı: ${weakest.subject} (${Curriculum.formatNet(weakest.net)} net). AI Koç ile sohbet ederek eksik konularını hemen pekiştir."
                            } else {
                                "Çözemediğin sorunun fotoğrafını veya PDF’ini gönder ya da AI Koç ile sohbet ederek kişisel çalışma planı al."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = onOpenQuestions,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("AI Koç ile Sohbet Et", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        } else {
            if (profile?.courseId.isNullOrBlank()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text("Bir Kursa Katılın (İsteğe Bağlı)", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
                            Text(
                                text = "Kurs yöneticinizden aldığınız katılım kodunu girerek sınıf ve kurs içi sıralamalarınızı takip edin.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            OutlinedTextField(
                                value = courseCodeInput,
                                onValueChange = { courseCodeInput = it.uppercase() },
                                label = { Text("Kurs Katılım Kodu") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("student_course_code_input")
                            )
                            Button(
                                onClick = {
                                    onJoinCourse(courseCodeInput)
                                    courseCodeInput = ""
                                },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("student_join_course_button")
                            ) {
                                Text("Kursa Katıl")
                            }
                        }
                    }
                }
            } else {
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
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Outlined.Verified, contentDescription = null, tint = SemanticColors.successContent())
                                Text(
                                    text = profile?.courseName?.ifBlank { "Kayıtlı Kurs" } ?: "Kurs",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Text(
                                text = "Sınıf: ${profile?.className?.ifBlank { "Belirtilmedi" }}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            val me = state.rankings.firstOrNull { it.studentId == profile?.userId }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                MetricStatCard(
                                    title = "Sınıf Sıralaması",
                                    value = if (me != null) "#${me.classRank}" else "-",
                                    subtitle = when {
                                        state.rankings.isEmpty() -> "Veri bekleniyor"
                                        state.rankings.size == 1 -> "Kendi sıralamanız"
                                        else -> "${state.rankings.size} öğrenci içinde"
                                    },
                                    icon = Icons.Outlined.EmojiEvents,
                                    accentColor = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.weight(1f)
                                )
                                MetricStatCard(
                                    title = "Kurs Sıralaması",
                                    value = if (me != null) "#${me.courseRank}" else "-",
                                    subtitle = "Kurum geneli",
                                    icon = Icons.Outlined.School,
                                    accentColor = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }

                if (state.rankings.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Outlined.Groups,
                            title = "Henüz sıralama verisi yok",
                            description = "Kurs yöneticiniz toplu deneme sonuçlarını yüklediğinde sıralama tablosu burada görünecektir."
                        )
                    }
                } else {
                    item {
                        Text(
                            text = "Sınıf Sıralama Tablosu",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    items(state.rankings, key = { it.studentId }) { ranked ->
                        val isMe = ranked.studentId == profile?.userId
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isMe) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surface
                            ),
                            border = BorderStroke(1.dp, if (isMe) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
                            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(if (isMe) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondaryContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "${ranked.classRank}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (isMe) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSecondaryContainer,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (isMe) "${ranked.name} (Sen)" else ranked.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "${ranked.className} • Kurs #${ranked.courseRank}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = "${Curriculum.formatNet(ranked.averageNet)} net",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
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

@Composable
private fun QuickActionTile(
    label: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    highlight: Boolean = false
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = if (highlight) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f) else MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(
            1.dp,
            if (highlight) MaterialTheme.colorScheme.primary.copy(alpha = 0.28f) else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (highlight) MaterialTheme.colorScheme.primary else PureWhite),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = if (highlight) PureWhite else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(19.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
