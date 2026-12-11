package com.nozqan.turkcezeka

import android.Manifest
import android.content.Intent
import android.os.Bundle
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LibraryBooks
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.ThumbDown
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.filled.Token
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Divider
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nozqan.turkcezeka.data.ChatMessage
import com.nozqan.turkcezeka.data.ChatSession
import com.nozqan.turkcezeka.data.KnowledgeDocument
import com.nozqan.turkcezeka.data.MemoryItem
import com.nozqan.turkcezeka.data.TokenUsage
import com.nozqan.turkcezeka.data.UserSettings
import com.nozqan.turkcezeka.ui.AppPage
import com.nozqan.turkcezeka.ui.MainViewModel
import com.nozqan.turkcezeka.ui.MainViewModelFactory
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
        window.setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE)
        setContent {
            val repository = (application as TurkceZekaApplication).repository
            val vm: MainViewModel = viewModel(factory = MainViewModelFactory(repository))
            TurkceZekaApp(vm, repository::hasApiKey)
        }
    }
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
private fun TurkceZekaApp(vm: MainViewModel, hasApiKey: () -> Boolean) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    val page by vm.page.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val error by vm.error.collectAsStateWithLifecycle()
    val toast by vm.toast.collectAsStateWithLifecycle()
    MaterialTheme(
        colorScheme = if (settings.darkTheme) androidx.compose.material3.darkColorScheme(
            primary = Color(0xFF76D7B5), secondary = Color(0xFFAAC9BE)
        ) else androidx.compose.material3.lightColorScheme(
            primary = Color(0xFF176B5B), secondary = Color(0xFF4E665D)
        )
    ) {
        LaunchedEffect(error, toast) {
            val message = error ?: toast
            if (!message.isNullOrBlank()) {
                snackbar.showSnackbar(message)
                if (error != null) vm.clearError() else vm.clearToast()
            }
        }
        Scaffold(
            contentWindowInsets = WindowInsets.navigationBars,
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text("Türkçe Zekâ", fontWeight = FontWeight.SemiBold)
                            Text(
                                if (settings.localMode || settings.provider == "demo") "Yerel demo · cihazda"
                                else "${settings.providerLabel()} · ${settings.model}",
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    },
                    actions = {
                        if (page == AppPage.CHAT) {
                            IconButton(onClick = { vm.navigate(AppPage.CHATS) }) {
                                Icon(Icons.Default.History, contentDescription = "Sohbet geçmişi")
                            }
                            IconButton(onClick = { vm.newChat() }) {
                                Icon(Icons.Default.Add, contentDescription = "Yeni sohbet")
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
                )
            },
            bottomBar = {
                NavigationBar {
                    listOf(AppPage.CHAT, AppPage.CHATS, AppPage.MEMORY, AppPage.KNOWLEDGE, AppPage.USAGE, AppPage.SETTINGS)
                        .forEach { destination ->
                            NavigationBarItem(
                                selected = page == destination,
                                onClick = { vm.navigate(destination) },
                                icon = { Icon(destination.icon(), contentDescription = destination.label) },
                                label = { Text(destination.label, maxLines = 1, fontSize = 9.sp) }
                            )
                        }
                }
            },
            snackbarHost = { SnackbarHost(snackbar) }
        ) { padding ->
            Box(Modifier.fillMaxSize().padding(padding)) {
                when (page) {
                    AppPage.CHAT -> ChatScreen(vm, settings, hasApiKey)
                    AppPage.CHATS -> HistoryScreen(vm)
                    AppPage.MEMORY -> MemoryScreen(vm)
                    AppPage.KNOWLEDGE -> KnowledgeScreen(vm)
                    AppPage.USAGE -> UsageScreen(vm, settings)
                    AppPage.SETTINGS -> SettingsScreen(vm, settings, hasApiKey)
                }
            }
        }
    }
}

private fun AppPage.icon() = when (this) {
    AppPage.CHAT -> Icons.Default.Home
    AppPage.CHATS -> Icons.Default.History
    AppPage.MEMORY -> Icons.Default.FavoriteBorder
    AppPage.KNOWLEDGE -> Icons.Default.LibraryBooks
    AppPage.USAGE -> Icons.Default.Token
    AppPage.SETTINGS -> Icons.Default.Settings
}

