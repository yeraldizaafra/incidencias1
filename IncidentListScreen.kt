package com.incidentia.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.incidentia.app.data.local.CategoryEntity
import com.incidentia.app.data.local.IncidentWithDetails
import com.incidentia.app.data.local.UserEntity
import com.incidentia.app.ui.Screen
import com.incidentia.app.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IncidentListScreen(
    user: UserEntity,
    incidents: List<IncidentWithDetails>,
    categories: List<CategoryEntity>,
    searchQuery: String,
    stateFilter: String,
    categoryFilter: String,
    onSearchChange: (String) -> Unit,
    onFilterChange: (String) -> Unit,
    onCategoryFilterChange: (String) -> Unit,
    onNavigate: (Screen) -> Unit
) {
    var expandedStateDropdown by remember { mutableStateOf(false) }
    var expandedCategoryDropdown by remember { mutableStateOf(false) }

    val stateFilters = listOf("Todos", "Pendiente", "En atención", "Resuelta")
    val categoryFilters = remember(categories) { listOf("Todas") + categories.map { it.nombre } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundColor)
    ) {
        IncidentiaHeader(sectionTitle = "Registro y seguimiento", user = user)
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 18.dp, vertical = 22.dp)
        ) {
            Text(text = "Reportes", fontSize = 27.sp, fontWeight = FontWeight.Bold, color = Ink)
            Spacer(modifier = Modifier.height(4.dp))
            Text(text = "Consulta incidencias y su estado actual.", fontSize = 14.sp, color = Muted)
            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = { onNavigate(Screen.Form(null)) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Teal)
            ) {
                Text("+ Crear incidencia", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color.White)
            }
            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                placeholder = { Text("Buscar por título, lugar o categoría", color = Muted) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Teal,
                    unfocusedBorderColor = BorderColor
                )
            )
            Spacer(modifier = Modifier.height(9.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ExposedDropdownMenuBox(
                    expanded = expandedStateDropdown,
                    onExpandedChange = { expandedStateDropdown = !expandedStateDropdown },
                    modifier = Modifier.weight(1f)
                ) {
                    OutlinedTextField(
                        value = "Estado: $stateFilter",
                        onValueChange = {},
                        readOnly = true,
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedStateDropdown) },
                        modifier = Modifier.menuAnchor().fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Teal,
                            unfocusedBorderColor = BorderColor
                        )
                    )
                    ExposedDropdownMenu(
                        expanded = expandedStateDropdown,
                        onDismissRequest = { expandedStateDropdown = false }
                    ) {
                        stateFilters.forEach { filter ->
                            DropdownMenuItem(
                                text = { Text(filter) },
                                onClick = {
                                    onFilterChange(filter)
                                    expandedStateDropdown = false
                                }
                            )
                        }
                    }
                }

                ExposedDropdownMenuBox(
                    expanded = expandedCategoryDropdown,
                    onExpandedChange = { expandedCategoryDropdown = !expandedCategoryDropdown },
                    modifier = Modifier.weight(1f)
                ) {
                    OutlinedTextField(
                        value = "Cat: $categoryFilter",
                        onValueChange = {},
                        readOnly = true,
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedCategoryDropdown) },
                        modifier = Modifier.menuAnchor().fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Teal,
                            unfocusedBorderColor = BorderColor
                        )
                    )
                    ExposedDropdownMenu(
                        expanded = expandedCategoryDropdown,
                        onDismissRequest = { expandedCategoryDropdown = false }
                    ) {
                        categoryFilters.forEach { cat ->
                            DropdownMenuItem(
                                text = { Text(cat) },
                                onClick = {
                                    onCategoryFilterChange(cat)
                                    expandedCategoryDropdown = false
                                }
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(15.dp))
            val countText = "${incidents.size} reporte${if (incidents.size == 1) "" else "s"} encontrado${if (incidents.size == 1) "" else "s"}"
            Text(text = countText, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Muted)
            Spacer(modifier = Modifier.height(10.dp))

            if (incidents.isEmpty()) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = CardDefaults.outlinedCardBorder().copy(brush = androidx.compose.ui.graphics.SolidColor(BorderColor))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(text = "Sin resultados", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Ink)
                        Spacer(modifier = Modifier.height(5.dp))
                        Text(text = "Prueba otra búsqueda o registra un nuevo reporte.", fontSize = 14.sp, color = Muted)
                    }
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 16.dp)
                ) {
                    items(incidents) { item ->
                        IncidentCard(
                            incidentWithDetails = item,
                            isAdmin = user.rol == "ADMIN",
                            onClick = { onNavigate(Screen.Detail(item.incident.id)) }
                        )
                    }
                }
            }
        }
        IncidentiaBottomNav(currentScreen = Screen.List, onNavigate = onNavigate)
    }
}
