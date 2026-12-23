package com.incidentia.app.ui.screens

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.incidentia.app.data.local.HistoryWithUser
import com.incidentia.app.data.local.IncidentWithDetails
import com.incidentia.app.data.local.UserEntity
import com.incidentia.app.ui.Screen
import com.incidentia.app.ui.theme.*
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IncidentDetailScreen(
    user: UserEntity,
    incidentWithDetails: IncidentWithDetails?,
    historyList: List<HistoryWithUser>,
    canEdit: Boolean,
    onNavigateBack: () -> Unit,
    onEdit: (Long) -> Unit,
    onDelete: (Long) -> Unit,
    onChangeState: (Long, String, String) -> Unit
) {
    if (incidentWithDetails == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = Teal)
        }
        return
    }

    val context = LocalContext.current
    val x = incidentWithDetails.incident
    var showStateDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var selectedState by remember { mutableStateOf(x.estado) }
    var stateNote by remember { mutableStateOf("") }
    var expandedStateDropdown by remember { mutableStateOf(false) }

    val states = listOf("Pendiente", "En atención", "Resuelta")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundColor)
    ) {
        IncidentiaHeader(sectionTitle = formatCode(x.id))
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 22.dp)
        ) {
            OutlinedButton(
                onClick = onNavigateBack,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Teal),
                border = ButtonDefaults.outlinedButtonBorder.copy(brush = androidx.compose.ui.graphics.SolidColor(BorderColor))
            ) {
                Text("‹ Volver a reportes", fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(16.dp))

            Text(text = x.titulo, fontSize = 26.sp, fontWeight = FontWeight.Bold, color = Ink)
            Spacer(modifier = Modifier.height(8.dp))
            StateTag(state = x.estado)
            Spacer(modifier = Modifier.height(15.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = CardDefaults.outlinedCardBorder().copy(brush = androidx.compose.ui.graphics.SolidColor(BorderColor))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(text = "Información de la incidencia", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Ink)
                    Spacer(modifier = Modifier.height(12.dp))

                    DetailItem("Descripción", x.descripcion)
                    DetailItem("Categoría", incidentWithDetails.categoryName)
                    DetailItem("Ubicación", x.ubicacion)
                    DetailItem("Prioridad", x.prioridad)
                    DetailItem("Reportante", incidentWithDetails.ownerName)
                    DetailItem("Fecha de registro", x.creadoEn)
                    DetailItem("Última actualización", x.actualizadoEn)
                }
            }

            if (!x.foto.isNullOrEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))
                val photoFile = File(File(context.filesDir, "evidencias"), x.foto)
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = CardDefaults.outlinedCardBorder().copy(brush = androidx.compose.ui.graphics.SolidColor(BorderColor))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(text = "Evidencia fotográfica", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = Ink)
                        Spacer(modifier = Modifier.height(12.dp))
                        if (photoFile.isFile) {
                            val bitmap = remember(x.foto) { BitmapFactory.decodeFile(photoFile.absolutePath) }
                            if (bitmap != null) {
                                Image(
                                    bitmap = bitmap.asImageBitmap(),
                                    contentDescription = "Evidencia fotográfica",
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(225.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(BackgroundColor)
                                )
                            } else {
                                Text("La imagen ya no está disponible.", fontSize = 14.sp, color = Muted)
                            }
                        } else {
                            Text("La imagen ya no está disponible.", fontSize = 14.sp, color = Muted)
                        }
                    }
                }
            }

            if (user.rol == "ADMIN") {
                Spacer(modifier = Modifier.height(13.dp))
                Button(
                    onClick = { showStateDialog = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Teal)
                ) {
                    Text("Cambiar estado", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color.White)
                }
            }

            if (canEdit) {
                Spacer(modifier = Modifier.height(9.dp))
                OutlinedButton(
                    onClick = { onEdit(x.id) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Teal),
                    border = ButtonDefaults.outlinedButtonBorder.copy(brush = androidx.compose.ui.graphics.SolidColor(BorderColor))
                ) {
                    Text("Editar reporte", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Teal)
                }
                Spacer(modifier = Modifier.height(9.dp))
                Button(
                    onClick = { showDeleteDialog = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFF5F5)),
                    border = ButtonDefaults.outlinedButtonBorder.copy(brush = androidx.compose.ui.graphics.SolidColor(Color(0xFFF1CED2)))
                ) {
                    Text("Eliminar reporte", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = IncidentiaRed)
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
            Text(text = "Historial de estados", fontSize = 19.sp, fontWeight = FontWeight.Bold, color = Ink)
            Spacer(modifier = Modifier.height(9.dp))

            for (h in historyList) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = CardDefaults.outlinedCardBorder().copy(brush = androidx.compose.ui.graphics.SolidColor(BorderColor))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        val transition = if (h.history.estadoAnterior == null) "Registro inicial" else "${h.history.estadoAnterior} → ${h.history.estadoNuevo}"
                        Text(text = transition, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Ink)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${h.history.estadoNuevo}  ·  ${h.personName}",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (h.history.estadoNuevo == "Resuelta") ResolvedStateFg else if (h.history.estadoNuevo == "En atención") InProgressStateFg else PendingStateFg
                        )
                        if (h.history.observacion.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(text = h.history.observacion, fontSize = 14.sp, color = Ink)
                        }
                        Spacer(modifier = Modifier.height(5.dp))
                        Text(text = h.history.fecha, fontSize = 12.sp, color = Muted)
                    }
                }
                Spacer(modifier = Modifier.height(9.dp))
            }
        }
    }

    if (showStateDialog) {
        AlertDialog(
            onDismissRequest = { showStateDialog = false },
            title = { Text("Actualizar estado") },
            text = {
                Column {
                    Text("Estado actual: ${x.estado}", fontSize = 14.sp, color = Muted)
                    Spacer(modifier = Modifier.height(12.dp))
                    ExposedDropdownMenuBox(
                        expanded = expandedStateDropdown,
                        onExpandedChange = { expandedStateDropdown = !expandedStateDropdown }
                    ) {
                        OutlinedTextField(
                            value = selectedState,
                            onValueChange = {},
                            readOnly = true,
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedStateDropdown) },
                            modifier = Modifier.menuAnchor().fillMaxWidth()
                        )
                        ExposedDropdownMenu(
                            expanded = expandedStateDropdown,
                            onDismissRequest = { expandedStateDropdown = false }
                        ) {
                            states.forEach { st ->
                                DropdownMenuItem(
                                    text = { Text(st) },
                                    onClick = {
                                        selectedState = st
                                        expandedStateDropdown = false
                                    }
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = stateNote,
                        onValueChange = { stateNote = it },
                        placeholder = { Text("Observación (opcional)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showStateDialog = false
                        onChangeState(x.id, selectedState, stateNote.trim())
                    }
                ) {
                    Text("Guardar", color = Teal, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showStateDialog = false }) {
                    Text("Cancelar", color = Muted)
                }
            }
        )
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Eliminar ${formatCode(x.id)}") },
            text = { Text("Se eliminará el reporte y su historial de manera permanente.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteDialog = false
                        onDelete(x.id)
                    }
                ) {
                    Text("Eliminar", color = IncidentiaRed, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text("Cancelar", color = Muted)
                }
            }
        )
    }
}

@Composable
private fun DetailItem(label: String, value: String) {
    Column {
        Text(text = label, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Muted)
        Spacer(modifier = Modifier.height(3.dp))
        Text(text = value, fontSize = 15.sp, color = Ink)
        Spacer(modifier = Modifier.height(12.dp))
    }
}
