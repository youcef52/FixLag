package com.example.fixlag.data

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

@Entity(tableName = "connection_sessions")
data class ConnectionSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val gamePackage: String,
    val gameTitle: String,
    val regionId: String,
    val regionName: String,
    val serverId: String,
    val startedAtMs: Long,
    val durationSec: Long,
    val avgPingMs: Int?,
    val avgJitterMs: Int?,
    val packetLossPct: Float?,
    val resultStatus: String
)

@Entity(tableName = "my_games")
data class MyGameEntity(
    @PrimaryKey val packageName: String,
    val title: String,
    val addedAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "favorite_regions")
data class FavoriteRegionEntity(
    @PrimaryKey val regionId: String,
    val addedAtMs: Long = System.currentTimeMillis()
)

@Dao
interface ConnectionSessionDao {
    @Query("SELECT * FROM connection_sessions ORDER BY startedAtMs DESC")
    fun observeSessions(): Flow<List<ConnectionSessionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: ConnectionSessionEntity): Long

    @Query("DELETE FROM connection_sessions WHERE id = :id")
    suspend fun deleteSession(id: Long)

    @Query("DELETE FROM connection_sessions")
    suspend fun clearAll()
}

@Dao
interface MyGameDao {
    @Query("SELECT * FROM my_games ORDER BY addedAtMs DESC")
    fun observeMyGames(): Flow<List<MyGameEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addMyGame(game: MyGameEntity)

    @Query("DELETE FROM my_games WHERE packageName = :packageName")
    suspend fun removeMyGame(packageName: String)
}

@Dao
interface FavoriteRegionDao {
    @Query("SELECT regionId FROM favorite_regions")
    fun observeFavoriteIds(): Flow<List<String>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addFavorite(region: FavoriteRegionEntity)

    @Query("DELETE FROM favorite_regions WHERE regionId = :regionId")
    suspend fun removeFavorite(regionId: String)
}

@Database(
    entities = [
        ConnectionSessionEntity::class,
        MyGameEntity::class,
        FavoriteRegionEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class FixLagDatabase : RoomDatabase() {
    abstract fun sessionDao(): ConnectionSessionDao
    abstract fun myGameDao(): MyGameDao
    abstract fun favoriteRegionDao(): FavoriteRegionDao

    companion object {
        @Volatile
        private var INSTANCE: FixLagDatabase? = null

        fun getInstance(context: Context): FixLagDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    FixLagDatabase::class.java,
                    "fixlag_local.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