@Composable
private fun ChatScreen(vm: MainViewModel, settings: UserSettings, hasApiKey: () -> Boolean) {
    val messages by vm.messages.collectAsStateWithLifecycle()
    val activeChat by vm.activeChat.collectAsStateWithLifecycle()
    val status by vm.status.collectAsStateWithLifecycle()
    val partialAnswer by vm.partialAnswer.collectAsStateWithLifecycle()
    val sending by vm.isSending.collectAsStateWithLifecycle()
    val error by vm.error.collectAsStateWithLifecycle()
    val retry by vm.pendingRetry.collectAsStateWithLifecycle()
    val memorySuggestion by vm.memorySuggestion.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var draft by remember { mutableStateOf("") }
    var memoryMessage by remember { mutableStateOf<ChatMessage?>(null) }
    val attachLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText().take(20_000) }
            }.onSuccess { text ->
                if (text.isNullOrBlank()) draft += "\n[Ek dosyadan metin okunamadı; desteklenen metin dosyası seçin.]"
                else draft += "\n\n--- Eklenen metin ---\n$text"
            }.onFailure { draft += "\n[Dosya açılamadı.]" }
        }
    }
    val speechLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val spoken = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
        if (!spoken.isNullOrBlank()) draft = listOf(draft, spoken).filter(String::isNotBlank).joinToString(" ")
    }
    val micPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted && SpeechRecognizer.isRecognitionAvailable(context)) {
            speechLauncher.launch(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "tr-TR")
                putExtra(RecognizerIntent.EXTRA_PROMPT, "Türkçe konuşun")
            })
        }
    }

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                if (settings.localMode || settings.provider == "demo") "Çevrimdışı demo"
                else if (hasApiKey()) "API anahtarı kayıtlı" else "API anahtarı eksik",
                style = MaterialTheme.typography.labelMedium,
                color = if (settings.localMode || settings.provider == "demo") MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary
            )
            Text("Token: ${messages.sumOf { it.inputTokens + it.outputTokens }}", style = MaterialTheme.typography.labelMedium)
        }
        Divider()
        if (messages.isEmpty()) {
            EmptyChat(onPrompt = { vm.send(it) }, modifier = Modifier.weight(1f))
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                reverseLayout = false,
                contentPadding = androidx.compose.foundation.layout.PaddingValues(12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                items(messages, key = { it.id }) { message ->
                    MessageCard(
                        message,
                        onCopy = { clipboard.setText(AnnotatedString(message.content)) },
                        onShare = {
                            context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"; putExtra(Intent.EXTRA_TEXT, message.content)
                            }, "Yanıtı paylaş"))
                        },
                        onMemory = { memoryMessage = message },
                        onFeedback = { rating -> vm.setFeedback(message, rating) }
                    )
                }
                if (sending && partialAnswer.isNotBlank()) {
                    item(key = "streaming-answer") {
                        MessageCard(
                            ChatMessage("streaming-answer", activeChat, "assistant", partialAnswer, System.currentTimeMillis()),
                            onCopy = { clipboard.setText(AnnotatedString(partialAnswer)) },
                            onShare = {},
                            onMemory = {},
                            onFeedback = {}
                        )
                    }
                }
                if (sending) {
                    item {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                            Text(if (status.isBlank()) "Yanıt hazırlanıyor…" else "$status…", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
        if (error != null) {
            Card(
                Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
            ) {
                Column(Modifier.padding(12.dp)) {
                    Text(error ?: "", color = MaterialTheme.colorScheme.onErrorContainer)
                    if (retry != null) TextButton(onClick = vm::retry) {
                        Icon(Icons.Default.Refresh, null); Spacer(Modifier.width(6.dp)); Text("Yeniden dene")
                    }
                }
            }
        }
        Row(
            Modifier.fillMaxWidth().imePadding().padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            IconButton(onClick = { attachLauncher.launch(arrayOf("text/plain", "text/markdown")) }) {
                Icon(Icons.Default.AttachFile, contentDescription = "Metin veya Markdown ekle")
            }
            IconButton(onClick = {
                if (!SpeechRecognizer.isRecognitionAvailable(context)) {
                    vm.showMessage("Bu cihazda Türkçe konuşma tanıma hizmeti bulunmuyor.")
                } else micPermission.launch(Manifest.permission.RECORD_AUDIO)
            }) {
                Icon(Icons.Default.Mic, contentDescription = "Sesli giriş")
            }
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it.take(40_000) },
                modifier = Modifier.weight(1f),
                placeholder = { Text("Türkçe bir mesaj yaz…") },
                shape = RoundedCornerShape(24.dp),
                maxLines = 5,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = {
                    if (!sending && draft.isNotBlank()) { vm.send(draft); draft = "" }
                })
            )
            FilledIconButton(
                onClick = {
                    if (sending) vm.stop()
                    else if (draft.isNotBlank()) { vm.send(draft); draft = "" }
                },
                enabled = sending || draft.isNotBlank(),
                modifier = Modifier.size(48.dp)
            ) {
                Icon(if (sending) Icons.Default.Stop else Icons.Default.Send,
                    contentDescription = if (sending) "Yanıtı durdur" else "Mesajı gönder")
            }
        }
    }
    memoryMessage?.let { message ->
        MemoryDialog(
            initial = message.content.take(1000),
            onDismiss = { memoryMessage = null },
            onSave = { content, category, source, confidence ->
                vm.saveMemory(content, category, source, confidence)
                memoryMessage = null
            }
        )
    }
    memorySuggestion?.let { suggestion ->
        AlertDialog(
            onDismissRequest = vm::clearMemorySuggestion,
            title = { Text("Hafıza önerisi") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Bu bilgi kalıcı hafızaya alınsın mı? Otomatik olarak kaydedilmez.")
                    Text("“$suggestion”", fontWeight = FontWeight.Medium)
                    Text("Kişisel veya hassas bilgileri kaydetmeden önce dikkatlice değerlendirin.", style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    vm.saveMemory(suggestion, "Genel", "Kullanıcının açık isteği", 80)
                    vm.clearMemorySuggestion()
                }) { Text("Onayla ve kaydet") }
            },
            dismissButton = { TextButton(onClick = vm::clearMemorySuggestion) { Text("Reddet") } }
        )
    }
}

@Composable
private fun EmptyChat(onPrompt: (String) -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(Icons.Default.Home, null, Modifier.size(42.dp), tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(12.dp))
        Text("Merhaba!", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
        Text("Bir soru yazın veya örneklerden birini seçin.", modifier = Modifier.padding(top = 6.dp))
        Spacer(Modifier.height(20.dp))
        listOf(
            "Fotosentezi basitçe açıklar mısın?",
            "Kotlin'de Flow ile StateFlow arasındaki fark nedir?",
            "Bir haftalık çalışma planı hazırla.",
            "Şans oyunlarında olasılık nasıl hesaplanır?"
        ).forEach { prompt ->
            AssistChip(onClick = { onPrompt(prompt) }, label = { Text(prompt) }, modifier = Modifier.padding(4.dp))
        }
        Text(
            "Yerel demo gerçek bir yapay zekâ değildir. Gerçek model yanıtı için Ayarlar'da sağlayıcı yapılandırın.",
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(top = 18.dp)
        )
    }
}

