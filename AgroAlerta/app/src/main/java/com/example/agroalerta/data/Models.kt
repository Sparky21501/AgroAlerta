package com.example.agroalerta.data

// Todos los campos tienen valor por defecto para que Gson nunca deje un null en una lista.

data class LoginRequest(val email: String, val password: String)
data class RegisterRequest(val name: String, val email: String, val password: String)
data class LoginResponse(
    val token: String = "", val email: String = "", val name: String = "", val role: String = "SUPERVISOR"
)

data class Lectura(
    val clave: String = "", val etiqueta: String = "", val valor: Double = 0.0,
    val unidad: String = "", val tendencia: Double = 0.0, val enAlerta: Boolean = false
)

data class Actuador(
    val nombre: String = "", val estado: String = "",
    val encendido: Boolean = false, val manual: Boolean = false
)

data class Sensor(
    val nombre: String = "", val conectado: Boolean = true, val bateria: Int = 0,
    val senal: Int = 0, val ultimaLectura: String = "",
    // Estado de mantenimiento persistido por el backend.
    val estadoMantenimiento: String = "FUNCIONANDO"
)

data class Cuartel(
    val id: String = "", val estacion: String = "", val severidad: String = "NORMAL",
    val ultimaLectura: String = "", val lecturas: List<Lectura> = emptyList(),
    val actuadores: List<Actuador> = emptyList(), val sensores: List<Sensor> = emptyList(),
    val serie: List<Double> = emptyList()
)

data class Alerta(
    val id: String = "", val tipo: String = "", val severidad: String = "ALTA",
    val cuartel: String = "", val estacion: String = "", val titulo: String = "",
    val valor: String = "", val umbral: String = "", val detectada: String = "",
    val estado: String = "", val activa: Boolean = true
)

data class Evento(
    val hora: String = "", val titulo: String = "", val detalle: String = "",
    val categoria: String = "", val severidad: String = "NORMAL"
)

data class Resumen(
    val cuartelesTotal: Int = 0, val cuartelesConAlertas: Int = 0, val alertasCriticas: Int = 0,
    val alertasAltas: Int = 0, val sensoresConectados: Int = 0, val sensoresTotal: Int = 0,
    val temperaturaPromedio: Double = 0.0, val humedadSueloPromedio: Double = 0.0,
    val nivelEstanquePromedio: Double = 0.0, val ultimaActualizacion: String = ""
)

data class SistemaInfo(
    val version: String = "", val uptimeMin: Long = 0, val usuarios: Int = 0, val usuariosActivos: Int = 0,
    val sensoresTotal: Int = 0, val sensoresConectados: Int = 0, val alertasActivas: Int = 0,
    val eventosRegistrados: Int = 0, val ultimaActualizacion: String = "", val intervaloSegundos: Int = 5
)

data class Snapshot(
    val generado: String = "", val cuarteles: List<Cuartel> = emptyList(),
    val alertas: List<Alerta> = emptyList(), val eventos: List<Evento> = emptyList(),
    val resumen: Resumen? = null, val sistema: SistemaInfo? = null
)

data class AtencionRequest(val tipo: String, val estado: String, val nota: String)

data class SensorEstadoRequest(val estadoMantenimiento: String)

/** activo = fija el actuador a mano; automatico = true lo devuelve al control automático. */
data class ActuadorEstadoRequest(val activo: Boolean? = null, val automatico: Boolean? = null)

data class PruebaAvisoResponse(val mensaje: String = "")

/** Preferencias personales para recibir avisos externos en un teléfono. */
data class PreferenciasAlerta(
    val telefono: String = "",
    val canal: String = "SMS", // SMS, LLAMADA o AMBOS
    val helada: Boolean = true,
    val fuga: Boolean = true,
    val agua: Boolean = true,
    val sensores: Boolean = true,
    val sistema: Boolean = true
)

data class Usuario(
    val id: Long = 0, val email: String = "", val name: String = "",
    val role: String = "SUPERVISOR", val activo: Boolean = true
)
data class UsuarioUpdate(val role: String? = null, val activo: Boolean? = null)
