package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material3.OutlinedButton
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import com.example.core.QrHelper
import com.example.ui.theme.SemanticColors
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning
import kotlinx.coroutines.launch
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.FamilyRestroom
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.School
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.Curriculum
import com.example.model.GradeStage
import com.example.model.UserRole
import com.example.ui.theme.PureWhite
import androidx.compose.material3.Surface

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingScreen(
    initialName: String,
    isLoading: Boolean,
    errorMessage: String?,
    onComplete: (
        displayName: String,
        role: UserRole,
        gradeLevel: Int,
        courseCode: String,
        parentLinkCode: String,
        teacherBranch: String,
        teacherJoinCode: String
    ) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var displayName by remember { mutableStateOf(initialName) }
    LaunchedEffect(initialName) {
        if (displayName.isBlank() && initialName.isNotBlank()) {
            displayName = initialName
        }
    }
    var selectedRole by remember { mutableStateOf(UserRole.STUDENT) }
    var selectedStage by remember { mutableStateOf(GradeStage.HIGH_SCHOOL) }
    var selectedGrade by remember { mutableIntStateOf(12) }
    var optionalCourseCode by remember { mutableStateOf("") }
    var parentLinkCode by remember { mutableStateOf("") }
    var parentScanError by remember { mutableStateOf<String?>(null) }
    var teacherBranch by remember { mutableStateOf("") }
    var teacherJoinCode by remember { mutableStateOf("") }
    var showInstitutionRoles by remember { mutableStateOf(false) }

    val galleryQrLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val decoded = QrHelper.decodeQrFromUri(context, uri)
                if (!decoded.isNullOrBlank()) {
                    parentLinkCode = QrHelper.parseLinkCode(decoded)
                    parentScanError = null
                } else {
                    parentScanError = "Görselde geçerli bir QR kod bulunamadı."
                }
            }
        }
    }

    fun startParentQrScan() {
        parentScanError = null
        try {
            GmsBarcodeScanning.getClient(context).startScan()
                .addOnSuccessListener { barcode ->
                    val raw = barcode.rawValue
                    if (!raw.isNullOrBlank()) {
                        parentLinkCode = QrHelper.parseLinkCode(raw)
                        parentScanError = null
                    }
                }
                .addOnFailureListener {
                    parentScanError = "Kamera tarayıcısı açılamadı. Galeriden QR seçebilir veya kodu yazabilirsiniz."
                }
        } catch (_: Exception) {
            parentScanError = "QR tarayıcı başlatılamadı. Kodu elle girebilirsiniz."
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier.widthIn(max = 560.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = PureWhite,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.logo_fikirden_rehberlik),
                        contentDescription = stringResource(R.string.app_name),
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .size(44.dp)
                            .padding(4.dp)
                    )
                }
                Column {
                    Text(
                        text = "Hesap Kurulumu",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Rolünüzü seçerek profilinizi tamamlayın.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            OutlinedTextField(
                value = displayName,
                onValueChange = { displayName = it },
                label = { Text("Ad Soyad") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("onboarding_name_input")
            )

            Text(
                text = "Öğrenci veya Veli Kaydı",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onBackground
            )

            listOf(UserRole.STUDENT, UserRole.PARENT).forEach { role ->
                OnboardingRoleCard(
                    role = role,
                    isSelected = selectedRole == role,
                    onClick = { selectedRole = role }
                )
            }

            // Secondary expandable section for Teacher & Course Manager roles
            TextButton(
                onClick = { showInstitutionRoles = !showInstitutionRoles },
                modifier = Modifier.testTag("toggle_institution_roles_button")
            ) {
                Text(
                    text = "Öğretmen veya Kurs Yöneticisi misiniz?",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Icon(
                    imageVector = if (showInstitutionRoles) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            }

            AnimatedVisibility(visible = showInstitutionRoles || selectedRole == UserRole.TEACHER || selectedRole == UserRole.COURSE_MANAGER) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    listOf(UserRole.TEACHER, UserRole.COURSE_MANAGER).forEach { role ->
                        OnboardingRoleCard(
                            role = role,
                            isSelected = selectedRole == role,
                            onClick = { selectedRole = role }
                        )
                    }
                }
            }

            AnimatedVisibility(visible = selectedRole == UserRole.STUDENT) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Sınıf Seviyeniz",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        FilterChip(
                            selected = selectedStage == GradeStage.MIDDLE_SCHOOL,
                            onClick = {
                                selectedStage = GradeStage.MIDDLE_SCHOOL
                                if (selectedGrade !in 5..8) selectedGrade = 8
                            },
                            label = {
                                Text(
                                    text = "Ortaokul (5-8)",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("stage_middle_chip")
                        )
                        FilterChip(
                            selected = selectedStage == GradeStage.HIGH_SCHOOL,
                            onClick = {
                                selectedStage = GradeStage.HIGH_SCHOOL
                                if (selectedGrade !in 9..12) selectedGrade = 12
                            },
                            label = {
                                Text(
                                    text = "Lise (9-12)",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("stage_high_chip")
                        )
                    }

                    val grades = if (selectedStage == GradeStage.MIDDLE_SCHOOL) listOf(5, 6, 7, 8) else listOf(9, 10, 11, 12)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        grades.forEach { g ->
                            FilterChip(
                                selected = selectedGrade == g,
                                onClick = { selectedGrade = g },
                                label = { Text("$g. Sınıf") }
                            )
                        }
                    }

                    val subjects = remember(selectedGrade) {
                        Curriculum.subjectsForGrade(selectedGrade).joinToString(", ") { it.shortName }
                    }
                    Text(
                        text = "Dersler: $subjects",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    OutlinedTextField(
                        value = optionalCourseCode,
                        onValueChange = { optionalCourseCode = it.uppercase() },
                        label = { Text("Kurs Katılım Kodu (İsteğe bağlı)") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("onboarding_course_code_input")
                    )
                }
            }

            AnimatedVisibility(visible = selectedRole == UserRole.PARENT) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = PureWhite),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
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
                            Icon(Icons.Outlined.QrCodeScanner, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Column {
                                Text(
                                    text = "İlk Öğrencinizi Ekleyin",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "İsteğe bağlı — sonra da yeni öğrenci ekleyebilirsiniz.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Button(
                            onClick = { startParentQrScan() },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = PureWhite),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("onboarding_parent_scan_qr_button")
                        ) {
                            Icon(Icons.Outlined.QrCodeScanner, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Öğrenci QR Kodu Tara")
                        }

                        OutlinedButton(
                            onClick = {
                                galleryQrLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            Icon(Icons.Outlined.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Galeriden QR Görseli Seç")
                        }

                        OutlinedTextField(
                            value = parentLinkCode,
                            onValueChange = {
                                parentLinkCode = it.uppercase()
                                parentScanError = null
                            },
                            label = { Text("veya Öğrenci Bağlantı Kodu") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("onboarding_parent_code_input")
                        )

                        if (parentLinkCode.length >= 4) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = SemanticColors.successContainer(),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        Icons.Outlined.CheckCircle,
                                        contentDescription = null,
                                        tint = SemanticColors.successContent(),
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "Kod hazır ($parentLinkCode) — profil oluşturulunca öğrenci eklenecek.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SemanticColors.onSuccessContainer(),
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }

                        if (!parentScanError.isNullOrBlank()) {
                            Text(
                                text = parentScanError.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(visible = selectedRole == UserRole.TEACHER) {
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
                        Text(
                            text = "Öğretmen Bilgileri (İsteğe bağlı)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        OutlinedTextField(
                            value = teacherBranch,
                            onValueChange = { teacherBranch = it },
                            label = { Text("Branş (örn. Matematik, Türkçe)") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = teacherJoinCode,
                            onValueChange = { teacherJoinCode = it.uppercase() },
                            label = { Text("Kurs Öğretmen Katılım Kodu") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("onboarding_teacher_code_input")
                        )
                    }
                }
            }

            if (!errorMessage.isNullOrBlank()) {
                Text(
                    text = errorMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Spacer(Modifier.height(6.dp))

            Button(
                onClick = {
                    onComplete(
                        displayName,
                        selectedRole,
                        if (selectedRole == UserRole.STUDENT) selectedGrade else 0,
                        optionalCourseCode,
                        if (selectedRole == UserRole.PARENT) parentLinkCode else "",
                        if (selectedRole == UserRole.TEACHER) teacherBranch else "",
                        if (selectedRole == UserRole.TEACHER) teacherJoinCode else ""
                    )
                },
                enabled = !isLoading,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("onboarding_continue_button")
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp
                    )
                } else {
                    Text(
                        text = "Profili Oluştur",
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun OnboardingRoleCard(
    role: UserRole,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val icon = when (role) {
        UserRole.STUDENT -> Icons.Outlined.School
        UserRole.PARENT -> Icons.Outlined.FamilyRestroom
        UserRole.TEACHER -> Icons.Outlined.MenuBook
        UserRole.COUNSELOR -> Icons.Outlined.Psychology
        UserRole.COURSE_MANAGER -> Icons.Outlined.AdminPanelSettings
    }
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("role_card_${role.name.lowercase()}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer
            else MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(
            width = if (isSelected) 1.5.dp else 1.dp,
            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = role.label,
                    tint = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = role.label,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = role.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            }
            if (isSelected) {
                Icon(
                    imageVector = Icons.Outlined.CheckCircle,
                    contentDescription = "Seçili",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}
