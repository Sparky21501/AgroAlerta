package com.example.agroalerta.ui.theme

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.agroalerta.data.Alerta
import com.example.agroalerta.data.Cuartel
import com.example.agroalerta.data.Lectura
import com.example.agroalerta.data.Snapshot

// ============================================================================
// RESUMEN: Supervisor ("Predio"), Gerencia y Administrador ("Resumen")
// ============================================================================

@Composable
fun ResumenScreen(
    snap: Snapshot?, titulo: String, subtitulo: String,
    mostrarPromedios: Boolean, banner: @Composable () -> Unit,
    onOpenAccount: () -> Unit, onVerAlertas: (() -> Unit)?,
    mostrarDetalleGerencial: Boolean = false, modifier: Modifier = Modifier
) {
    Column(modifier.fillMaxSize().background(Pal.Bg)) {
        Cabecera(titulo, subtitulo, onCuenta = onOpenAccount)
        banner()
        if (snap == null) { Vacio("Esperando datos del servidor…"); return@Column }
        val r = snap.resumen
        val activas = snap.alertas.filter { it.activa }
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
            if (mostrarDetalleGerencial) {
                val cuartelesConAlertasEnAlertas = activas.map { it.cuartel }.filter { it.isNotBlank() }.distinct().size
                val cuartelesConAlertas = maxOf(r?.cuartelesConAlertas ?: 0, cuartelesConAlertasEnAlertas)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KpiTile("Cuarteles", "${r?.cuartelesTotal?.takeIf { it > 0 } ?: snap.cuarteles.size}", modifier = Modifier.weight(1f))
                    KpiTile("Con alertas", "$cuartelesConAlertas", if (cuartelesConAlertas > 0) Pal.Amber else Pal.Green, Modifier.weight(1f))
                    KpiTile("Alertas activas", "${activas.size}", if (activas.isNotEmpty()) Pal.Red else Pal.Green, Modifier.weight(1f))
                }
                Spacer(Modifier.height(10.dp))
            }

            if (r != null) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KpiTile("Alertas críticas", "${r.alertasCriticas}", if (r.alertasCriticas > 0) Pal.Red else Pal.Green, Modifier.weight(1f))
                    KpiTile("Alertas altas", "${r.alertasAltas}", if (r.alertasAltas > 0) Pal.Amber else Pal.Green, Modifier.weight(1f))
                    KpiTile("Sensores", "${r.sensoresConectados}/${r.sensoresTotal}",
                        if (r.sensoresConectados < r.sensoresTotal) Pal.Amber else Pal.Green, Modifier.weight(1f))
                }
                if (mostrarPromedios) {
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        KpiTile("Temp. promedio", "${r.temperaturaPromedio.fmt()} °C", modifier = Modifier.weight(1f))
                        KpiTile("Humedad suelo", "${r.humedadSueloPromedio.fmt(0)} %", modifier = Modifier.weight(1f))
                        KpiTile("Estanques", "${r.nivelEstanquePromedio.fmt(0)} %", modifier = Modifier.weight(1f))
                    }
                }
            }

            Spacer(Modifier.height(20.dp))
            Seccion("Alertas activas", if (onVerAlertas != null && activas.isNotEmpty()) "Ver todas" else null)
            Spacer(Modifier.height(10.dp))
            if (activas.isEmpty()) {
                Row(Modifier.panel(Pal.GreenSoft).padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.CheckCircle, null, tint = Pal.Green)
                    Spacer(Modifier.width(10.dp))
                    Text("Sin alertas activas. Todo el predio opera normal.", fontSize = 14.sp, color = Pal.Green, fontWeight = FontWeight.SemiBold)
                }
            }
            activas.take(3).forEach { a ->
                AlertaFilaCompacta(a, onClick = onVerAlertas)
                Spacer(Modifier.height(8.dp))
            }

            Spacer(Modifier.height(16.dp))
            Seccion("Cuarteles", "${snap.cuarteles.size} estaciones")
            Spacer(Modifier.height(10.dp))
            Column(Modifier.panel()) {
                snap.cuarteles.sortedBy { it.id }.forEachIndexed { i, c ->
                    val (fg, _, _) = sevColors(c.severidad)
                    if (i > 0) HorizontalDivider(color = Pal.Border)
                    Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(10.dp).clip(CircleShape).background(fg))
                        Spacer(Modifier.width(12.dp))
                        Text("Cuartel ${c.id} · ${c.estacion}", fontSize = 14.sp, color = Pal.Text, modifier = Modifier.weight(1f))
                        SevChip(c.severidad)
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Text("Actualizado ${r?.ultimaActualizacion ?: snap.generado}", fontSize = 11.sp, color = Pal.Muted)
        }
    }
}

