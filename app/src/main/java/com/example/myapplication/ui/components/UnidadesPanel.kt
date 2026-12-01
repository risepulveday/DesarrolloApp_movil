package com.example.myapplication.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.data.model.EstadoContenido
import com.example.myapplication.data.model.UnidadPedagogica
import com.example.myapplication.data.repository.UtpRepository
import com.example.myapplication.ui.theme.*
import kotlinx.coroutines.launch

/**
 * Unidades con su estado real (las mismas que ve el servidor).
 *  - JEFATURA: aprueba o rechaza las unidades pendientes que envían los docentes.
 *  - DOCENTE: ve en qué estado va cada unidad; cuando Jefatura la aprueba, los estudiantes la ven.
 */
@Composable
fun UnidadesPanel(rol: String) {
    val scope = rememberCoroutineScope()
    val unidades by UtpRepository.unidadesState.collectAsState()
    var cargando by remember { mutableStateOf(false) }
    var rechazando by remember { mutableStateOf<UnidadPedagogica?>(null) }
    var observaciones by remember { mutableStateOf("") }
    val esJefatura = rol.uppercase() == "JEFATURA"

    fun actualizar() {
        scope.launch {
            cargando = true
            UtpRepository.sincronizarConServidor()
            cargando = false
        }
    }
    LaunchedEffect(Unit) { actualizar() }

    // Pendientes primero
    val ordenadas = unidades
        .filter { it.estado != EstadoContenido.BORRADOR || !esJefatura }
        .sortedBy { if (it.estado == EstadoContenido.PENDIENTE) 0 else 1 }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = UtpCardBackground),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        if (esJefatura) "Unidades por revisar" else "Estado de mis unidades",
                        fontSize = 15.sp, fontWeight = FontWeight.Bold, color = UtpTextPrimary
                    )
                    Text(
                        if (esJefatura) "Aprueba o rechaza lo que envían los docentes"
                        else "Al aprobarse, los estudiantes la ven",
                        fontSize = 11.sp, color = UtpTextSecondary
                    )
                }
                IconButton(onClick = { actualizar() }, enabled = !cargando) {
                    Icon(Icons.Default.Refresh, contentDescription = "Actualizar", tint = UtpPurplePrimary)
                }
            }
            if (cargando) LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = UtpPurplePrimary)

            if (ordenadas.isEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text("Aún no hay unidades.", fontSize = 12.sp, color = UtpTextSecondary)
            }

            ordenadas.forEach { u ->
                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(color = UtpPurpleSoft)
                Spacer(modifier = Modifier.height(10.dp))

                val (bg, fg, texto) = when (u.estado) {
                    EstadoContenido.APROBADO, EstadoContenido.PUBLICADO -> Triple(UtpBadgeGreenBg, UtpBadgeGreenText, "APROBADA")
                    EstadoContenido.RECHAZADO -> Triple(UtpBadgeRedBg, UtpBadgeRedText, "RECHAZADA")
                    else -> Triple(Color(0xFFFEF3C7), Color(0xFFD97706), "PENDIENTE")
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "${u.asignatura.displayName} • Unidad ${u.numero}",
                        fontSize = 11.sp, fontWeight = FontWeight.Bold, color = UtpPurplePrimary
                    )
                    Surface(shape = RoundedCornerShape(6.dp), color = bg) {
                        Text(texto, color = fg, fontSize = 10.sp, fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(u.titulo, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = UtpTextPrimary)
                Text(u.descripcion, fontSize = 12.sp, color = UtpTextSecondary)
                Text("Enviado por: ${u.modificadoPor}", fontSize = 11.sp, color = UtpTextSecondary)

                if (u.estado == EstadoContenido.RECHAZADO && !u.observacionesUTP.isNullOrBlank()) {
                    Text("Motivo: ${u.observacionesUTP}", fontSize = 11.sp, color = UtpBadgeRedText)
                }
                if (!esJefatura && (u.estado == EstadoContenido.APROBADO || u.estado == EstadoContenido.PUBLICADO)) {
                    Text("Aprobada por Jefatura UTP: ya la ven los estudiantes.", fontSize = 11.sp, color = UtpBadgeGreenText)
                }

                if (esJefatura && u.estado == EstadoContenido.PENDIENTE) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
                    ) {
                        OutlinedButton(
                            onClick = { observaciones = ""; rechazando = u },
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Rechazar", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = { UtpRepository.cambiarEstadoUnidad(u.id, EstadoContenido.APROBADO, "Aprobada por Jefatura UTP") },
                            colors = ButtonDefaults.buttonColors(containerColor = UtpPurplePrimary),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Aprobar", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }

    rechazando?.let { u ->
        AlertDialog(
            onDismissRequest = { rechazando = null },
            title = { Text("Rechazar unidad", fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = observaciones,
                    onValueChange = { observaciones = it },
                    label = { Text("Motivo para el docente") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        UtpRepository.cambiarEstadoUnidad(u.id, EstadoContenido.RECHAZADO, observaciones.ifBlank { "Sin observaciones" })
                        rechazando = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = UtpRed)
                ) { Text("Rechazar") }
            },
            dismissButton = { TextButton(onClick = { rechazando = null }) { Text("Cancelar") } }
        )
    }
}
