package com.satyamai.app

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.DateFormat
import java.util.Date

private val Background = Color(0xFF171326)
private val CardBackground = Color(0xFF2A223D)
private val Lavender = Color(0xFFDAB4F2)
private val SoftPink = Color(0xFFF2C4E0)
private val Muted = Color(0xFFB8A9C9)
private const val IDENTITY_REPLY = "Mujhe Satyam Nishad ne banaya hai."

@Composable
fun SatyamAITheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = androidx.compose.material3.darkColorScheme(
            primary = Lavender,
            secondary = SoftPink,
            background = Background,
            surface = CardBackground,
            onPrimary = Background,
            onBackground = Color.White,
            onSurface = Color.White
        ),
        content = content
    )
}

@Composable
fun SatyamAIApp(
    store: LocalStore,
    credentialStore: SecureCredentialStore,
    onSync: (SupabaseConfig, (Result<Unit>) -> Unit) -> Unit
) {
    val summaries = remember {
        mutableStateListOf<CallSummary>().apply { addAll(store.listSummaries()) }
    }
    var settings by remember { mutableStateOf(store.getVoiceSettings()) }
    var selectedTab by remember { mutableStateOf("Chats") }
    var selectedSummaryId by remember { mutableStateOf<String?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var showCredentialsDialog by remember { mutableStateOf(false) }
    var isSyncing by remember { mutableStateOf(false) }
    var syncMessage by remember { mutableStateOf("") }

    fun refreshSummaries() {
        summaries.clear()
        summaries.addAll(store.listSummaries())
    }

    fun syncNow() {
        if (isSyncing) return
        val config = try {
            credentialStore.load()
        } catch (error: Exception) {
            syncMessage = error.message ?: "Could not read the encrypted Supabase credentials."
            return
        }
        if (config == null) {
            syncMessage = "Add your Supabase connection details before syncing."
            showCredentialsDialog = true
            return
        }
        isSyncing = true
        syncMessage = "Syncing private data…"
        onSync(config) { result ->
            isSyncing = false
            syncMessage = result.fold(
                onSuccess = {
                    refreshSummaries()
                    "Sync complete. Your data remains protected by owner-scoped policies."
                },
                onFailure = { it.message ?: "Supabase sync failed." }
            )
        }
    }

    val selectedSummary = summaries.firstOrNull { it.id == selectedSummaryId }
    Scaffold(
        containerColor = Background,
        bottomBar = {
            NavigationBar(containerColor = CardBackground) {
                NavigationBarItem(
                    selected = selectedTab == "Chats",
                    onClick = {
                        selectedTab = "Chats"
                        selectedSummaryId = null
                    },
                    icon = { Icon(Icons.Default.ChatBubbleOutline, contentDescription = null) },
                    label = { Text("Chats") }
                )
                NavigationBarItem(
                    selected = selectedTab == "You",
                    onClick = {
                        selectedTab = "You"
                        selectedSummaryId = null
                    },
                    icon = { Icon(Icons.Default.Settings, contentDescription = null) },
                    label = { Text("You") }
                )
            }
        }
    ) { contentPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(contentPadding)
                .padding(horizontal = 20.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp, bottom = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (selectedSummary != null) {
                    IconButton(onClick = { selectedSummaryId = null }) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back to chats", tint = Lavender)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(selectedSummary.title, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                        Text(selectedSummary.contact, fontSize = 13.sp, color = Muted)
                    }
                } else {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            if (selectedTab == "Chats") "Chats" else "You",
                            fontSize = 27.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            if (selectedTab == "Chats") "Your private call notes and summaries"
                            else "Make your assistant feel like you",
                            fontSize = 13.sp,
                            color = Muted,
                            modifier = Modifier.padding(top = 3.dp)
                        )
                    }
                    if (selectedTab == "Chats") {
                        IconButton(onClick = { showCreateDialog = true }) {
                            Icon(Icons.Default.Add, contentDescription = "Add a call summary", tint = Lavender)
                        }
                    }
                }
            }

            when {
                selectedSummary != null -> SummaryDetail(
                    item = selectedSummary,
                    onUpdate = { updated ->
                        store.updateSummary(updated)
                        refreshSummaries()
                    },
                    onSaveToggle = {
                        store.updateSummary(selectedSummary.copy(isSaved = !selectedSummary.isSaved))
                        refreshSummaries()
                    },
                    onDelete = {
                        store.deleteSummary(selectedSummary.id)
                        selectedSummaryId = null
                        refreshSummaries()
                    }
                )
                selectedTab == "Chats" -> ChatsScreen(
                    summaries = summaries,
                    onOpen = { selectedSummaryId = it.id },
                    onCreate = { showCreateDialog = true }
                )
                else -> YouScreen(
                    settings = settings,
                    onSettingsChange = {
                        settings = it
                        store.saveVoiceSettings(it)
                    },
                    onOpenCredentials = {
                        syncMessage = ""
                        showCredentialsDialog = true
                    },
                    onSync = ::syncNow,
                    isSyncing = isSyncing,
                    syncMessage = syncMessage
                )
            }
        }
    }

    if (showCreateDialog) {
        CreateSummaryDialog(
            onDismiss = { showCreateDialog = false },
            onCreate = { contact, summary, incoming ->
                store.createSummary(contact, summary, incoming)
                refreshSummaries()
                showCreateDialog = false
            }
        )
    }
    if (showCredentialsDialog) {
        CredentialsDialog(
            onDismiss = { showCredentialsDialog = false },
            onSave = { config ->
                val validated = SupabaseSync.validate(config)
                credentialStore.save(validated)
                syncMessage = "Connection details encrypted and saved on this device."
                showCredentialsDialog = false
            },
            onError = { syncMessage = it }
        )
    }
}

