package com.incidentia.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.incidentia.app.data.local.CategoryEntity
import com.incidentia.app.data.local.HistoryWithUser
import com.incidentia.app.data.local.IncidentWithDetails
import com.incidentia.app.data.local.IncidentiaDatabase
import com.incidentia.app.data.local.UserEntity
import com.incidentia.app.data.repository.AuthRepository
import com.incidentia.app.data.repository.IncidentRepository
import com.incidentia.app.data.repository.UserPreferencesRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed class Screen {
    object Login : Screen()
    object Register : Screen()
    object Dashboard : Screen()
    object List : Screen()
    data class Detail(val incidentId: Long) : Screen()
    data class Form(val incidentId: Long? = null) : Screen()
    object Profile : Screen()
}

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val db = IncidentiaDatabase.getDatabase(application)
    private val authRepo = AuthRepository(db.userDao())
    private val incidentRepo = IncidentRepository(db.categoryDao(), db.incidentDao(), db.stateHistoryDao())
    private val prefsRepo = UserPreferencesRepository(application)

    private val _currentUser = MutableStateFlow<UserEntity?>(null)
    val currentUser: StateFlow<UserEntity?> = _currentUser.asStateFlow()

    private val _currentScreen = MutableStateFlow<Screen>(Screen.Login)
    val currentScreen: StateFlow<Screen> = _currentScreen.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _stateFilter = MutableStateFlow("Todos")
    val stateFilter: StateFlow<String> = _stateFilter.asStateFlow()

    private val _categoryFilter = MutableStateFlow("Todas")
    val categoryFilter: StateFlow<String> = _categoryFilter.asStateFlow()

    private val _incidents = MutableStateFlow<List<IncidentWithDetails>>(emptyList())
    val incidents: StateFlow<List<IncidentWithDetails>> = _incidents.asStateFlow()

    private val _categories = MutableStateFlow<List<CategoryEntity>>(emptyList())
    val categories: StateFlow<List<CategoryEntity>> = _categories.asStateFlow()

    private val _selectedIncident = MutableStateFlow<IncidentWithDetails?>(null)
    val selectedIncident: StateFlow<IncidentWithDetails?> = _selectedIncident.asStateFlow()

    private val _selectedHistory = MutableStateFlow<List<HistoryWithUser>>(emptyList())
    val selectedHistory: StateFlow<List<HistoryWithUser>> = _selectedHistory.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    init {
        checkSession()
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    private fun checkSession() {
        val savedId = prefsRepo.getSavedUserId()
        if (savedId > 0) {
            viewModelScope.launch {
                val user = authRepo.getUser(savedId)
                if (user != null) {
                    _currentUser.value = user
                    loadCategories()
                    refreshIncidents()
                    _currentScreen.value = Screen.Dashboard
                } else {
                    _currentScreen.value = Screen.Login
                }
            }
        } else {
            _currentScreen.value = Screen.Login
        }
    }

    fun navigateTo(screen: Screen) {
        _currentScreen.value = screen
        when (screen) {
            is Screen.Dashboard, is Screen.List -> refreshIncidents()
            is Screen.Detail -> loadIncidentDetail(screen.incidentId)
            is Screen.Form -> loadCategories()
            else -> {}
        }
    }

    fun login(email: String, pass: String) {
        viewModelScope.launch {
            val user = authRepo.login(email, pass)
            if (user != null) {
                prefsRepo.saveUserSession(user.id)
                _currentUser.value = user
                loadCategories()
                refreshIncidents()
                _currentScreen.value = Screen.Dashboard
            } else {
                _toastMessage.value = "Correo o contraseña incorrectos."
            }
        }
    }

    fun register(name: String, email: String, pass: String) {
        viewModelScope.launch {
            try {
                val user = authRepo.register(name, email, pass)
                prefsRepo.saveUserSession(user.id)
                _currentUser.value = user
                loadCategories()
                refreshIncidents()
                _toastMessage.value = "Cuenta creada."
                _currentScreen.value = Screen.Dashboard
            } catch (e: Exception) {
                _toastMessage.value = "Este correo ya está registrado."
            }
        }
    }

    fun logout() {
        prefsRepo.clearSession()
        _currentUser.value = null
        _currentScreen.value = Screen.Login
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
        refreshIncidents()
    }

    fun setStateFilter(filter: String) {
        _stateFilter.value = filter
        refreshIncidents()
    }

    fun setCategoryFilter(filter: String) {
        _categoryFilter.value = filter
        refreshIncidents()
    }

    fun refreshIncidents() {
        val user = _currentUser.value ?: return
        viewModelScope.launch {
            _incidents.value = incidentRepo.listIncidents(user, _searchQuery.value, _stateFilter.value, _categoryFilter.value)
        }
    }

    fun loadCategories() {
        viewModelScope.launch {
            _categories.value = incidentRepo.getCategories()
        }
    }

    fun loadIncidentDetail(id: Long) {
        val user = _currentUser.value ?: return
        viewModelScope.launch {
            val detail = incidentRepo.getIncident(user, id)
            _selectedIncident.value = detail
            if (detail != null) {
                _selectedHistory.value = incidentRepo.getIncidentHistory(user, id)
            }
        }
    }

    fun canEdit(incident: IncidentWithDetails?): Boolean {
        val user = _currentUser.value ?: return false
        return incidentRepo.canEditIncident(user, incident)
    }

    fun saveIncident(
        id: Long?,
        categoryId: Long,
        title: String,
        description: String,
        location: String,
        priority: String,
        photo: String?,
        onSuccess: (Long) -> Unit
    ) {
        val user = _currentUser.value ?: return
        viewModelScope.launch {
            if (id == null || id <= 0) {
                val newId = incidentRepo.createIncident(user, categoryId, title, description, location, priority, photo)
                _toastMessage.value = "Incidencia guardada."
                refreshIncidents()
                onSuccess(newId)
            } else {
                val updated = incidentRepo.updateIncident(user, id, categoryId, title, description, location, priority, photo)
                if (updated) {
                    _toastMessage.value = "Incidencia guardada."
                    refreshIncidents()
                    onSuccess(id)
                } else {
                    _toastMessage.value = "No tienes permiso para editar."
                }
            }
        }
    }

    fun deleteIncident(id: Long, onSuccess: () -> Unit) {
        val user = _currentUser.value ?: return
        viewModelScope.launch {
            if (incidentRepo.deleteIncident(user, id)) {
                _toastMessage.value = "Reporte eliminado."
                refreshIncidents()
                onSuccess()
            } else {
                _toastMessage.value = "No tienes permiso para eliminarlo."
            }
        }
    }

    fun changeState(id: Long, newState: String, note: String, onSuccess: () -> Unit) {
        val user = _currentUser.value ?: return
        viewModelScope.launch {
            if (incidentRepo.changeIncidentState(user, id, newState, note)) {
                _toastMessage.value = "Estado actualizado."
                loadIncidentDetail(id)
                refreshIncidents()
                onSuccess()
            } else {
                _toastMessage.value = "No se pudo actualizar."
            }
        }
    }

    fun changePassword(current: String, next: String, onSuccess: () -> Unit) {
        val user = _currentUser.value ?: return
        viewModelScope.launch {
            if (authRepo.changePassword(user, current, next)) {
                _toastMessage.value = "Contraseña actualizada."
                val updated = authRepo.getUser(user.id)
                if (updated != null) _currentUser.value = updated
                onSuccess()
            } else {
                _toastMessage.value = "Contraseña incorrecta."
            }
        }
    }
}
