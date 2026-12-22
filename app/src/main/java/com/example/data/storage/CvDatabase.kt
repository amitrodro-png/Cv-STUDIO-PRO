package com.example.data.storage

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
import com.example.data.model.CvDocument
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Entity(tableName = "cv_documents")
data class CvDocumentEntity(
    @PrimaryKey val id: String,
    val title: String,
    val templateId: String,
    val themeId: String,
    val pageMode: String,
    val jsonPayload: String,
    val updatedAt: Long,
    val isActive: Boolean = false,
    val isTrashed: Boolean = false
)

@Dao
interface CvDao {
    @Query("SELECT * FROM cv_documents WHERE isTrashed = 0 ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<CvDocumentEntity>>

    @Query("SELECT * FROM cv_documents WHERE isTrashed = 1 ORDER BY updatedAt DESC")
    fun observeTrashed(): Flow<List<CvDocumentEntity>>

    @Query("SELECT * FROM cv_documents WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): CvDocumentEntity?

    @Query("SELECT * FROM cv_documents WHERE isActive = 1 AND isTrashed = 0 ORDER BY updatedAt DESC LIMIT 1")
    suspend fun getActive(): CvDocumentEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: CvDocumentEntity)

    @Query("UPDATE cv_documents SET isActive = (id = :activeId)")
    suspend fun markActive(activeId: String)

    @Query("UPDATE cv_documents SET isTrashed = :trashed, isActive = 0 WHERE id = :id")
    suspend fun setTrashed(id: String, trashed: Boolean)

    @Query("DELETE FROM cv_documents WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Database(entities = [CvDocumentEntity::class], version = 2, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun cvDao(): CvDao

    companion object {
        @Volatile
        private var instance: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "cv_studio_db"
                ).fallbackToDestructiveMigration(dropAllTables = true).build().also { instance = it }
            }
    }
}

data class SavedCvSummary(
    val id: String,
    val title: String,
    val templateId: String,
    val pageMode: String,
    val updatedAt: Long,
    val isActive: Boolean,
    val isTrashed: Boolean = false
)

class CvRepository(private val dao: CvDao) {
    val savedSummaries: Flow<List<SavedCvSummary>> = dao.observeAll().map { rows ->
        rows.map {
            SavedCvSummary(it.id, it.title, it.templateId, it.pageMode, it.updatedAt, it.isActive, it.isTrashed)
        }
    }

    val trashedSummaries: Flow<List<SavedCvSummary>> = dao.observeTrashed().map { rows ->
        rows.map {
            SavedCvSummary(it.id, it.title, it.templateId, it.pageMode, it.updatedAt, it.isActive, it.isTrashed)
        }
    }

    suspend fun loadActiveOrNull(): CvDocument? {
        val row = dao.getActive() ?: return null
        return runCatching { CvSerializer.fromJson(row.jsonPayload) }.getOrNull()
    }

    suspend fun loadById(id: String): CvDocument? {
        val row = dao.getById(id) ?: return null
        return runCatching {
            val doc = CvSerializer.fromJson(row.jsonPayload)
            dao.setTrashed(id, false)
            dao.markActive(id)
            doc
        }.getOrNull()
    }

    suspend fun save(doc: CvDocument, markActive: Boolean = true) {
        val now = System.currentTimeMillis()
        val updated = doc.copy(updatedAt = now)
        dao.upsert(
            CvDocumentEntity(
                id = updated.id,
                title = updated.title,
                templateId = updated.templateId.name,
                themeId = updated.themeId.name,
                pageMode = updated.pageMode.name,
                jsonPayload = CvSerializer.toJson(updated),
                updatedAt = now,
                isActive = markActive,
                isTrashed = false
            )
        )
        if (markActive) dao.markActive(updated.id)
    }

    suspend fun moveToTrash(id: String) = dao.setTrashed(id, true)
    suspend fun restoreFromTrash(id: String) = dao.setTrashed(id, false)
    suspend fun deletePermanently(id: String) = dao.deleteById(id)
}
