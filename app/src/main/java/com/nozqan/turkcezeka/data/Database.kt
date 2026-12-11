package com.nozqan.turkcezeka.data

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.Serializable

@Serializable
@Entity(indices = [Index("updatedAt"), Index("isPinned"), Index("isArchived")])
data class ChatSession(
    @PrimaryKey val id: String,
    val title: String,
    val createdAt: Long,
    val updatedAt: Long,
    val isPinned: Boolean = false,
    val isArchived: Boolean = false
)

@Serializable
@Entity(
    foreignKeys = [ForeignKey(
        entity = ChatSession::class,
        parentColumns = ["id"],
        childColumns = ["chatId"],
        onDelete = ForeignKey.CASCADE
    )],
    indices = [Index("chatId"), Index("createdAt")]
)
data class ChatMessage(
    @PrimaryKey val id: String,
    val chatId: String,
    val role: String,
    val content: String,
    val createdAt: Long,
    val inputTokens: Int = 0,
    val outputTokens: Int = 0,
    val tokenEstimate: Boolean = false,
    val feedback: Int? = null,
    val sources: String = ""
)

@Serializable
@Entity(indices = [Index("category"), Index("updatedAt")])
data class MemoryItem(
    @PrimaryKey val id: String,
    val content: String,
    val category: String,
    val source: String,
    val confidence: Int,
    val createdAt: Long,
    val updatedAt: Long
)

@Serializable
@Entity(indices = [Index("title"), Index("contentHash"), Index("createdAt")])
data class KnowledgeDocument(
    @PrimaryKey val id: String,
    val title: String,
    val category: String,
    val tags: String,
    val sourceUrl: String,
    val contentHash: String,
    val status: String,
    val createdAt: Long,
    val updatedAt: Long,
    val error: String = ""
)

@Serializable
@Entity(
    foreignKeys = [ForeignKey(
        entity = KnowledgeDocument::class,
        parentColumns = ["id"],
        childColumns = ["documentId"],
        onDelete = ForeignKey.CASCADE
    )],
    indices = [Index("documentId"), Index("text")]
)
data class KnowledgeChunk(
    @PrimaryKey val id: String,
    val documentId: String,
    val ordinal: Int,
    val text: String
)

@Serializable
@Entity(
    foreignKeys = [ForeignKey(
        entity = ChatMessage::class,
        parentColumns = ["id"],
        childColumns = ["messageId"],
        onDelete = ForeignKey.CASCADE
    )],
    indices = [Index("messageId")]
)
data class UserFeedback(
    @PrimaryKey val id: String,
    val messageId: String,
    val rating: Int,
    val note: String,
    val createdAt: Long
)

@Serializable
@Entity(indices = [Index("createdAt"), Index("chatId"), Index("provider"), Index("model")])
data class TokenUsage(
    @PrimaryKey val id: String,
    val chatId: String,
    val provider: String,
    val model: String,
    val inputTokens: Int,
    val outputTokens: Int,
    val estimated: Boolean,
    val createdAt: Long,
    val costMicros: Long? = null
)

@Serializable
@Entity(indices = [Index("day")])
data class DailyUsage(@PrimaryKey val day: String, val inputTokens: Long, val outputTokens: Long)

@Serializable
@Entity(indices = [Index("month")])
data class MonthlyUsage(@PrimaryKey val month: String, val inputTokens: Long, val outputTokens: Long)

@Serializable
@Entity
data class ExportRecord(
    @PrimaryKey val id: String,
    val format: String,
    val createdAt: Long,
    val itemCount: Int
)

@Serializable
@Entity(indices = [Index("createdAt"), Index("category")])
data class AppEvent(
    @PrimaryKey val id: String,
    val category: String,
    val message: String,
    val requestId: String?,
    val createdAt: Long
)

@Serializable
@Entity
data class ProviderHealthStatus(
    @PrimaryKey val provider: String,
    val reachable: Boolean,
    val checkedAt: Long,
    val message: String
)

@Dao
interface ChatDao {
    @Query("SELECT * FROM ChatSession WHERE isArchived = 0 ORDER BY isPinned DESC, updatedAt DESC")
    fun observeChats(): Flow<List<ChatSession>>

    @Query("SELECT * FROM ChatSession WHERE title LIKE '%' || :query || '%' ORDER BY updatedAt DESC")
    fun searchChats(query: String): Flow<List<ChatSession>>

    @Query("SELECT * FROM ChatSession WHERE id = :id")
    suspend fun getChat(id: String): ChatSession?

    @Query("SELECT * FROM ChatSession WHERE id = :id")
    fun observeChat(id: String): Flow<ChatSession?>

    @Query("SELECT * FROM ChatMessage WHERE chatId = :chatId ORDER BY createdAt ASC")
    fun observeMessages(chatId: String): Flow<List<ChatMessage>>

