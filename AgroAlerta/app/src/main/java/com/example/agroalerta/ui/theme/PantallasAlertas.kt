package com.example.agroalerta.ui.theme

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.agroalerta.data.Alerta
import com.example.agroalerta.data.Evento

/** Fila compacta reutilizada en los resúmenes. */
@Composable
fun AlertaFilaCompacta(a: Alerta, onClick: (() -> Unit)? = null) {
    val (fg, bg, borde) = sevColors(a.severidad)
    var m = Modifier.panel(bg, borde)
    if (onClick != null) m = m.clickable(onClick = onClick)
    Row(m.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(alertaIcono(a.tipo), null, tint = fg, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(a.titulo, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = fg)
            Text("Cuartel ${a.cuartel} · ${a.estacion} · ${a.detectada}", fontSize = 11.sp, color = Pal.Muted)
        }
        Text(a.valor, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = fg)
    }
}

// ============================================================================
// ALERTAS (supervisor: con registro de atención · gerencia/ASTI/técnico: solo lectura)
// ============================================================================

@Composable
fun AlertasScreen(
    alertas: List<Alerta>,
    titulo: String,
    canAttend: Boolean,
    banner: @Composable () -> Unit,
    onRegistrar: (id: String, tipo: String, estado: String, nota: String, done: (String?) -> Unit) -> Unit,
    onOpenAccount: () -> Unit,
    modifier: Modifier = Modifier
) {
    var sel by rememberSaveable { mutableStateOf<String?>(null) }
    var registrando by rememberSaveable { mutableStateOf(false) }
    val alerta = alertas.firstOrNull { it.id == sel }

    BackHandler(enabled = alerta != null) { if (registrando) registrando = false else sel = null }
    if (alerta == null && registrando) LaunchedEffect(Unit) { registrando = false }

    Column(modifier.fillMaxSize().background(Pal.Bg)) {
        when {
            alerta == null -> ListaAlertas(alertas, titulo, banner, onOpenAccount) { sel = it.id }
            registrando && canAttend -> FormAtencion(
                a = alerta, banner = banner, onVolver = { registrando = false },
                onGuardar = { tipo, estado, nota, done ->
                    onRegistrar(alerta.id, tipo, estado, nota) { err ->
                        if (err == null) { registrando = false; sel = null }
                        done(err)
                    }
                }
            )
            else -> DetalleAlerta(alerta, canAttend, banner, { sel = null }) { registrando = true }
        }
    }
}

@Composable
private fun ListaAlertas(
    alertas: List<Alerta>, titulo: String, banner: @Composable () -> Unit,
    onOpenAccount: () -> Unit, onAbrir: (Alerta) -> Unit
) {
    var filtro by rememberSaveable { mutableStateOf("Activas") }
    val activas = alertas.filter { it.activa }
    val visibles = when (filtro) {
        "Críticas" -> activas.filter { it.severidad == "CRITICA" }
        "Altas" -> activas.filter { it.severidad == "ALTA" }
        "Resueltas" -> alertas.filter { !it.activa }
        else -> activas
    }
    Column(Modifier.fillMaxSize()) {
        Cabecera(titulo, "${activas.size} activas · Predio Buin", onCuenta = onOpenAccount)
        banner()
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FiltroChip("Activas · ${activas.size}", filtro == "Activas") { filtro = "Activas" }
                FiltroChip("Críticas · ${activas.count { it.severidad == "CRITICA" }}", filtro == "Críticas") { filtro = "Críticas" }
                FiltroChip("Altas · ${activas.count { it.severidad == "ALTA" }}", filtro == "Altas") { filtro = "Altas" }
            }
            Row { FiltroChip("Resueltas recientes", filtro == "Resueltas") { filtro = "Resueltas" } }
            if (visibles.isEmpty()) Vacio(if (filtro == "Resueltas") "Aún no hay alertas resueltas." else "Sin alertas con este filtro. ✔")
            visibles.forEach { a -> TarjetaAlerta(a) { onAbrir(a) } }
        }
    }
}

