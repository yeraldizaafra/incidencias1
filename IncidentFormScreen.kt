package com.incidentia.app.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.incidentia.app.data.local.CategoryEntity
import com.incidentia.app.data.local.IncidentWithDetails
import com.incidentia.app.ui.theme.*
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IncidentFormScreen(
    incidentWithDetails: IncidentWithDetails?,
    categories: List<CategoryEntity>,
    onSave: (Long?, Long, String, String, String, String, String?, (Long) -> Unit) -> Unit,
    onCancel: () -> Unit
) {
    val context = LocalContext.current
    var title by remember { mutableStateOf(incidentWithDetails?.incident?.titulo ?: "") }
    var description by remember { mutableStateOf(incidentWithDetails?.incident?.descripcion ?: "") }
    var location by remember { mutableStateOf(incidentWithDetails?.incident?.ubicacion ?: "") }
    var priority by remember { mutableStateOf(incidentWithDetails?.incident?.prioridad ?: "Media") }
    var selectedCategory by remember {
        mutableStateOf(categories.find { it.id == incidentWithDetails?.incident?.categoriaId } ?: categories.firstOrNull())
    }
    var photoFileName by remember { mutableStateOf(incidentWithDetails?.incident?.foto) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var showCancelDialog by remember { mutableStateOf(false) }

    var expandedCat by remember { mutableStateOf(false) }
    var expandedPri by remember { mutableStateOf(false) }

    val priorities = listOf("Baja", "Media", "Alta", "Crítica")

    fun storeBitmap(bitmap: Bitmap): String {
        val max = 1280
        val w = bitmap.width
        val h = bitmap.height
        val factor = Math.min(1f, max.toFloat() / Math.max(w, h))
        val scaled = if (factor < 1) Bitmap.createScaledBitmap(bitmap, Math.max(1, (w * factor).toInt()), Math.max(1, (h * factor).toInt()), true) else bitmap
        val name = UUID.randomUUID().toString() + ".jpg"
        val folder = File(context.filesDir, "evidencias")
        if (!folder.exists()) folder.mkdirs()
        val file = File(folder, name)
        FileOutputStream(file).use { out -> scaled.compress(Bitmap.CompressFormat.JPEG, 85, out) }
        if (scaled != bitmap) scaled.recycle()
        return name
    }

    val galleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            try {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    val bitmap = BitmapFactory.decodeStream(stream)
                    if (bitmap != null) {
                        photoFileName = storeBitmap(bitmap)
                    }
                }
            } catch (_: Exception) {}
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()) { bitmap: Bitmap? ->
        if (bitmap != null) {
            photoFileName = storeBitmap(bitmap)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundColor)
    ) {
        IncidentiaHeader(sectionTitle = if (incidentWithDetails == null) "Nuevo reporte" else formatCode(incidentWithDetails.incident.id))
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 22.dp)
        ) {
            Text(
                text = if (incidentWithDetails == null) "Registrar incidencia" else "Editar incidencia",
                fontSize = 27.sp,
                fontWeight = FontWeight.Bold,
                color = Ink
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(text = "Completa los datos para facilitar su atención.", fontSize = 14.sp, color = Muted)
            Spacer(modifier = Modifier.height(17.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = CardDefaults.outlinedCardBorder().copy(brush = androidx.compose.ui.graphics.SolidColor(BorderColor))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(text = "Título *", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Ink)
                    Spacer(modifier = Modifier.height(5.dp))
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it; errorMessage = null },
                        placeholder = { Text("Ej. Fuga de agua en el patio", color = Muted) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    Text(text = "Descripción *", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Ink)
                    Spacer(modifier = Modifier.height(5.dp))
                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it; errorMessage = null },
                        placeholder = { Text("Describe qué ocurrió y qué se necesita.", color = Muted) },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 4
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    Text(text = "Ubicación *", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Ink)
                    Spacer(modifier = Modifier.height(5.dp))
                    OutlinedTextField(
                        value = location,
                        onValueChange = { location = it; errorMessage = null },
                        placeholder = { Text("Ej. Área de informática, primer piso", color = Muted) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    Text(text = "Categoría *", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Ink)
                    Spacer(modifier = Modifier.height(5.dp))
                    ExposedDropdownMenuBox(
                        expanded = expandedCat,
                        onExpandedChange = { expandedCat = !expandedCat }
                    ) {
                        OutlinedTextField(
                            value = selectedCategory?.nombre ?: "",
                            onValueChange = {},
                            readOnly = true,
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedCat) },
                            modifier = Modifier.menuAnchor().fillMaxWidth()
                        )
                        ExposedDropdownMenu(
                            expanded = expandedCat,
                            onDismissRequest = { expandedCat = false }
                        ) {
                            categories.forEach { cat ->
                                DropdownMenuItem(
                                    text = { Text(cat.nombre) },
                                    onClick = {
                                        selectedCategory = cat
                                        expandedCat = false
                                    }
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))

                    Text(text = "Prioridad *", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Ink)
                    Spacer(modifier = Modifier.height(5.dp))
                    ExposedDropdownMenuBox(
                        expanded = expandedPri,
                        onExpandedChange = { expandedPri = !expandedPri }
                    ) {
                        OutlinedTextField(
                            value = priority,
                            onValueChange = {},
                            readOnly = true,
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedPri) },
                            modifier = Modifier.menuAnchor().fillMaxWidth()
                        )
                        ExposedDropdownMenu(
                            expanded = expandedPri,
                            onDismissRequest = { expandedPri = false }
                        ) {
                            priorities.forEach { pr ->
                                DropdownMenuItem(
                                    text = { Text(pr) },
                                    onClick = {
                                        priority = pr
                                        expandedPri = false
                                    }
                                )
                            }
                        }
                    }

                    if (errorMessage != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(text = errorMessage!!, color = IncidentiaRed, fontSize = 13.sp)
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = CardDefaults.outlinedCardBorder().copy(brush = androidx.compose.ui.graphics.SolidColor(BorderColor))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(text = "Evidencia fotográfica", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Ink)
                    Spacer(modifier = Modifier.height(5.dp))
                    Text(text = "Opcional. Selecciona una imagen o toma una foto.", fontSize = 13.sp, color = Muted)
                    Spacer(modifier = Modifier.height(10.dp))

                    if (!photoFileName.isNullOrEmpty()) {
                        val file = File(File(context.filesDir, "evidencias"), photoFileName!!)
                        if (file.isFile) {
                            val bitmap = remember(photoFileName) { BitmapFactory.decodeFile(file.absolutePath) }
                            if (bitmap != null) {
                                Image(
                                    bitmap = bitmap.asImageBitmap(),
                                    contentDescription = "Vista previa de foto",
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(170.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(BackgroundColor)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = if (!photoFileName.isNullOrEmpty()) "Fotografía adjunta" else "Sin fotografía adjunta",
                        fontSize = 13.sp,
                        color = Muted
                    )
                    Spacer(modifier = Modifier.height(11.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { galleryLauncher.launch("image/*") },
                            modifier = Modifier.weight(1f).height(48.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Galería", color = Teal, fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = { cameraLauncher.launch(null) },
                            modifier = Modifier.weight(1f).height(48.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Cámara", color = Teal, fontWeight = FontWeight.Bold)
                        }
                    }

                    if (!photoFileName.isNullOrEmpty()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(
                            onClick = { photoFileName = null },
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFF5F5))
                        ) {
                            Text("Quitar fotografía", color = IncidentiaRed, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(17.dp))
            Button(
                onClick = {
                    val t = title.trim()
                    val d = description.trim()
                    val l = location.trim()
                    val cat = selectedCategory
                    if (t.length < 4) {
                        errorMessage = "Escribe un título de al menos 4 caracteres."
                        return@Button
                    }
                    if (d.length < 8) {
                        errorMessage = "Describe la incidencia con al menos 8 caracteres."
                        return@Button
                    }
                    if (l.length < 2) {
                        errorMessage = "Indica la ubicación."
                        return@Button
                    }
                    if (cat == null) {
                        errorMessage = "Selecciona una categoría."
                        return@Button
                    }
                    onSave(incidentWithDetails?.incident?.id, cat.id, t, d, l, priority, photoFileName) { _ -> }
                },
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Teal)
            ) {
                Text(if (incidentWithDetails == null) "Guardar reporte" else "Guardar cambios", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color.White)
            }
            Spacer(modifier = Modifier.height(9.dp))

            OutlinedButton(
                onClick = { showCancelDialog = true },
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Teal),
                border = ButtonDefaults.outlinedButtonBorder.copy(brush = androidx.compose.ui.graphics.SolidColor(BorderColor))
            ) {
                Text("Cancelar", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Teal)
            }
        }
    }

    if (showCancelDialog) {
        AlertDialog(
            onDismissRequest = { showCancelDialog = false },
            title = { Text("Salir del formulario") },
            text = { Text("Los cambios no guardados se perderán.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showCancelDialog = false
                        onCancel()
                    }
                ) {
                    Text("Salir", color = Teal, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCancelDialog = false }) {
                    Text("Continuar editando", color = Muted)
                }
            }
        )
    }
}