    @Query("SELECT * FROM ChatMessage WHERE chatId = :chatId ORDER BY createdAt ASC")
    suspend fun messages(chatId: String): List<ChatMessage>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putChat(chat: ChatSession)

    @Insert
    suspend fun insertMessage(message: ChatMessage)

    @Update
    suspend fun updateMessage(message: ChatMessage)

    @Query("UPDATE ChatSession SET title = :title, updatedAt = :updatedAt WHERE id = :id")
    suspend fun rename(id: String, title: String, updatedAt: Long)

    @Query("UPDATE ChatSession SET isPinned = :pinned WHERE id = :id")
    suspend fun pin(id: String, pinned: Boolean)

    @Query("UPDATE ChatSession SET isArchived = :archived WHERE id = :id")
    suspend fun archive(id: String, archived: Boolean)

    @Query("DELETE FROM ChatSession WHERE id = :id")
    suspend fun deleteChat(id: String)

    @Query("DELETE FROM ChatSession")
    suspend fun deleteAllChats()

    @Query("SELECT * FROM ChatSession WHERE isArchived = 1 ORDER BY updatedAt DESC")
    fun observeArchived(): Flow<List<ChatSession>>

    @Transaction
    suspend fun insertPair(user: ChatMessage, assistant: ChatMessage) {
        insertMessage(user)
        insertMessage(assistant)
    }
}

@Dao
interface MemoryDao {
    @Query("SELECT * FROM MemoryItem ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<MemoryItem>>

    @Query("SELECT * FROM MemoryItem WHERE content LIKE '%' || :query || '%' OR category LIKE '%' || :query || '%' ORDER BY updatedAt DESC")
    fun search(query: String): Flow<List<MemoryItem>>

    @Query("SELECT * FROM MemoryItem")
    suspend fun all(): List<MemoryItem>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun put(item: MemoryItem)

    @Query("DELETE FROM MemoryItem WHERE id = :id")
    suspend fun delete(id: String)

    @Query("DELETE FROM MemoryItem")
    suspend fun deleteAll()
}

@Dao
interface KnowledgeDao {
    @Query("SELECT * FROM KnowledgeDocument ORDER BY createdAt DESC")
    fun observeDocuments(): Flow<List<KnowledgeDocument>>

    @Query("SELECT * FROM KnowledgeDocument WHERE id = :id")
    suspend fun getDocument(id: String): KnowledgeDocument?

    @Query("SELECT * FROM KnowledgeDocument WHERE contentHash = :hash LIMIT 1")
    suspend fun findByHash(hash: String): KnowledgeDocument?

    @Query("SELECT * FROM KnowledgeChunk")
    suspend fun allChunks(): List<KnowledgeChunk>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putDocument(document: KnowledgeDocument)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putChunks(chunks: List<KnowledgeChunk>)

    @Query("DELETE FROM KnowledgeDocument WHERE id = :id")
    suspend fun deleteDocument(id: String)

    @Query("DELETE FROM KnowledgeChunk WHERE documentId = :documentId")
    suspend fun deleteChunks(documentId: String)

    @Query("DELETE FROM KnowledgeDocument")
    suspend fun deleteAll()
}

@Dao
interface UsageDao {
    @Query("SELECT * FROM TokenUsage ORDER BY createdAt DESC")
    fun observeUsage(): Flow<List<TokenUsage>>

    @Query("SELECT * FROM TokenUsage WHERE createdAt >= :from ORDER BY createdAt DESC")
    suspend fun since(from: Long): List<TokenUsage>

    @Insert
    suspend fun insertUsage(item: TokenUsage)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putDaily(item: DailyUsage)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putMonthly(item: MonthlyUsage)

    @Query("DELETE FROM TokenUsage")
    suspend fun clearUsage()
}

@Dao
interface FeedbackDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun put(item: UserFeedback)
}

@Dao
interface RecordsDao {
    @Insert
    suspend fun putExport(item: ExportRecord)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putEvent(item: AppEvent)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putHealth(item: ProviderHealthStatus)
}

@Database(
    entities = [
        ChatSession::class, ChatMessage::class, MemoryItem::class, KnowledgeDocument::class,
        KnowledgeChunk::class, UserFeedback::class, TokenUsage::class, DailyUsage::class,
        MonthlyUsage::class, ExportRecord::class, AppEvent::class, ProviderHealthStatus::class
    ],
    version = 1,
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun chatDao(): ChatDao
    abstract fun memoryDao(): MemoryDao
    abstract fun knowledgeDao(): KnowledgeDao
    abstract fun usageDao(): UsageDao
    abstract fun feedbackDao(): FeedbackDao
    abstract fun recordsDao(): RecordsDao
}
