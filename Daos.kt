package com.incidentia.app.data.local

import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update

data class IncidentWithDetails(
    @Embedded val incident: IncidentEntity,
    val categoryName: String,
    val ownerName: String
)

data class HistoryWithUser(
    @Embedded val history: StateHistoryEntity,
    val personName: String
)

@Dao
interface UserDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(user: UserEntity): Long

    @Query("SELECT * FROM usuarios WHERE correo = :email COLLATE NOCASE LIMIT 1")
    suspend fun getByEmail(email: String): UserEntity?

    @Query("SELECT * FROM usuarios WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): UserEntity?

    @Query("UPDATE usuarios SET salt = :salt, clave_hash = :claveHash WHERE id = :userId")
    suspend fun updatePassword(userId: Long, salt: String, claveHash: String): Int
}

@Dao
interface CategoryDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(categories: List<CategoryEntity>)

    @Query("SELECT * FROM categorias ORDER BY id ASC")
    suspend fun getAll(): List<CategoryEntity>
}

@Dao
interface IncidentDao {
    @Insert
    suspend fun insert(incident: IncidentEntity): Long

    @Update
    suspend fun update(incident: IncidentEntity): Int

    @Query("DELETE FROM incidencias WHERE id = :id")
    suspend fun deleteById(id: Long): Int

    @Query("""
        SELECT i.*, c.nombre AS categoryName, u.nombre AS ownerName 
        FROM incidencias i 
        JOIN categorias c ON i.categoria_id = c.id 
        JOIN usuarios u ON i.usuario_id = u.id 
        WHERE i.id = :id LIMIT 1
    """)
    suspend fun getById(id: Long): IncidentWithDetails?

    @Query("""
        SELECT i.*, c.nombre AS categoryName, u.nombre AS ownerName 
        FROM incidencias i 
        JOIN categorias c ON i.categoria_id = c.id 
        JOIN usuarios u ON i.usuario_id = u.id 
        WHERE i.id = :id AND i.usuario_id = :userId LIMIT 1
    """)
    suspend fun getByIdForUser(id: Long, userId: Long): IncidentWithDetails?

    @Query("""
        SELECT i.*, c.nombre AS categoryName, u.nombre AS ownerName 
        FROM incidencias i 
        JOIN categorias c ON i.categoria_id = c.id 
        JOIN usuarios u ON i.usuario_id = u.id 
        WHERE (:stateFilter IS NULL OR :stateFilter = 'Todos' OR i.estado = :stateFilter)
          AND (:categoryFilter IS NULL OR :categoryFilter = 'Todas' OR c.nombre = :categoryFilter)
          AND (:search IS NULL OR :search = '' OR 
               i.titulo LIKE '%' || :search || '%' OR 
               i.descripcion LIKE '%' || :search || '%' OR 
               i.ubicacion LIKE '%' || :search || '%' OR 
               c.nombre LIKE '%' || :search || '%' OR 
               u.nombre LIKE '%' || :search || '%')
        ORDER BY i.actualizado_en DESC, i.id DESC
    """)
    suspend fun listAll(search: String?, stateFilter: String?, categoryFilter: String?): List<IncidentWithDetails>

    @Query("""
        SELECT i.*, c.nombre AS categoryName, u.nombre AS ownerName 
        FROM incidencias i 
        JOIN categorias c ON i.categoria_id = c.id 
        JOIN usuarios u ON i.usuario_id = u.id 
        WHERE i.usuario_id = :userId
          AND (:stateFilter IS NULL OR :stateFilter = 'Todos' OR i.estado = :stateFilter)
          AND (:categoryFilter IS NULL OR :categoryFilter = 'Todas' OR c.nombre = :categoryFilter)
          AND (:search IS NULL OR :search = '' OR 
               i.titulo LIKE '%' || :search || '%' OR 
               i.descripcion LIKE '%' || :search || '%' OR 
               i.ubicacion LIKE '%' || :search || '%' OR 
               c.nombre LIKE '%' || :search || '%' OR 
               u.nombre LIKE '%' || :search || '%')
        ORDER BY i.actualizado_en DESC, i.id DESC
    """)
    suspend fun listForUser(userId: Long, search: String?, stateFilter: String?, categoryFilter: String?): List<IncidentWithDetails>
}

@Dao
interface StateHistoryDao {
    @Insert
    suspend fun insert(history: StateHistoryEntity): Long

    @Query("""
        SELECT h.*, u.nombre AS personName 
        FROM historial_estados h 
        JOIN usuarios u ON u.id = h.usuario_id 
        WHERE incidencia_id = :incidentId 
        ORDER BY h.id DESC
    """)
    suspend fun getByIncidentId(incidentId: Long): List<HistoryWithUser>
}
