package com.example.agroalerta.ui.theme

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.agroalerta.data.PreferenciasAlerta
import com.example.agroalerta.ui.theme.Dat.UserRole

private val McGreen = Color(0xFF1B4D3E)
private val McGreenSoft = Color(0xFFE4ECE6)
private val McBg = Color(0xFFF4F6F1)
private val McText = Color(0xFF1F2A24)
private val McMuted = Color(0xFF6B766F)
private val McBorder = Color(0xFFDDE3DD)
private val McRed = Color(0xFFB3261E)

private data class Aviso(
    val clave: String,
    val icono: ImageVector,
    val titulo: String,
    val detalle: String
)

private val avisos = listOf(
    Aviso("helada", Icons.Outlined.AcUnit, "Riesgo de helada", "Avisos críticos de temperatura"),
    Aviso("fuga", Icons.Outlined.Waves, "Fuga u obstrucción", "Desviaciones críticas de caudal"),
    Aviso("agua", Icons.Outlined.Inventory2, "Nivel de agua", "Nivel crítico de estanque"),
    Aviso("sensores", Icons.Outlined.Sensors, "Sensores y mantenimiento", "Sensores desconectados o que requieren revisión"),
    Aviso("sistema", Icons.Outlined.Sync, "Sistema", "Problemas de conexión y estado del servicio")
)

