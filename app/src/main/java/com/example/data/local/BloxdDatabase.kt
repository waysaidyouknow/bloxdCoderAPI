package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "chat_messages")
data class ChatMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val role: String,
    val rawText: String,
    val targetName: String,
    val timestamp: Long,
    val modelTag: String? = null,
    val autoFixedCount: Int = 0
)

@Entity(tableName = "saved_snippets")
data class SavedSnippetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val code: String,
    val targetName: String,
    val note: String,
    val updatedAt: Long
)

@Dao
interface BloxdDao {
    @Query("SELECT * FROM chat_messages ORDER BY timestamp ASC, id ASC")
    fun observeMessages(): Flow<List<ChatMessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(entity: ChatMessageEntity): Long

    @Query("DELETE FROM chat_messages")
    suspend fun clearMessages()

    @Query("SELECT * FROM saved_snippets ORDER BY updatedAt DESC, id DESC")
    fun observeSnippets(): Flow<List<SavedSnippetEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSnippet(entity: SavedSnippetEntity): Long

    @Query("DELETE FROM saved_snippets WHERE id = :id")
    suspend fun deleteSnippet(id: Long)
}

@Database(
    entities = [ChatMessageEntity::class, SavedSnippetEntity::class],
    version = 1,
    exportSchema = false
)
abstract class BloxdDatabase : RoomDatabase() {
    abstract fun bloxdDao(): BloxdDao

    companion object {
        @Volatile
        private var instance: BloxdDatabase? = null

        fun getInstance(context: Context): BloxdDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    BloxdDatabase::class.java,
                    "bloxd_coder_local.db"
                ).build().also { instance = it }
            }
    }
}