@Composable
private fun MessageCard(
    message: ChatMessage,
    onCopy: () -> Unit,
    onShare: () -> Unit,
    onMemory: () -> Unit,
    onFeedback: (Int) -> Unit
) {
    val user = message.role == "user"
    Column(
        Modifier.fillMaxWidth(),
        horizontalAlignment = if (user) Alignment.End else Alignment.Start
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(if (user) 0.9f else 1f),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(
                containerColor = if (user) MaterialTheme.colorScheme.primaryContainer
                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
            )
        ) {
            Column(Modifier.padding(14.dp)) {
                Text(if (user) "Sen" else "Türkçe Zekâ", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                MarkdownText(message.content)
                if (message.role == "assistant" && message.sources.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text("Bilgi tabanı kaynakları: ${message.sources.replace("\n", ", ")}", style = MaterialTheme.typography.labelSmall)
                }
                if (message.role == "assistant" && message.inputTokens + message.outputTokens > 0) {
                    Text(
                        "Token: ${message.inputTokens + message.outputTokens}${if (message.tokenEstimate) " · tahmini" else " · sağlayıcı verisi"}",
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
            }
        }
        if (!user) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onCopy, modifier = Modifier.size(40.dp)) {
                    Icon(Icons.Default.ContentCopy, "Kopyala", Modifier.size(18.dp))
                }
                IconButton(onClick = onShare, modifier = Modifier.size(40.dp)) {
                    Icon(Icons.Default.Share, "Paylaş", Modifier.size(18.dp))
                }
                IconButton(onClick = { onFeedback(1) }, modifier = Modifier.size(40.dp)) {
                    Icon(Icons.Default.ThumbUp, "Beğendim", Modifier.size(18.dp),
                        tint = if (message.feedback == 1) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = { onFeedback(-1) }, modifier = Modifier.size(40.dp)) {
                    Icon(Icons.Default.ThumbDown, "Beğenmedim", Modifier.size(18.dp),
                        tint = if (message.feedback == -1) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = onMemory, modifier = Modifier.size(40.dp)) {
                    Icon(Icons.Default.FavoriteBorder, "Hafıza önerisi", Modifier.size(18.dp))
                }
            }
        }
    }
}

@Composable
private fun MarkdownText(markdown: String) {
    val clipboard = LocalClipboardManager.current
    val blocks = remember(markdown) { splitCodeBlocks(markdown) }
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        blocks.forEach { block ->
            if (block.first) {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(Modifier.fillMaxWidth().padding(10.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(block.second.substringBefore('\n').takeIf { it.isNotBlank() } ?: "Kod",
                                style = MaterialTheme.typography.labelSmall)
                            IconButton(onClick = {
                                clipboard.setText(AnnotatedString(block.second.substringAfter('\n', "")))
                            }, modifier = Modifier.size(32.dp)) {
                                Icon(Icons.Default.ContentCopy, "Kod bloğunu kopyala", Modifier.size(16.dp))
                            }
                        }
                        val code = block.second.substringAfter('\n', "")
                        code.lines().forEachIndexed { index, line ->
                            Text(
                                buildAnnotatedString {
                                    pushStyle(SpanStyle(color = MaterialTheme.colorScheme.onSurfaceVariant))
                                    append("${index + 1}  ")
                                    pop()
                                    pushStyle(SpanStyle(fontWeight = if (line.trimStart().startsWith("//")) FontWeight.Light else FontWeight.Normal))
                                    append(line)
                                    pop()
                                },
                                fontFamily = FontFamily.Monospace,
                                fontSize = 13.sp
                            )
                        }
                    }
                }
            } else {
                val value = block.second.trim()
                if (value.isNotEmpty()) {
                    val lines = value.lines()
                    lines.forEach { line ->
                        when {
                            line.startsWith("# ") -> Text(line.removePrefix("# "), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            line.startsWith("## ") -> Text(line.removePrefix("## "), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            line.startsWith("### ") -> Text(line.removePrefix("### "), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            line.startsWith("> ") -> Text(line.removePrefix("> "), color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 10.dp))
                            line.startsWith("- ") || line.startsWith("* ") -> Text("• ${line.drop(2)}")
                            Regex("^\\d+\\.\\s").containsMatchIn(line) -> Text(line)
                            line.isBlank() -> Spacer(Modifier.height(2.dp))
                            else -> Text(line.replace(Regex("\\*\\*(.+?)\\*\\*"), "$1").replace(Regex("`([^`]+)`"), "$1"))
                        }
                    }
                }
            }
        }
    }
}

private fun splitCodeBlocks(text: String): List<Pair<Boolean, String>> {
    val result = mutableListOf<Pair<Boolean, String>>()
    val regex = Regex("```([^\\n`]*)\\n?(.*?)```", setOf(RegexOption.DOT_MATCHES_ALL))
    var cursor = 0
    regex.findAll(text).forEach { match ->
        if (match.range.first > cursor) result += false to text.substring(cursor, match.range.first)
        result += true to (match.groupValues[1].ifBlank { "Kod" } + "\n" + match.groupValues[2].trimEnd())
        cursor = match.range.last + 1
    }
    if (cursor < text.length) result += false to text.substring(cursor)
    if (result.isEmpty()) result += false to text
    return result
}

@Composable
private fun HistoryScreen(vm: MainViewModel) {
    val chats by vm.chats.collectAsStateWithLifecycle()
    val active by vm.activeChat.collectAsStateWithLifecycle()
    var query by remember { mutableStateOf("") }
    val selected = remember { mutableStateListOf<String>() }
    var renameTarget by remember { mutableStateOf<ChatSession?>(null) }
    var deleteTarget by remember { mutableStateOf<ChatSession?>(null) }
    var exportTarget by remember { mutableStateOf<ChatSession?>(null) }
    var pendingExport by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val saveFile = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/markdown")) { uri ->
        if (uri != null) runCatching {
            context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { it.write(pendingExport) }
        }.onFailure { vm.showMessage("Dışa aktarma başarısız oldu.") }
    }

    Column(Modifier.fillMaxSize().padding(12.dp)) {
        OutlinedTextField(
            query, { query = it }, Modifier.fillMaxWidth(),
            leadingIcon = { Icon(Icons.Default.Search, null) },
            label = { Text("Sohbetlerde ara") },
            singleLine = true
        )
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("${chats.size} sohbet", Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
            if (selected.isNotEmpty()) {
                TextButton(onClick = {
                    chats.filter { it.id in selected }.forEach(vm::archiveChat)
                    selected.clear()
                }) { Text("Arşivle (${selected.size})") }
                TextButton(onClick = {
                    chats.filter { it.id in selected }.forEach(vm::deleteChat)
                    selected.clear()
                }) { Text("Sil (${selected.size})") }
            }
            TextButton(onClick = vm::newChat) { Icon(Icons.Default.Add, null); Text("Yeni") }
        }
        val visible = chats.filter { it.title.contains(query, ignoreCase = true) }
        if (visible.isEmpty()) {
            EmptyState("Sohbet bulunamadı", "Yeni bir sohbet başlatabilir veya aramayı değiştirebilirsiniz.")
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(visible, key = { it.id }) { chat ->
                    Card(
                        Modifier.fillMaxWidth().clickable { vm.selectChat(chat.id); vm.navigate(AppPage.CHAT) },
                        colors = CardDefaults.cardColors(
                            containerColor = if (chat.id == active) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                        )
                    ) {
                        Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = chat.id in selected, onCheckedChange = {
                                if (it) selected.add(chat.id) else selected.remove(chat.id)
                            })
                            Column(Modifier.weight(1f).clickable { vm.selectChat(chat.id); vm.navigate(AppPage.CHAT) }) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(chat.title, maxLines = 1, fontWeight = FontWeight.SemiBold)
                                    if (chat.isPinned) Icon(Icons.Default.PushPin, "Sabitlenmiş", Modifier.size(16.dp).padding(start = 4.dp))
                                }
                                Text(dateText(chat.updatedAt), style = MaterialTheme.typography.labelSmall)
                            }
                            var menu by remember { mutableStateOf(false) }
                            Box {
                                IconButton(onClick = { menu = true }) { Icon(Icons.Default.MoreVert, "Sohbet seçenekleri") }
                                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                                    DropdownMenuItem(text = { Text("Yeniden adlandır") }, onClick = { menu = false; renameTarget = chat })
                                    DropdownMenuItem(text = { Text(if (chat.isPinned) "Sabitlemeyi kaldır" else "Sabitle") }, onClick = { menu = false; vm.pinChat(chat) })
                                    DropdownMenuItem(text = { Text("Arşivle") }, onClick = { menu = false; vm.archiveChat(chat) })
                                    DropdownMenuItem(text = { Text("Dışa aktar") }, onClick = { menu = false; exportTarget = chat })
                                    DropdownMenuItem(text = { Text("Sil") }, onClick = { menu = false; deleteTarget = chat })
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    renameTarget?.let { chat ->
        TextInputDialog("Sohbeti yeniden adlandır", chat.title, "Yeni başlık", onDismiss = { renameTarget = null }) {
            vm.renameChat(chat, it); renameTarget = null
        }
    }
    deleteTarget?.let { chat ->
        ConfirmDialog("Sohbet silinsin mi?", "“${chat.title}” ve bu sohbetteki mesajlar kalıcı olarak silinecek.", onDismiss = { deleteTarget = null }) {
            vm.deleteChat(chat); deleteTarget = null
        }
    }
    exportTarget?.let { chat ->
        ChoiceDialog(
            "Sohbeti dışa aktar",
            listOf("Markdown" to "md", "Metin" to "txt", "JSON" to "json"),
            onDismiss = { exportTarget = null }
        ) { format ->
            scope.launch {
                try {
                    pendingExport = vm.exportChat(chat.id, format)
                    saveFile.launch("${safeFilename(chat.title)}.$format")
                } catch (_: Exception) {
                    vm.showMessage("Sohbet dışa aktarılamadı.")
                }
                exportTarget = null
            }
        }
    }
}

@Composable
private fun MemoryScreen(vm: MainViewModel) {
    val memories by vm.memories.collectAsStateWithLifecycle()
    var query by remember { mutableStateOf("") }
    var editing by remember { mutableStateOf<MemoryItem?>(null) }
    var add by remember { mutableStateOf(false) }
    var deleteTarget by remember { mutableStateOf<MemoryItem?>(null) }
    var clearConfirm by remember { mutableStateOf(false) }
    var pendingExport by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) runCatching {
            context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { it.write(pendingExport) }
        }.onFailure { vm.showMessage("Hafıza dışa aktarılamadı.") }
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            try {
                val json = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText().take(1_000_001) }
                    ?: throw IllegalStateException()
                val count = vm.importMemories(json)
                vm.showMessage("$count hafıza kaydı içe aktarıldı.")
            } catch (_: Exception) {
                vm.showMessage("Hafıza yedeği içe aktarılamadı.")
            }
        }
    }
    Column(Modifier.fillMaxSize().padding(12.dp)) {
        Text("Hafıza", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text("Kalıcı kayıtlar yalnızca sizin açık onayınızla oluşturulur. Hassas sağlık, kimlik veya finans bilgisini kaydetmeyin.",
            style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(vertical = 8.dp))
        OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth(), label = { Text("Hafızada ara") }, leadingIcon = { Icon(Icons.Default.Search, null) })
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            TextButton(onClick = { add = true }) { Icon(Icons.Default.Add, null); Text("Bilgi ekle") }
            TextButton(onClick = { importLauncher.launch(arrayOf("application/json", "text/*")) }) { Text("İçe aktar") }
            TextButton(onClick = {
                scope.launch {
                    try { pendingExport = vm.exportMemories(); exportLauncher.launch("turkce-zeka-hafiza.json") }
                    catch (_: Exception) { vm.showMessage("Hafıza dışa aktarılamadı.") }
                }
            }) { Text("Dışa aktar") }
            TextButton(onClick = { clearConfirm = true }) { Icon(Icons.Default.Delete, null); Text("Tümünü sil") }
        }
        val visible = memories.filter {
            query.isBlank() || it.content.contains(query, true) || it.category.contains(query, true)
        }
        if (visible.isEmpty()) EmptyState("Hafıza boş", "Bir bilgiyi yalnızca açıkça onayladıktan sonra kaydedin.")
        else LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(visible, key = { it.id }) { item ->
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(item.category.ifBlank { "Genel" }, Modifier.weight(1f), style = MaterialTheme.typography.labelLarge)
                            IconButton(onClick = { editing = item }) { Icon(Icons.Default.Edit, "Düzenle") }
                            IconButton(onClick = { deleteTarget = item }) { Icon(Icons.Default.Delete, "Sil") }
                        }
                        Text(item.content)
                        Text("Kaynak: ${item.source.ifBlank { "Belirtilmedi" }} · Güven: ${item.confidence}%",
                            style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(top = 6.dp))
                        Text("Oluşturuldu ${dateText(item.createdAt)} · Güncellendi ${dateText(item.updatedAt)}",
                            style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
    if (add) MemoryDialog(null, onDismiss = { add = false }, onSave = { text, category, source, confidence ->
        vm.saveMemory(text, category, source, confidence); add = false
    })
    editing?.let { item ->
        MemoryDialog(item.content, item.category, item.source, item.confidence, onDismiss = { editing = null }, onSave = { text, category, source, confidence ->
            vm.saveMemory(text, category, source, confidence, item.id); editing = null
        })
    }
    deleteTarget?.let { item ->
        ConfirmDialog("Hafıza kaydı silinsin mi?", "Bu bilgi kalıcı hafızadan kaldırılacak.", onDismiss = { deleteTarget = null }) {
            vm.deleteMemory(item.id); deleteTarget = null
        }
    }
    if (clearConfirm) ConfirmDialog("Tüm hafıza silinsin mi?", "Bu işlem geri alınamaz. Sohbet geçmişi ve belgeler etkilenmez.", onDismiss = { clearConfirm = false }) {
        scope.launch { vm.deleteAllMemories() }; clearConfirm = false
    }
}

