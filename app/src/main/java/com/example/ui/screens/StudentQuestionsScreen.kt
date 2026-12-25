package com.example.ui.screens

import android.provider.OpenableColumns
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Quiz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.Curriculum
import com.example.data.QuestionAttachment
import com.example.model.PrivateQuestion
import com.example.model.UiState
import com.example.ui.FikirdenUiState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.PrivacyNoticeCard
import com.example.ui.theme.SemanticColors

@Composable
fun StudentQuestionsScreen(
    state: FikirdenUiState,
    onAnalyzeQuestion: (subject: String, topic: String, wrongAnswer: String, attachments: List<QuestionAttachment>) -> Unit,
    onGenerateQuiz: (subject: String) -> Unit,
    onSelectQuizAnswer: (questionIndex: Int, optionIndex: Int) -> Unit,
    onSubmitQuiz: () -> Unit
) {
    val context = LocalContext.current
    val subjects = remember(state.activeGradeLevel) { Curriculum.subjectsForGrade(state.activeGradeLevel) }
    var activeSubTab by remember { mutableIntStateOf(0) } // 0 = Analiz, 1 = Alıştırma
    var selectedSubject by remember(subjects) { mutableStateOf(subjects.firstOrNull()?.name ?: "Matematik") }
    var topicInput by remember { mutableStateOf("") }
    var wrongAnswerInput by remember { mutableStateOf("") }
    val attachments = remember { mutableStateListOf<QuestionAttachment>() }

    val multiPhotoLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(maxItems = 5)
    ) { uris ->
        uris.forEach { uri ->
            if (attachments.size < 5 && attachments.none { it.uri == uri }) {
                val name = "soru_foto_${attachments.size + 1}.jpg"
                attachments.add(QuestionAttachment(uri, name, isPdf = false))
            }
        }
    }

    val multiPdfLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        uris.forEach { uri ->
            if (attachments.size < 5 && attachments.none { it.uri == uri }) {
                val name = runCatching {
                    context.contentResolver.query(uri, null, null, null, null)?.use { c ->
                        val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (c.moveToFirst() && idx >= 0) c.getString(idx) else null
                    }
                }.getOrNull() ?: "soru_dosya.pdf"
                attachments.add(QuestionAttachment(uri, name, isPdf = true))
            }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Soru Analizi",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                PrivacyNoticeCard(
                    text = "Yüklediğiniz soru fotoğrafları ve analizleriniz gizlidir; veli, öğretmen veya kurs yöneticisi göremez."
                )
            }
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.secondaryContainer)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf("Soru Yükle & Analiz", "Kişisel Alıştırma").forEachIndexed { idx, label ->
                    val active = activeSubTab == idx
                    Surface(
                        onClick = { activeSubTab = idx },
                        shape = RoundedCornerShape(10.dp),
                        color = if (active) MaterialTheme.colorScheme.primary else Color.Transparent,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("ai_subtab_$idx")
                    ) {
                        Box(modifier = Modifier.padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSecondaryContainer,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }

        if (activeSubTab == 0) {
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
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("Fotoğraf veya PDF Seç", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    multiPhotoLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("pick_question_photos_button")
                            ) {
                                Icon(Icons.Outlined.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Fotoğraf")
                            }
                            OutlinedButton(
                                onClick = { multiPdfLauncher.launch(arrayOf("application/pdf")) },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("pick_question_pdfs_button")
                            ) {
                                Icon(Icons.Outlined.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("PDF Seç")
                            }
                        }

                        if (attachments.isNotEmpty()) {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(attachments, key = { it.uri.toString() + it.displayName }) { att ->
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.secondaryContainer,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(start = 8.dp, top = 4.dp, bottom = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            if (att.isPdf) {
                                                Icon(
                                                    Icons.Outlined.PictureAsPdf,
                                                    contentDescription = "PDF dosyası",
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(26.dp)
                                                )
                                            } else {
                                                AsyncImage(
                                                    model = att.uri,
                                                    contentDescription = att.displayName,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier
                                                        .size(34.dp)
                                                        .clip(RoundedCornerShape(8.dp))
                                                )
                                            }
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                text = att.displayName,
                                                style = MaterialTheme.typography.labelSmall,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.width(88.dp)
                                            )
                                            IconButton(
                                                onClick = { attachments.remove(att) }
                                            ) {
                                                Icon(
                                                    Icons.Outlined.Close,
                                                    contentDescription = "Dosyayı kaldır",
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Text("Ders", style = MaterialTheme.typography.labelLarge)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(subjects) { s ->
                                FilterChip(
                                    selected = selectedSubject == s.name,
                                    onClick = { selectedSubject = s.name },
                                    label = { Text(s.shortName) }
                                )
                            }
                        }

                        OutlinedTextField(
                            value = topicInput,
                            onValueChange = { topicInput = it },
                            label = { Text("Konu") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedTextField(
                            value = wrongAnswerInput,
                            onValueChange = { wrongAnswerInput = it },
                            label = { Text("Verdiğiniz Yanlış Cevap ve Düşünceniz") },
                            minLines = 2,
                            maxLines = 4,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("wrong_answer_input")
                        )

                        val isAnalyzing = state.aiAnalysisState is UiState.Loading
                        val hasInput = attachments.isNotEmpty() || topicInput.isNotBlank() || wrongAnswerInput.isNotBlank()
                        Button(
                            onClick = {
                                onAnalyzeQuestion(
                                    selectedSubject,
                                    topicInput,
                                    wrongAnswerInput,
                                    attachments.toList()
                                )
                            },
                            enabled = !isAnalyzing && hasInput,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("analyze_question_button")
                        ) {
                            if (isAnalyzing) {
                                CircularProgressIndicator(modifier = Modifier.size(20.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
                                Spacer(Modifier.width(8.dp))
                                Text("Analiz ediliyor...")
                            } else {
                                Icon(Icons.Outlined.Psychology, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text("Soruyu Analiz Et")
                            }
                        }

                        if (state.aiAnalysisState is UiState.Error) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.errorContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = state.aiAnalysisState.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (state.privateQuestions.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Outlined.Psychology,
                        title = "Henüz soru analizi yok",
                        description = "Çözemediğiniz veya yanlış yaptığınız soruyu yükleyerek adım adım çözüm ve hata türü analizi alın."
                    )
                }
            } else {
                item {
                    Text("Son Soru Analizlerim", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                }
                items(state.privateQuestions, key = { it.id }) { q ->
                    QuestionAnalysisCard(q)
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
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Outlined.Quiz, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text("Kişisel Alıştırma Testi Üret", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                        }
                        Text(
                            text = "Yüklediğiniz sorulara ve eksik konularınıza göre 4 soruluk mini alıştırma testi hazırlanır.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(subjects, key = { it.name }) { s ->
                                FilterChip(
                                    selected = selectedSubject == s.name,
                                    onClick = { selectedSubject = s.name },
                                    label = { Text(s.shortName) }
                                )
                            }
                        }
                        val generating = state.quizState is UiState.Loading
                        Button(
                            onClick = { onGenerateQuiz(selectedSubject) },
                            enabled = !generating,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("generate_quiz_button")
                        ) {
                            if (generating) {
                                CircularProgressIndicator(modifier = Modifier.size(20.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
                                Spacer(Modifier.width(8.dp))
                                Text("Test hazırlanıyor...")
                            } else {
                                Text("Yeni Kişisel Test Oluştur")
                            }
                        }
                        if (state.quizState is UiState.Error) {
                            Text(
                                text = state.quizState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }

            val quiz = state.activeQuiz
            if (quiz == null) {
                item {
                    EmptyStateCard(
                        icon = Icons.Outlined.Quiz,
                        title = "Hazır alıştırma testi yok",
                        description = "Yukarıdan ders seçerek eksik konularınıza uygun yeni bir alıştırma testi oluşturun."
                    )
                }
            } else {
                item {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = quiz.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold
                            )
                            if (quiz.submitted) {
                                Text(
                                    text = "${quiz.score} / ${quiz.questions.size} Doğru",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = SemanticColors.successContent(),
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                itemsIndexed(quiz.questions, key = { _, q -> q.id }) { qIdx, q ->
                    val chosen = quiz.selectedAnswers[qIdx]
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
                            Text(
                                text = "${qIdx + 1}. ${q.subject} · ${q.topic}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(text = q.questionText, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
                            q.options.forEachIndexed { oIdx, opt ->
                                val isSelected = chosen == oIdx
                                val isCorrect = quiz.submitted && oIdx == q.correctIndex
                                val isWrongSelected = quiz.submitted && isSelected && oIdx != q.correctIndex
                                Surface(
                                    onClick = { onSelectQuizAnswer(qIdx, oIdx) },
                                    enabled = !quiz.submitted,
                                    shape = RoundedCornerShape(12.dp),
                                    color = when {
                                        isCorrect -> SemanticColors.successContainer()
                                        isWrongSelected -> MaterialTheme.colorScheme.errorContainer
                                        isSelected -> MaterialTheme.colorScheme.primaryContainer
                                        else -> MaterialTheme.colorScheme.surface
                                    },
                                    border = BorderStroke(
                                        1.dp,
                                        when {
                                            isCorrect -> SemanticColors.successContent()
                                            isWrongSelected -> MaterialTheme.colorScheme.error
                                            isSelected -> MaterialTheme.colorScheme.primary
                                            else -> MaterialTheme.colorScheme.outlineVariant
                                        }
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        RadioButton(
                                            selected = isSelected,
                                            enabled = !quiz.submitted,
                                            onClick = { onSelectQuizAnswer(qIdx, oIdx) }
                                        )
                                        Text(
                                            text = opt,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = when {
                                                isCorrect -> SemanticColors.onSuccessContainer()
                                                isWrongSelected -> MaterialTheme.colorScheme.onErrorContainer
                                                isSelected -> MaterialTheme.colorScheme.onPrimaryContainer
                                                else -> MaterialTheme.colorScheme.onSurface
                                            },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                            if (quiz.submitted) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "Açıklama: ${q.explanation}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                if (!quiz.submitted) {
                    item {
                        val answeredCount = quiz.selectedAnswers.size
                        val totalCount = quiz.questions.size
                        Button(
                            onClick = onSubmitQuiz,
                            enabled = answeredCount > 0,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SemanticColors.successContainer(),
                                contentColor = SemanticColors.onSuccessContainer()
                            ),
                            border = BorderStroke(1.dp, SemanticColors.successContent().copy(alpha = 0.4f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("submit_quiz_button")
                        ) {
                            Icon(Icons.Outlined.CheckCircle, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Testi Değerlendir ($answeredCount/$totalCount)", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun QuestionAnalysisCard(q: PrivateQuestion) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${q.subject} · ${q.topic}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = "Analiz",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(shape = RoundedCornerShape(8.dp), color = SemanticColors.successContainer()) {
                    Text(
                        text = "Doğru: ${q.correctAnswer}",
                        style = MaterialTheme.typography.labelMedium,
                        color = SemanticColors.onSuccessContainer(),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.secondaryContainer) {
                    Text(
                        text = q.errorType,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            if (q.studentWrongAnswer.isNotBlank()) {
                Text(
                    text = "Yanlış cevabın: ${q.studentWrongAnswer}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
            Text("Çözüm: ${q.solutionSummary}", style = MaterialTheme.typography.bodySmall)
            Text(
                text = "Açıklama: ${q.explanation}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (q.studyRecommendations.isNotEmpty()) {
                Text("Çalışma Önerileri", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                q.studyRecommendations.forEach { rec ->
                    Text("• $rec", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}
