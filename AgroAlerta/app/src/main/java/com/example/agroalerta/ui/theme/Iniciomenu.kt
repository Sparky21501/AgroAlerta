package com.example.agroalerta.ui.theme

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.agroalerta.ui.AgroViewModel
import com.example.agroalerta.ui.theme.Dat.UserRole

private data class Pestana(val id: String, val etiqueta: String, val icono: ImageVector)

/**
 * Cada perfil recibe SOLO las pestañas que le corresponden. Además el servidor filtra los datos
 * por rol, así que aunque se manipulara la app no llegaría información de otro perfil.
 *
 *  SUPERVISOR  → Predio · Cuarteles · Alertas (registra atención) · Historial
 *  MAINTENANCE → Equipos (sensores/actuadores) · Fallas · Historial de equipos
 *  ADMIN       → Resumen · Usuarios · Sistema · Auditoría
 *  MANAGEMENT  → Resumen ejecutivo · Alertas (lectura) · Historial
 *  ASTI        → Sistema · Equipos · Alertas (lectura) · Historial
 */
private fun pestanasPara(rol: UserRole): List<Pestana> = when (rol) {
    UserRole.SUPERVISOR -> listOf(
        Pestana("inicio", "Predio", Icons.Outlined.Dashboard),
        Pestana("cuarteles", "Cuarteles", Icons.Outlined.GridView),
        Pestana("alertas", "Alertas", Icons.Outlined.NotificationsNone),
        Pestana("historial", "Historial", Icons.Outlined.History)
    )
    UserRole.MAINTENANCE -> listOf(
        Pestana("equipos", "Equipos", Icons.Outlined.Router),
        Pestana("fallas", "Fallas", Icons.Outlined.Build),
        Pestana("historial", "Historial", Icons.Outlined.History)
    )
    UserRole.ADMIN -> listOf(
        Pestana("resumen", "Resumen", Icons.Outlined.Dashboard),
        Pestana("usuarios", "Usuarios", Icons.Outlined.Group),
        Pestana("sistema", "Sistema", Icons.Outlined.Memory),
        Pestana("auditoria", "Auditoría", Icons.Outlined.History)
    )
    UserRole.MANAGEMENT -> listOf(
        Pestana("resumen", "Resumen", Icons.Outlined.Business),
        Pestana("alertas", "Alertas", Icons.Outlined.NotificationsNone),
        Pestana("historial", "Historial", Icons.Outlined.History)
    )
    UserRole.ASTI -> listOf(
        Pestana("sistema", "Sistema", Icons.Outlined.Memory),
        Pestana("equipos", "Equipos", Icons.Outlined.Router),
        Pestana("alertas", "Alertas", Icons.Outlined.NotificationsNone),
        Pestana("historial", "Historial", Icons.Outlined.History)
    )
}

