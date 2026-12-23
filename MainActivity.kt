package com.incidentia.app

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import com.incidentia.app.ui.*
import com.incidentia.app.ui.screens.*
import com.incidentia.app.ui.theme.IncidentiaTheme

class MainActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            IncidentiaTheme {
                IncidentiaApp(viewModel = viewModel)
            }
        }
    }
}

@Composable
fun IncidentiaApp(viewModel: MainViewModel) {
    val context = LocalContext.current
    val currentScreen by viewModel.currentScreen.collectAsState()
    val currentUser by viewModel.currentUser.collectAsState()
    val incidents by viewModel.incidents.collectAsState()
    val categories by viewModel.categories.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val stateFilter by viewModel.stateFilter.collectAsState()
    val categoryFilter by viewModel.categoryFilter.collectAsState()
    val selectedIncident by viewModel.selectedIncident.collectAsState()
    val selectedHistory by viewModel.selectedHistory.collectAsState()
    val toastMessage by viewModel.toastMessage.collectAsState()

    LaunchedEffect(toastMessage) {
        toastMessage?.let {
            Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
            viewModel.clearToast()
        }
    }

    when (val screen = currentScreen) {
        is Screen.Login -> {
            LoginScreen(
                onLogin = { email, pass -> viewModel.login(email, pass) },
                onNavigateRegister = { viewModel.navigateTo(Screen.Register) }
            )
        }
        is Screen.Register -> {
            RegisterScreen(
                onRegister = { name, email, pass -> viewModel.register(name, email, pass) },
                onNavigateLogin = { viewModel.navigateTo(Screen.Login) }
            )
        }
        is Screen.Dashboard -> {
            currentUser?.let { user ->
                DashboardScreen(
                    user = user,
                    incidents = incidents,
                    onNavigate = { viewModel.navigateTo(it) },
                    onOpenFiltered = { filter ->
                        viewModel.setStateFilter(filter)
                        viewModel.setCategoryFilter("Todas")
                        viewModel.setSearchQuery("")
                        viewModel.navigateTo(Screen.List)
                    }
                )
            }
        }
        is Screen.List -> {
            currentUser?.let { user ->
                IncidentListScreen(
                    user = user,
                    incidents = incidents,
                    categories = categories,
                    searchQuery = searchQuery,
                    stateFilter = stateFilter,
                    categoryFilter = categoryFilter,
                    onSearchChange = { viewModel.setSearchQuery(it) },
                    onFilterChange = { viewModel.setStateFilter(it) },
                    onCategoryFilterChange = { viewModel.setCategoryFilter(it) },
                    onNavigate = { viewModel.navigateTo(it) }
                )
            }
        }
        is Screen.Detail -> {
            currentUser?.let { user ->
                IncidentDetailScreen(
                    user = user,
                    incidentWithDetails = selectedIncident,
                    historyList = selectedHistory,
                    canEdit = viewModel.canEdit(selectedIncident),
                    onNavigateBack = { viewModel.navigateTo(Screen.List) },
                    onEdit = { id -> viewModel.navigateTo(Screen.Form(id)) },
                    onDelete = { id ->
                        viewModel.deleteIncident(id) {
                            viewModel.navigateTo(Screen.List)
                        }
                    },
                    onChangeState = { id, newState, note ->
                        viewModel.changeState(id, newState, note) {}
                    }
                )
            }
        }
        is Screen.Form -> {
            val formIncident = if (screen.incidentId != null && screen.incidentId > 0) {
                selectedIncident
            } else null

            IncidentFormScreen(
                incidentWithDetails = formIncident,
                categories = categories,
                onSave = { id, catId, title, desc, loc, priority, photo, _ ->
                    viewModel.saveIncident(id, catId, title, desc, loc, priority, photo) { newId ->
                        viewModel.navigateTo(Screen.Detail(newId))
                    }
                },
                onCancel = {
                    if (screen.incidentId != null && screen.incidentId > 0) {
                        viewModel.navigateTo(Screen.Detail(screen.incidentId))
                    } else {
                        viewModel.navigateTo(Screen.List)
                    }
                }
            )
        }
        is Screen.Profile -> {
            currentUser?.let { user ->
                ProfileScreen(
                    user = user,
                    incidents = incidents,
                    onNavigate = { viewModel.navigateTo(it) },
                    onChangePassword = { current, next, onSuccess ->
                        viewModel.changePassword(current, next, onSuccess)
                    },
                    onLogout = { viewModel.logout() }
                )
            }
        }
    }
}
