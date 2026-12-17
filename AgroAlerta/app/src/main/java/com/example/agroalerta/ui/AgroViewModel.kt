package com.example.agroalerta.ui

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.agroalerta.data.*
import com.example.agroalerta.ui.theme.Dat.UserRole
import com.google.gson.Gson
import com.google.gson.JsonObject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import retrofit2.HttpException
import java.io.IOException

/** La autenticación y las cuentas siempre se validan en el backend conectado a MySQL.
 * CacheStore conserva únicamente la última instantánea para consulta temporal sin señal. */
data class Session(val email: String, val name: String, val role: UserRole, val token: String?)

class AgroViewModel(app: Application) : AndroidViewModel(app) {

    private val cache = CacheStore(app)
    private var token: String? = null
    private val api: ApiService = ApiClient.create { token }

    var session by mutableStateOf<Session?>(null); private set
    var snapshot by mutableStateOf<Snapshot?>(null); private set
    var online by mutableStateOf(true); private set
    var lastSync by mutableStateOf<Long?>(null); private set
    var cargando by mutableStateOf(false); private set
    var error by mutableStateOf<String?>(null)
    var usuarios by mutableStateOf<List<Usuario>>(emptyList()); private set
    var preferenciasAlerta by mutableStateOf<PreferenciasAlerta?>(null); private set
    var preferenciasCargando by mutableStateOf(false); private set
    var preferenciasError by mutableStateOf<String?>(null); private set
    var guardandoPreferencias by mutableStateOf(false); private set
    var sensorEnActualizacion by mutableStateOf<String?>(null); private set
    var errorEstadoSensor by mutableStateOf<String?>(null); private set
    var actuadorEnActualizacion by mutableStateOf<String?>(null); private set
    var errorActuador by mutableStateOf<String?>(null); private set

    private var polling: Job? = null

    // Ids de alertas activas ya vistas; null = aún no se ha cargado el primer snapshot.
    private var alertasConocidas: Set<String>? = null

    private fun detectarAlertasNuevas(snap: Snapshot) {
        val activas = snap.alertas.filter { it.activa }
        val previas = alertasConocidas
        if (previas != null) {
            activas.filter { it.id !in previas }.forEach { Notificador.alerta(getApplication(), it) }
        }
        alertasConocidas = activas.map { it.id }.toSet()
    }

    // ------------------------------------------------------------------ sesión

    fun login(email: String, password: String) {
        viewModelScope.launch {
            cargando = true
            error = null
            try {
                val r = api.login(LoginRequest(email.trim(), password))
                iniciar(Session(r.email, r.name, UserRole.fromDatabase(r.role), r.token))
            } catch (e: CancellationException) {
                throw e
            } catch (e: HttpException) {
                error = mensajeHttp(e, "Correo o contraseña incorrectos")
            } catch (e: IOException) {
                error = "No se pudo contactar con el servidor. Comprueba que Spring Boot esté iniciado y que la URL del backend sea correcta."
            } catch (e: Exception) {
                error = "Respuesta inesperada del servidor"
            }
            cargando = false
        }
    }

    fun registrar(name: String, email: String, password: String, onDone: (String?) -> Unit) {
        viewModelScope.launch {
            cargando = true
            try {
                api.register(RegisterRequest(name, email, password))
                onDone(null)
            } catch (e: CancellationException) {
                throw e
            } catch (e: HttpException) {
                onDone(mensajeHttp(e, "No se pudo crear la cuenta"))
            } catch (e: IOException) {
                onDone("No se pudo contactar con el servidor. La cuenta no fue creada; revisa la conexión con el backend.")
            } catch (e: Exception) {
                onDone("Respuesta inesperada del servidor")
            }
            cargando = false
        }
    }

    private suspend fun iniciar(s: Session) {
        token = s.token
        session = s
        usuarios = emptyList()
        val cached = withContext(Dispatchers.IO) { cache.load(s.email) }
        snapshot = cached?.first
        lastSync = cached?.second
        online = s.token != null
        if (s.token != null) refrescar()
        iniciarPolling()
    }

