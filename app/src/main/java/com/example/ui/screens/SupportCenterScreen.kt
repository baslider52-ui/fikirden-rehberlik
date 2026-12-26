package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.HelpOutline
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SupportAgent
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.SupportMessage
import com.example.model.SupportPriority
import com.example.model.SupportStatus
import com.example.model.SupportTicket
import com.example.ui.FikirdenUiState
import com.example.ui.components.EmptyStateCard
import com.example.ui.theme.IceBlue
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.SkyBlueSoft
import com.example.ui.theme.SuccessContainer
import com.example.ui.theme.OnSuccessContainer
import com.example.ui.theme.WarningContainer
import com.example.ui.theme.OnWarningContainer
import java.text.SimpleDateFormat
import java.util.Locale

private data class FaqItem(val category: String, val question: String, val answer: String)

private val DEFAULT_FAQS = listOf(
    FaqItem(
        "Sınıf yükseltme",
        "Sınıf seviyemi neden kendim değiştiremiyorum?",
        "Akademik kayıt güvenliği ve deneme sıralamalarının doğruluğu için sınıf seviyeleri yılda bir kez otomatik olarak yükseltilir. Hatalı bir sınıf kaydı varsa destek talebi açarak düzeltme talep edebilirsiniz."
    ),
    FaqItem(
        "Rehberlik randevuları",
        "Rehber öğretmenimle nasıl randevu alırım?",
        "Kursunuza bağlıysanız Konular / Kurs sekmesinden atanmış rehber öğretmeninizin uygun saatlerini seçerek randevu talebi gönderebilirsiniz. Görüşme notlarınız kesinlikle gizlidir ve branş öğretmenleriyle paylaşılmaz."
    ),
    FaqItem(
        "Kurs işlemleri",
        "Kursuma veya sınıfıma nasıl katılırım?",
        "Profil sekmesindeki 'Kurs Katılım Kodu' alanına kurs yöneticinizin verdiği kodu girerek sınıfınıza katılabilirsiniz. Öğretmenler için ayrı öğretmen katılım kodu kullanılır."
    ),
    FaqItem(
        "Bildirimler",
        "Bildirimler ne zaman ulaşır?",
        "Yeni ödev, duyuru, deneme sonucu, randevu güncellemesi ve destek yanıtları uygulama açıkken anlık olarak düşer. Planlı denemeler için yerel cihaz hatırlatmaları otomatik kurulur. Uygulama kapalıyken anlık push bildirimi sunucu tarafı Cloud Function yapılandırmasına bağlıdır."
    ),
    FaqItem(
        "Hesap ve gizlilik",
        "Özel soru analizlerimi velim veya öğretmenim görebilir mi?",
        "Hayır. AI Koç sohbet geçmişiniz ve yüklediğiniz özel soru görselleri yalnızca size özeldir. Veli ve öğretmenler yalnızca genel deneme netlerini ve konu başarı özetlerini görebilir."
    ),
    FaqItem(
        "Teknik problemler",
        "Bir hata ile karşılaştım, ne yapmalıyım?",
        "Aşağıdaki 'Yeni Talep' butonuna dokunarak ekran adı ve kısa açıklama ile destek talebi oluşturabilirsiniz. Talep kodunuzla (FRD-XXXX) canlı yanıt alabilirsiniz."
    )
)

private val SUPPORT_CATEGORIES = listOf(
    "Teknik problemler",
    "Kurs işlemleri",
    "Öğretmen ve sınıf ataması",
    "Rehberlik randevuları",
    "Sınıf yükseltme",
    "Bildirimler",
    "Hesap ve gizlilik"
)

