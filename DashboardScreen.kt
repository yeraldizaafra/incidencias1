package com.incidentia.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.incidentia.app.data.local.IncidentWithDetails
import com.incidentia.app.data.local.UserEntity
import com.incidentia.app.ui.Screen
import com.incidentia.app.ui.theme.*

@Composable
fun DashboardScreen(
    user: UserEntity,
    incidents: List<IncidentWithDetails>,
    onNavigate: (Screen) -> Unit,
    onOpenFiltered: (String) -> Unit
) {
    val pendingCount = incidents.count { it.incident.estado == "Pendiente" }
    val inProgressCount = incidents.count { it.incident.estado == "En atención" }
    val resolvedCount = incidents.count { it.incident.estado == "Resuelta" }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundColor)
    ) {
        IncidentiaHeader(sectionTitle = "Panel de control", user = user)
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 22.dp)
        ) {
            val firstName = user.nombre.split(" ").firstOrNull() ?: user.nombre
            Text(text = "Hola, $firstName", fontSize = 27.sp, fontWeight = FontWeight.Bold, color = Ink)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = if (user.rol == "ADMIN") "Consulta el estado de todos los reportes." else "Consulta el estado de tus reportes.",
                fontSize = 14.sp,
                color = Muted
            )
            Spacer(modifier = Modifier.height(18.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = Navy)
            ) {
                Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 17.dp)) {
                    Text(text = "REPORTAR INCIDENCIA", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF7FDA7D))
                    Spacer(modifier = Modifier.height(5.dp))
                    Text(text = "¿Detectaste un problema?", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    Spacer(modifier = Modifier.height(5.dp))
                    Text(
                        text = "Registra el lugar, la prioridad y adjunta una evidencia.",
                        fontSize = 14.sp,
                        color = Color(0xFFC7DAE6)
                    )
                    Spacer(modifier = Modifier.height(13.dp))
                    Button(
                        onClick = { onNavigate(Screen.Form(null)) },
                        modifier = Modifier.height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Teal)
                    ) {
                        Text("+ Nuevo reporte", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
            Text(text = "Resumen de reportes", fontSize = 19.sp, fontWeight = FontWeight.Bold, color = Ink)
            Spacer(modifier = Modifier.height(10.dp))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                MetricCard(
                    title = "Total",
                    count = incidents.size,
                    fg = Navy,
                    bg = Color(0xFFE0E7F0),
                    modifier = Modifier.weight(1f),
                    onClick = { onOpenFiltered("Todos") }
                )
                MetricCard(
                    title = "Pendientes",
                    count = pendingCount,
                    fg = PendingStateFg,
                    bg = PendingStateBg,
                    modifier = Modifier.weight(1f),
                    onClick = { onOpenFiltered("Pendiente") }
                )
            }
            Spacer(modifier = Modifier.height(9.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                MetricCard(
                    title = "En atención",
                    count = inProgressCount,
                    fg = InProgressStateFg,
                    bg = InProgressStateBg,
                    modifier = Modifier.weight(1f),
                    onClick = { onOpenFiltered("En atención") }
                )
                MetricCard(
                    title = "Resueltas",
                    count = resolvedCount,
                    fg = ResolvedStateFg,
                    bg = ResolvedStateBg,
                    modifier = Modifier.weight(1f),
                    onClick = { onOpenFiltered("Resuelta") }
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
            Text(text = "Últimos reportes", fontSize = 19.sp, fontWeight = FontWeight.Bold, color = Ink)
            Spacer(modifier = Modifier.height(10.dp))

            if (incidents.isEmpty()) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = CardDefaults.outlinedCardBorder().copy(brush = androidx.compose.ui.graphics.SolidColor(BorderColor))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(text = "Aún no tienes reportes", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Ink)
                        Spacer(modifier = Modifier.height(5.dp))
                        Text(text = "Registra tu primera incidencia para comenzar.", fontSize = 14.sp, color = Muted)
                    }
                }
            } else {
                val recent = incidents.take(3)
                for (item in recent) {
                    IncidentCard(
                        incidentWithDetails = item,
                        isAdmin = user.rol == "ADMIN",
                        onClick = { onNavigate(Screen.Detail(item.incident.id)) }
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                }
                Spacer(modifier = Modifier.height(2.dp))
                OutlinedButton(
                    onClick = { onOpenFiltered("Todos") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Teal),
                    border = ButtonDefaults.outlinedButtonBorder.copy(brush = androidx.compose.ui.graphics.SolidColor(BorderColor))
                ) {
                    Text("Ver todos los reportes", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Teal)
                }
            }
        }
        IncidentiaBottomNav(currentScreen = Screen.Dashboard, onNavigate = onNavigate)
    }
}

@Composable
private fun MetricCard(
    title: String,
    count: Int,
    fg: Color,
    bg: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = bg)
    ) {
        Column(modifier = Modifier.padding(horizontal = 13.dp, vertical = 12.dp)) {
            Text(text = count.toString(), fontSize = 30.sp, fontWeight = FontWeight.Bold, color = fg)
            Spacer(modifier = Modifier.height(3.dp))
            Text(text = title, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = fg)
        }
    }
}
