package com.hpl.voiceoperating.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [CommandEntity::class, ModeEntity::class, HistoryEntity::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun commands(): CommandDao
    abstract fun modes(): ModeDao
    abstract fun history(): HistoryDao

    companion object {
        fun create(context: Context): AppDatabase =
            Room.databaseBuilder(context.applicationContext, AppDatabase::class.java, "hpl.db").build()

        val defaultModes = listOf(
            ModeEntity(name = "study", brightness = 60, dnd = 1),
            ModeEntity(name = "night", brightness = 10, volume = 20, dnd = 1, openDisplaySettings = true),
            ModeEntity(name = "office", volume = 30)
        )
    }
}
