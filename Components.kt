package com.incidentia.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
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

fun formatCode(id: Long): String = String.format(java.util.Locale.ROOT, "INC-%04d", id)

@Composable
fun IncidentiaHeader(
    sectionTitle: String,
    user: UserEntity? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Navy)
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "▣",
            fontSize = 27.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF6ADECA),
            modifier = Modifier.width(38.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Incidentia",
                fontSize = 21.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            Text(
                text = sectionTitle,
                fontSize = 12.sp,
                color = Color(0xFFB5D3E0)
            )
        }
        if (user != null) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color(0xFF2A4558))
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Text(
                    text = if (user.rol == "ADMIN") "ADMIN" else "REPORTANTE",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        }
    }
}

@Composable
fun IncidentiaBottomNav(
    currentScreen: Screen,
    onNavigate: (Screen) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.White)
            .padding(horizontal = 5.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        NavItem(
            symbol = "⌂",
            label = "Inicio",
            active = currentScreen is Screen.Dashboard,
            modifier = Modifier.weight(1f),
            onClick = { onNavigate(Screen.Dashboard) }
        )
        NavItem(
            symbol = "☷",
            label = "Reportes",
            active = currentScreen is Screen.List,
            modifier = Modifier.weight(1f),
            onClick = { onNavigate(Screen.List) }
        )
        NavItem(
            symbol = "●",
            label = "Perfil",
            active = currentScreen is Screen.Profile,
            modifier = Modifier.weight(1f),
            onClick = { onNavigate(Screen.Profile) }
        )
    }
}

@Composable
private fun NavItem(
    symbol: String,
    label: String,
    active: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val fg = if (active) Teal else Muted
    val bg = if (active) LightTeal else Color.White
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(bg)
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(text = symbol, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = fg)
        Text(text = label, fontSize = 12.sp, fontWeight = if (active) FontWeight.Bold else FontWeight.Normal, color = fg)
    }
}

@Composable
fun StateTag(state: String) {
    val (fg, bg) = when (state) {
        "Resuelta" -> ResolvedStateFg to ResolvedStateBg
        "En atención" -> InProgressStateFg to InProgressStateBg
        else -> PendingStateFg to PendingStateBg
    }
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .background(bg)
            .padding(horizontal = 10.dp, vertical = 5.dp)
    ) {
        Text(
            text = state,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = fg
        )
    }
}

@Composable
fun IncidentCard(
    incidentWithDetails: IncidentWithDetails,
    isAdmin: Boolean,
    onClick: () -> Unit
) {
    val x = incidentWithDetails.incident
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = CardDefaults.outlinedCardBorder().copy(brush = androidx.compose.ui.graphics.SolidColor(BorderColor))
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 15.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = formatCode(x.id),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = Muted
                )
                StateTag(state = x.estado)
            }
            Spacer(modifier = Modifier.height(9.dp))
            Text(
                text = x.titulo,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = Ink
            )
            Spacer(modifier = Modifier.height(5.dp))
            Text(
                text = "${incidentWithDetails.categoryName}  ·  ${x.ubicacion}",
                fontSize = 13.sp,
                color = Muted
            )
            Spacer(modifier = Modifier.height(11.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                val prColor = if (x.prioridad == "Alta" || x.prioridad == "Crítica") IncidentiaRed else Ink
                Text(
                    text = "Prioridad: ${x.prioridad}",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = prColor
                )
                Text(
                    text = "Ver detalle  ›",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = Teal
                )
            }
            if (isAdmin) {
                Spacer(modifier = Modifier.height(7.dp))
                Text(
                    text = "Reportante: ${incidentWithDetails.ownerName}",
                    fontSize = 12.sp,
                    color = Muted
                )
            }
        }
    }
}