@Composable
private fun TarjetaAlerta(a: Alerta, onClick: () -> Unit) {
    val (fg, _, _) = sevColors(a.severidad)
    Surface(
        onClick = onClick, shape = RoundedCornerShape(16.dp), color = Color.White,
        border = androidx.compose.foundation.BorderStroke(1.dp, Pal.Border), modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SevChip(a.severidad)
                Spacer(Modifier.weight(1f))
                Text(a.estado, fontSize = 12.sp, color = Pal.Muted)
            }
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(alertaIcono(a.tipo), null, tint = fg, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(8.dp))
                Text(a.titulo, fontSize = 17.sp, fontWeight = FontWeight.Medium, color = Pal.Text, modifier = Modifier.weight(1f))
                Icon(Icons.Outlined.ChevronRight, null, tint = Pal.Muted)
            }
            Spacer(Modifier.height(6.dp))
            Text("Cuartel ${a.cuartel} · Estación ${a.estacion} · ${a.detectada}", fontSize = 12.sp, color = Pal.Muted)
            Spacer(Modifier.height(8.dp))
            Text(a.valor, fontSize = 28.sp, fontWeight = FontWeight.Bold, color = fg)
            Text("Umbral: ${a.umbral}", fontSize = 12.sp, color = Pal.Muted)
        }
    }
}