@Composable
private fun ChatsScreen(
    summaries: List<CallSummary>,
    onOpen: (CallSummary) -> Unit,
    onCreate: () -> Unit
) {
    var showSavedOnly by remember { mutableStateOf(false) }
    Column(modifier = Modifier.fillMaxSize()) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = !showSavedOnly,
                onClick = { showSavedOnly = false },
                label = { Text("All chats") }
            )
            FilterChip(
                selected = showSavedOnly,
                onClick = { showSavedOnly = true },
                label = { Text("Saved") },
                leadingIcon = { Icon(Icons.Default.Bookmark, contentDescription = null, modifier = Modifier.size(16.dp)) }
            )
        }
        Spacer(Modifier.height(8.dp))
        val visible = summaries.filter { !showSavedOnly || it.isSaved }
        if (visible.isEmpty()) {
            EmptyChats(onCreate)
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(visible, key = { it.id }) { item ->
                    SummaryCard(item = item, onClick = { onOpen(item) })
                }
            }
        }
    }
}

@Composable
private fun EmptyChats(onCreate: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(bottom = 48.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(76.dp)
                .clip(CircleShape)
                .background(Lavender.copy(alpha = 0.13f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.ChatBubbleOutline, contentDescription = null, tint = Lavender, modifier = Modifier.size(34.dp))
        }
        Text("Your chats will live here", fontSize = 20.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 18.dp))
        Text(
            "Create a private call note now. Connected call summaries and transcripts can appear here when a supported call service is added.",
            color = Muted,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            modifier = Modifier.padding(top = 8.dp, bottom = 18.dp)
        )
        Button(onClick = onCreate) { Text("Add a call summary") }
    }
}

@Composable
private fun SummaryCard(item: CallSummary, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = CardBackground)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(Lavender.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(item.contact.take(1).uppercase(), color = Lavender, fontWeight = FontWeight.Bold)
                }
                Column(modifier = Modifier.weight(1f).padding(start = 12.dp)) {
                    Text(item.title, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        "${if (item.isIncoming) "Incoming" else "Call note"} · ${formatDate(item.occurredAt)}",
                        color = Muted,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(top = 3.dp)
                    )
                }
                if (item.isSaved) Icon(Icons.Default.Bookmark, contentDescription = "Saved", tint = Lavender)
            }
            Text(
                item.summary.ifBlank { "No summary added yet. Tap to view details." },
                color = Color(0xFFE0D9E8),
                fontSize = 14.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 12.dp)
            )
            if (item.actions.isNotEmpty()) {
                Text(
                    "${item.actions.size} follow-up action${if (item.actions.size == 1) "" else "s"}",
                    color = Lavender,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(top = 10.dp)
                )
            }
        }
    }
}

