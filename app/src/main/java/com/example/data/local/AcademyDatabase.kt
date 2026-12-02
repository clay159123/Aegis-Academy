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
import androidx.room.Transaction

@Entity(tableName = "academy")
data class AcademyEntity(
    @PrimaryKey val id: Int = 1,
    val year: Int,
    val semesterName: String,
    val week: Int,
    val treasury: Int,
    val prestige: Int,
    val honor: Double,
    val commissionedTotal: Int,
    val pendingDilemmaId: String?,
    val officeHours: Int,
    /** "BILLET=cadetId;BILLET=cadetId" */
    val billetsCsv: String,
    val rngSeed: Long,
    /** "PILLAR=hours;..." */
    val curriculumCsv: String,
    val rigorName: String,
    val uniformCsv: String,
    /** "AWARD=n;..." */
    val boardUsedCsv: String,
    val boardAdjourned: Boolean,
    val appointmentsPending: Boolean,
    val squadLeadersPending: Boolean,
    val sortingPending: Boolean,
    /** "ALPHA=12;..." */
    val companyPointsCsv: String,
    /** "ALPHA=1,3;..." years won */
    val streamersCsv: String,
    val recentDilemmasCsv: String,
    val inboxCsv: String = "",
    val recentInboxCsv: String = "",
    val calendarCsv: String = "",
    val boardConferredCsv: String = "",
    val pendingCeremonyText: String = "",
    val ceremoniesText: String = "",
    val staffText: String = "",
    val applicantsText: String = "",
    /** "cadetId|AWARD|reason" per line */
    val reviewsText: String,
    val billetReviewsText: String = "",
    /** "BUILDING=tier;..." */
    val campusCsv: String,
    /** "BUILDING=toTier:weeksLeft;..." */
    val projectsCsv: String,
    /** "graduationYear=entered;..." */
    val classSizesCsv: String
)

@Entity(tableName = "cadets")
data class CadetEntity(
    @PrimaryKey val id: String,
    val firstName: String,
    val lastName: String,
    val skinToneName: String,
    val faceSeed: Int,
    val hometown: String,
    val classYearName: String,
    val companyName: String,
    val squad: Int,
    val leadership: Double,
    val tactics: Double,
    val academics: Double,
    val fitness: Double,
    val discipline: Double,
    val morale: Double,
    val fatigue: Double,
    val potential: Double,
    val demerits: Int,
    val onProbation: Boolean,
    val lastMentoredTurn: Int,
    /** "AWARD=n;..." */
    val awardsCsv: String,
    val cleanTerms: Int,
    val specialtyName: String?,
    val declaredName: String?,
    val specialtyOverdue: Boolean,
    val counseledTurn: Int,
    val waverName: String?,
    val waverWeeks: Int,
    val deniedName: String?
)

@Entity(tableName = "alumni")
data class AlumnusEntity(
    @PrimaryKey val id: String,
    val name: String,
    val gradYear: Int,
    val overall: Int,
    val branchName: String,
    val classRank: Int,
    val honors: String
)

@Entity(tableName = "reports")
data class ReportEntity(
    @PrimaryKey val turn: Int,
    val title: String,
    /** One line per entry: "TONE|text" */
    val linesText: String,
    val treasuryDelta: Int,
    val prestigeDelta: Int,
    val honorDelta: Double
)

@Dao
interface AcademyDao {
    @Query("SELECT * FROM academy WHERE id = 1")
    suspend fun academy(): AcademyEntity?

    @Query("SELECT * FROM cadets")
    suspend fun cadets(): List<CadetEntity>

    @Query("SELECT * FROM alumni ORDER BY gradYear DESC, classRank ASC")
    suspend fun alumni(): List<AlumnusEntity>

    @Query("SELECT * FROM reports ORDER BY turn DESC LIMIT :limit")
    suspend fun recentReports(limit: Int): List<ReportEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAcademy(a: AcademyEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCadets(c: List<CadetEntity>)

    @Query("DELETE FROM cadets WHERE id NOT IN (:keep)")
    suspend fun deleteCadetsNotIn(keep: List<String>)

    @Query("DELETE FROM cadets")
    suspend fun deleteAllCadets()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAlumni(a: List<AlumnusEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertReport(r: ReportEntity)

    @Query("DELETE FROM reports WHERE turn < :minTurn")
    suspend fun trimReports(minTurn: Int)

    @Query("DELETE FROM academy")
    suspend fun deleteAcademy()

    @Query("DELETE FROM alumni")
    suspend fun deleteAlumni()

    @Query("DELETE FROM reports")
    suspend fun deleteReports()

    @Transaction
    suspend fun saveAll(academy: AcademyEntity, cadets: List<CadetEntity>, alumni: List<AlumnusEntity>, report: ReportEntity?) {
        upsertAcademy(academy)
        if (cadets.isEmpty()) deleteAllCadets() else deleteCadetsNotIn(cadets.map { it.id })
        upsertCadets(cadets)
        upsertAlumni(alumni)
        if (report != null) {
            upsertReport(report)
            trimReports(report.turn - 40)
        }
    }

    @Transaction
    suspend fun wipe() {
        deleteAcademy(); deleteAllCadets(); deleteAlumni(); deleteReports()
    }
}

@Database(
    entities = [AcademyEntity::class, CadetEntity::class, AlumnusEntity::class, ReportEntity::class],
    version = 22,
    exportSchema = false
)
abstract class AcademyDatabase : RoomDatabase() {
    abstract fun dao(): AcademyDao

    companion object {
        @Volatile private var INSTANCE: AcademyDatabase? = null

        fun getInstance(context: Context): AcademyDatabase = INSTANCE ?: synchronized(this) {
            INSTANCE ?: Room.databaseBuilder(context.applicationContext, AcademyDatabase::class.java, "aegis_academy.db")
                .fallbackToDestructiveMigration(dropAllTables = true)
                .build()
                .also { INSTANCE = it }
        }
    }
}
