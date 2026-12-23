package com.incidentia.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.incidentia.app.security.SecurityUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [UserEntity::class, CategoryEntity::class, IncidentEntity::class, StateHistoryEntity::class],
    version = 1,
    exportSchema = false
)
abstract class IncidentiaDatabase : RoomDatabase() {
    abstract fun userDao(): UserDao
    abstract fun categoryDao(): CategoryDao
    abstract fun incidentDao(): IncidentDao
    abstract fun stateHistoryDao(): StateHistoryDao

    companion object {
        @Volatile
        private var INSTANCE: IncidentiaDatabase? = null

        fun getDatabase(context: Context): IncidentiaDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    IncidentiaDatabase::class.java,
                    "incidentia.db"
                )
                .addCallback(DatabaseCallback())
                .build()
                INSTANCE = instance
                instance
            }
        }

        private class DatabaseCallback : Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                super.onCreate(db)
                INSTANCE?.let { database ->
                    CoroutineScope(Dispatchers.IO).launch {
                        populateInitialData(database)
                    }
                }
            }

            private suspend fun populateInitialData(database: IncidentiaDatabase) {
                val categoryDao = database.categoryDao()
                val userDao = database.userDao()
                val incidentDao = database.incidentDao()
                val historyDao = database.stateHistoryDao()

                val categories = listOf(
                    CategoryEntity(id = 1, nombre = "Infraestructura"),
                    CategoryEntity(id = 2, nombre = "Tecnología"),
                    CategoryEntity(id = 3, nombre = "Seguridad"),
                    CategoryEntity(id = 4, nombre = "Servicios"),
                    CategoryEntity(id = 5, nombre = "Medio ambiente"),
                    CategoryEntity(id = 6, nombre = "Otros")
                )
                categoryDao.insertAll(categories)

                val adminSalt = SecurityUtils.generateSalt()
                val adminId = userDao.insert(
                    UserEntity(
                        id = 1,
                        nombre = "Administrador",
                        correo = "admin@incidentia.local",
                        salt = adminSalt,
                        claveHash = SecurityUtils.hashPassword("Admin2026!", adminSalt),
                        rol = "ADMIN",
                        creadoEn = SecurityUtils.now()
                    )
                )

                val userSalt = SecurityUtils.generateSalt()
                val userId = userDao.insert(
                    UserEntity(
                        id = 2,
                        nombre = "Usuario de prueba",
                        correo = "usuario@incidentia.local",
                        salt = userSalt,
                        claveHash = SecurityUtils.hashPassword("Usuario2026!", userSalt),
                        rol = "REPORTANTE",
                        creadoEn = SecurityUtils.now()
                    )
                )

                val now = SecurityUtils.now()

                val inc1 = incidentDao.insert(
                    IncidentEntity(
                        id = 1,
                        usuarioId = userId,
                        categoriaId = 1,
                        titulo = "Luminaria del pasillo averiada",
                        descripcion = "La luz no enciende desde el inicio de la jornada.",
                        ubicacion = "Pabellón A, pasillo",
                        prioridad = "Media",
                        estado = "Pendiente",
                        creadoEn = now,
                        actualizadoEn = now
                    )
                )
                historyDao.insert(
                    StateHistoryEntity(
                        incidenciaId = inc1,
                        usuarioId = userId,
                        estadoAnterior = null,
                        estadoNuevo = "Pendiente",
                        observacion = "Incidencia registrada.",
                        fecha = now
                    )
                )

                val inc2 = incidentDao.insert(
                    IncidentEntity(
                        id = 2,
                        usuarioId = userId,
                        categoriaId = 2,
                        titulo = "Computadora no inicia",
                        descripcion = "El equipo se apaga antes de cargar el sistema.",
                        ubicacion = "Laboratorio 2",
                        prioridad = "Alta",
                        estado = "En atención",
                        creadoEn = now,
                        actualizadoEn = now
                    )
                )
                historyDao.insert(
                    StateHistoryEntity(
                        incidenciaId = inc2,
                        usuarioId = userId,
                        estadoAnterior = null,
                        estadoNuevo = "Pendiente",
                        observacion = "Incidencia registrada.",
                        fecha = now
                    )
                )
                historyDao.insert(
                    StateHistoryEntity(
                        incidenciaId = inc2,
                        usuarioId = adminId,
                        estadoAnterior = "Pendiente",
                        estadoNuevo = "En atención",
                        observacion = "Asignado al personal técnico.",
                        fecha = now
                    )
                )

                val inc3 = incidentDao.insert(
                    IncidentEntity(
                        id = 3,
                        usuarioId = userId,
                        categoriaId = 4,
                        titulo = "Fuga de agua corregida",
                        descripcion = "Se detectó una fuga junto al lavadero.",
                        ubicacion = "Servicios generales",
                        prioridad = "Baja",
                        estado = "Resuelta",
                        creadoEn = now,
                        actualizadoEn = now
                    )
                )
                historyDao.insert(
                    StateHistoryEntity(
                        incidenciaId = inc3,
                        usuarioId = userId,
                        estadoAnterior = null,
                        estadoNuevo = "Pendiente",
                        observacion = "Incidencia registrada.",
                        fecha = now
                    )
                )
                historyDao.insert(
                    StateHistoryEntity(
                        incidenciaId = inc3,
                        usuarioId = adminId,
                        estadoAnterior = "Pendiente",
                        estadoNuevo = "Resuelta",
                        observacion = "La fuga fue reparada.",
                        fecha = now
                    )
                )
            }
        }
    }
}