// ============================================================================
// CUARTELES (supervisor): lecturas, gráfico y estado de equipos en solo lectura
// ============================================================================

@Composable
fun CuartelesScreen(
    cuarteles: List<Cuartel>, alertas: List<Alerta>, banner: @Composable () -> Unit,
    canControl: Boolean, actuadorEnActualizacion: String?, errorActuador: String?,
    onAccionar: (cuartelId: String, nombre: String, activo: Boolean?, automatico: Boolean) -> Unit,
    onOpenAccount: () -> Unit, modifier: Modifier = Modifier
) {
    var sel by rememberSaveable { mutableStateOf<String?>(null) }
    val cuartel = cuarteles.firstOrNull { it.id == sel }
    BackHandler(enabled = cuartel != null) { sel = null }

    Column(modifier.fillMaxSize().background(Pal.Bg)) {
        if (cuartel == null) {
            Cabecera("Cuarteles", "Predio Buin · ${cuarteles.size} estaciones", onCuenta = onOpenAccount)
            banner()
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (cuarteles.isEmpty()) Vacio("Sin datos de cuarteles todavía.")
                cuarteles.sortedBy { it.id }.forEach { c -> TarjetaCuartel(c) { sel = c.id } }
            }
        } else {
            DetalleCuartel(
                cuartel, alertas.filter { it.cuartel == cuartel.id && it.activa }, banner,
                canControl, actuadorEnActualizacion, errorActuador, onAccionar
            ) { sel = null }
        }
    }
}

@Composable
private fun TarjetaCuartel(c: Cuartel, onClick: () -> Unit) {
    val (fg, bg, _) = sevColors(c.severidad)
    val temp = c.lecturas.firstOrNull { it.clave == "temp" }
    Column(Modifier.panel(radio = 16).clickable(onClick = onClick).padding(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(44.dp).clip(RoundedCornerShape(10.dp)).background(Pal.GreenSoft), contentAlignment = Alignment.Center) {
                Text(c.id, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Pal.Green)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("Cuartel ${c.id}", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Pal.Text)
                Text("Estación ${c.estacion} · Lectura ${c.ultimaLectura}", fontSize = 11.sp, color = Pal.Muted)
            }
            Icon(Icons.Outlined.ChevronRight, null, tint = Pal.Muted)
        }
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(
                sevLabel(c.severidad), fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = fg,
                modifier = Modifier.clip(RoundedCornerShape(6.dp)).background(bg).padding(horizontal = 8.dp, vertical = 4.dp)
            )
            if (temp != null) Text("${temp.valor.fmt()} °C", fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = if (temp.enAlerta) Pal.Red else Pal.Text)
        }
    }
}

private fun textoTendencia(l: Lectura): String {
    val dec = if (l.unidad == "W/m²") 0 else 1
    return when {
        kotlin.math.abs(l.tendencia) < 0.05 -> "→ estable · 5 min"
        l.tendencia > 0 -> "↑ ${l.tendencia.fmt(dec)} ${l.unidad} · 5 min"
        else -> "↓ ${kotlin.math.abs(l.tendencia).fmt(dec)} ${l.unidad} · 5 min"
    }
}