@Composable
fun InicioMenuScreen(vm: AgroViewModel, onLogout: () -> Unit) {
    val s = vm.session ?: return
    val rol = s.role
    val pestanas = remember(rol) { pestanasPara(rol) }
    var tabId by rememberSaveable(rol) { mutableStateOf(pestanas.first().id) }
    var mostrarCuenta by remember { mutableStateOf(false) }
    val snap = vm.snapshot
    val activas = snap?.alertas?.count { it.activa } ?: 0
    val banner: @Composable () -> Unit = { BannerConexion(vm.online, vm.lastSync, s.token == null) }
    val abrirCuenta = { mostrarCuenta = true }

    LaunchedEffect(mostrarCuenta) {
        if (mostrarCuenta) vm.cargarPreferenciasAlerta()
    }

    Scaffold(
        containerColor = Pal.Bg,
        bottomBar = {
            NavigationBar(containerColor = Color.White, contentColor = Pal.Green, tonalElevation = 8.dp) {
                pestanas.forEach { t ->
                    NavigationBarItem(
                        selected = t.id == tabId && !mostrarCuenta,
                        onClick = { tabId = t.id; mostrarCuenta = false },
                        icon = {
                            if ((t.id == "alertas" || t.id == "fallas") && activas > 0) {
                                BadgedBox(badge = { Badge { Text("$activas") } }) { Icon(t.icono, t.etiqueta) }
                            } else Icon(t.icono, t.etiqueta)
                        },
                        label = { Text(t.etiqueta, fontSize = 10.sp) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Pal.Green, selectedTextColor = Pal.Green,
                            indicatorColor = Pal.GreenSoft,
                            unselectedIconColor = Pal.Muted, unselectedTextColor = Pal.Muted
                        )
                    )
                }
                // Acceso permanente para que TODOS los roles configuren sus avisos personales.
                NavigationBarItem(
                    selected = mostrarCuenta,
                    onClick = { mostrarCuenta = true },
                    icon = { Icon(Icons.Outlined.AccountCircle, contentDescription = "Mi cuenta") },
                    label = { Text("Cuenta", fontSize = 10.sp) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = Pal.Green, selectedTextColor = Pal.Green,
                        indicatorColor = Pal.GreenSoft,
                        unselectedIconColor = Pal.Muted, unselectedTextColor = Pal.Muted
                    )
                )
            }
        }
    ) { pad ->
        val m = Modifier.padding(pad)
        if (mostrarCuenta) {
            MiCuentaScreen(
                userName = s.name,
                userRole = rol,
                preferencias = vm.preferenciasAlerta,
                preferenciasCargando = vm.preferenciasCargando,
                preferenciasError = vm.preferenciasError,
                guardandoPreferencias = vm.guardandoPreferencias,
                onGuardarPreferencias = { preferencias, done -> vm.guardarPreferenciasAlerta(preferencias, done) },
                onEnviarPrueba = { done -> vm.enviarAvisoPrueba(done) },
                onVolver = { mostrarCuenta = false },
                onLogout = onLogout,
                modifier = m
            )
            return@Scaffold
        }
        when (tabId) {
            "inicio" -> ResumenScreen(
                snap, "Predio", "Predio Buin · Panel del supervisor", mostrarPromedios = true, banner = banner,
                onOpenAccount = abrirCuenta, onVerAlertas = { tabId = "alertas" }, modifier = m
            )
            "resumen" -> ResumenScreen(
                snap,
                if (rol == UserRole.MANAGEMENT) "Resumen ejecutivo" else "Resumen del predio",
                if (rol == UserRole.MANAGEMENT) "Agrícola FRUTIS · Estado general" else "Panel de administración",
                mostrarPromedios = true, banner = banner, onOpenAccount = abrirCuenta,
                onVerAlertas = if (rol == UserRole.MANAGEMENT) ({ tabId = "alertas" }) else null,
                mostrarDetalleGerencial = rol == UserRole.MANAGEMENT,
                modifier = m
            )
            "cuarteles" -> CuartelesScreen(
                cuarteles = snap?.cuarteles.orEmpty(), alertas = snap?.alertas.orEmpty(), banner = banner,
                canControl = rol == UserRole.SUPERVISOR,
                actuadorEnActualizacion = vm.actuadorEnActualizacion,
                errorActuador = vm.errorActuador,
                onAccionar = { cid, nombre, activo, auto -> vm.accionarActuador(cid, nombre, activo, auto) },
                onOpenAccount = abrirCuenta, modifier = m
            )
            "alertas" -> AlertasScreen(
                alertas = snap?.alertas.orEmpty(), titulo = "Alertas",
                canAttend = rol == UserRole.SUPERVISOR, banner = banner,
                onRegistrar = { id, tipo, estado, nota, done -> vm.registrarAtencion(id, tipo, estado, nota, done) },
                onOpenAccount = abrirCuenta, modifier = m
            )
            "fallas" -> AlertasScreen(
                alertas = snap?.alertas.orEmpty(), titulo = "Fallas de equipos", canAttend = false, banner = banner,
                onRegistrar = { _, _, _, _, done -> done(null) }, onOpenAccount = abrirCuenta, modifier = m
            )
            "equipos" -> EquiposScreen(
                cuarteles = snap?.cuarteles.orEmpty(),
                banner = banner,
                canEditSensors = rol == UserRole.MAINTENANCE,
                sensorEnActualizacion = vm.sensorEnActualizacion,
                errorEstadoSensor = vm.errorEstadoSensor,
                onCambiarEstado = vm::actualizarEstadoSensor,
                onOpenAccount = abrirCuenta,
                modifier = m
            )
            "usuarios" -> UsuariosScreen(
                vm.usuarios, s.email, banner, vm::cargarUsuarios,
                { id, role, activo, done -> vm.actualizarUsuario(id, role, activo, done) }, abrirCuenta, m
            )
            "sistema" -> SistemaScreen(snap?.sistema, vm.online, vm.lastSync, s.token == null, banner, abrirCuenta, m)
            "auditoria" -> HistorialScreen(
                snap?.eventos.orEmpty(), "Auditoría", "Todos los eventos del sistema", banner, abrirCuenta, m
            )
            else -> HistorialScreen(
                snap?.eventos.orEmpty(), "Historial",
                if (rol == UserRole.MAINTENANCE) "Eventos de equipos" else "Eventos y acciones registradas",
                banner, abrirCuenta, m
            )
        }
    }
}
