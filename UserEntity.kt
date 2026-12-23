package com.incidentia.app.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "usuarios",
    indices = [Index(value = ["correo"], unique = true)]
)
data class UserEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val nombre: String,
    val correo: String,
    val salt: String,
    @ColumnInfo(name = "clave_hash")
    val claveHash: String,
    val rol: String,
    @ColumnInfo(name = "creado_en")
    val creadoEn: String
)
