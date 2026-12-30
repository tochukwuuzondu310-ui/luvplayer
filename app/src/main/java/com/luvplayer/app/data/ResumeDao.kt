package com.luvplayer.app.data

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import android.content.Context

@Entity(tableName = "resume_positions")
data class ResumeEntity(
    @PrimaryKey val mediaId: Long,
    val positionMs: Long,
    val durationMs: Long,
    val updatedAt: Long,
)

@Dao
interface ResumeDao {
    @Query("SELECT * FROM resume_positions WHERE mediaId = :mediaId LIMIT 1")
    suspend fun get(mediaId: Long): ResumeEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: ResumeEntity)
}

@Database(entities = [ResumeEntity::class], version = 1, exportSchema = false)
abstract class LuvDatabase : RoomDatabase() {
    abstract fun resumeDao(): ResumeDao

    companion object {
        @Volatile
        private var instance: LuvDatabase? = null

        fun get(context: Context): LuvDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    LuvDatabase::class.java,
                    "luvplayer.db",
                ).build().also { instance = it }
            }
    }
}
