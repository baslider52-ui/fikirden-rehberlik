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
    onToggleTeacher: (classId: String, teacherId: String) -> Unit,
    onRemoveStudent: (classId: String, studentId: String) -> Unit,
    onUploadBulkExam: (classId: String, publisher: String, booklet: String, date: String, type: String, nets: Map<String, Double>) -> Unit
) {
    var showCreateCourseDialog by remember { mutableStateOf(false) }
    var showCreateClassDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        when (tabIndex) {
            0 -> {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = state.managedCourse?.name ?: "Kurs Yönetim Paneli",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Bu panel yalnızca yetkili kurs yöneticilerine açıktır.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (state.managedCourse == null) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Outlined.Domain,
                            title = "Henüz kurs oluşturulmadı",
                            description = "Sınıf oluşturmak, katılım kodu üretmek ve toplu deneme yönetmek için önce kurumunuzu tanımlayın.",
                            action = {
                                Button(
                                    onClick = { showCreateCourseDialog = true },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary),
                                    modifier = Modifier.testTag("create_course_button")
                                ) {
                                    Text("Kurs Oluştur")
                                }
                            }
                        )
                    }
                } else {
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
                                value = "${state.courseClasses.sumOf { it.studentCount }}",
                                subtitle = "Kayıtlı öğrenci",
                                icon = Icons.Outlined.EmojiEvents,
                                accentColor = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    if (state.rankings.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Outlined.Groups,
                                title = "Kurs sıralaması henüz oluşmadı",
                                description = "Öğrenciler sınıflara katılıp deneme sonuçları yüklendiğinde sıralama tablosu burada görünecektir."
                            )
                        }
                    } else {
                        item { Text("Kurs İçi Sıralama", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface) }
                        items(state.rankings) { ranked ->
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("#${ranked.courseRank} ${ranked.name}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                                        Text(ranked.className, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Text(
                                        text = "Ort: ${Curriculum.formatNet(ranked.averageNet)}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold
                                    )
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

                                if (state.teachers.isNotEmpty()) {
                                    Text("Atanan Öğretmenler", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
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
}