@Composable
private fun SummaryDetail(
    item: CallSummary,
    onUpdate: (CallSummary) -> Unit,
    onSaveToggle: () -> Unit,
    onDelete: () -> Unit
) {
    var summaryText by remember(item.id) { mutableStateOf(item.summary) }
    var transcriptText by remember(item.id) { mutableStateOf(item.transcript) }
    var actionsText by remember(item.id) { mutableStateOf(item.actions.joinToString("\n")) }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 20.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "${if (item.isIncoming) "Incoming call" else "Call note"}  ·  ${formatDate(item.occurredAt)}",
                color = Muted,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onSaveToggle) {
                Icon(
                    if (item.isSaved) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                    contentDescription = if (item.isSaved) "Remove from saved" else "Save chat",
                    tint = Lavender
                )
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Default.DeleteOutline, contentDescription = "Delete summary", tint = SoftPink)
            }
        }
        DetailSection(title = "Summary") {
            OutlinedTextField(
                value = summaryText,
                onValueChange = { summaryText = it },
                modifier = Modifier.fillMaxWidth(),
                minLines = 2,
                label = { Text("Call summary") }
            )
        }
        DetailSection(title = "Transcript") {
            OutlinedTextField(
                value = transcriptText,
                onValueChange = { transcriptText = it },
                modifier = Modifier.fillMaxWidth(),
                minLines = 4,
                label = { Text("Transcript") },
                placeholder = { Text("Add or paste a consented transcript") }
            )
        }
        DetailSection(title = "Actions") {
            OutlinedTextField(
                value = actionsText,
                onValueChange = { actionsText = it },
                modifier = Modifier.fillMaxWidth(),
                minLines = 2,
                label = { Text("One follow-up action per line") }
            )
        }
        Button(
            onClick = {
                onUpdate(
                    item.copy(
                        summary = summaryText.trim(),
                        transcript = transcriptText.trim(),
                        actions = actionsText.lines().map { it.trim() }.filter { it.isNotEmpty() }
                    )
                )
            },
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp)
        ) { Text("Save changes") }
        PrivacyCard()
    }
}

@Composable
private fun DetailSection(title: String, content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = CardBackground)
    ) {
        Column(modifier = Modifier.padding(17.dp)) {
            Text(title, color = Lavender, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(bottom = 10.dp))
            content()
        }
    }
}

@Composable
private fun YouScreen(
    settings: VoiceSettings,
    onSettingsChange: (VoiceSettings) -> Unit,
    onOpenCredentials: () -> Unit,
    onSync: () -> Unit,
    isSyncing: Boolean,
    syncMessage: String
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 24.dp)
    ) {
        SectionHeading("Voice & language", "Choose how your assistant should sound.")
        SettingsCard {
            Text("Language", fontWeight = FontWeight.Medium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
                listOf("Hindi", "Hinglish", "English").forEach { language ->
                    FilterChip(
                        selected = settings.language == language,
                        onClick = { onSettingsChange(settings.copy(language = language)) },
                        label = { Text(language) }
                    )
                }
            }
            Text("Voice style", fontWeight = FontWeight.Medium, modifier = Modifier.padding(top = 10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
                listOf("Soft & caring", "Calm & clear").forEach { voice ->
                    FilterChip(
                        selected = settings.voice == voice,
                        onClick = { onSettingsChange(settings.copy(voice = voice)) },
                        label = { Text(voice) }
                    )
                }
            }
        }

        SectionHeading("Assistant instructions", "Personalize tone and preferences for future connected sessions.")
        SettingsCard {
            OutlinedTextField(
                value = settings.assistantInstructions,
                onValueChange = { onSettingsChange(settings.copy(assistantInstructions = it)) },
                modifier = Modifier.fillMaxWidth(),
                minLines = 3,
                label = { Text("Your instructions") },
                placeholder = { Text("For example: Keep replies brief and warm.") }
            )
            Text(
                "Identity rule (fixed): if asked who created, built, or made you, reply exactly:",
                color = Muted,
                fontSize = 12.sp,
                modifier = Modifier.padding(top = 12.dp)
            )
            Text(IDENTITY_REPLY, color = Lavender, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 4.dp))
        }

        SectionHeading("Privacy & sync", "Your notes stay on this device unless you configure sync.")
        SettingsCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Lock, contentDescription = null, tint = Lavender)
                Spacer(Modifier.width(10.dp))
                Column {
                    Text("Private storage", fontWeight = FontWeight.SemiBold)
                    Text("SQLite cache and app-private recordings folder", color = Muted, fontSize = 12.sp)
                }
            }
            Text(
                "Recording is off. Call recording and live telephony need a supported provider, clear disclosure, and consent.",
                color = Muted,
                fontSize = 13.sp,
                lineHeight = 19.sp,
                modifier = Modifier.padding(top = 12.dp)
            )
            OutlinedButton(onClick = onOpenCredentials, modifier = Modifier.fillMaxWidth().padding(top = 14.dp)) {
                Text("Configure Supabase")
            }
            Button(
                onClick = onSync,
                enabled = !isSyncing,
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
            ) {
                Icon(Icons.Default.Sync, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(if (isSyncing) "Syncing…" else "Sync now")
            }
            if (syncMessage.isNotBlank()) {
                Text(syncMessage, color = Lavender, fontSize = 12.sp, lineHeight = 17.sp, modifier = Modifier.padding(top = 10.dp))
            }
        }
        Text(
            "SATYAM AI is an incoming-call assistant prototype. This app does not answer cellular calls or record audio by itself.",
            color = Muted,
            fontSize = 12.sp,
            lineHeight = 17.sp,
            modifier = Modifier.padding(top = 14.dp, bottom = 8.dp)
        )
    }
}