@Composable
fun MiCuentaScreen(
    userName: String,
    userRole: UserRole,
    preferencias: PreferenciasAlerta?,
    preferenciasCargando: Boolean,
    preferenciasError: String?,
    guardandoPreferencias: Boolean,
    onGuardarPreferencias: (PreferenciasAlerta, (String?) -> Unit) -> Unit,
    onEnviarPrueba: ((String) -> Unit) -> Unit,
    onVolver: () -> Unit,
    onLogout: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onVolver)

    val nombreVisible = userName.trim().ifBlank { "Usuario" }
    val iniciales = nombreVisible.split(Regex("\\s+")).filter { it.isNotBlank() }
        .take(2).mapNotNull { it.firstOrNull()?.uppercaseChar() }.joinToString("").ifBlank { "U" }
    var telefono by rememberSaveable { mutableStateOf("") }
    var canal by rememberSaveable { mutableStateOf("SMS") }
    val notificaciones = remember {
        mutableStateMapOf(
            "helada" to true, "fuga" to true, "agua" to true,
            "sensores" to true, "sistema" to true
        )
    }
    var errorFormulario by remember { mutableStateOf<String?>(null) }
    var mensajeGuardado by remember { mutableStateOf<String?>(null) }
    var probandoAviso by remember { mutableStateOf(false) }
    var mensajePrueba by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(preferencias) {
        if (preferencias != null) {
            telefono = preferencias.telefono
            canal = preferencias.canal.uppercase()
            notificaciones["helada"] = preferencias.helada
            notificaciones["fuga"] = preferencias.fuga
            notificaciones["agua"] = preferencias.agua
            notificaciones["sensores"] = preferencias.sensores
            notificaciones["sistema"] = preferencias.sistema
        }
    }

    val activas = avisos.count { notificaciones[it.clave] ?: true }
    val resumen = when (activas) {
        avisos.size -> "Todas activadas"
        0 -> "Todas desactivadas"
        else -> "$activas de ${avisos.size} activadas"
    }
    val canalVisible = when (canal) {
        "LLAMADA" -> "Llamada telefónica"
        "AMBOS" -> "SMS y llamada"
        else -> "Mensaje SMS"
    }

    Column(modifier.fillMaxSize().background(McBg)) {
        Row(
            Modifier.padding(start = 4.dp, end = 16.dp, top = 12.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onVolver) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Volver", tint = McText)
            }
            Column(Modifier.weight(1f)) {
                Text("Mi cuenta", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = McText)
                Text("Perfil y canales de aviso", fontSize = 12.sp, color = McMuted)
            }
            Box(
                Modifier.size(44.dp).clip(CircleShape).background(McGreenSoft),
                contentAlignment = Alignment.Center
            ) {
                Text(iniciales, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = McGreen)
            }
        }

        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp)) {
            // Perfil
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(McGreenSoft)
                    .border(1.dp, McBorder, RoundedCornerShape(16.dp)).padding(16.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.size(56.dp).clip(CircleShape).background(McBg)
                            .border(2.dp, McGreen, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(iniciales, fontSize = 18.sp, fontWeight = FontWeight.Medium, color = McGreen)
                    }
                    Spacer(Modifier.width(14.dp))
                    Column {
                        Text(nombreVisible, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = McText)
                        Text(userRole.displayName, fontSize = 13.sp, color = McMuted)
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    "Agrícola FRUTIS · Predio Buin",
                    fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = McGreen
                )
            }

            // Alcance y permisos
            Spacer(Modifier.height(20.dp))
            Text("Alcance y permisos", fontSize = 18.sp, color = McText)
            Spacer(Modifier.height(10.dp))
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color.White)
                    .border(1.dp, McBorder, RoundedCornerShape(14.dp)).padding(16.dp)
            ) {
                val (permiso, limite) = when (userRole) {
                    UserRole.SUPERVISOR ->
                        "Consultar lecturas por cuartel, alertas e historial, y registrar atenciones sobre las alertas del predio Buin." to
                            "Sin acceso al diagnóstico de equipos ni a la administración de usuarios."
                    UserRole.MAINTENANCE ->
                        "Consultar sensores y actuadores, y actualizar cada sensor entre Funcionando y Necesita mantenimiento." to
                            "Sin lecturas agronómicas ni administración de usuarios."
                    UserRole.ADMIN ->
                        "Administrar usuarios y perfiles, revisar el estado del sistema y la auditoría de eventos." to
                            "Sin accionamiento remoto de equipos."
                    UserRole.MANAGEMENT ->
                        "Ver el resumen ejecutivo del predio, los indicadores, las alertas y su historial." to
                            "Solo lectura: sin registro de atenciones ni edición de equipos."
                    UserRole.ASTI ->
                        "Soporte técnico: estado del sistema, equipos, alertas (lectura) e historial completo." to
                            "Puede consultar equipos, pero la edición de su estado corresponde al perfil de mantenimiento."
                }
                Text(permiso, fontSize = 14.sp, lineHeight = 20.sp, color = McText)
                Spacer(Modifier.height(10.dp))
                Text(limite, fontSize = 12.sp, lineHeight = 17.sp, color = McMuted)
                Spacer(Modifier.height(8.dp))
                Text("Soporte y configuración: equipo ASTI.", fontSize = 12.sp, color = McMuted)
            }

            // Preferencias de SMS y llamadas
            Spacer(Modifier.height(20.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Avisos por mensaje o llamada", fontSize = 18.sp, color = McText, modifier = Modifier.weight(1f))
                Text(resumen, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = McGreen)
            }
            Spacer(Modifier.height(6.dp))
            Text(
                "Disponible para todos los perfiles: técnico, gerente, supervisor, administrador y soporte. Registra tu teléfono y elige si quieres recibir alertas por mensaje SMS, llamada telefónica o ambos canales.",
                fontSize = 12.sp, lineHeight = 17.sp, color = McMuted
            )
            Spacer(Modifier.height(12.dp))
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color.White)
                    .border(1.dp, McBorder, RoundedCornerShape(14.dp)).padding(14.dp)
            ) {
                Text("Número de teléfono", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = McText)
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = telefono,
                    onValueChange = { telefono = it; errorFormulario = null; mensajeGuardado = null },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    placeholder = { Text("Ej. +56912345678") },
                    leadingIcon = { Icon(Icons.Outlined.Phone, null, tint = McMuted) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = McGreen, unfocusedBorderColor = McBorder,
                        focusedContainerColor = Color.White, unfocusedContainerColor = Color.White,
                        cursorColor = McGreen
                    )
                )
                Spacer(Modifier.height(14.dp))
                Text("Canal de entrega", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = McText)
                Spacer(Modifier.height(6.dp))
                Selector(
                    valor = canalVisible,
                    opciones = listOf("Mensaje SMS", "Llamada telefónica", "SMS y llamada"),
                    onSelect = {
                        canal = when (it) {
                            "Llamada telefónica" -> "LLAMADA"
                            "SMS y llamada" -> "AMBOS"
                            else -> "SMS"
                        }
                        mensajeGuardado = null
                    }
                )
                Spacer(Modifier.height(16.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Tipos de alertas", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = McText, modifier = Modifier.weight(1f))
                    Text("$activas/${avisos.size}", fontSize = 12.sp, color = McMuted)
                }
                avisos.forEach { aviso ->
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(aviso.icono, null, tint = McMuted, modifier = Modifier.size(21.dp))
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(aviso.titulo, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = McText)
                            Text(aviso.detalle, fontSize = 11.sp, color = McMuted)
                        }
                        Switch(
                            checked = notificaciones[aviso.clave] ?: true,
                            onCheckedChange = {
                                notificaciones[aviso.clave] = it
                                mensajeGuardado = null
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = McGreen,
                                checkedBorderColor = McGreen,
                                uncheckedThumbColor = Color.White,
                                uncheckedTrackColor = McBorder,
                                uncheckedBorderColor = McBorder
                            )
                        )
                    }
                }

                if (preferenciasCargando) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = McGreen)
                        Spacer(Modifier.width(8.dp))
                        Text("Consultando preferencias guardadas…", fontSize = 12.sp, color = McMuted)
                    }
                }
                if (preferenciasError != null) {
                    Spacer(Modifier.height(6.dp))
                    Text(preferenciasError, fontSize = 12.sp, lineHeight = 17.sp, color = McRed)
                }
                if (errorFormulario != null) {
                    Spacer(Modifier.height(6.dp))
                    Text(errorFormulario!!, fontSize = 12.sp, color = McRed)
                }
                if (mensajeGuardado != null) {
                    Spacer(Modifier.height(6.dp))
                    Text(mensajeGuardado!!, fontSize = 12.sp, color = McGreen)
                }

                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = {
                        val digitos = telefono.filter { it.isDigit() }
                        if (digitos.length !in 8..15) {
                            errorFormulario = "Ingresa un teléfono válido con código de país. Ejemplo: +56912345678."
                            mensajeGuardado = null
                        } else {
                            errorFormulario = null
                            mensajeGuardado = null
                            val request = PreferenciasAlerta(
                                telefono = telefono.trim(),
                                canal = canal,
                                helada = notificaciones["helada"] ?: true,
                                fuga = notificaciones["fuga"] ?: true,
                                agua = notificaciones["agua"] ?: true,
                                sensores = notificaciones["sensores"] ?: true,
                                sistema = notificaciones["sistema"] ?: true
                            )
                            onGuardarPreferencias(request) { error ->
                                if (error == null) mensajeGuardado = "Preferencias guardadas correctamente."
                                else errorFormulario = error
                            }
                        }
                    },
                    enabled = !guardandoPreferencias,
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = McGreen)
                ) {
                    if (guardandoPreferencias) {
                        CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.White)
                        Spacer(Modifier.width(8.dp))
                        Text("Guardando…")
                    } else {
                        Icon(Icons.Outlined.Save, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Guardar preferencias", fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            OutlinedButton(
                onClick = {
                    probandoAviso = true
                    mensajePrueba = null
                    onEnviarPrueba { msg -> probandoAviso = false; mensajePrueba = msg }
                },
                enabled = !probandoAviso && !guardandoPreferencias,
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = CircleShape,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = McGreen)
            ) {
                Icon(Icons.Outlined.NotificationsActive, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(if (probandoAviso) "Enviando…" else "Enviar aviso de prueba", fontWeight = FontWeight.SemiBold)
            }
            if (mensajePrueba != null) {
                Spacer(Modifier.height(6.dp))
                Text(mensajePrueba!!, fontSize = 12.sp, lineHeight = 17.sp, color = McMuted)
            }
            Text(
                "Guarda tus preferencias antes de enviar la prueba; se usa el teléfono guardado en el servidor.",
                fontSize = 11.sp, lineHeight = 16.sp, color = McMuted,
                modifier = Modifier.padding(top = 4.dp)
            )

            Spacer(Modifier.height(10.dp))
            Text(
                "Las preferencias se guardan por separado para cada cuenta. El backend envía el aviso cuando se genera una alerta. Con un proveedor de telefonía configurado (Twilio) el mensaje o la llamada es real; sin él, el envío queda simulado y registrado en el historial del sistema.",
                fontSize = 11.sp, lineHeight = 16.sp, color = McMuted
            )

            Spacer(Modifier.height(16.dp))
            TextButton(onClick = onLogout, modifier = Modifier.fillMaxWidth()) {
                Text("Cerrar sesión", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = McRed)
            }
        }
    }
}
