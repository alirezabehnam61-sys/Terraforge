package com.terraforge.android.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.withTransaction
import org.json.JSONArray
import java.util.UUID

@Entity(tableName = "survey_projects")
data class SurveyProjectEntity(
    @PrimaryKey val id: String,
    val name: String,
    val createdAt: Long,
    val updatedAt: Long
)

@Entity(
    tableName = "survey_points",
    foreignKeys = [ForeignKey(
        entity = SurveyProjectEntity::class,
        parentColumns = ["id"],
        childColumns = ["projectId"],
        onDelete = ForeignKey.CASCADE
    )],
    indices = [Index("projectId"), Index(value = ["projectId", "ordinal"], unique = true)]
)
data class SurveyPointEntity(
    @PrimaryKey val id: String,
    val projectId: String,
    val ordinal: Int,
    val easting: Double,
    val northing: Double,
    val elevation: Double,
    val code: String?,
    val sourceLine: Int
)

@Entity(
    tableName = "survey_surfaces",
    foreignKeys = [ForeignKey(
        entity = SurveyProjectEntity::class,
        parentColumns = ["id"],
        childColumns = ["projectId"],
        onDelete = ForeignKey.CASCADE
    )],
    indices = [Index("projectId")]
)
data class SurveySurfaceEntity(
    @PrimaryKey val id: String,
    val projectId: String,
    val name: String,
    val createdAt: Long,
    val updatedAt: Long,
    val status: String = "EMPTY"
)

@Dao
interface ProjectDao {
    @Query("SELECT * FROM survey_projects ORDER BY updatedAt DESC, name COLLATE NOCASE")
    suspend fun getAll(): List<SurveyProjectEntity>

    @Query("SELECT * FROM survey_projects WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): SurveyProjectEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnore(project: SurveyProjectEntity)

    @Query("UPDATE survey_projects SET name = :name, updatedAt = :updatedAt WHERE id = :id")
    suspend fun rename(id: String, name: String, updatedAt: Long)

    @Query("DELETE FROM survey_projects WHERE id = :id")
    suspend fun deleteById(id: String): Int

    @Query("SELECT COUNT(*) FROM survey_projects")
    suspend fun count(): Int
}

@Dao
interface SurveyPointDao {
    @Query("SELECT * FROM survey_points WHERE projectId = :projectId ORDER BY ordinal ASC")
    suspend fun getForProject(projectId: String): List<SurveyPointEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAllIgnore(points: List<SurveyPointEntity>)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAll(points: List<SurveyPointEntity>)

    @Query("DELETE FROM survey_points WHERE projectId = :projectId")
    suspend fun deleteForProject(projectId: String)

    @Transaction
    suspend fun replaceForProject(projectId: String, points: List<SurveyPointEntity>) {
        deleteForProject(projectId)
        if (points.isNotEmpty()) insertAll(points)
    }
}

@Dao
interface SurveySurfaceDao {
    @Query("SELECT * FROM survey_surfaces WHERE projectId = :projectId ORDER BY name COLLATE NOCASE")
    suspend fun getForProject(projectId: String): List<SurveySurfaceEntity>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(surface: SurveySurfaceEntity)
}

@Database(
    entities = [SurveyProjectEntity::class, SurveyPointEntity::class, SurveySurfaceEntity::class],
    version = 1,
    exportSchema = false
)
abstract class TerraForgeDatabase : RoomDatabase() {
    abstract fun projectDao(): ProjectDao
    abstract fun pointDao(): SurveyPointDao
    abstract fun surfaceDao(): SurveySurfaceDao

    companion object {
        @Volatile private var INSTANCE: TerraForgeDatabase? = null

        fun getInstance(context: Context): TerraForgeDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    TerraForgeDatabase::class.java,
                    "terraforge.db"
                ).build().also { INSTANCE = it }
            }
    }
}

sealed interface LegacyMigrationResult {
    data object AlreadyMigrated : LegacyMigrationResult
    data class Migrated(val projectId: String, val pointCount: Int) : LegacyMigrationResult
    data class Failed(val reason: String) : LegacyMigrationResult
}

object LegacyProjectMigration {
    private const val PREFS = "terraforge_project"
    private const val POINTS_KEY = "points_v1"
    private const val MIGRATED_KEY = "room_migration_v1"
    const val LEGACY_PROJECT_ID = "legacy-default-project"

    suspend fun migrateIfNeeded(context: Context, database: TerraForgeDatabase): LegacyMigrationResult {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (prefs.getBoolean(MIGRATED_KEY, false)) return LegacyMigrationResult.AlreadyMigrated

        val raw = prefs.getString(POINTS_KEY, null)
        val parsed = try {
            if (raw.isNullOrBlank()) emptyList() else {
                val array = JSONArray(raw)
                List(array.length()) { index ->
                    val item = array.getJSONObject(index)
                    LegacyPoint(
                        ordinal = index,
                        easting = item.getDouble("e"),
                        northing = item.getDouble("n"),
                        elevation = item.getDouble("z"),
                        code = item.optString("code").takeIf { it.isNotEmpty() },
                        sourceLine = item.optInt("line", index + 1)
                    )
                }
            }
        } catch (error: Exception) {
            return LegacyMigrationResult.Failed(error.message ?: "Legacy points could not be parsed")
        }

        val now = System.currentTimeMillis()
        return try {
            database.withTransaction {
                database.projectDao().insertIgnore(
                    SurveyProjectEntity(LEGACY_PROJECT_ID, "Site Survey 01", now, now)
                )
                database.pointDao().insertAllIgnore(parsed.map { point ->
                    SurveyPointEntity(
                        id = "legacy-point-${point.ordinal}",
                        projectId = LEGACY_PROJECT_ID,
                        ordinal = point.ordinal,
                        easting = point.easting,
                        northing = point.northing,
                        elevation = point.elevation,
                        code = point.code,
                        sourceLine = point.sourceLine
                    )
                })
            }
            val marked = prefs.edit().putBoolean(MIGRATED_KEY, true).commit()
            if (!marked) LegacyMigrationResult.Failed("Migration saved, but completion marker could not be written; safe retry is available")
            else LegacyMigrationResult.Migrated(LEGACY_PROJECT_ID, parsed.size)
        } catch (error: Exception) {
            LegacyMigrationResult.Failed(error.message ?: "Database migration failed")
        }
    }

    private data class LegacyPoint(
        val ordinal: Int,
        val easting: Double,
        val northing: Double,
        val elevation: Double,
        val code: String?,
        val sourceLine: Int
    )
}

object ProjectFactory {
    fun create(name: String, now: Long = System.currentTimeMillis()) =
        SurveyProjectEntity(UUID.randomUUID().toString(), name.trim(), now, now)
}
