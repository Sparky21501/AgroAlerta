package com.example.agroalerta.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Paleta compartida por todas las pantallas nuevas. */
object Pal {
    val Green = Color(0xFF1B4D3E)
    val GreenSoft = Color(0xFFE4ECE6)
    val Bg = Color(0xFFF4F6F1)
    val Text = Color(0xFF1F2A24)
    val Muted = Color(0xFF6B766F)
    val Border = Color(0xFFDDE3DD)
    val Strip = Color(0xFFE9EEE8)
    val Red = Color(0xFFB3261E)
    val RedSoft = Color(0xFFFCE4E1)
    val RedBorder = Color(0xFFF3C6C0)
    val Amber = Color(0xFF9A6700)
    val AmberSoft = Color(0xFFFFF0CC)
    val AmberBorder = Color(0xFFEBD28A)
}

/** (texto, fondo, borde) según severidad CRITICA / ALTA / otra. */
fun sevColors(sev: String): Triple<Color, Color, Color> = when (sev) {
    "CRITICA" -> Triple(Pal.Red, Pal.RedSoft, Pal.RedBorder)
    "ALTA" -> Triple(Pal.Amber, Pal.AmberSoft, Pal.AmberBorder)
    else -> Triple(Pal.Green, Pal.GreenSoft, Pal.Border)
}

fun sevLabel(sev: String) = when (sev) {
    "CRITICA" -> "Crítica"
    "ALTA" -> "Alta"
    else -> "Sin alertas"
}

fun alertaIcono(tipo: String): ImageVector = when (tipo) {
    "HELADA" -> Icons.Outlined.AcUnit
    "FUGA" -> Icons.Outlined.Waves
    "AGUA" -> Icons.Outlined.WaterDrop
    "SENSOR" -> Icons.Outlined.SensorsOff
    else -> Icons.Outlined.WarningAmber
}

fun Double.fmt(decimales: Int = 1): String =
    String.format(Locale.forLanguageTag("es-CL"), "%.${decimales}f", this)

fun horaDe(ms: Long?): String =
    if (ms == null) "—" else SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date(ms))

fun Modifier.panel(bg: Color = Color.White, borde: Color = Pal.Border, radio: Int = 14): Modifier =
    this.fillMaxWidth()
        .clip(RoundedCornerShape(radio.dp))
        .background(bg)
        .border(1.dp, borde, RoundedCornerShape(radio.dp))

@Composable
fun Cabecera(
    titulo: String, subtitulo: String,
    onVolver: (() -> Unit)? = null, onCuenta: (() -> Unit)? = null
) {
    Row(
        Modifier.padding(start = if (onVolver == null) 16.dp else 4.dp, end = 16.dp, top = 12.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (onVolver != null) {
            IconButton(onClick = onVolver) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Volver", tint = Pal.Text)
            }
        }
        Column(Modifier.weight(1f)) {
            Text(titulo, fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Pal.Text)
            Text(subtitulo, fontSize = 12.sp, color = Pal.Muted)
        }
        if (onCuenta != null) {
            IconButton(onClick = onCuenta) {
                Box(Modifier.size(44.dp).clip(CircleShape).background(Pal.GreenSoft), contentAlignment = Alignment.Center) {
                    Icon(Icons.Outlined.AccountCircle, "Mi cuenta", tint = Pal.Green, modifier = Modifier.size(28.dp))
                }
            }
        }
    }
}

/** Franja que dice si los datos son en vivo o de la caché local. */
@Composable
fun BannerConexion(online: Boolean, lastSync: Long?, modoLocal: Boolean) {
    val hora = horaDe(lastSync)
    val texto = when {
        modoLocal -> "MODO LOCAL · Sin servidor · Datos guardados $hora"
        online -> "EN LÍNEA · Actualizado $hora"
        else -> "SIN CONEXIÓN · Mostrando últimos datos guardados ($hora)"
    }
    val ok = online && !modoLocal
    Text(
        texto, fontSize = 11.sp, color = if (ok) Pal.Muted else Pal.Amber, textAlign = TextAlign.Center,
        fontWeight = if (ok) FontWeight.Normal else FontWeight.SemiBold,
        modifier = Modifier.fillMaxWidth().background(if (ok) Pal.Strip else Pal.AmberSoft).padding(vertical = 6.dp)
    )
}

@Composable
fun SevChip(sev: String, texto: String = sevLabel(sev)) {
    val (fg, bg, _) = sevColors(sev)
    Text(
        texto, fontSize = 11.sp, color = fg, fontWeight = FontWeight.SemiBold,
        modifier = Modifier.clip(RoundedCornerShape(6.dp)).background(bg).padding(horizontal = 8.dp, vertical = 3.dp)
    )
}

@Composable
fun Seccion(titulo: String, derecha: String? = null) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(titulo, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = Pal.Text, modifier = Modifier.weight(1f))
        if (derecha != null) Text(derecha, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Pal.Green)
    }
}

@Composable
fun Vacio(texto: String) {
    Text(
        texto, fontSize = 14.sp, color = Pal.Muted, textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().padding(vertical = 28.dp)
    )
}

@Composable
fun KpiTile(titulo: String, valor: String, color: Color = Pal.Text, modifier: Modifier = Modifier) {
    Column(
        modifier.clip(RoundedCornerShape(14.dp)).background(Color.White)
            .border(1.dp, Pal.Border, RoundedCornerShape(14.dp)).padding(12.dp)
    ) {
        Text(titulo, fontSize = 11.sp, color = Pal.Muted)
        Spacer(Modifier.height(4.dp))
        Text(valor, fontSize = 22.sp, fontWeight = FontWeight.SemiBold, color = color)
    }
}

@Composable
fun FiltroChip(texto: String, activo: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick, shape = RoundedCornerShape(50),
        color = if (activo) Pal.GreenSoft else Color.White,
        border = BorderStroke(1.dp, if (activo) Pal.Green else Pal.Border)
    ) {
        Row(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            if (activo) {
                Icon(Icons.Outlined.Check, null, tint = Pal.Green, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(4.dp))
            }
            Text(texto, fontSize = 13.sp, color = Pal.Text, fontWeight = if (activo) FontWeight.SemiBold else FontWeight.Normal)
        }
    }
}

@Composable
fun Selector(valor: String, opciones: List<String>, onSelect: (String) -> Unit, modifier: Modifier = Modifier) {
    var abierto by remember { mutableStateOf(false) }
    Box(modifier.fillMaxWidth()) {
        Surface(
            onClick = { abierto = true }, shape = RoundedCornerShape(12.dp), color = Color.White,
            border = BorderStroke(1.dp, Pal.Border), modifier = Modifier.fillMaxWidth()
        ) {
            Row(Modifier.padding(horizontal = 14.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(valor, fontSize = 14.sp, color = Pal.Text, modifier = Modifier.weight(1f))
                Icon(Icons.Outlined.ExpandMore, null, tint = Pal.Muted)
            }
        }
        DropdownMenu(expanded = abierto, onDismissRequest = { abierto = false }) {
            opciones.forEach { o ->
                DropdownMenuItem(text = { Text(o) }, onClick = { onSelect(o); abierto = false })
            }
        }
    }
}
