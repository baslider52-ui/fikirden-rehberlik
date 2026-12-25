package com.example.ui.screens

import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.Curriculum
import com.example.model.SubjectResult
import com.example.ui.FikirdenUiState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.NetTrendChart
import com.example.ui.components.NotificationBellButton
import com.example.ui.components.SubjectBarChart
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SemanticColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudentExamsScreen(
    state: FikirdenUiState,
    onAddExam: (
        publisher: String,
        bookletName: String,
        examDate: String,
        examType: String,
        pdfAttachedName: String,
        subjectResults: List<SubjectResult>
    ) -> Unit,
    onOpenNotifications: () -> Unit
) {
    val gradeLevel = state.activeGradeLevel
    val subjects = remember(gradeLevel) { Curriculum.subjectsForGrade(gradeLevel) }
    val examTypes = remember(gradeLevel) { Curriculum.examTypesForGrade(gradeLevel) }
    val reversedExams = remember(state.exams) { state.exams.reversed() }
    val chartLabels = remember(state.exams) {
        state.exams.mapIndexed { idx, e -> e.examDate.take(5).ifBlank { "D${idx + 1}" } }
    }
    val chartValues = remember(state.exams) {
        state.exams.map { it.totalNet }
    }
    val myRank = remember(state.rankings, state.profile?.userId) {
        state.rankings.firstOrNull { it.studentId == state.profile?.userId }
    }
    val totalInCourse = state.rankings.size
    val totalInClass = remember(state.rankings, myRank?.className) {
        if (myRank == null) 0 else state.rankings.count { it.className == myRank.className }.coerceAtLeast(1)
    }
    var showAddSheet by remember { mutableStateOf(false) }
    var expandedExamId by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(PureWhite),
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
                        text = "Denemelerim",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = Curriculum.netFormulaLabel(gradeLevel),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    NotificationBellButton(
                        unreadCount = state.unreadNotificationCount,
                        onClick = onOpenNotifications
                    )
                    Button(
                        onClick = { showAddSheet = true },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = PureWhite),
                        modifier = Modifier.testTag("add_exam_button")
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Ekle")
                    }
                }
            }
        }

        if (myRank != null && (myRank.classRank > 0 || myRank.courseRank > 0)) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text("Sınıf Sıram", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                text = if (totalInClass > 1) "#${myRank.classRank} / $totalInClass" else "#${myRank.classRank}",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text("Kurs Sıram", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                text = if (totalInCourse > 1) "#${myRank.courseRank} / $totalInCourse" else "#${myRank.courseRank}",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        if (state.exams.isNotEmpty()) {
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
                        Text("Genel Net Gelişimi", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                        NetTrendChart(
                            labels = chartLabels,
                            values = chartValues
                        )
                    }
                }
            }
        }

        if (state.exams.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Outlined.Assessment,
                    title = "Kayıtlı deneme bulunamadı",
                    description = "Yayın, kitapçık adı ve ders bazında doğru-yanlış-boş sayılarıyla denemenizi ekleyin.",
                    action = {
                        Button(
                            onClick = { showAddSheet = true },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary)
                        ) { Text("Deneme Ekle") }
                    }
                )
            }
        } else {
            items(reversedExams, key = { it.id }) { exam ->
                val expanded = expandedExamId == exam.id
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { expandedExamId = if (expanded) null else exam.id },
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
                                Text(
                                    text = "${exam.examType} • ${exam.examDate}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = exam.publisher,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = exam.bookletName,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Text(
                                        text = "${Curriculum.formatNet(exam.totalNet)} Net",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                                Icon(
                                    imageVector = if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                    contentDescription = "Detay"
                                )
                            }
                        }

                        if (exam.classRank > 0 || exam.courseRank > 0) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (exam.classRank > 0) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer
                                    ) {
                                        Text(
                                            text = if (exam.classTotal > 0) "Sınıf #${exam.classRank}/${exam.classTotal}" else "Sınıf #${exam.classRank}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                                if (exam.courseRank > 0) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant
                                    ) {
                                        Text(
                                            text = if (exam.courseTotal > 0) "Kurs #${exam.courseRank}/${exam.courseTotal}" else "Kurs #${exam.courseRank}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            Text("D: ${exam.totalCorrect}", style = MaterialTheme.typography.bodySmall, color = SemanticColors.successContent(), fontWeight = FontWeight.SemiBold)
                            Text("Y: ${exam.totalWrong}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.SemiBold)
                            Text("B: ${exam.totalBlank}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            if (exam.pdfAttachedName.isNotBlank()) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Icon(Icons.Outlined.PictureAsPdf, contentDescription = "PDF", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(14.dp))
                                    Text(
                                        text = exam.pdfAttachedName,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        AnimatedVisibility(visible = expanded) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                SubjectBarChart(
                                    items = exam.subjectResults.map { it.subject to it.net }
                                )
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }

    if (showAddSheet) {
        val context = LocalContext.current
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        var publisher by remember { mutableStateOf("") }
        var bookletName by remember { mutableStateOf("") }
        var publisherError by remember { mutableStateOf<String?>(null) }
        var bookletError by remember { mutableStateOf<String?>(null) }
        var examDate by remember {
            mutableStateOf(SimpleDateFormat("dd.MM.yyyy", Locale.forLanguageTag("tr-TR")).format(Date()))
        }
        var examType by remember(examTypes) { mutableStateOf(examTypes.firstOrNull() ?: "TYT") }
        var pdfName by remember { mutableStateOf("") }

        val correctMap = remember { mutableStateMapOf<String, String>() }
        val wrongMap = remember { mutableStateMapOf<String, String>() }
        val blankMap = remember { mutableStateMapOf<String, String>() }

        val pdfLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) {
                val resolved = runCatching {
                    context.contentResolver.query(uri, null, null, null, null)?.use { c ->
                        val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (c.moveToFirst() && idx >= 0) c.getString(idx) else null
                    }
                }.getOrNull() ?: "deneme_kitapcik.pdf"
                pdfName = resolved
            }
        }

        ModalBottomSheet(
            onDismissRequest = { showAddSheet = false },
            sheetState = sheetState,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Yeni Deneme Ekle", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onSurface)
                Text(Curriculum.netFormulaLabel(gradeLevel), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)

                OutlinedTextField(
                    value = publisher,
                    onValueChange = {
                        publisher = it
                        if (publisherError != null) publisherError = null
                    },
                    label = { Text("Yayın Adı") },
                    isError = publisherError != null,
                    supportingText = publisherError?.let { msg -> { Text(msg) } },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("exam_publisher_input")
                )
                OutlinedTextField(
                    value = bookletName,
                    onValueChange = {
                        bookletName = it
                        if (bookletError != null) bookletError = null
                    },
                    label = { Text("Kitapçık Adı") },
                    isError = bookletError != null,
                    supportingText = bookletError?.let { msg -> { Text(msg) } },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("exam_booklet_input")
                )
                OutlinedTextField(
                    value = examDate,
                    onValueChange = { examDate = it },
                    label = { Text("Tarih (GG.AA.YYYY)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Deneme Türü", style = MaterialTheme.typography.labelLarge)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(examTypes) { type ->
                        FilterChip(
                            selected = examType == type,
                            onClick = { examType = type },
                            label = { Text(type) }
                        )
                    }
                }

                OutlinedButton(
                    onClick = { pdfLauncher.launch(arrayOf("application/pdf")) },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Outlined.AttachFile, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (pdfName.isBlank()) "Deneme PDF Ekle (İsteğe Bağlı)" else "PDF: $pdfName")
                }

                Text("Ders Bazında Sonuçlar", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                subjects.forEach { sub ->
                    val cVal = correctMap[sub.name].orEmpty().toIntOrNull() ?: 0
                    val wVal = wrongMap[sub.name].orEmpty().toIntOrNull() ?: 0
                    val liveNet = Curriculum.calculateNet(cVal, wVal, gradeLevel)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(sub.shortName, style = MaterialTheme.typography.labelLarge)
                            Text(
                                text = "${Curriculum.formatNet(liveNet)} net",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = correctMap[sub.name].orEmpty(),
                                onValueChange = { correctMap[sub.name] = it.filter(Char::isDigit).take(3) },
                                label = { Text("D") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = wrongMap[sub.name].orEmpty(),
                                onValueChange = { wrongMap[sub.name] = it.filter(Char::isDigit).take(3) },
                                label = { Text("Y") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = blankMap[sub.name].orEmpty(),
                                onValueChange = { blankMap[sub.name] = it.filter(Char::isDigit).take(3) },
                                label = { Text("B") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                Button(
                    onClick = {
                        val pubBlank = publisher.isBlank()
                        val bookBlank = bookletName.isBlank()
                        publisherError = if (pubBlank) "Yayın adı zorunludur." else null
                        bookletError = if (bookBlank) "Kitapçık adı zorunludur." else null
                        if (!pubBlank && !bookBlank) {
                            val results = subjects.map { sub ->
                                Curriculum.calculateSubjectResult(
                                    subject = sub.name,
                                    correct = correctMap[sub.name].orEmpty().toIntOrNull() ?: 0,
                                    wrong = wrongMap[sub.name].orEmpty().toIntOrNull() ?: 0,
                                    blank = blankMap[sub.name].orEmpty().toIntOrNull() ?: 0,
                                    gradeLevel = gradeLevel
                                )
                            }
                            onAddExam(publisher, bookletName, examDate, examType, pdfName, results)
                            showAddSheet = false
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary),
                    modifier = Modifier.fillMaxWidth().height(52.dp).testTag("save_exam_button")
                ) {
                    Text("Denemeyi Kaydet ve Hesapla")
                }
                Spacer(Modifier.height(20.dp))
            }
        }
    }
}
