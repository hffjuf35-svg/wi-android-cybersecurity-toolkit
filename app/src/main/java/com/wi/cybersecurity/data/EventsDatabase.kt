package com.wi.cybersecurity.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "security_events")
data class SecurityEvent(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestamp: Long,
    val category: String,
    val message: String,
    val severity: String = "INFO"
)

@Dao
interface EventDao {
    @Query("SELECT * FROM security_events ORDER BY timestamp DESC LIMIT 300")
    fun observeRecent(): Flow<List<SecurityEvent>>

    @Insert
    suspend fun insert(event: SecurityEvent)

    @Query("DELETE FROM security_events")
    suspend fun clear()
}

@Database(entities = [SecurityEvent::class], version = 1, exportSchema = false)
abstract class EventsDatabase : RoomDatabase() {
    abstract fun events(): EventDao

    companion object {
        @Volatile private var INSTANCE: EventsDatabase? = null
        fun get(context: Context): EventsDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    EventsDatabase::class.java,
                    "wi-events.db"
                ).build().also { INSTANCE = it }
            }
    }
}