@Composable
private fun MemoryDialog(
    initial: String?,
    initialCategory: String = "Genel",
    initialSource: String = "",
    initialConfidence: Int = 80,
    onDismiss: () -> Unit,
    onSave: (String, String, String, Int) -> Unit
) {
    var content by remember { mutableStateOf(initial.orEmpty()) }
    var category by remember { mutableStateOf(initialCategory) }
    var source by remember { mutableStateOf(initialSource) }
    var confidence by remember { mutableFloatStateOf(initialConfidence.toFloat()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Hafızaya bilgi ekle" else "Hafıza bilgisini düzenle") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Kalıcı hafızaya eklemek için onayınız gerekir. Hassas kişisel bilgileri kaydetmekten kaçının.",
                    style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(content, { content = it.take(2000) }, label = { Text("Bilgi") }, minLines = 3)
                OutlinedTextField(category, { category = it }, label = { Text("Kategori") }, singleLine = true)
                OutlinedTextField(source, { source = it.take(300) }, label = { Text("Kaynak") }, singleLine = true)
                Text("Güven seviyesi: ${confidence.toInt()}%")
                Slider(confidence, { confidence = it }, valueRange = 1f..100f)
            }
        },
        confirmButton = { TextButton(enabled = content.isNotBlank(), onClick = { onSave(content, category, source, confidence.toInt()) }) { Text("Onayla ve kaydet") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Vazgeç") } }
    )
}

@Composable
private fun KnowledgeScreen(vm: MainViewModel) {
    val docs by vm.documents.collectAsStateWithLifecycle()
    var query by remember { mutableStateOf("") }
    var addText by remember { mutableStateOf(false) }
    var deleteTarget by remember { mutableStateOf<KnowledgeDocument?>(null) }
    val context = LocalContext.current
    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val name = runCatching {
                context.contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)
                    ?.use { cursor -> if (cursor.moveToFirst()) cursor.getString(0) else "Belge" }
            }.getOrNull() ?: "Belge"
            vm.importDocument(uri, name, context.contentResolver.getType(uri), "Genel", "", "")
        }
    }
    Column(Modifier.fillMaxSize().padding(12.dp)) {
        Text("Bilgi tabanı", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text("Belgeler cihazda metne dönüştürülür ve yerel olarak aranır. Harici modele yalnızca yanıt bağlamında seçilen parçalar gider.",
            style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(vertical = 8.dp))
        Row(Modifier.horizontalScroll(rememberScrollState())) {
            TextButton(onClick = { addText = true }) { Icon(Icons.Default.Add, null); Text("Metin ekle") }
            TextButton(onClick = { filePicker.launch(arrayOf("text/plain", "text/markdown", "application/pdf", "application/vnd.openxmlformats-officedocument.wordprocessingml.document")) }) {
                Icon(Icons.Default.AttachFile, null); Text("Dosya ekle")
            }
        }
        OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth(), label = { Text("Belge ara") }, leadingIcon = { Icon(Icons.Default.Search, null) })
        val visible = docs.filter { it.title.contains(query, true) || it.tags.contains(query, true) }
        if (visible.isEmpty()) EmptyState("Bilgi tabanı boş", "Metin, TXT, Markdown, PDF veya DOCX ekleyin.")
        else LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(visible, key = { it.id }) { doc ->
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(doc.title, Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
                            Text(doc.status, style = MaterialTheme.typography.labelSmall)
                        }
                        Text("${doc.category} · ${doc.tags.ifBlank { "etiketsiz" }}", style = MaterialTheme.typography.bodySmall)
                        Text("Eklenme: ${dateText(doc.createdAt)}${if (doc.sourceUrl.isBlank()) "" else "\nKaynak: ${doc.sourceUrl}"}",
                            style = MaterialTheme.typography.labelSmall)
                        Row {
                            TextButton(onClick = { vm.reindexDocument(doc.id) }) { Icon(Icons.Default.Refresh, null); Text("Yeniden indeksle") }
                            TextButton(onClick = { deleteTarget = doc }) { Icon(Icons.Default.Delete, null); Text("Sil") }
                        }
                    }
                }
            }
        }
    }
    if (addText) TextDocumentDialog(onDismiss = { addText = false }, onAdd = { title, text, category, tags, source ->
        vm.addTextDocument(title, text, category, tags, source); addText = false
    })
    deleteTarget?.let { doc ->
        ConfirmDialog("Belge silinsin mi?", "“${doc.title}” ve tüm indekslenmiş parçaları silinecek.", onDismiss = { deleteTarget = null }) {
            vm.deleteDocument(doc.id); deleteTarget = null
        }
    }
}

