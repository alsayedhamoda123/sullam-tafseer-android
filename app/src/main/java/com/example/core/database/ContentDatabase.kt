package com.example.core.database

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
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "content_packs")
data class ContentPackEntity(
    @PrimaryKey val packId: String,
    val titleAr: String,
    val titleEn: String,
    val descriptionAr: String,
    val descriptionEn: String,
    val version: String,
    val schemaVersion: String,
    val author: String,
    val isBuiltIn: Boolean,
    val courseCount: Int,
    val unitCount: Int,
    val lessonCount: Int,
    val installedAt: Long,
    val sizeBytes: Long,
    val license: String,
)

@Entity(
    tableName = "courses",
    indices = [androidx.room.Index(value = ["packId"])],
)
data class CourseEntity(
    @PrimaryKey val id: String,
    val packId: String,
    val titleAr: String,
    val titleEn: String,
    val subtitleAr: String,
    val subtitleEn: String,
    val descriptionAr: String,
    val descriptionEn: String,
    val author: String,
    val level: String,
    val estimatedMinutes: Int,
    val unitCount: Int,
    val lessonCount: Int,
    val tagsCsv: String,
    val orderIndex: Int,
    val trackId: String = "beginners",
    val category: String = "",
    val colorKey: String = "",
)

@Entity(
    tableName = "units",
    indices = [androidx.room.Index(value = ["courseId"])],
)
data class UnitEntity(
    @PrimaryKey val id: String,
    val packId: String,
    val courseId: String,
    val titleAr: String,
    val titleEn: String,
    val descriptionAr: String,
    val descriptionEn: String,
    val orderIndex: Int,
    val lessonCount: Int,
)

@Entity(
    tableName = "lessons",
    indices = [androidx.room.Index(value = ["unitId"])],
)
data class LessonEntity(
    @PrimaryKey val id: String,
    val packId: String,
    val unitId: String,
    val courseId: String,
    val titleAr: String,
    val titleEn: String,
    val orderIndex: Int,
    val estimatedMinutes: Int,
    val isRequired: Boolean,
    val pageCount: Int,
    val pagesJson: String,
)

@Entity(tableName = "knowledge_items")
data class KnowledgeItemEntity(
    @PrimaryKey val id: String,
    val packId: String,
    val courseId: String,
    val title: String,
    val summary: String,
    val surahName: String,
    val ayahRef: String,
    val domain: String,
    val examplePrompt: String,
    val exampleAnswer: String,
    val relatedLessonId: String?,
)

@Dao
interface ContentDao {

    @Query("SELECT * FROM content_packs ORDER BY isBuiltIn DESC, installedAt DESC")
    fun observePacks(): Flow<List<ContentPackEntity>>

    @Query("SELECT * FROM content_packs WHERE packId = :packId LIMIT 1")
    suspend fun getPackById(packId: String): ContentPackEntity?

    @Query("SELECT COUNT(*) FROM content_packs")
    suspend fun countPacks(): Int

    @Query("SELECT * FROM courses ORDER BY orderIndex ASC, id ASC")
    fun observeCourses(): Flow<List<CourseEntity>>

    @Query("SELECT * FROM courses WHERE id = :courseId LIMIT 1")
    fun observeCourse(courseId: String): Flow<CourseEntity?>

    @Query("SELECT * FROM units WHERE courseId = :courseId ORDER BY orderIndex ASC")
    fun observeUnitsForCourse(courseId: String): Flow<List<UnitEntity>>

    @Query("SELECT * FROM units WHERE id = :unitId LIMIT 1")
    fun observeUnit(unitId: String): Flow<UnitEntity?>

    @Query("SELECT * FROM lessons ORDER BY orderIndex ASC")
    fun observeAllLessons(): Flow<List<LessonEntity>>

    @Query("SELECT * FROM lessons WHERE courseId = :courseId ORDER BY orderIndex ASC")
    fun observeLessonsForCourse(courseId: String): Flow<List<LessonEntity>>

    @Query("SELECT * FROM lessons WHERE unitId = :unitId ORDER BY orderIndex ASC")
    fun observeLessonsForUnit(unitId: String): Flow<List<LessonEntity>>

    @Query("SELECT * FROM lessons WHERE id = :lessonId LIMIT 1")
    suspend fun getLessonById(lessonId: String): LessonEntity?

    @Query("SELECT * FROM knowledge_items ORDER BY courseId ASC, id ASC")
    fun observeAllKnowledgeItems(): Flow<List<KnowledgeItemEntity>>

    @Query("SELECT * FROM knowledge_items WHERE id = :id LIMIT 1")
    suspend fun getKnowledgeItemById(id: String): KnowledgeItemEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPack(pack: ContentPackEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCourses(courses: List<CourseEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUnits(units: List<UnitEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLessons(lessons: List<LessonEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertKnowledgeItems(items: List<KnowledgeItemEntity>)

    @Query("DELETE FROM knowledge_items WHERE packId = :packId")
    suspend fun deleteKnowledgeForPack(packId: String)

    @Query("DELETE FROM lessons WHERE packId = :packId")
    suspend fun deleteLessonsForPack(packId: String)

    @Query("DELETE FROM units WHERE packId = :packId")
    suspend fun deleteUnitsForPack(packId: String)

    @Query("DELETE FROM courses WHERE packId = :packId")
    suspend fun deleteCoursesForPack(packId: String)

    @Query("DELETE FROM content_packs WHERE packId = :packId")
    suspend fun deletePack(packId: String)

    @Transaction
    suspend fun deletePackAtomically(packId: String) {
        deleteKnowledgeForPack(packId)
        deleteLessonsForPack(packId)
        deleteUnitsForPack(packId)
        deleteCoursesForPack(packId)
        deletePack(packId)
    }

    @Transaction
    suspend fun replacePackAtomically(
        pack: ContentPackEntity,
        courses: List<CourseEntity>,
        units: List<UnitEntity>,
        lessons: List<LessonEntity>,
        knowledgeItems: List<KnowledgeItemEntity>,
    ) {
        deletePackAtomically(pack.packId)
        insertPack(pack)
        insertCourses(courses)
        insertUnits(units)
        insertLessons(lessons)
        insertKnowledgeItems(knowledgeItems)
    }
}

@Database(
    entities = [
        ContentPackEntity::class,
        CourseEntity::class,
        UnitEntity::class,
        LessonEntity::class,
        KnowledgeItemEntity::class,
    ],
    version = 3,
    exportSchema = false,
)
abstract class ContentDatabase : RoomDatabase() {
    abstract fun contentDao(): ContentDao

    companion object {
        val MIGRATION_2_3 = object : androidx.room.migration.Migration(2, 3) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                // Schema-compatible upgrade keeping all existing content packs, courses, units, and lessons intact.
                db.execSQL("CREATE INDEX IF NOT EXISTS index_courses_packId ON courses(packId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_units_courseId ON units(courseId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_lessons_unitId ON lessons(unitId)")
            }
        }

        fun build(context: Context): ContentDatabase =
            Room.databaseBuilder(
                context.applicationContext,
                ContentDatabase::class.java,
                "sullam_content.db",
            )
                .addMigrations(MIGRATION_2_3)
                .build()
    }
}
