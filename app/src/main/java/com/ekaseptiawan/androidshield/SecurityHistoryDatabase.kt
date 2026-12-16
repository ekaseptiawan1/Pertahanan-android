package com.ekaseptiawan.androidshield

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase

@Entity(tableName = "security_scan_history")
data class SecurityScanHistory(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val scannedAt: Long,
    val visibleApps: Int,
    val appsNeedingReview: Int,
    val sensitivePermissions: Int,
    val grantedSensitivePermissions: Int,
    val warningChecks: Int
)

@Dao
interface SecurityHistoryDao {
    @Insert
    suspend fun insert(record: SecurityScanHistory)

    @Query("SELECT * FROM security_scan_history ORDER BY scannedAt DESC LIMIT 50")
    suspend fun getLatest(): List<SecurityScanHistory>

    @Query("DELETE FROM security_scan_history")
    suspend fun clear()
}

@Database(entities = [SecurityScanHistory::class], version = 1, exportSchema = false)
abstract class SecurityHistoryDatabase : RoomDatabase() {
    abstract fun historyDao(): SecurityHistoryDao

    companion object {
        @Volatile private var INSTANCE: SecurityHistoryDatabase? = null

        fun getInstance(context: Context): SecurityHistoryDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    SecurityHistoryDatabase::class.java,
                    "android_shield_history.db"
                ).build().also { INSTANCE = it }
            }
    }
}
