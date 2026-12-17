package com.example.agroalerta.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.agroalerta.data.Cuartel
import com.example.agroalerta.data.Sensor

private const val BATERIA_BAJA = 20
private const val ESTADO_OK = "FUNCIONANDO"
private const val ESTADO_MANTENCION = "NECESITA_MANTENIMIENTO"
private const val ESTADO_ERROR = "ERROR"

private val OPCIONES_ESTADO = listOf("OK", "En mantención", "Error")

private fun Sensor.estadoNormalizado(): String = when (estadoMantenimiento.trim().uppercase()) {
    "ERROR" -> ESTADO_ERROR
    "NECESITA_MANTENIMIENTO", "NECESITA MANTENIMIENTO", "MANTENIMIENTO", "EN_MANTENCION" -> ESTADO_MANTENCION
    else -> ESTADO_OK
}

private fun Sensor.conFalla() =
    !conectado || bateria < BATERIA_BAJA || estadoNormalizado() != ESTADO_OK

private fun textoEstadoSensor(estado: String) = when (estado) {
    ESTADO_ERROR -> "Error"
    ESTADO_MANTENCION -> "En mantención"
    else -> "OK"
}

private fun estadoDesdeTexto(texto: String) = when (texto) {
    "Error" -> ESTADO_ERROR
    "En mantención" -> ESTADO_MANTENCION
    else -> ESTADO_OK
}

