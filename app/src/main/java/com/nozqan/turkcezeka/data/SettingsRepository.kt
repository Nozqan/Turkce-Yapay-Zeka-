package com.nozqan.turkcezeka.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.settingsStore by preferencesDataStore(name = "user_settings")

data class UserSettings(
    val provider: String = "demo",
    val model: String = "gpt-4o-mini",
    val baseUrl: String = "https://api.openai.com/",
    val systemPrompt: String = DEFAULT_SYSTEM_PROMPT,
    val maxTokens: Int = 1024,
    val maxContext: Int = 12000,
    val temperature: Double = 0.7,
    val topP: Double = 1.0,
    val streaming: Boolean = true,
    val autoMemory: Boolean = true,
    val useMemory: Boolean = true,
    val localMode: Boolean = true,
    val darkTheme: Boolean = false,
    val fontScale: Float = 1f,
    val tokenLimit: Long = 100_000,
    val customMethod: String = "POST",
    val customHeaders: String = "",
    val customBody: String = """{"model":"{{model}}","messages":{{messages}},"max_tokens":{{max_tokens}},"temperature":{{temperature}}}""",
    val customResponsePath: String = "choices.0.message.content",
    val customInputUsagePath: String = "usage.prompt_tokens",
    val customOutputUsagePath: String = "usage.completion_tokens"
)

const val DEFAULT_SYSTEM_PROMPT =
    "Sen Türkçe konuşan, dürüst, dikkatli, açık ve öğretici bir yapay zekâ asistanısın. " +
        "Bilmediğin bilgileri uydurma; güncel doğrulama gereken konularda bunu belirt. " +
        "Kendini insan veya bilinçli bir varlık gibi tanıtma. Kişisel bilgileri izinsiz hafızaya alma. " +
        "Sağlık, hukuk, finans ve şans oyunlarında kesin sonuç veya garanti verme. " +
        "Şans oyunlarında olasılık ve riskleri açıkla; kazanma garantisi veya hile önerme. " +
        "Kod verirken güvenlik risklerini açıkla. Zararlı veya yasa dışı taleplerde güvenli alternatif sun. " +
        "Yanıtlarını mümkün olduğunca Türkçe, düzenli ve amaca uygun ver."

class SettingsRepository(private val context: Context) {
    private object Keys {
        val provider = stringPreferencesKey("provider")
        val model = stringPreferencesKey("model")
        val baseUrl = stringPreferencesKey("base_url")
        val systemPrompt = stringPreferencesKey("system_prompt")
        val maxTokens = intPreferencesKey("max_tokens")
        val maxContext = intPreferencesKey("max_context")
        val temperature = doublePreferencesKey("temperature")
        val topP = doublePreferencesKey("top_p")
        val streaming = booleanPreferencesKey("streaming")
        val autoMemory = booleanPreferencesKey("auto_memory")
        val useMemory = booleanPreferencesKey("use_memory")
        val localMode = booleanPreferencesKey("local_mode")
        val darkTheme = booleanPreferencesKey("dark_theme")
        val fontScale = doublePreferencesKey("font_scale")
        val tokenLimit = stringPreferencesKey("token_limit")
        val customMethod = stringPreferencesKey("custom_method")
        val customHeaders = stringPreferencesKey("custom_headers")
        val customBody = stringPreferencesKey("custom_body")
        val customResponsePath = stringPreferencesKey("custom_response_path")
        val customInputUsagePath = stringPreferencesKey("custom_input_usage_path")
        val customOutputUsagePath = stringPreferencesKey("custom_output_usage_path")
    }

    val settings: Flow<UserSettings> = context.settingsStore.data.map { p ->
        UserSettings(
            provider = p[Keys.provider] ?: "demo",
            model = p[Keys.model] ?: "gpt-4o-mini",
            baseUrl = p[Keys.baseUrl] ?: "https://api.openai.com/",
            systemPrompt = p[Keys.systemPrompt] ?: DEFAULT_SYSTEM_PROMPT,
            maxTokens = (p[Keys.maxTokens] ?: 1024).coerceIn(64, 16_384),
            maxContext = (p[Keys.maxContext] ?: 12_000).coerceIn(512, 200_000),
            temperature = (p[Keys.temperature] ?: 0.7).coerceIn(0.0, 2.0),
            topP = (p[Keys.topP] ?: 1.0).coerceIn(0.0, 1.0),
            streaming = p[Keys.streaming] ?: true,
            autoMemory = p[Keys.autoMemory] ?: true,
            useMemory = p[Keys.useMemory] ?: true,
            localMode = p[Keys.localMode] ?: true,
            darkTheme = p[Keys.darkTheme] ?: false,
            fontScale = ((p[Keys.fontScale] ?: 1.0).toFloat()).coerceIn(0.85f, 1.5f),
            tokenLimit = (p[Keys.tokenLimit]?.toLongOrNull() ?: 100_000L).coerceAtLeast(0),
            customMethod = p[Keys.customMethod] ?: "POST",
            customHeaders = p[Keys.customHeaders] ?: "",
            customBody = p[Keys.customBody] ?: UserSettings().customBody,
            customResponsePath = p[Keys.customResponsePath] ?: "choices.0.message.content",
            customInputUsagePath = p[Keys.customInputUsagePath] ?: "usage.prompt_tokens",
            customOutputUsagePath = p[Keys.customOutputUsagePath] ?: "usage.completion_tokens"
        )
    }

    suspend fun update(transform: (UserSettings) -> UserSettings) {
        val old = settings.first()
        val value = transform(old)
        val protectedHeader = Regex("(?i)^(authorization|proxy-authorization|cookie|set-cookie|.*(?:api[-_]?key|token|secret|credential).*)$")
        require(value.customHeaders.lineSequence().filter { it.contains(':') }.none { line ->
            protectedHeader.matches(line.substringBefore(':').trim())
        }) {
            "Gizli değerleri header ayarlarında tutmayın; sağlayıcı anahtarı şifreli alanda saklanmalıdır."
        }
        context.settingsStore.edit { p ->
            p[Keys.provider] = value.provider
            p[Keys.model] = value.model
            p[Keys.baseUrl] = value.baseUrl
            p[Keys.systemPrompt] = value.systemPrompt.take(12_000)
            p[Keys.maxTokens] = value.maxTokens.coerceIn(64, 16_384)
            p[Keys.maxContext] = value.maxContext.coerceIn(512, 200_000)
            p[Keys.temperature] = value.temperature.coerceIn(0.0, 2.0)
            p[Keys.topP] = value.topP.coerceIn(0.0, 1.0)
            p[Keys.streaming] = value.streaming
            p[Keys.autoMemory] = value.autoMemory
            p[Keys.useMemory] = value.useMemory
            p[Keys.localMode] = value.localMode
            p[Keys.darkTheme] = value.darkTheme
            p[Keys.fontScale] = value.fontScale.toDouble().coerceIn(0.85, 1.5)
            p[Keys.tokenLimit] = value.tokenLimit.coerceAtLeast(0).toString()
            p[Keys.customMethod] = value.customMethod
            p[Keys.customHeaders] = value.customHeaders.take(8000)
            p[Keys.customBody] = value.customBody.take(20_000)
            p[Keys.customResponsePath] = value.customResponsePath.take(200)
            p[Keys.customInputUsagePath] = value.customInputUsagePath.take(200)
            p[Keys.customOutputUsagePath] = value.customOutputUsagePath.take(200)
        }
    }
}
