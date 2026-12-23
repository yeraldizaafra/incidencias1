package com.incidentia.app.data.repository

import com.incidentia.app.data.local.CategoryDao
import com.incidentia.app.data.local.CategoryEntity
import com.incidentia.app.data.local.HistoryWithUser
import com.incidentia.app.data.local.IncidentDao
import com.incidentia.app.data.local.IncidentEntity
import com.incidentia.app.data.local.IncidentWithDetails
import com.incidentia.app.data.local.StateHistoryDao
import com.incidentia.app.data.local.StateHistoryEntity
import com.incidentia.app.data.local.UserEntity
import com.incidentia.app.security.SecurityUtils

class IncidentRepository(
    private val categoryDao: CategoryDao,
    private val incidentDao: IncidentDao,
    private val stateHistoryDao: StateHistoryDao
) {

    suspend fun getCategories(): List<CategoryEntity> {
        return categoryDao.getAll()
    }

    suspend fun createIncident(
        user: UserEntity,
        categoryId: Long,
        title: String,
        description: String,
        location: String,
        priority: String,
        photo: String?
    ): Long {
        val now = SecurityUtils.now()
        val entity = IncidentEntity(
            usuarioId = user.id,
            categoriaId = categoryId,
            titulo = title,
            descripcion = description,
            ubicacion = location,
            prioridad = priority,
            estado = "Pendiente",
            foto = photo,
            creadoEn = now,
            actualizadoEn = now
        )
        val incidentId = incidentDao.insert(entity)
        stateHistoryDao.insert(
            StateHistoryEntity(
                incidenciaId = incidentId,
                usuarioId = user.id,
                estadoAnterior = null,
                estadoNuevo = "Pendiente",
                observacion = "Incidencia registrada.",
                fecha = now
            )
        )
        return incidentId
    }

    suspend fun listIncidents(
        user: UserEntity,
        search: String?,
        stateFilter: String?,
        categoryFilter: String? = null
    ): List<IncidentWithDetails> {
        return if (user.rol == "ADMIN") {
            incidentDao.listAll(search, stateFilter, categoryFilter)
        } else {
            incidentDao.listForUser(user.id, search, stateFilter, categoryFilter)
        }
    }

    suspend fun getIncident(user: UserEntity, id: Long): IncidentWithDetails? {
        return if (user.rol == "ADMIN") {
            incidentDao.getById(id)
        } else {
            incidentDao.getByIdForUser(id, user.id)
        }
    }

    fun canEditIncident(user: UserEntity, incidentDetails: IncidentWithDetails?): Boolean {
        if (incidentDetails == null) return false
        val inc = incidentDetails.incident
        return user.rol == "ADMIN" || (inc.usuarioId == user.id && inc.estado == "Pendiente")
    }

    suspend fun updateIncident(
        user: UserEntity,
        id: Long,
        categoryId: Long,
        title: String,
        description: String,
        location: String,
        priority: String,
        photo: String?
    ): Boolean {
        val existing = getIncident(user, id) ?: return false
        if (!canEditIncident(user, existing)) return false

        val updated = existing.incident.copy(
            categoriaId = categoryId,
            titulo = title,
            descripcion = description,
            ubicacion = location,
            prioridad = priority,
            foto = photo,
            actualizadoEn = SecurityUtils.now()
        )
        return incidentDao.update(updated) == 1
    }

    suspend fun deleteIncident(user: UserEntity, id: Long): Boolean {
        val existing = getIncident(user, id) ?: return false
        if (!canEditIncident(user, existing)) return false
        return incidentDao.deleteById(id) == 1
    }

    suspend fun changeIncidentState(
        adminUser: UserEntity,
        id: Long,
        newState: String,
        note: String
    ): Boolean {
        if (adminUser.rol != "ADMIN") return false
        val existing = getIncident(adminUser, id) ?: return false
        if (existing.incident.estado == newState) return false

        val now = SecurityUtils.now()
        val updated = existing.incident.copy(
            estado = newState,
            actualizadoEn = now
        )
        if (incidentDao.update(updated) == 1) {
            stateHistoryDao.insert(
                StateHistoryEntity(
                    incidenciaId = id,
                    usuarioId = adminUser.id,
                    estadoAnterior = existing.incident.estado,
                    estadoNuevo = newState,
                    observacion = note,
                    fecha = now
                )
            )
            return true
        }
        return false
    }

    suspend fun getIncidentHistory(user: UserEntity, incidentId: Long): List<HistoryWithUser> {
        if (getIncident(user, incidentId) == null) return emptyList()
        return stateHistoryDao.getByIncidentId(incidentId)
    }
}
