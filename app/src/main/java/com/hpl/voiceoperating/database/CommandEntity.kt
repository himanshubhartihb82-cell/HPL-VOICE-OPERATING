package com.hpl.voiceoperating.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "commands")
data class CommandEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val trigger: String,
    val actionType: String,
    val actionValue: String,
    val requireOwner: Boolean = false,
    val enabled: Boolean = true
)

@Entity(tableName = "modes")
data class ModeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val appPackage: String = "",
    val secondAppPackage: String = "",
    /** -1 means "leave unchanged". */
    val brightness: Int = -1,
    val volume: Int = -1,
    /** -1 unchanged, 0 off, 1 on. */
    val dnd: Int = -1,
    val openDisplaySettings: Boolean = false,
    val stopListening: Boolean = false
)

@Entity(tableName = "history")
data class HistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val time: Long,
    val command: String,
    val result: String,
    val success: Boolean
)