@Composable
private fun TextDocumentDialog(
    onDismiss: () -> Unit,
    onAdd: (String, String, String, String, String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var text by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Genel") }
    var tags by remember { mutableStateOf("") }
    var source by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Bilgi tabanına metin ekle") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(title, { title = it.take(200) }, label = { Text("Belge adı") }, singleLine = true)
                OutlinedTextField(text, { text = it.take(500_000) }, label = { Text("Metin") }, minLines = 5)
                OutlinedTextField(category, { category = it }, label = { Text("Kategori") }, singleLine = true)
                OutlinedTextField(tags, { tags = it }, label = { Text("Etiketler") }, singleLine = true)
                OutlinedTextField(source, { source = it }, label = { Text("Kaynak adresi (isteğe bağlı)") }, singleLine = true)
            }
        },
        confirmButton = { TextButton(enabled = title.isNotBlank() && text.isNotBlank(), onClick = { onAdd(title, text, category, tags, source) }) { Text("Ekle") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("İptal") } }
    )
}

@Composable
private fun UsageScreen(vm: MainViewModel, settings: UserSettings) {
    val usage by vm.usage.collectAsStateWithLifecycle()
    var pendingExport by remember { mutableStateOf("") }
    var resetConfirm by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) runCatching {
            context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { it.write(pendingExport) }
        }.onFailure { vm.showMessage("Kullanım verileri dışa aktarılamadı.") }
    }
    val totalIn = usage.sumOf { it.inputTokens.toLong() }
    val totalOut = usage.sumOf { it.outputTokens.toLong() }
    val today = java.time.LocalDate.now()
    val month = java.time.YearMonth.now()
    val daily = usage.filter { java.time.Instant.ofEpochMilli(it.createdAt).atZone(java.time.ZoneId.systemDefault()).toLocalDate() == today }
    val monthly = usage.filter {
        java.time.YearMonth.from(java.time.Instant.ofEpochMilli(it.createdAt).atZone(java.time.ZoneId.systemDefault())) == month
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        Text("Token kullanımı", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text("Sağlayıcının verdiği kullanım gerçek olarak, yerel sayım ise yaklaşık olarak etiketlenir. Fiyat listesi yapılandırılmadığı için maliyet bilinmiyor.",
            style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(vertical = 8.dp))
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Toplam", style = MaterialTheme.typography.titleMedium)
                Text("Girdi: $totalIn · Çıktı: $totalOut · Toplam: ${totalIn + totalOut}")
                Text("Bugün: ${daily.sumOf { it.inputTokens + it.outputTokens }} token")
                Text("Bu ay: ${monthly.sumOf { it.inputTokens + it.outputTokens }} token")
                val estimatedCount = usage.count { it.estimated }
                Text("$estimatedCount kayıt yaklaşık ölçüm", style = MaterialTheme.typography.labelSmall)
                Text("Limit: ${if (settings.tokenLimit == 0L) "sınırsız" else "${settings.tokenLimit} token"}")
                if (settings.tokenLimit > 0) {
                    val ratio = (totalIn + totalOut).toFloat() / settings.tokenLimit
                    Text(if (ratio >= 1f) "Limit aşıldı" else if (ratio >= .8f) "Limite yaklaşıyorsunuz" else "Limit içinde",
                        color = if (ratio >= .8f) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary)
                }
                Text("Tahmini maliyet: bilinmiyor", style = MaterialTheme.typography.bodyMedium)
            }
        }
        Row {
            TextButton(onClick = {
                scope.launch {
                    try { pendingExport = vm.exportUsage(); exportLauncher.launch("turkce-zeka-kullanim.json") }
                    catch (_: Exception) { vm.showMessage("Kullanım verileri dışa aktarılamadı.") }
                }
            }) { Text("Kullanım geçmişini dışa aktar") }
            TextButton(onClick = { resetConfirm = true }) { Text("Sıfırla") }
        }
        Text("Sağlayıcı ve model", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 12.dp))
        usage.groupBy { it.provider to it.model }.forEach { (key, items) ->
            Card(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(Modifier.weight(1f)) {
                        Text(key.first, fontWeight = FontWeight.SemiBold)
                        Text(key.second, style = MaterialTheme.typography.bodySmall)
                    }
                    Text("${items.sumOf { it.inputTokens + it.outputTokens }} token")
                }
            }
        }
        if (usage.isEmpty()) EmptyState("Henüz kullanım kaydı yok", "Her yanıtın token ölçümü bu ekranda görünür.")
    }
    if (resetConfirm) ConfirmDialog("Kullanım geçmişi silinsin mi?", "Bu işlem yalnızca yerel kullanım kayıtlarını siler; limit ayarınız değişmez.",
        onDismiss = { resetConfirm = false }) {
        scope.launch { vm.clearUsage(); vm.showMessage("Kullanım geçmişi sıfırlandı.") }
        resetConfirm = false
    }
}

