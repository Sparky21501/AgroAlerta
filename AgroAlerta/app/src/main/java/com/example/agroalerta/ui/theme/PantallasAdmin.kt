package com.example.agroalerta.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.agroalerta.data.AppConfig
import com.example.agroalerta.data.SistemaInfo
import com.example.agroalerta.data.Usuario
import com.example.agroalerta.ui.theme.Dat.UserRole

// ============================================================================
// ADMINISTRADOR: gestión de usuarios
// ============================================================================

@Composable
fun UsuariosScreen(
    usuarios: List<Usuario>, miEmail: String, banner: @Composable () -> Unit,
    onCargar: () -> Unit, onActualizar: (id: Long, role: String?, activo: Boolean?, done: (String?) -> Unit) -> Unit,
    onOpenAccount: () -> Unit, modifier: Modifier = Modifier
) {
    var mensaje by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) { onCargar() }

    Column(modifier.fillMaxSize().background(Pal.Bg)) {
        Cabecera("Usuarios", "${usuarios.size} cuentas · ${usuarios.count { it.activo }} activas", onCuenta = onOpenAccount)
        banner()
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (mensaje != null) Text(mensaje!!, color = Pal.Red, fontSize = 13.sp)
            if (usuarios.isEmpty()) Vacio("Cargando usuarios…")
            usuarios.forEach { u ->
                val propio = u.email.equals(miEmail, ignoreCase = true)
                Column(Modifier.panel().padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(u.name + if (propio) " (tú)" else "", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Pal.Text)
                            Text(u.email, fontSize = 12.sp, color = Pal.Muted)
                        }
                        Switch(
                            checked = u.activo, enabled = !propio,
                            onCheckedChange = { v -> mensaje = null; onActualizar(u.id, null, v) { mensaje = it } },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White, checkedTrackColor = Pal.Green, checkedBorderColor = Pal.Green,
                                uncheckedThumbColor = Color.White, uncheckedTrackColor = Pal.Border, uncheckedBorderColor = Pal.Border
                            )
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Text("Perfil", fontSize = 11.sp, color = Pal.Muted)
                    Spacer(Modifier.height(4.dp))
                    if (propio) {
                        Text(UserRole.fromDatabase(u.role).displayName, fontSize = 14.sp, color = Pal.Text)
                    } else {
                        Selector(
                            valor = UserRole.fromDatabase(u.role).displayName,
                            opciones = UserRole.values().map { it.displayName },
                            onSelect = { nombre ->
                                val rol = UserRole.values().first { it.displayName == nombre }
                                mensaje = null
                                onActualizar(u.id, rol.dbValue, null) { mensaje = it }
                            }
                        )
                    }
                }
            }
            Text(
                "Desactivar una cuenta cierra sus sesiones. Los cambios quedan en la auditoría del sistema.",
                fontSize = 11.sp, color = Pal.Muted
            )
        }
    }
}

// ============================================================================
// ADMINISTRADOR / ASTI: estado del sistema
// ============================================================================

@Composable
fun SistemaScreen(
    info: SistemaInfo?, online: Boolean, lastSync: Long?, modoLocal: Boolean,
    banner: @Composable () -> Unit, onOpenAccount: () -> Unit, modifier: Modifier = Modifier
) {
    Column(modifier.fillMaxSize().background(Pal.Bg)) {
        Cabecera("Sistema", "Estado de la plataforma", onCuenta = onOpenAccount)
        banner()
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
            val estado = when {
                modoLocal -> "Sin servidor (modo local)"
                online -> "Conectado"
                else -> "Sin conexión"
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KpiTile("Servidor", estado, if (online && !modoLocal) Pal.Green else Pal.Amber, Modifier.weight(1f))
                KpiTile("Última sync", horaDe(lastSync), modifier = Modifier.weight(1f))
            }
            Spacer(Modifier.height(10.dp))
            if (info == null) { Vacio("Sin datos del sistema todavía."); return@Column }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KpiTile("Usuarios activos", "${info.usuariosActivos}/${info.usuarios}", modifier = Modifier.weight(1f))
                KpiTile("Alertas activas", "${info.alertasActivas}", if (info.alertasActivas > 0) Pal.Red else Pal.Green, Modifier.weight(1f))
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KpiTile("Sensores en línea", "${info.sensoresConectados}/${info.sensoresTotal}",
                    if (info.sensoresConectados < info.sensoresTotal) Pal.Amber else Pal.Green, Modifier.weight(1f))
                KpiTile("Eventos registrados", "${info.eventosRegistrados}", modifier = Modifier.weight(1f))
            }
            Spacer(Modifier.height(20.dp))
            Seccion("Detalle técnico")
            Spacer(Modifier.height(10.dp))
            Column(Modifier.panel()) {
                val filas = listOf(
                    "Versión API" to info.version,
                    "Tiempo activo" to "${info.uptimeMin} min",
                    "Frecuencia de datos" to "cada ${info.intervaloSegundos} s",
                    "Refresco de la app" to "cada ${AppConfig.INTERVALO_REFRESCO_MS / 1000} s",
                    "Última actualización" to info.ultimaActualizacion,
                    "Servidor" to AppConfig.BASE_URL
                )
                filas.forEachIndexed { i, (k, v) ->
                    if (i > 0) HorizontalDivider(color = Pal.Border)
                    Row(Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(k, fontSize = 13.sp, color = Pal.Muted)
                        Text(v, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Pal.Text)
                    }
                }
            }
        }
    }
}
