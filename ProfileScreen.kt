package com.incidentia.app.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.incidentia.app.data.local.IncidentWithDetails
import com.incidentia.app.data.local.UserEntity
import com.incidentia.app.ui.Screen
import com.incidentia.app.ui.theme.*
import java.nio.charset.StandardCharsets

@Composable
fun ProfileScreen(
    user: UserEntity,
    incidents: List<IncidentWithDetails>,
    onNavigate: (Screen) -> Unit,
    onChangePassword: (String, String, () -> Unit) -> Unit,
    onLogout: () -> Unit
) {
    val context = LocalContext.current
    var showPasswordDialog by remember { mutableStateOf(false) }
    var showLogoutDialog by remember { mutableStateOf(false) }
    var currentPass by remember { mutableStateOf("") }
    var newPass by remember { mutableStateOf("") }
    var confirmPass by remember { mutableStateOf("") }
    var dialogError by remember { mutableStateOf<String?>(null) }

    fun writeCsv(uri: android.net.Uri) {
        try {
            context.contentResolver.openOutputStream(uri)?.use { out ->
                val sb = StringBuilder("\uFEFFID;Título;Categoría;Ubicación;Prioridad;Estado;Reportante;Registro;Actualización;Descripción\r\n")
                for (item in incidents) {
                    val x = item.incident
                    val values = listOf(
                        formatCode(x.id), x.titulo, item.categoryName, x.ubicacion,
                        x.prioridad, x.estado, item.ownerName, x.creadoEn, x.actualizadoEn, x.descripcion
                    )
                    val row = values.joinToString(";") { v ->
                        var str = v.trim()
                        if (str.isNotEmpty() && "=+@-".indexOf(str[0]) >= 0) str = "'$str"
                        "\"" + str.replace("\"", "\"\"") + "\""
                    }
                    sb.append(row).append("\r\n")
                }
                out.write(sb.toString().toByteArray(StandardCharsets.UTF_8))
            }
        } catch (_: Exception) {}
    }

    val createDocumentLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        if (uri != null) {
            writeCsv(uri)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundColor)
    ) {
        IncidentiaHeader(sectionTitle = "Mi cuenta", user = user)
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 22.dp)
        ) {
            Text(text = "Perfil", fontSize = 27.sp, fontWeight = FontWeight.Bold, color = Ink)
            Spacer(modifier = Modifier.height(4.dp))
            Text(text = "Administra tu cuenta de Incidentia.", fontSize = 14.sp, color = Muted)
            Spacer(modifier = Modifier.height(18.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = CardDefaults.outlinedCardBorder().copy(brush = androidx.compose.ui.graphics.SolidColor(BorderColor))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(text = user.nombre, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Ink)
                    Spacer(modifier = Modifier.height(5.dp))
                    Text(text = user.correo, fontSize = 14.sp, color = Muted)
                    Spacer(modifier = Modifier.height(12.dp))

                    Text(text = "Rol", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Muted)
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = if (user.rol == "ADMIN") "Administrador: gestiona todos los reportes y sus estados." else "Reportante: registra y consulta sus propios reportes; puede editar o eliminar mientras estén pendientes.",
                        fontSize = 15.sp,
                        color = Ink
                    )
                    Spacer(modifier = Modifier.height(16.dp))

                    OutlinedButton(
                        onClick = { showPasswordDialog = true },
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Teal),
                        border = ButtonDefaults.outlinedButtonBorder.copy(brush = androidx.compose.ui.graphics.SolidColor(BorderColor))
                    ) {
                        Text("Cambiar contraseña", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Teal)
                    }
                    Spacer(modifier = Modifier.height(9.dp))

                    OutlinedButton(
                        onClick = { createDocumentLauncher.launch("reportes_incidentia.csv") },
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Teal),
                        border = ButtonDefaults.outlinedButtonBorder.copy(brush = androidx.compose.ui.graphics.SolidColor(BorderColor))
                    ) {
                        Text("Exportar reportes a CSV", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Teal)
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = { showLogoutDialog = true },
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFF5F5)),
                border = ButtonDefaults.outlinedButtonBorder.copy(brush = androidx.compose.ui.graphics.SolidColor(Color(0xFFF1CED2)))
            ) {
                Text("Cerrar sesión", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = IncidentiaRed)
            }

            Spacer(modifier = Modifier.height(17.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = CardDefaults.outlinedCardBorder().copy(brush = androidx.compose.ui.graphics.SolidColor(BorderColor))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(text = "Almacenamiento local", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Ink)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Los reportes, usuarios e historial se guardan en SQLite en este dispositivo. No se sincronizan con otros teléfonos.",
                        fontSize = 14.sp,
                        color = Muted
                    )
                }
            }
        }
        IncidentiaBottomNav(currentScreen = Screen.Profile, onNavigate = onNavigate)
    }

    if (showPasswordDialog) {
        AlertDialog(
            onDismissRequest = { showPasswordDialog = false },
            title = { Text("Cambiar contraseña") },
            text = {
                Column {
                    OutlinedTextField(
                        value = currentPass,
                        onValueChange = { currentPass = it; dialogError = null },
                        placeholder = { Text("Contraseña actual") },
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = newPass,
                        onValueChange = { newPass = it; dialogError = null },
                        placeholder = { Text("Mínimo 8 caracteres") },
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = confirmPass,
                        onValueChange = { confirmPass = it; dialogError = null },
                        placeholder = { Text("Repite la nueva contraseña") },
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (dialogError != null) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(text = dialogError!!, color = IncidentiaRed, fontSize = 13.sp)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (newPass.length < 8) {
                            dialogError = "Mínimo 8 caracteres."
                            return@TextButton
                        }
                        if (newPass != confirmPass) {
                            dialogError = "Las contraseñas no coinciden."
                            return@TextButton
                        }
                        onChangePassword(currentPass, newPass) {
                            showPasswordDialog = false
                        }
                    }
                ) {
                    Text("Guardar", color = Teal, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showPasswordDialog = false }) {
                    Text("Cancelar", color = Muted)
                }
            }
        )
    }

    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            title = { Text("Cerrar sesión") },
            text = { Text("¿Deseas salir de tu cuenta?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showLogoutDialog = false
                        onLogout()
                    }
                ) {
                    Text("Salir", color = IncidentiaRed, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutDialog = false }) {
                    Text("Cancelar", color = Muted)
                }
            }
        )
    }
}