@Composable
private fun SettingsScreen(vm: MainViewModel, settings: UserSettings, hasApiKey: () -> Boolean) {
    var apiKey by remember { mutableStateOf("") }
    var backendEmail by remember { mutableStateOf("") }
    var backendPassword by remember { mutableStateOf("") }
    var showKey by remember { mutableStateOf(false) }
    var titleDialog by remember { mutableStateOf<String?>(null) }
    var legalText by remember { mutableStateOf<String?>(null) }
    var deleteConfirm by remember { mutableStateOf(false) }
    val health by vm.health.collectAsStateWithLifecycle()
    val currentKeySaved = remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { currentKeySaved.value = hasApiKey() }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        Text("Ayarlar", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text("Sağlayıcı ve gizlilik tercihleri bu cihazda saklanır.", style = MaterialTheme.typography.bodySmall)
        SectionTitle("Yapay zekâ sağlayıcısı")
        listOf(
            "demo" to "Yerel demo",
            "openai" to "OpenAI uyumlu API",
            "custom" to "Özel REST API",
            "backend" to "Kendi backend proxy'm"
        ).forEach { (id, label) ->
            Row(Modifier.fillMaxWidth().clickable {
                vm.saveSettings { current -> current.copy(provider = id, localMode = id == "demo") }
            }.padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically) {
                RadioButton(selected = settings.provider == id, onClick = {
                    vm.saveSettings { current -> current.copy(provider = id, localMode = id == "demo") }
                })
                Column {
                    Text(label)
                    if (id == "demo") Text("Ağ kullanmaz; cevaplar demo olarak belirtilir.", style = MaterialTheme.typography.labelSmall)
                }
            }
        }
        if (settings.provider != "demo") {
            SettingSwitch("Yerel çalışma modu", "Açıkken harici sağlayıcıya istek gönderilmez.", settings.localMode) {
                val enabled = it
                vm.saveSettings { current -> current.copy(localMode = enabled) }
            }
            SettingField("Model adı", settings.model) { value -> vm.saveSettings { it.copy(model = value) } }
            SettingField("API adresi (HTTPS)", settings.baseUrl) { value -> vm.saveSettings { it.copy(baseUrl = value) } }
            if (settings.provider == "backend") {
                Text(
                    "Bu modda sağlayıcı anahtarı sunucuda kalır. Parola TLS üzerinden gönderilir; uygulama kısa ömürlü erişim belirtecini Keystore'da tutar.",
                    style = MaterialTheme.typography.bodySmall
                )
                SettingField("Hesap e-postası", backendEmail) { backendEmail = it }
                OutlinedTextField(
                    backendPassword,
                    { backendPassword = it.take(128) },
                    Modifier.fillMaxWidth(),
                    label = { Text("Parola (en az 12 karakter)") },
                    visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showKey = !showKey }) {
                            Icon(if (showKey) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                if (showKey) "Parolayı gizle" else "Parolayı göster")
                        }
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)
                )
                Row {
                    Button(onClick = {
                        vm.authenticateBackend(backendEmail, backendPassword, register = true)
                        backendPassword = ""
                    }) { Text("Hesap oluştur") }
                    TextButton(onClick = {
                        vm.authenticateBackend(backendEmail, backendPassword, register = false)
                        backendPassword = ""
                    }) { Text("Giriş yap") }
                }
                TextButton(onClick = {
                    vm.removeApiKey()
                    currentKeySaved.value = false
                }, enabled = currentKeySaved.value) { Text("Backend oturumunu kapat") }
            } else {
                OutlinedTextField(
                    value = apiKey,
                    onValueChange = { apiKey = it.take(500) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(if (currentKeySaved.value) "API anahtarı (yenilemek için girin)" else "API anahtarı") },
                    visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showKey = !showKey }) {
                            Icon(if (showKey) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                if (showKey) "Anahtarı gizle" else "Anahtarı göster")
                        }
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)
                )
                Row {
                    Button(onClick = {
                        if (apiKey.isNotBlank()) {
                            vm.saveApiKey(apiKey)
                            apiKey = ""
                            currentKeySaved.value = true
                        } else vm.showMessage("Kaydetmek için API anahtarı girin.")
                    }) { Text("Anahtarı güvenli kaydet") }
                    TextButton(onClick = {
                        vm.removeApiKey()
                        currentKeySaved.value = false
                    }, enabled = currentKeySaved.value) { Text("Anahtarı sil") }
                }
                Text(
                    "Anahtar bu cihazda Android Keystore ile şifrelenir. Root erişimi, kötü amaçlı yazılım veya cihaz yedeği risklerini ortadan kaldırmaz. Üretimde anahtarı güvenli bir backend'de tutmanız önerilir.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error
                )
            }
            if (settings.provider == "custom") {
                SectionTitle("Özel REST sözleşmesi")
                Text("Özel adres yalnızca HTTPS olmalıdır. İstek gövdesinde {{model}}, {{messages}}, {{max_tokens}}, {{temperature}} ve {{top_p}} yer tutucuları kullanılabilir.",
                    style = MaterialTheme.typography.bodySmall)
                SettingField("HTTP metodu (POST veya PUT)", settings.customMethod) { value ->
                    vm.saveSettings { it.copy(customMethod = value.uppercase().take(4)) }
                }
                SettingField("Ek header'lar (satır başına Ad: Değer)", settings.customHeaders) { value ->
                    vm.saveSettings { it.copy(customHeaders = value) }
                }
                SettingField("İstek JSON şablonu", settings.customBody, minLines = 4) { value ->
                    vm.saveSettings { it.copy(customBody = value) }
                }
                SettingField("Yanıt metni JSON yolu", settings.customResponsePath) { value ->
                    vm.saveSettings { it.copy(customResponsePath = value) }
                }
                SettingField("Girdi token yolu", settings.customInputUsagePath) { value ->
                    vm.saveSettings { it.copy(customInputUsagePath = value) }
                }
                SettingField("Çıktı token yolu", settings.customOutputUsagePath) { value ->
                    vm.saveSettings { it.copy(customOutputUsagePath = value) }
                }
            }
            OutlinedButton(onClick = vm::testConnection, modifier = Modifier.padding(top = 8.dp)) { Text("API bağlantısını test et") }
            health?.let { Text(it, modifier = Modifier.padding(vertical = 6.dp), color = MaterialTheme.colorScheme.primary) }
        }

        SectionTitle("Yanıt ve bağlam")
        SettingField("Sistem talimatı", settings.systemPrompt, minLines = 5) { value ->
            vm.saveSettings { it.copy(systemPrompt = value) }
        }
        NumberSetting("Maksimum yanıt tokenı", settings.maxTokens, 64, 16_384) {
            vm.saveSettings { current -> current.copy(maxTokens = it) }
        }
        NumberSetting("Maksimum bağlam tokenı", settings.maxContext, 512, 200_000) {
            vm.saveSettings { current -> current.copy(maxContext = it) }
        }
        Text("Sıcaklık: ${"%.2f".format(Locale.US, settings.temperature)}")
        Slider(settings.temperature.toFloat(), { value ->
            vm.saveSettings { it.copy(temperature = value.toDouble()) }
        }, valueRange = 0f..2f)
        Text("Top-p: ${"%.2f".format(Locale.US, settings.topP)}")
        Slider(settings.topP.toFloat(), { value ->
            vm.saveSettings { it.copy(topP = value.toDouble()) }
        }, valueRange = 0f..1f)
        SettingSwitch("Akışlı yanıt iste", "Sağlayıcı destekliyorsa yanıt parça parça alınır; aksi halde normal yanıt kullanılır.", settings.streaming) {
            val enabled = it
            vm.saveSettings { current -> current.copy(streaming = enabled) }
        }
        SettingSwitch("Otomatik hafıza önerisi", "Öneriler kendiliğinden kaydedilmez; kullanıcı onayı gerekir.", settings.autoMemory) {
            val enabled = it
            vm.saveSettings { current -> current.copy(autoMemory = enabled) }
        }
        SettingSwitch("Onaylı hafızayı yanıtlarda kullan", "İlgili yerel kayıtlar bağlam olarak eklenebilir.", settings.useMemory) {
            val enabled = it
            vm.saveSettings { current -> current.copy(useMemory = enabled) }
        }
        SectionTitle("Web araması")
        Text("Harici web araması bu sürümde etkin değil. Güncel bilgi gerekiyorsa yanıt bunu açıkça belirtir; kaynak uydurulmaz. Bilgi tabanı yerel RAG araması desteklenir.",
            style = MaterialTheme.typography.bodySmall)
        SectionTitle("Görünüm ve erişilebilirlik")
        SettingSwitch("Koyu tema", "Arayüz renklerini değiştirir.", settings.darkTheme) {
            val enabled = it
            vm.saveSettings { current -> current.copy(darkTheme = enabled) }
        }
        Text("Yazı boyutu: ${"%.0f".format(settings.fontScale * 100)}%")
        Slider(settings.fontScale, { value -> vm.saveSettings { it.copy(fontScale = value) } }, valueRange = .85f..1.5f)
        SettingField("Kullanım token limiti (0 = limitsiz)", settings.tokenLimit.toString()) { value ->
            value.toLongOrNull()?.let { limit -> vm.saveSettings { it.copy(tokenLimit = limit.coerceAtLeast(0)) } }
        }
        Text("Türkçe arayüz varsayılandır. Android'in ekran okuyucusu ve sistem yazı boyutu desteklenir.",
            style = MaterialTheme.typography.bodySmall)

        SectionTitle("Yerel veriler ve gizlilik")
        Text("Sohbet, hafıza ve belgeler cihazda Room ile saklanır. Harici modele gönderdiğiniz mesaj, seçili hafıza ve ilgili belge parçaları cihaz dışına çıkar. Uygulama konuşmaları izniniz olmadan model eğitimi için göndermez.",
            style = MaterialTheme.typography.bodySmall)
        TextButton(onClick = { legalText = "privacy" }) { Text("Gizlilik politikası") }
        TextButton(onClick = { legalText = "terms" }) { Text("Kullanım şartları") }
        TextButton(onClick = { legalText = "training" }) { Text("Hafıza, RAG ve eğitim") }
        TextButton(onClick = { legalText = "licenses" }) { Text("Açık kaynak lisansları") }
        Button(onClick = { deleteConfirm = true }, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Default.Delete, null); Spacer(Modifier.width(6.dp)); Text("Tüm yerel verileri sil")
        }
        Spacer(Modifier.height(8.dp))
        Text("Türkçe Zekâ · Sürüm 1.0.0 · Android 8.0+", style = MaterialTheme.typography.labelSmall)
        Text("Bu uygulama bilinçli değildir ve yanıt doğruluğunu garanti etmez. Çocuklar için ebeveyn gözetimi önerilir.",
            style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 8.dp))
    }
    val scope = rememberCoroutineScope()
    if (deleteConfirm) ConfirmDialog(
        "Tüm yerel veriler silinsin mi?",
        "Sohbetler, hafıza, bilgi tabanı, kullanım geçmişi ve kaydedilmiş API anahtarı silinir. Bu işlem geri alınamaz.",
        onDismiss = { deleteConfirm = false }
    ) {
        deleteConfirm = false
        scope.launch { vm.deleteAllData() }
    }
    legalText?.let { section ->
        val body = when (section) {
            "privacy" -> "Sohbetler, hafıza ve belgeler varsayılan olarak cihazınızda saklanır. Harici sağlayıcıyı etkinleştirip istek gönderdiğinizde, mesaj içeriği ve seçilen bağlam sağlayıcıya iletilir. Sağlayıcının veriyi saklama ve işleme koşulları kendi politikasına tabidir. API anahtarı Android Keystore kullanılarak şifrelenir. Uygulama analitik veya eğitim verisi göndermez. Yerel kayıtları Ayarlar'dan veya Android uygulama verisini temizleyerek silebilirsiniz."
            "terms" -> "Uygulama genel bilgilendirme amaçlıdır. Sağlık, hukuk, finans veya acil durumlarda uzman ve resmi kaynaklara başvurun. Yanıtlar hatalı veya güncelliğini yitirmiş olabilir; doğruluk garantisi yoktur. Model yanıtlarının kullanımı ve sağlayıcıya veri aktarımı kullanıcının seçimine bağlıdır."
            "training" -> "Hafıza, kullanıcının onayıyla cihazda saklanan kişisel tercih ve bilgidir. RAG, ilgili yerel belge parçalarını bir soruya bağlam olarak ekler. Prompt ayarı, modele gönderilen davranış talimatını değiştirir. Fine-tuning model ağırlıklarını değiştirir; bu Android uygulaması model eğitimi veya ağırlık güncellemesi yapmaz. Model bilinçli değildir."
            else -> "AndroidX, Jetpack Compose, Kotlin, Retrofit, OkHttp, Room, DataStore, WorkManager, Kotlin Serialization ve PDFBox-Android. Bileşenler kendi açık kaynak lisansları altında sunulur."
        }
        AlertDialog(onDismissRequest = { legalText = null }, title = {
            Text(when (section) {
                "privacy" -> "Gizlilik politikası"
                "terms" -> "Kullanım şartları"
                "training" -> "Hafıza ve eğitim"
                else -> "Açık kaynak lisansları"
            })
        }, text = { Text(body) }, confirmButton = { TextButton(onClick = { legalText = null }) { Text("Kapat") } })
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(text, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(top = 20.dp, bottom = 8.dp))
    Divider()
}