@Composable
private fun DetalleCuartel(
    c: Cuartel, alertas: List<Alerta>, banner: @Composable () -> Unit,
    canControl: Boolean, actuadorEnActualizacion: String?, errorActuador: String?,
    onAccionar: (cuartelId: String, nombre: String, activo: Boolean?, automatico: Boolean) -> Unit,
    onVolver: () -> Unit
) {
    Column(Modifier.fillMaxSize()) {
        Cabecera("Cuartel ${c.id}", "Estación ${c.estacion} · Predio Buin", onVolver = onVolver)
        banner()
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
            if (alertas.isEmpty()) {
                SevChip("NORMAL")
            } else {
                alertas.forEach { AlertaFilaCompacta(it); Spacer(Modifier.height(8.dp)) }
            }
            Spacer(Modifier.height(18.dp))
            Seccion("Lecturas actuales", c.ultimaLectura)
            Spacer(Modifier.height(12.dp))
            c.lecturas.chunked(2).forEach { fila ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    fila.forEach { LecturaCard(it, Modifier.weight(1f)) }
                }
                Spacer(Modifier.height(10.dp))
            }
            Spacer(Modifier.height(4.dp))
            GraficoTemperatura(c.serie)

            Spacer(Modifier.height(22.dp))
            Seccion("Actuadores", if (canControl) "Control del supervisor" else "Solo monitoreo")
            Spacer(Modifier.height(12.dp))
            if (errorActuador != null) {
                Column(Modifier.panel(Pal.RedSoft, Pal.RedBorder).padding(12.dp)) {
                    Text(errorActuador, fontSize = 13.sp, color = Pal.Red)
                }
                Spacer(Modifier.height(10.dp))
            }
            Column(Modifier.panel()) {
                c.actuadores.forEachIndexed { i, a ->
                    val key = "${c.id}::${a.nombre}"
                    if (i > 0) HorizontalDivider(color = Pal.Border, modifier = Modifier.padding(horizontal = 14.dp))
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(a.nombre, fontSize = 13.sp, color = Pal.Text)
                            Text(
                                a.estado + if (a.manual) " · modo manual" else " · automático",
                                fontSize = 12.sp, fontWeight = FontWeight.Bold,
                                color = if (a.encendido) Pal.Green else Pal.Muted
                            )
                        }
                        if (canControl) {
                            if (actuadorEnActualizacion == key) {
                                CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = Pal.Green)
                            } else {
                                if (a.manual) {
                                    TextButton(onClick = { onAccionar(c.id, a.nombre, null, true) }) {
                                        Text("Auto", fontSize = 12.sp, color = Pal.Green)
                                    }
                                }
                                Switch(
                                    checked = a.encendido,
                                    onCheckedChange = { v -> onAccionar(c.id, a.nombre, v, false) },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = Color.White, checkedTrackColor = Pal.Green, checkedBorderColor = Pal.Green,
                                        uncheckedThumbColor = Color.White, uncheckedTrackColor = Pal.Border, uncheckedBorderColor = Pal.Border
                                    )
                                )
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            Text(
                if (canControl) "Al activar o desactivar un actuador queda en modo manual y se registra en el historial. Pulsa Auto para devolverlo al control automático."
                else "Estados reportados por ${c.estacion}. Esta vista no permite accionar equipos.",
                fontSize = 11.sp, lineHeight = 16.sp, color = Pal.Muted
            )
        }
    }
}

@Composable
private fun LecturaCard(l: Lectura, modifier: Modifier = Modifier) {
    val forma = RoundedCornerShape(12.dp)
    val dec = if (l.unidad == "W/m²") 0 else 1
    Column(
        modifier.clip(forma).background(if (l.enAlerta) Pal.RedSoft else Color.White)
            .border(1.dp, if (l.enAlerta) Pal.RedBorder else Pal.Border, forma)
            .padding(12.dp)
    ) {
        Text(l.etiqueta, fontSize = 11.sp, color = if (l.enAlerta) Pal.Red else Pal.Muted)
        Spacer(Modifier.height(4.dp))
        Text("${l.valor.fmt(dec)} ${l.unidad}", fontSize = 20.sp, fontWeight = FontWeight.SemiBold, color = if (l.enAlerta) Pal.Red else Pal.Text)
        Spacer(Modifier.height(4.dp))
        Text(textoTendencia(l), fontSize = 10.sp, color = Pal.Muted)
    }
}

@Composable
private fun GraficoTemperatura(serie: List<Double>) {
    val umbral = 2.0
    Column(Modifier.panel().padding(14.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Temperatura · últimas lecturas", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Pal.Text)
            Text("Umbral 2 °C", fontSize = 11.sp, color = Pal.Muted)
        }
        Spacer(Modifier.height(8.dp))
        if (serie.size < 2) { Vacio("Reuniendo datos…"); return@Column }
        val yMin = minOf(serie.min(), umbral) - 0.4
        val yMax = maxOf(serie.max(), umbral) + 0.4
        Canvas(Modifier.fillMaxWidth().height(90.dp)) {
            val w = size.width
            val h = size.height
            fun x(i: Int) = w * i / (serie.size - 1)
            fun y(v: Double) = (h - (v - yMin) / (yMax - yMin) * h).toFloat()
            drawLine(
                color = Pal.Muted, start = Offset(0f, y(umbral)), end = Offset(w, y(umbral)),
                strokeWidth = 1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(10.dp.toPx(), 8.dp.toPx()))
            )
            val path = Path().apply {
                moveTo(x(0), y(serie[0]))
                for (i in 1 until serie.size) lineTo(x(i), y(serie[i]))
            }
            val ultimo = serie.last()
            drawPath(path, if (ultimo < umbral) Pal.Red else Color(0xFF2B3A33), style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round))
        }
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("hace ${serie.size * 5 / 60} min", fontSize = 10.sp, color = Pal.Muted)
            Text("ahora · ${serie.last().fmt()} °C", fontSize = 10.sp, fontWeight = FontWeight.SemiBold,
                color = if (serie.last() < umbral) Pal.Red else Pal.Green)
        }
    }
}