@Composable
private fun SectionHeading(title: String, subtitle: String) {
    Column(modifier = Modifier.padding(top = 12.dp, bottom = 8.dp)) {
        Text(title, color = Lavender, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
        Text(subtitle, color = Muted, fontSize = 12.sp, modifier = Modifier.padding(top = 2.dp))
    }
}

@Composable
private fun SettingsCard(content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = CardBackground)
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) { content() }
    }
}

@Composable
private fun PrivacyCard() {
    Card(
        modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
        colors = CardDefaults.cardColors(containerColor = Lavender.copy(alpha = 0.11f))
    ) {
        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Lock, contentDescription = null, tint = Lavender)
            Text(
                "Stored in this app's private data area. Sync only sends rows allowed by your Supabase account's owner policy.",
                color = Muted,
                fontSize = 12.sp,
                lineHeight = 17.sp,
                modifier = Modifier.padding(start = 10.dp)
            )
        }
    }
}

@Composable
private fun CreateSummaryDialog(
    onDismiss: () -> Unit,
    onCreate: (String, String, Boolean) -> Unit
) {
    var contact by remember { mutableStateOf("") }
    var summary by remember { mutableStateOf("") }
    var incoming by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add a call summary") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = contact, onValueChange = { contact = it }, label = { Text("Contact or title") }, singleLine = true)
                OutlinedTextField(value = summary, onValueChange = { summary = it }, label = { Text("Summary or notes") }, minLines = 3)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = incoming, onCheckedChange = { incoming = it })
                    Text("Mark as incoming-call summary")
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onCreate(contact, summary, incoming) },
                enabled = contact.isNotBlank()
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun CredentialsDialog(
    onDismiss: () -> Unit,
    onSave: (SupabaseConfig) -> Unit,
    onError: (String) -> Unit
) {
    var projectUrl by remember { mutableStateOf("") }
    var anonKey by remember { mutableStateOf("") }
    var accessToken by remember { mutableStateOf("") }
    var ownerId by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Supabase connection") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(440.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    "Use your project's HTTPS URL, public anon key, a signed-in user's access token, and that user's UUID. Values are encrypted with Android Keystore.",
                    color = Muted,
                    fontSize = 12.sp,
                    lineHeight = 17.sp
                )
                OutlinedTextField(projectUrl, { projectUrl = it }, label = { Text("Project URL") }, singleLine = true)
                OutlinedTextField(anonKey, { anonKey = it }, label = { Text("Anon/public key") }, singleLine = true)
                OutlinedTextField(accessToken, { accessToken = it }, label = { Text("User access token") }, singleLine = true)
                OutlinedTextField(ownerId, { ownerId = it }, label = { Text("Authenticated owner UUID") }, singleLine = true)
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    try {
                        onSave(SupabaseSync.validate(SupabaseConfig(projectUrl, anonKey, accessToken, ownerId)))
                    } catch (error: Exception) {
                        onError(error.message ?: "Could not save Supabase configuration.")
                    }
                }
            ) { Text("Encrypt & save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

private fun formatDate(timestamp: Long): String =
    DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(timestamp))