@Composable
private fun SettingField(label: String, value: String, minLines: Int = 1, onValueChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        label = { Text(label) },
        minLines = minLines,
        singleLine = minLines == 1
    )
}

@Composable
private fun SettingSwitch(title: String, subtitle: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().clickable { onCheckedChange(!checked) }.padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, fontWeight = FontWeight.Medium)
            Text(subtitle, style = MaterialTheme.typography.bodySmall)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun NumberSetting(label: String, value: Int, minimum: Int, maximum: Int, onValue: (Int) -> Unit) {
    var text by remember(value) { mutableStateOf(value.toString()) }
    OutlinedTextField(
        text,
        { input ->
            if (input.length <= 6 && input.all(Char::isDigit)) {
                text = input
                input.toIntOrNull()?.let { onValue(it.coerceIn(minimum, maximum)) }
            }
        },
        Modifier.fillMaxWidth().padding(vertical = 4.dp),
        label = { Text(label) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true
    )
}

@Composable
private fun EmptyState(title: String, description: String) {
    Column(Modifier.fillMaxWidth().padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(Icons.Default.Info, null, Modifier.size(32.dp), tint = MaterialTheme.colorScheme.primary)
        Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp))
        Text(description, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 4.dp))
    }
}

@Composable
private fun ConfirmDialog(
    title: String,
    text: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(text) },
        confirmButton = { TextButton(onClick = onConfirm) { Text("Sil") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("İptal") } }
    )
}

@Composable
private fun TextInputDialog(
    title: String,
    initial: String,
    label: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var text by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { OutlinedTextField(text, { text = it.take(80) }, label = { Text(label) }, singleLine = true) },
        confirmButton = { TextButton(onClick = { onSave(text) }) { Text("Kaydet") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("İptal") } }
    )
}

@Composable
private fun ChoiceDialog(
    title: String,
    options: List<Pair<String, String>>,
    onDismiss: () -> Unit,
    onChoose: (String) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column {
                options.forEach { (label, value) ->
                    TextButton(onClick = { onChoose(value) }) { Text(label) }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("İptal") } }
    )
}

private fun dateText(timestamp: Long): String =
    DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT, Locale.forLanguageTag("tr-TR"))
        .format(Date(timestamp))

private fun safeFilename(value: String): String =
    value.lowercase(Locale.forLanguageTag("tr-TR")).replace(Regex("[^a-z0-9çğıöşü-]+"), "-").trim('-').take(50).ifBlank { "sohbet" }

private fun UserSettings.providerLabel(): String = when (provider) {
    "openai" -> "OpenAI uyumlu"
    "custom" -> "Özel REST"
    "backend" -> "Backend proxy"
    else -> "Yerel demo"
}