@Composable
fun SupportCenterScreen(
    state: FikirdenUiState,
    onOpenTicket: (String?) -> Unit,
    onCreateTicket: (category: String, title: String, description: String) -> Unit,
    onSendMessage: (SupportTicket, String) -> Unit,
    onBack: () -> Unit
) {
    val activeTicket = state.activeSupportTicket
    if (activeTicket != null) {
        BackHandler { onOpenTicket(null) }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(IceBlue)
        ) {
            Surface(color = PureWhite, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { onOpenTicket(null) }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Geri")
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(activeTicket.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = NavyDeep)
                        Text("${activeTicket.ticketCode} • ${activeTicket.parsedStatus.label}", style = MaterialTheme.typography.bodySmall, color = InkSecondary)
                    }
                }
            }
            SupportTicketChatPanel(
                ticket = activeTicket,
                messages = state.supportMessages,
                isAdmin = false,
                onSend = { text -> onSendMessage(activeTicket, text) },
                onUpdateStatus = null,
                modifier = Modifier.weight(1f)
            )
        }
        return
    }

    BackHandler { onBack() }

    var selectedTab by remember { mutableIntStateOf(0) }
    var faqSearch by remember { mutableStateOf("") }
    var expandedFaqIdx by remember { mutableIntStateOf(-1) }
    var showCreateDialog by remember { mutableStateOf(false) }

    val filteredFaqs = remember(faqSearch) {
        val q = faqSearch.trim().lowercase()
        if (q.isBlank()) DEFAULT_FAQS
        else DEFAULT_FAQS.filter {
            it.question.lowercase().contains(q) || it.answer.lowercase().contains(q) || it.category.lowercase().contains(q)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(IceBlue)
            .testTag("support_center_screen")
    ) {
        Surface(color = PureWhite, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onBack, modifier = Modifier.testTag("support_back_button")) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Geri")
                        }
                        Column {
                            Text("Destek Merkezi", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = NavyDeep)
                            Text("Sık sorulan sorular ve canlı destek talepleri", style = MaterialTheme.typography.bodySmall, color = InkSecondary)
                        }
                    }
                    Button(
                        onClick = { showCreateDialog = true },
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier
                            .padding(end = 8.dp)
                            .testTag("support_new_ticket_button")
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Talep")
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        label = { Text("Taleplerim (${state.supportTickets.size})") }
                    )
                    FilterChip(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        label = { Text("Yardım & SSS") }
                    )
                }
            }
        }

        if (!state.globalConfig.supportEnabled) {
            Surface(
                color = WarningContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    "Destek talebi oluşturma şu anda geliştirici tarafından geçici olarak kapatılmıştır.",
                    modifier = Modifier.padding(12.dp),
                    color = OnWarningContainer,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (selectedTab == 0) {
                if (state.supportTickets.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Outlined.SupportAgent,
                            title = "Henüz destek talebiniz yok",
                            description = "Teknik sorun, sınıf düzeltme veya öneri için yeni bir talep oluşturarak doğrudan geliştirici ekibe ulaşabilirsiniz.",
                            action = {
                                Button(onClick = { showCreateDialog = true }) {
                                    Text("İlk Talebi Oluştur")
                                }
                            }
                        )
                    }
                } else {
                    items(state.supportTickets, key = { it.id }) { t ->
                        SupportTicketRowCard(ticket = t, isAdmin = false, onClick = { onOpenTicket(t.id) })
                    }
                }
            } else {
                item {
                    OutlinedTextField(
                        value = faqSearch,
                        onValueChange = { faqSearch = it },
                        label = { Text("Sorular içinde ara...") },
                        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                items(filteredFaqs.size) { idx ->
                    val faq = filteredFaqs[idx]
                    val expanded = expandedFaqIdx == idx
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { expandedFaqIdx = if (expanded) -1 else idx },
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = PureWhite),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Outlined.HelpOutline, contentDescription = null, tint = RoyalBlue, modifier = Modifier.size(18.dp))
                                    Text(faq.question, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = NavyDeep)
                                }
                                Icon(
                                    if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                    contentDescription = null,
                                    tint = InkSecondary
                                )
                            }
                            if (expanded) {
                                Text(faq.answer, style = MaterialTheme.typography.bodySmall, color = InkSecondary)
                                Text(faq.category, style = MaterialTheme.typography.labelSmall, color = RoyalBlue)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        var category by remember { mutableStateOf(SUPPORT_CATEGORIES.first()) }
        var title by remember { mutableStateOf("") }
        var description by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text("Yeni Destek Talebi") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Kategori", style = MaterialTheme.typography.labelMedium, color = InkSecondary)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SUPPORT_CATEGORIES.forEach { cat ->
                            FilterChip(
                                selected = category == cat,
                                onClick = { category = cat },
                                label = { Text(cat, maxLines = 1) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Başlık") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = { Text("Sorununuz veya talebiniz") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onCreateTicket(category, title, description)
                        showCreateDialog = false
                    },
                    enabled = title.isNotBlank() && description.isNotBlank() && state.globalConfig.supportEnabled
                ) { Text("Gönder") }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) { Text("İptal") }
            }
        )
    }
}

