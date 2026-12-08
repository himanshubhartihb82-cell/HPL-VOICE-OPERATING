package com.hpl.voiceoperating.database

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface CommandDao {
    @Query("SELECT * FROM commands ORDER BY name")
    fun observe(): Flow<List<CommandEntity>>

    @Query("SELECT * FROM commands WHERE enabled = 1")
    suspend fun enabled(): List<CommandEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun save(command: CommandEntity)

    @Delete
    suspend fun delete(command: CommandEntity)
}

@Dao
interface ModeDao {
    @Query("SELECT * FROM modes ORDER BY id")
    fun observe(): Flow<List<ModeEntity>>

    @Query("SELECT * FROM modes")
    suspend fun all(): List<ModeEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun save(mode: ModeEntity)

    @Delete
    suspend fun delete(mode: ModeEntity)
}

@Dao
interface HistoryDao {
    @Query("SELECT * FROM history ORDER BY time DESC LIMIT 100")
    fun observe(): Flow<List<HistoryEntity>>

    @Insert
    suspend fun add(item: HistoryEntity)

    @Query("DELETE FROM history")
    suspend fun clear()
}