    fun cerrarSesion(mensaje: String? = null) {
        polling?.cancel()
        polling = null
        token = null
        session = null
        snapshot = null
        alertasConocidas = null
        usuarios = emptyList()
        preferenciasAlerta = null
        preferenciasError = null
        sensorEnActualizacion = null
        errorEstadoSensor = null
        actuadorEnActualizacion = null
        errorActuador = null
        error = mensaje
    }

    // ------------------------------------------------------------------ datos en vivo

    private fun iniciarPolling() {
        polling?.cancel()
        if (session?.token == null) return
        polling = viewModelScope.launch {
            while (isActive) {
                delay(AppConfig.INTERVALO_REFRESCO_MS)
                refrescar()
            }
        }
    }

    private suspend fun refrescar() {
        val s = session ?: return
        if (s.token == null) return
        try {
            val snap = api.snapshot()
            snapshot = snap
            detectarAlertasNuevas(snap)
            online = true
            lastSync = System.currentTimeMillis()
            withContext(Dispatchers.IO) { cache.save(s.email, snap) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: HttpException) {
            if (e.code() == 401 || e.code() == 403) cerrarSesion("Tu sesión expiró o fue desactivada. Vuelve a ingresar.")
            else online = false
        } catch (e: Exception) {
            online = false
        }
    }

    // ------------------------------------------------------------------ acciones

    /** Supervisor: registra una atención sobre una alerta activa. onDone(null) = éxito. */
    fun registrarAtencion(id: String, tipo: String, estado: String, nota: String, onDone: (String?) -> Unit) {
        viewModelScope.launch {
            try {
                api.atender(id, AtencionRequest(tipo, estado, nota))
                refrescar()
                onDone(null)
            } catch (e: CancellationException) {
                throw e
            } catch (e: HttpException) {
                onDone(mensajeHttp(e, "No se pudo guardar la atención"))
            } catch (e: IOException) {
                onDone("Sin conexión. La atención no se guardó; inténtalo cuando vuelva la señal.")
            } catch (e: Exception) {
                onDone("Respuesta inesperada del servidor")
            }
        }
    }


    /** Técnico: actualiza el estado de mantenimiento de un sensor en el backend. */
    fun actualizarEstadoSensor(cuartelId: String, sensorNombre: String, estado: String) {
        val key = "$cuartelId::$sensorNombre"
        viewModelScope.launch {
            sensorEnActualizacion = key
            errorEstadoSensor = null
            try {
                val response = api.actualizarEstadoSensor(
                    cuartelId,
                    sensorNombre,
                    SensorEstadoRequest(estado)
                )
                if (!response.isSuccessful) throw HttpException(response)
                refrescar()
            } catch (e: CancellationException) {
                throw e
            } catch (e: HttpException) {
                errorEstadoSensor = mensajeHttp(
                    e,
                    "El backend no pudo actualizar el estado del sensor. Verifica que exista la ruta PATCH de sensores."
                )
            } catch (e: IOException) {
                errorEstadoSensor = "Sin conexión: el estado del sensor no se guardó."
            } catch (e: Exception) {
                errorEstadoSensor = "No se pudo actualizar el estado del sensor."
            } finally {
                sensorEnActualizacion = null
            }
        }
    }

    /** Supervisor: activa/desactiva un actuador (queda en modo manual) o lo devuelve a modo automático. */
    fun accionarActuador(cuartelId: String, nombre: String, activo: Boolean?, automatico: Boolean = false) {
        val key = "$cuartelId::$nombre"
        viewModelScope.launch {
            actuadorEnActualizacion = key
            errorActuador = null
            try {
                val response = api.actualizarActuador(
                    cuartelId,
                    nombre,
                    ActuadorEstadoRequest(activo = activo, automatico = if (automatico) true else null)
                )
                if (!response.isSuccessful) throw HttpException(response)
                refrescar()
            } catch (e: CancellationException) {
                throw e
            } catch (e: HttpException) {
                errorActuador = mensajeHttp(e, "El servidor no pudo cambiar el estado del actuador.")
            } catch (e: IOException) {
                errorActuador = "Sin conexión: el actuador no cambió."
            } catch (e: Exception) {
                errorActuador = "No se pudo cambiar el estado del actuador."
            } finally {
                actuadorEnActualizacion = null
            }
        }
    }

    /** Pide al backend un aviso de prueba (SMS o llamada) y muestra además una notificación local. */
    fun enviarAvisoPrueba(onDone: (String) -> Unit) {
        viewModelScope.launch {
            try {
                val msg = api.avisoPrueba().mensaje.ifBlank { "Aviso de prueba enviado." }
                Notificador.prueba(getApplication(), msg)
                onDone(msg)
            } catch (e: CancellationException) {
                throw e
            } catch (e: HttpException) {
                onDone(mensajeHttp(e, "No se pudo enviar el aviso de prueba."))
            } catch (e: IOException) {
                onDone("Sin conexión con el servidor.")
            } catch (e: Exception) {
                onDone("No se pudo enviar el aviso de prueba.")
            }
        }
    }

    /** Carga las preferencias del usuario autenticado desde el backend. */
    fun cargarPreferenciasAlerta() {
        viewModelScope.launch {
            preferenciasCargando = true
            preferenciasError = null
            try {
                preferenciasAlerta = api.preferenciasAlerta()
            } catch (e: CancellationException) {
                throw e
            } catch (e: HttpException) {
                preferenciasError = mensajeHttp(
                    e,
                    "El backend aún no implementa GET /api/notificaciones/preferencias."
                )
            } catch (e: IOException) {
                preferenciasError = "No se pudo consultar la configuración de avisos."
            } catch (e: Exception) {
                preferenciasError = "No se pudo cargar la configuración de avisos."
            } finally {
                preferenciasCargando = false
            }
        }
    }

    /** Guarda el teléfono y los canales de aviso del usuario autenticado. */
    fun guardarPreferenciasAlerta(preferencias: PreferenciasAlerta, onDone: (String?) -> Unit) {
        viewModelScope.launch {
            guardandoPreferencias = true
            preferenciasError = null
            try {
                preferenciasAlerta = api.guardarPreferenciasAlerta(preferencias)
                onDone(null)
            } catch (e: CancellationException) {
                throw e
            } catch (e: HttpException) {
                val msg = mensajeHttp(
                    e,
                    "El backend aún no implementa PUT /api/notificaciones/preferencias."
                )
                preferenciasError = msg
                onDone(msg)
            } catch (e: IOException) {
                val msg = "Sin conexión: las preferencias no se guardaron en el servidor."
                preferenciasError = msg
                onDone(msg)
            } catch (e: Exception) {
                val msg = "No se pudieron guardar las preferencias de avisos."
                preferenciasError = msg
                onDone(msg)
            } finally {
                guardandoPreferencias = false
            }
        }
    }

    /** Administrador. */
    fun cargarUsuarios() {
        viewModelScope.launch {
            try {
                usuarios = api.usuarios()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // Se mantiene la lista previa; el banner de conexión ya informa del estado.
            }
        }
    }

    fun actualizarUsuario(id: Long, role: String?, activo: Boolean?, onDone: (String?) -> Unit) {
        viewModelScope.launch {
            try {
                val u = api.actualizarUsuario(id, UsuarioUpdate(role, activo))
                usuarios = usuarios.map { if (it.id == u.id) u else it }
                onDone(null)
            } catch (e: CancellationException) {
                throw e
            } catch (e: HttpException) {
                onDone(mensajeHttp(e, "No se pudo actualizar el usuario"))
            } catch (e: Exception) {
                onDone("Sin conexión con el servidor")
            }
        }
    }

    private fun mensajeHttp(e: HttpException, porDefecto: String): String = try {
        val body = e.response()?.errorBody()?.string()
        Gson().fromJson(body, JsonObject::class.java)?.get("message")?.asString ?: porDefecto
    } catch (_: Exception) {
        porDefecto
    }
}