@Composable
fun SupportTicketRowCard(
    ticket: SupportTicket,
    isAdmin: Boolean,
    onClick: () -> Unit
) {
    val isUnread = if (isAdmin) ticket.unreadForAdmin else ticket.unreadForUser
    val statusBg = when (ticket.parsedStatus) {
        SupportStatus.RESOLVED, SupportStatus.CLOSED -> SuccessContainer
        SupportStatus.NEW -> WarningContainer
        else -> SkyBlueSoft
    }
    val statusFg = when (ticket.parsedStatus) {
        SupportStatus.RESOLVED, SupportStatus.CLOSED -> OnSuccessContainer
        SupportStatus.NEW -> OnWarningContainer
        else -> RoyalBlue
    }
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = PureWhite),
        border = BorderStroke(if (isUnread) 1.5.dp else 1.dp, if (isUnread) RoyalBlue else MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(ticket.ticketCode, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = RoyalBlue)
                Surface(color = statusBg, shape = RoundedCornerShape(999.dp)) {
                    Text(
                        ticket.parsedStatus.label,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = statusFg
                    )
                }
            }
            Text(ticket.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = NavyDeep)
            Text(
                text = if (isAdmin) "${ticket.userName} (${ticket.userEmail}) • ${ticket.category}" else ticket.category,
                style = MaterialTheme.typography.bodySmall,
                color = InkSecondary
            )
            if (isUnread) {
                Text(
                    text = if (isAdmin) "Yeni mesaj var" else "Yanıt geldi",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = RoyalBlue
                )
            }
        }
    }
}

@Composable
fun SupportTicketChatPanel(
    ticket: SupportTicket,
    messages: List<SupportMessage>,
    isAdmin: Boolean,
    onSend: (String) -> Unit,
    onUpdateStatus: ((SupportStatus, SupportPriority) -> Unit)?,
    modifier: Modifier = Modifier
) {
    var draft by remember { mutableStateOf("") }
    val fmt = remember { SimpleDateFormat("dd MMM · HH:mm", Locale.forLanguageTag("tr-TR")) }

    Column(modifier = modifier.fillMaxWidth()) {
        if (isAdmin && onUpdateStatus != null) {
            Surface(color = PureWhite, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Durum Güncelle (${ticket.userName} • ${ticket.category})", style = MaterialTheme.typography.labelMedium, color = InkSecondary)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SupportStatus.entries.forEach { st ->
                            FilterChip(
                                selected = ticket.parsedStatus == st,
                                onClick = { onUpdateStatus(st, ticket.parsedPriority) },
                                label = { Text(st.label) }
                            )
                        }
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(messages, key = { it.id.ifBlank { "${it.senderId}_${it.text.hashCode()}" } }) { msg ->
                val isMine = if (isAdmin) msg.isFromAdmin else !msg.isFromAdmin
                val timeStr = msg.createdAt?.toDate()?.let { fmt.format(it) }.orEmpty()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start
                ) {
                    Surface(
                        color = if (isMine) NavyDeep else PureWhite,
                        shape = RoundedCornerShape(14.dp),
                        border = if (isMine) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.widthIn(max = 290.dp)
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = msg.senderName.ifBlank { if (msg.isFromAdmin) "Geliştirici" else "Kullanıcı" },
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (isMine) SkyBlueSoft else RoyalBlue
                            )
                            Text(
                                text = msg.text,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isMine) PureWhite else NavyDeep
                            )
                            if (timeStr.isNotBlank()) {
                                Text(
                                    text = timeStr,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isMine) PureWhite.copy(alpha = 0.7f) else InkSecondary
                                )
                            }
                        }
                    }
                }
            }
        }

        Surface(
            color = PureWhite,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    placeholder = { Text("Yanıtınızı yazın...") },
                    maxLines = 3,
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = {
                        if (draft.isNotBlank()) {
                            onSend(draft)
                            draft = ""
                        }
                    },
                    enabled = draft.isNotBlank(),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = NavyDeep),
                    modifier = Modifier.height(48.dp)
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Gönder", modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}
