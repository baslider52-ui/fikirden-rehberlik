package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Surface
import androidx.compose.ui.graphics.Brush
import com.example.data.Curriculum
import com.example.model.ResourceBook
import com.example.ui.FikirdenUiState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.NotificationBellButton
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalBlue

@Composable
fun StudentResourcesScreen(
    state: FikirdenUiState,
    onAddBook: (title: String, publisher: String, subject: String, totalTests: Int, totalQuestions: Int) -> Unit,
    onUpdateProgress: (book: ResourceBook, completedTests: Int, solvedQuestions: Int) -> Unit,
    onOpenAiCoach: () -> Unit = {},
    onOpenNotifications: () -> Unit = {}
) {
    val subjects = remember(state.activeGradeLevel) { Curriculum.subjectsForGrade(state.activeGradeLevel) }
    var showAddDialog by remember { mutableStateOf(false) }
    var editingBook by remember { mutableStateOf<ResourceBook?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    val categories = remember {
        listOf(
            "Tümü",
            "Konu Anlatımları",
            "Soru Bankaları",
            "Deneme Sınavları",
            "Kişiselleştirilmiş Testler",
            "AI Alıştırmaları"
        )
    }
    var selectedCategory by remember { mutableStateOf("Tümü") }
    val filteredBooks = remember(state.books, searchQuery, selectedCategory) {
        val q = searchQuery.trim().lowercase()
        state.books.filter { book ->
            val matchesQuery = q.isEmpty() ||
                book.title.lowercase().contains(q) ||
                book.subject.lowercase().contains(q) ||
                book.publisher.lowercase().contains(q)
            val matchesCat = when (selectedCategory) {
                "Tümü", "Soru Bankaları" -> true
                "Deneme Sınavları" -> book.title.lowercase().contains("deneme")
                "Konu Anlatımları" -> book.title.lowercase().contains("konu") || book.title.lowercase().contains("anlatım")
                else -> false
            }
            matchesQuery && matchesCat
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Kaynak Kitaplarım",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Çözülen test ve soru sayılarınızı kaydedin.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { showAddDialog = true },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary),
                        modifier = Modifier.testTag("add_book_button")
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("Ekle")
                    }
                    NotificationBellButton(
                        unreadCount = state.unreadNotificationCount,
                        onClick = onOpenNotifications
                    )
                }
            }
        }

        // Quick 1-tap AI Coach banner
        item {
            Surface(
                onClick = onOpenAiCoach,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("resources_open_ai_coach_card")
            ) {
                Row(
                    modifier = Modifier
                        .background(Brush.horizontalGradient(listOf(NavyDeep, RoyalBlue)))
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AutoAwesome,
                        contentDescription = null,
                        tint = PureWhite
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "AI Koç ile Alıştırma & Analiz",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = PureWhite
                        )
                        Text(
                            text = "Çözemediğin soruyu yükle veya kişiselleştirilmiş mini test üret.",
                            style = MaterialTheme.typography.bodySmall,
                            color = PureWhite.copy(alpha = 0.85f)
                        )
                    }
                }
            }
        }

        // Search Bar
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Kitap, ders veya yayınevi ara...") },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("resources_search_input")
            )
        }

        // Category Filter Chips
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(categories) { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat) }
                    )
                }
            }
        }

        if (selectedCategory == "Kişiselleştirilmiş Testler" || selectedCategory == "AI Alıştırmaları") {
            item {
                EmptyStateCard(
                    icon = Icons.Outlined.AutoAwesome,
                    title = selectedCategory,
                    description = "Seviyene ve eksik konularına özel alıştırmaları AI Koç üzerinden hemen başlatabilirsin.",
                    action = {
                        Button(
                            onClick = onOpenAiCoach,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = NavyDeep, contentColor = PureWhite)
                        ) { Text("AI Koç'u Aç") }
                    }
                )
            }
        } else if (filteredBooks.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Outlined.MenuBook,
                    title = if (state.books.isEmpty()) "Henüz kaynak kitap eklemediniz" else "Sonuç bulunamadı",
                    description = if (state.books.isEmpty()) {
                        "Çalıştığınız soru bankalarını ekleyip test bazlı ilerlemenizi takip edin."
                    } else {
                        "Arama veya filtre ölçütünü değiştirerek tekrar deneyin."
                    },
                    action = if (state.books.isEmpty()) {
                        {
                            Button(
                                onClick = { showAddDialog = true },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary)
                            ) { Text("İlk Kitabı Ekle") }
                        }
                    } else null
                )
            }
        } else {
            items(filteredBooks, key = { it.id }) { book ->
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
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = book.subject,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = book.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = book.publisher,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = "%${kotlin.math.round(book.progressFraction * 100).toInt()}",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        LinearProgressIndicator(
                            progress = { book.progressFraction },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(6.dp)),
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.primaryContainer
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Test: ${book.completedTests} / ${book.totalTests}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "Soru: ${book.solvedQuestions} / ${book.totalQuestions}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val isCompleted = book.completedTests >= book.totalTests && book.solvedQuestions >= book.totalQuestions
                            OutlinedButton(
                                onClick = {
                                    val approxPerTest = (book.totalQuestions / book.totalTests.coerceAtLeast(1)).coerceAtLeast(10)
                                    onUpdateProgress(
                                        book,
                                        (book.completedTests + 1).coerceAtMost(book.totalTests),
                                        (book.solvedQuestions + approxPerTest).coerceAtMost(book.totalQuestions)
                                    )
                                },
                                enabled = !isCompleted,
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = if (isCompleted) "Tamamlandı" else "+1 Test",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Button(
                                onClick = { editingBook = book },
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = "İlerleme Gir",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }

    if (showAddDialog) {
        var title by remember { mutableStateOf("") }
        var publisher by remember { mutableStateOf("") }
        var subject by remember(subjects) { mutableStateOf(subjects.firstOrNull()?.name ?: "Matematik") }
        var totalTests by remember { mutableStateOf("") }
        var totalQuestions by remember { mutableStateOf("") }
        var titleError by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("Kaynak Kitap Ekle") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = {
                            title = it
                            if (titleError != null) titleError = null
                        },
                        label = { Text("Kitap Adı") },
                        isError = titleError != null,
                        supportingText = titleError?.let { msg -> { Text(msg) } },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = publisher,
                        onValueChange = { publisher = it },
                        label = { Text("Yayınevi") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("Ders", style = MaterialTheme.typography.labelMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(subjects) { s ->
                            FilterChip(
                                selected = subject == s.name,
                                onClick = { subject = s.name },
                                label = { Text(s.shortName) }
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = totalTests,
                            onValueChange = { totalTests = it.filter(Char::isDigit) },
                            label = { Text("Toplam Test") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = totalQuestions,
                            onValueChange = { totalQuestions = it.filter(Char::isDigit) },
                            label = { Text("Toplam Soru") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (title.isBlank()) {
                        titleError = "Lütfen kitap adını girin."
                    } else {
                        onAddBook(
                            title,
                            publisher,
                            subject,
                            (totalTests.toIntOrNull() ?: 20).coerceAtLeast(1),
                            (totalQuestions.toIntOrNull() ?: 400).coerceAtLeast(1)
                        )
                        showAddDialog = false
                    }
                }) { Text("Kaydet") }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) { Text("İptal") }
            }
        )
    }

    editingBook?.let { book ->
        var completedTests by remember(book.id) { mutableStateOf(book.completedTests.toString()) }
        var solvedQuestions by remember(book.id) { mutableStateOf(book.solvedQuestions.toString()) }

        AlertDialog(
            onDismissRequest = { editingBook = null },
            title = { Text("İlerleme Güncelle") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(book.title, style = MaterialTheme.typography.titleSmall)
                    OutlinedTextField(
                        value = completedTests,
                        onValueChange = { completedTests = it.filter(Char::isDigit) },
                        label = { Text("Çözülen Test (Maks ${book.totalTests})") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = solvedQuestions,
                        onValueChange = { solvedQuestions = it.filter(Char::isDigit) },
                        label = { Text("Çözülen Soru (Maks ${book.totalQuestions})") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onUpdateProgress(
                        book,
                        completedTests.toIntOrNull() ?: book.completedTests,
                        solvedQuestions.toIntOrNull() ?: book.solvedQuestions
                    )
                    editingBook = null
                }) { Text("Güncelle") }
            },
            dismissButton = {
                TextButton(onClick = { editingBook = null }) { Text("Vazgeç") }
            }
        )
    }
}