@Composable
private fun DetalleAlerta(a: Alerta, canAttend: Boolean, banner: @Composable () -> Unit, onVolver: () -> Unit, onRegistrar: () -> Unit) {
    val (fg, bg, borde) = sevColors(a.severidad)
    Column(Modifier.fillMaxSize()) {
        Cabecera("Detalle de alerta", "Cuartel ${a.cuartel} · Estación ${a.estacion}", onVolver = onVolver)
        banner()
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp)) {
            Column(Modifier.panel(bg, borde, 16).padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(if (a.activa) sevLabel(a.severidad) else "Resuelta", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = fg)
                    Spacer(Modifier.weight(1f))
                    Text(a.id, fontSize = 12.sp, color = fg)
                }
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(alertaIcono(a.tipo), null, tint = fg, modifier = Modifier.size(28.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(a.titulo, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = fg)
                }
                Spacer(Modifier.height(14.dp))
                Row(Modifier.fillMaxWidth()) {
                    Column(Modifier.weight(1f)) {
                        Text(if (a.activa) "Lectura actual" else "Última lectura", fontSize = 12.sp, color = fg)
                        Text(a.valor, fontSize = 30.sp, fontWeight = FontWeight.Medium, color = fg)
                    }
                    Column(Modifier.weight(1f)) {
                        Text("Umbral / esperado", fontSize = 12.sp, color = fg)
                        Text(a.umbral, fontSize = 18.sp, fontWeight = FontWeight.Medium, color = fg)
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text("Detectada ${a.detectada}.", fontSize = 13.sp, color = fg)
            }

            Spacer(Modifier.height(20.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Estado de la alerta", fontSize = 18.sp, color = Pal.Text, modifier = Modifier.weight(1f))
                Text(
                    a.estado, fontSize = 12.sp, color = Pal.Muted,
                    modifier = Modifier.clip(RoundedCornerShape(6.dp)).background(Pal.Strip).padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(Modifier.panel(Pal.GreenSoft).padding(14.dp)) {
                Icon(Icons.Outlined.Shield, null, tint = Pal.Green)
                Spacer(Modifier.width(10.dp))
                Text(
                    "Solo monitoreo: la app no acciona equipos ni cambia umbrales. Registrar una atención deja trazabilidad y no cierra la alerta; se cierra sola cuando la lectura vuelve a la normalidad.",
                    fontSize = 13.sp, lineHeight = 18.sp, color = Pal.Muted
                )
            }

            Spacer(Modifier.height(20.dp))
            if (canAttend && a.activa) {
                Button(
                    onClick = onRegistrar, modifier = Modifier.fillMaxWidth().height(52.dp), shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = Pal.Green)
                ) {
                    Icon(Icons.Outlined.EditNote, null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Registrar atención", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                }
            } else {
                Text(
                    if (!a.activa) "Esta alerta ya se resolvió." else "Tu perfil es de solo lectura para alertas.",
                    fontSize = 12.sp, color = Pal.Muted, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun FormAtencion(
    a: Alerta, banner: @Composable () -> Unit, onVolver: () -> Unit,
    onGuardar: (tipo: String, estado: String, nota: String, done: (String?) -> Unit) -> Unit
) {
    var tipo by rememberSaveable { mutableStateOf("Revisión en terreno") }
    var estado by rememberSaveable { mutableStateOf("En revisión") }
    var nota by rememberSaveable { mutableStateOf("") }
    var guardando by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    Column(Modifier.fillMaxSize()) {
        Cabecera("Registrar atención", "$tipo · Borrador", onVolver = onVolver)
        banner()
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp)) {
            Column(Modifier.panel(Pal.GreenSoft).padding(14.dp)) {
                Text("Cuartel ${a.cuartel} · Estación ${a.estacion}", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = Pal.Text)
                Text("${a.titulo} · ${a.id}", fontSize = 14.sp, color = Pal.Text)
                Spacer(Modifier.height(4.dp))
                Text("Detectada ${a.detectada} · ${a.valor} · Umbral ${a.umbral}", fontSize = 12.sp, color = Pal.Muted)
            }
            Spacer(Modifier.height(16.dp))
            Text("Tipo de registro", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Pal.Text)
            Spacer(Modifier.height(6.dp))
            Selector(tipo, listOf("Revisión en terreno", "Verificación remota", "Seguimiento"), { tipo = it })

            Spacer(Modifier.height(16.dp))
            Text("Nota de la revisión *", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Pal.Text)
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(
                value = nota, onValueChange = { nota = it }, minLines = 3, shape = RoundedCornerShape(12.dp),
                placeholder = { Text("Qué verificaste y qué observaste", fontSize = 14.sp) },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = Color.White, unfocusedContainerColor = Color.White,
                    focusedBorderColor = Pal.Green, unfocusedBorderColor = Pal.Border, cursorColor = Pal.Green
                ),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(16.dp))
            Text("Estado a registrar", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Pal.Text)
            Spacer(Modifier.height(6.dp))
            Selector(estado, listOf("En revisión", "Atendida en terreno", "Requiere seguimiento"), { estado = it })

            if (error != null) {
                Spacer(Modifier.height(12.dp))
                Text(error!!, color = Pal.Red, fontSize = 13.sp)
            }
            Spacer(Modifier.height(20.dp))
            Button(
                onClick = {
                    guardando = true; error = null
                    onGuardar(tipo, estado, nota.trim()) { err -> guardando = false; error = err }
                },
                enabled = nota.isNotBlank() && !guardando,
                modifier = Modifier.fillMaxWidth().height(52.dp), shape = CircleShape,
                colors = ButtonDefaults.buttonColors(containerColor = Pal.Green)
            ) {
                Icon(Icons.Outlined.Check, null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(if (guardando) "Guardando…" else "Guardar atención", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.height(10.dp))
            Text(
                "La atención queda registrada con tu nombre y la hora del servidor.",
                fontSize = 11.sp, color = Pal.Muted, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

// ============================================================================
// HISTORIAL (cada perfil recibe del servidor solo los eventos que le corresponden)
// ============================================================================

@Composable
fun HistorialScreen(
    eventos: List<Evento>, titulo: String, subtitulo: String,
    banner: @Composable () -> Unit, onOpenAccount: () -> Unit, modifier: Modifier = Modifier
) {
    var filtro by rememberSaveable { mutableStateOf("TODOS") }
    val etiquetas = mapOf("ALERTA" to "Alertas", "EQUIPO" to "Equipos", "ATENCION" to "Atenciones", "SISTEMA" to "Sistema")
    val categorias = eventos.map { it.categoria }.distinct().filter { it in etiquetas }
    val visibles = if (filtro == "TODOS") eventos else eventos.filter { it.categoria == filtro }

    Column(modifier.fillMaxSize().background(Pal.Bg)) {
        Cabecera(titulo, subtitulo, onCuenta = onOpenAccount)
        banner()
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
            if (categorias.size > 1) {
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FiltroChip("Todos · ${eventos.size}", filtro == "TODOS") { filtro = "TODOS" }
                    categorias.forEach { c -> FiltroChip(etiquetas.getValue(c), filtro == c) { filtro = c } }
                }
                Spacer(Modifier.height(14.dp))
            }
            if (visibles.isEmpty()) Vacio("Aún no hay eventos registrados.")
            visibles.forEachIndexed { i, e ->
                val punto = when (e.severidad) { "CRITICA" -> Pal.Red; "ALTA" -> Pal.Amber; else -> Color(0xFF4D9667) }
                Row(Modifier.fillMaxWidth().padding(bottom = 14.dp)) {
                    Column(Modifier.width(22.dp).padding(top = 5.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(Modifier.size(9.dp).clip(CircleShape).background(punto))
                    }
                    Column(Modifier.weight(1f)) {
                        Text(e.titulo, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Pal.Text)
                        Text(e.detalle, fontSize = 12.sp, color = Pal.Muted, lineHeight = 17.sp)
                        Text(e.hora, fontSize = 11.sp, color = Pal.Muted)
                    }
                }
                if (i == visibles.lastIndex) Spacer(Modifier.height(8.dp))
            }
        }
    }
}