@Composable
fun EquiposScreen(
    cuarteles: List<Cuartel>,
    banner: @Composable () -> Unit,
    canEditSensors: Boolean,
    sensorEnActualizacion: String?,
    errorEstadoSensor: String?,
    onCambiarEstado: (cuartelId: String, sensorNombre: String, estado: String) -> Unit,
    onOpenAccount: () -> Unit,
    modifier: Modifier = Modifier
) {
    var soloFallas by rememberSaveable { mutableStateOf(false) }
    val sensores = cuarteles.flatMap { it.sensores }
    val enMantenimiento = sensores.count { it.estadoNormalizado() == ESTADO_MANTENCION }
    val enError = sensores.count { it.estadoNormalizado() == ESTADO_ERROR }
    val sinSenal = sensores.count { !it.conectado }
    val funcionando = sensores.count { it.estadoNormalizado() == ESTADO_OK && it.conectado }
    val bateriaBaja = sensores.count { it.conectado && it.bateria < BATERIA_BAJA }
    val visibles = cuarteles.sortedBy { it.id }
        .filter { c -> !soloFallas || c.sensores.any { it.conFalla() } }

    Column(modifier.fillMaxSize().background(Pal.Bg)) {
        Cabecera("Equipos", "Sensores y mantenimiento · Predio Buin", onCuenta = onOpenAccount)
        banner()
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KpiTile("OK", "$funcionando", if (funcionando > 0) Pal.Green else Pal.Muted, Modifier.weight(1f))
                KpiTile("Mantención", "$enMantenimiento", if (enMantenimiento > 0) Pal.Amber else Pal.Green, Modifier.weight(1f))
                KpiTile("Error", "$enError", if (enError > 0) Pal.Red else Pal.Green, Modifier.weight(1f))
                KpiTile("Sin señal", "$sinSenal", if (sinSenal > 0) Pal.Amber else Pal.Green, Modifier.weight(1f))
            }
            if (bateriaBaja > 0) {
                Spacer(Modifier.height(8.dp))
                Text("También hay $bateriaBaja sensor(es) con batería baja.", fontSize = 12.sp, color = Pal.Amber)
            }
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FiltroChip("Todos · ${cuarteles.size}", !soloFallas) { soloFallas = false }
                FiltroChip("Con fallas", soloFallas) { soloFallas = true }
            }
            Spacer(Modifier.height(14.dp))

            if (errorEstadoSensor != null) {
                Column(Modifier.panel(Pal.RedSoft, Pal.RedBorder).padding(12.dp)) {
                    Text(errorEstadoSensor, fontSize = 13.sp, color = Pal.Red)
                }
                Spacer(Modifier.height(12.dp))
            }

            if (visibles.isEmpty()) {
                Vacio(if (cuarteles.isEmpty()) "Esperando datos del servidor…" else "Ningún equipo con fallas. ✔")
            }
            visibles.forEach { c ->
                val fallas = c.sensores.count { it.conFalla() }
                Column(Modifier.panel(radio = 16).padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "Cuartel ${c.id} · ${c.estacion}", fontSize = 16.sp,
                            fontWeight = FontWeight.Bold, color = Pal.Text, modifier = Modifier.weight(1f)
                        )
                        if (fallas > 0) SevChip("ALTA", "$fallas con falla") else SevChip("NORMAL", "Equipos OK")
                    }
                    Spacer(Modifier.height(10.dp))
                    Text("SENSORES", fontSize = 10.sp, color = Pal.Muted, letterSpacing = 0.5.sp)

                    if (c.sensores.isEmpty()) {
                        Vacio("Este cuartel no tiene sensores registrados.")
                    }

                    c.sensores.forEachIndexed { index, sensor ->
                        val key = "${c.id}::${sensor.nombre}"
                        val estado = sensor.estadoNormalizado()
                        val estadoColor = when (estado) { ESTADO_ERROR -> Pal.Red; ESTADO_MANTENCION -> Pal.Amber; else -> Pal.Green }
                        val conectividadColor = when {
                            !sensor.conectado -> Pal.Red
                            sensor.bateria < BATERIA_BAJA -> Pal.Amber
                            else -> Pal.Green
                        }

                        if (index > 0) HorizontalDivider(color = Pal.Border)
                        Column(Modifier.fillMaxWidth().padding(vertical = 10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.size(9.dp).clip(CircleShape).background(conectividadColor))
                                Spacer(Modifier.width(10.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(sensor.nombre, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Pal.Text)
                                    Text(
                                        if (sensor.conectado) "Señal ${sensor.senal}% · Batería ${sensor.bateria}% · ${sensor.ultimaLectura}"
                                        else "Sin señal desde ${sensor.ultimaLectura}",
                                        fontSize = 11.sp, color = if (sensor.conectado) Pal.Muted else Pal.Red
                                    )
                                }
                                if (!sensor.conectado) {
                                    Icon(Icons.Outlined.SensorsOff, null, tint = Pal.Red, modifier = Modifier.size(19.dp))
                                } else if (sensor.bateria < BATERIA_BAJA) {
                                    Icon(Icons.Outlined.BatteryAlert, null, tint = Pal.Amber, modifier = Modifier.size(19.dp))
                                }
                            }

                            Spacer(Modifier.height(8.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text("Estado técnico", fontSize = 11.sp, color = Pal.Muted)
                                    Text(textoEstadoSensor(estado), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = estadoColor)
                                }
                                if (canEditSensors) {
                                    if (sensorEnActualizacion == key) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = Pal.Green)
                                            Spacer(Modifier.width(7.dp))
                                            Text("Guardando…", fontSize = 12.sp, color = Pal.Muted)
                                        }
                                    } else {
                                        Selector(
                                            valor = textoEstadoSensor(estado),
                                            opciones = OPCIONES_ESTADO,
                                            onSelect = { elegido ->
                                                val nuevo = estadoDesdeTexto(elegido)
                                                if (nuevo != estado) onCambiarEstado(c.id, sensor.nombre, nuevo)
                                            },
                                            modifier = Modifier.widthIn(min = 174.dp, max = 210.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (c.actuadores.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        HorizontalDivider(color = Pal.Border)
                        Spacer(Modifier.height(8.dp))
                        Text("ACTUADORES", fontSize = 10.sp, color = Pal.Muted, letterSpacing = 0.5.sp)
                        c.actuadores.forEach { actuador ->
                            Row(
                                Modifier.fillMaxWidth().padding(vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(actuador.nombre, fontSize = 13.sp, color = Pal.Text)
                                Text(actuador.estado, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Pal.Green)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
            Text(
                if (canEditSensors) "Los cambios de estado se guardan en el servidor y quedan visibles para el resto del equipo."
                else "Vista de consulta de equipos. Solo el perfil técnico puede modificar el estado de mantenimiento.",
                fontSize = 11.sp, color = Pal.Muted
            )
        }
    }
}
