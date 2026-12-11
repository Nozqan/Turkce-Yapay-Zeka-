package com.nozqan.turkcezeka.ui

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nozqan.turkcezeka.data.AssistantException
import com.nozqan.turkcezeka.data.AssistantRepository
import com.nozqan.turkcezeka.data.ChatMessage
import com.nozqan.turkcezeka.data.ChatSession
import com.nozqan.turkcezeka.data.KnowledgeDocument
import com.nozqan.turkcezeka.data.MemoryItem
import com.nozqan.turkcezeka.data.TokenUsage
import com.nozqan.turkcezeka.data.UserSettings
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

enum class AppPage(val label: String) {
    CHAT("Sohbet"), CHATS("Geçmiş"), MEMORY("Hafıza"), KNOWLEDGE("Bilgi tabanı"),
    USAGE("Kullanım"), SETTINGS("Ayarlar")
}

class MainViewModel(private val repository: AssistantRepository) : ViewModel() {
    val settings: StateFlow<UserSettings> = repository.settings.settings.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000), UserSettings()
    )
    val chats: StateFlow<List<ChatSession>> = repository.observeChats().stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList()
    )
    val memories: StateFlow<List<MemoryItem>> = repository.observeMemories("").stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList()
    )
    val documents: StateFlow<List<KnowledgeDocument>> = repository.observeDocuments().stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList()
    )
    val archivedChats: StateFlow<List<ChatSession>> = repository.observeArchived().stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList()
    )
    val usage: StateFlow<List<TokenUsage>> = repository.observeUsage().stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList()
    )

    private val _page = MutableStateFlow(AppPage.CHAT)
    val page = _page.asStateFlow()
    private val _activeChat = MutableStateFlow("")
    val activeChat = _activeChat.asStateFlow()
    private val _messages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val messages = _messages.asStateFlow()
    private val _status = MutableStateFlow("")
    val status = _status.asStateFlow()
    private val _partialAnswer = MutableStateFlow("")
    val partialAnswer = _partialAnswer.asStateFlow()
    private val _memorySuggestion = MutableStateFlow<String?>(null)
    val memorySuggestion = _memorySuggestion.asStateFlow()
    private val _error = MutableStateFlow<String?>(null)
    val error = _error.asStateFlow()
    private val _toast = MutableStateFlow<String?>(null)
    val toast = _toast.asStateFlow()
    private val _isSending = MutableStateFlow(false)
    val isSending = _isSending.asStateFlow()
    private val _pendingRetry = MutableStateFlow<String?>(null)
    val pendingRetry = _pendingRetry.asStateFlow()
    private val _health = MutableStateFlow<String?>(null)
    val health = _health.asStateFlow()
    private var sendJob: Job? = null

    init {
        viewModelScope.launch {
            chats.collect { items ->
                if (_activeChat.value.isBlank() && items.isNotEmpty()) selectChat(items.first().id)
                else if (_activeChat.value.isBlank() && items.isEmpty()) newChat()
            }
        }
    }

    fun navigate(page: AppPage) { _page.value = page }

    fun selectChat(id: String) {
        if (id.isBlank()) return
        _activeChat.value = id
        viewModelScope.launch {
            repository.observeMessages(id).collect { _messages.value = it }
        }
    }

    fun newChat() {
        viewModelScope.launch {
            runCatching { repository.newChat() }
                .onSuccess { selectChat(it); navigate(AppPage.CHAT) }
                .onFailure { showError("Yeni sohbet oluşturulamadı.") }
        }
    }

    fun send(text: String) {
        val trimmed = text.trim()
        if (trimmed.isEmpty() || _isSending.value) return
        if (settings.value.autoMemory) _memorySuggestion.value = extractMemorySuggestion(trimmed)
        var chatId = _activeChat.value
        sendJob = viewModelScope.launch {
            _isSending.value = true
            _partialAnswer.value = ""
            _error.value = null
            _pendingRetry.value = null
            try {
                if (chatId.isBlank()) {
                    chatId = repository.newChat()
                    _activeChat.value = chatId
                }
                repository.sendMessage(
                    chatId, trimmed,
                    onStatus = { _status.value = it },
                    onDelta = { delta -> _partialAnswer.value += delta }
                )
            } catch (e: AssistantException) {
                _error.value = e.userMessage
                _pendingRetry.value = trimmed
            } catch (e: kotlinx.coroutines.CancellationException) {
                _toast.value = "Yanıt üretimi durduruldu. Gönderilen mesaj sohbet geçmişinde kaldı."
                throw e
            } catch (e: Exception) {
                _error.value = "Beklenmeyen bir hata oluştu. Tekrar deneyin."
            } finally {
                _status.value = ""
                _isSending.value = false
                sendJob = null
                _partialAnswer.value = ""
            }
        }
    }

    fun retry() {
        val prompt = _pendingRetry.value ?: return
        val id = _activeChat.value
        if (id.isBlank() || _isSending.value) return
        sendJob = viewModelScope.launch {
            _isSending.value = true
            _partialAnswer.value = ""
            _error.value = null
            _pendingRetry.value = null
            try {
                repository.retryMessage(
                    id, prompt,
                    onStatus = { _status.value = it },
                    onDelta = { delta -> _partialAnswer.value += delta }
                )
            } catch (e: AssistantException) {
                _error.value = e.userMessage
                _pendingRetry.value = prompt
            } catch (e: kotlinx.coroutines.CancellationException) {
                _toast.value = "Yanıt üretimi durduruldu."
                throw e
            } catch (e: Exception) {
                _error.value = "Beklenmeyen bir hata oluştu. Tekrar deneyin."
                _pendingRetry.value = prompt
            } finally {
                _status.value = ""
                _isSending.value = false
                sendJob = null
                _partialAnswer.value = ""
            }
        }
    }

    fun stop() {
        sendJob?.cancel()
    }

    fun clearError() { _error.value = null }
    fun clearToast() { _toast.value = null }
    fun clearHealth() { _health.value = null }
    fun showMessage(message: String) { _toast.value = message }
    fun clearMemorySuggestion() { _memorySuggestion.value = null }

    fun saveSettings(transform: (UserSettings) -> UserSettings) {
        viewModelScope.launch {
            runCatching { repository.settings.update(transform) }
                .onFailure { showError("Ayarlar kaydedilemedi.") }
        }
    }

    fun saveApiKey(value: String) {
        viewModelScope.launch {
            runCatching { repository.saveApiKey(value) }
                .onSuccess { _toast.value = "API anahtarı Keystore ile şifrelenerek kaydedildi." }
                .onFailure { showError("API anahtarı güvenli biçimde kaydedilemedi.") }
        }
    }

    fun removeApiKey() {
        viewModelScope.launch {
            runCatching { repository.deleteApiKey() }
                .onSuccess { _toast.value = "API anahtarı silindi." }
                .onFailure { showError("API anahtarı silinemedi.") }
        }
    }

    fun authenticateBackend(email: String, password: String, register: Boolean) {
        viewModelScope.launch {
            runCatching { repository.authenticateBackend(email, password, register) }
                .onSuccess {
                    _toast.value = if (register) "Backend hesabı oluşturuldu ve giriş yapıldı."
                    else "Backend'e giriş yapıldı."
                }
                .onFailure {
                    showError((it as? AssistantException)?.userMessage ?: "Backend kimlik doğrulaması başarısız oldu.")
                }
        }
    }

    fun testConnection() {
        viewModelScope.launch {
            _health.value = "Bağlantı test ediliyor…"
            try {
                _health.value = repository.healthCheck()
            } catch (e: AssistantException) {
                _health.value = e.userMessage
            } catch (_: Exception) {
                _health.value = "Bağlantı testi başarısız oldu. Ağ ve ayarları kontrol edin."
            }
        }
    }

    fun saveMemory(content: String, category: String, source: String, confidence: Int, id: String? = null) {
        viewModelScope.launch {
            runCatching { repository.saveMemory(content, category, source, confidence, id) }
                .onSuccess { _toast.value = "Hafıza kaydı kaydedildi." }
                .onFailure { showError(it.message ?: "Hafıza kaydedilemedi.") }
        }
    }

    fun deleteMemory(id: String) {
        viewModelScope.launch {
            runCatching { repository.deleteMemory(id) }
                .onFailure { showError("Hafıza kaydı silinemedi.") }
        }
    }

    fun deleteAllMemories() {
        viewModelScope.launch {
            runCatching { repository.clearMemories() }
                .onSuccess { _toast.value = "Tüm hafıza kayıtları silindi." }
                .onFailure { showError("Hafıza temizlenemedi.") }
        }
    }

    fun deleteDocument(id: String) {
        viewModelScope.launch {
            runCatching { repository.deleteDocument(id) }
                .onSuccess { _toast.value = "Belge silindi." }
                .onFailure { showError("Belge silinemedi.") }
        }
    }

    fun reindexDocument(id: String) {
        viewModelScope.launch {
            runCatching { repository.reindexDocument(id) }
                .onSuccess { success ->
                    _toast.value = if (success) "Belge indeksleri kontrol edildi." else "Belgenin indekslenecek parçası bulunamadı."
                }
                .onFailure { showError("Belge yeniden indekslenemedi.") }
        }
    }

    fun addTextDocument(title: String, text: String, category: String, tags: String, source: String) {
        viewModelScope.launch {
            runCatching { repository.addTextDocument(title, text, category, tags, source) }
                .onSuccess { _toast.value = "Metin bilgi tabanına eklendi." }
                .onFailure { showError(it.message ?: "Metin eklenemedi.") }
        }
    }

    fun importDocument(uri: Uri, name: String, mime: String?, category: String, tags: String, source: String) {
        viewModelScope.launch {
            _toast.value = "Belge cihazda inceleniyor…"
            try {
                repository.importDocument(uri, name, mime, category, tags, source)
                _toast.value = "Belge bilgi tabanına eklendi."
            } catch (e: AssistantException) {
                showError(e.userMessage)
            } catch (_: Exception) {
                showError("Belge içe aktarılamadı.")
            }
        }
    }

    fun setFeedback(message: ChatMessage, rating: Int) {
        viewModelScope.launch {
            runCatching { repository.addFeedback(message, rating) }
                .onSuccess { _toast.value = "Geri bildiriminiz cihazda kaydedildi." }
                .onFailure { showError("Geri bildirim kaydedilemedi.") }
        }
    }

    suspend fun exportChat(chatId: String, format: String): String = repository.exportChat(chatId, format)
    suspend fun exportMemories(): String = repository.exportMemories()
    suspend fun exportUsage(): String = repository.exportUsage()
    suspend fun importMemories(content: String): Int = repository.importMemories(content)
    suspend fun deleteAllData() {
        repository.deleteAllLocalData()
        _activeChat.value = ""
        _messages.value = emptyList()
        _toast.value = "Yerel sohbetler, hafıza, belgeler, kullanım verileri ve API anahtarı silindi."
    }
    suspend fun clearUsage() = repository.clearUsage()

    fun renameChat(chat: ChatSession, title: String) {
        viewModelScope.launch {
            runCatching { repository.renameChat(chat.id, title) }
                .onFailure { showError(it.message ?: "Sohbet adı değiştirilemedi.") }
        }
    }

    fun pinChat(chat: ChatSession) {
        viewModelScope.launch { repository.pinChat(chat.id, !chat.isPinned) }
    }

    fun archiveChat(chat: ChatSession) {
        viewModelScope.launch {
            repository.archiveChat(chat.id)
            if (_activeChat.value == chat.id) newChat()
        }
    }

    fun restoreChat(chat: ChatSession) {
        viewModelScope.launch { repository.restoreChat(chat.id) }
    }

    fun deleteChat(chat: ChatSession) {
        viewModelScope.launch {
            repository.deleteChat(chat.id)
            if (_activeChat.value == chat.id) {
                _activeChat.value = ""
                _messages.value = emptyList()
                if (chats.value.none { it.id != chat.id }) newChat()
            }
            _toast.value = "Sohbet silindi."
        }
    }

    private fun showError(message: String) {
        _error.value = message
    }

    private fun extractMemorySuggestion(text: String): String? {
        val match = Regex("^(?:lütfen\\s+)?(?:hatırla(?:\\s+ki)?|not\\s+et)\\s*[:,-]?\\s*(.+)$",
            RegexOption.IGNORE_CASE).find(text) ?: return null
        return match.groupValues[1].trim().takeIf { it.length in 3..1000 }
    }
}
