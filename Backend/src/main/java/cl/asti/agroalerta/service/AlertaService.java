package cl.asti.agroalerta.service;

import cl.asti.agroalerta.config.SimulacionLock;
import cl.asti.agroalerta.dto.Dto;
import cl.asti.agroalerta.model.AlertaState;
import cl.asti.agroalerta.model.CuartelState;
import cl.asti.agroalerta.model.SensorState;
import cl.asti.agroalerta.repository.AlertaRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

import static cl.asti.agroalerta.util.Formato.*;

/** Evaluación de umbrales (abre / cierra alertas en MySQL) y atención de alertas por parte del personal. */
@Service
public class AlertaService {

    private static final Set<String> ESTADOS = Set.of("En revisión", "Atendida en terreno", "Requiere seguimiento");
    private static final Set<String> TIPOS = Set.of("Revisión en terreno", "Verificación remota", "Seguimiento");

    private final AlertaRepository repo;
    private final EventoService eventos;
    private final NotificacionService notificaciones;
    private final SimulacionLock lock;

    public AlertaService(AlertaRepository repo, EventoService eventos, NotificacionService notificaciones,
                         SimulacionLock lock) {
        this.repo = repo;
        this.eventos = eventos;
        this.notificaciones = notificaciones;
        this.lock = lock;
    }

    // ---------------------------------------------------------------- evaluación de umbrales

    /** Llamado por el simulador en cada tick. */
    public void evaluar(CuartelState c, List<SensorState> sensores) {
        synchronized (lock.mutex) {
            condicion(c, "HELADA", "", c.temp < 2.0, c.temp < 2.3, "CRITICA", "HEL",
                    "Riesgo de helada", f1(c.temp) + " °C", "< 2 °C");
            condicion(c, "AGUA", "", c.nivel < 15, c.nivel < 17, "CRITICA", "AGU",
                    "Nivel crítico de agua", f0(c.nivel) + " %", "< 15 %");
            condicion(c, "FUGA", "", c.valvula && c.caudal < 10, c.valvula && c.caudal < 10.5, "ALTA", "FUG",
                    "Posible fuga u obstrucción", f1(c.caudal) + " m³/h", "Esperado 10–14 m³/h");
            for (SensorState s : sensores) {
                condicion(c, "SENSOR", s.nombre, !s.conectado, !s.conectado, "ALTA", "SEN",
                        "Sensor sin señal: " + s.nombre, "Sin datos", "Conexión requerida");
            }
        }
    }

    private void condicion(CuartelState c, String tipo, String extra, boolean disparar, boolean mantener,
                           String sev, String prefijo, String titulo, String valor, String umbral) {
        String clave = tipo + "|" + c.id + "|" + extra;
        AlertaState a = repo.findFirstByClaveAndActivaTrue(clave).orElse(null);
        if (a != null) {
            if (mantener) {
                if (!valor.equals(a.valor)) {
                    a.valor = valor;
                    repo.save(a);
                }
            } else {
                a.activa = false;
                a.valor = valor;
                a.resueltaEn = Instant.now();
                if (a.estado.startsWith("Sin atención")) a.estado = "Resuelta · valores normales";
                else a.estado = a.estado + " · resuelta";
                repo.save(a);
                eventos.registrar("ALERTA", tipo, "Alerta resuelta: " + titulo,
                        "Cuartel " + c.id + " · " + c.estacion + " · " + valor, "NORMAL");
            }
        } else if (disparar) {
            a = new AlertaState();
            int n = (int) repo.countByClave(clave) + 1;
            a.id = prefijo + "-" + FECHA.format(Instant.now()) + "-" + c.id + (n > 1 ? "-" + n : "")
                    + (extra.isEmpty() ? "" : "-" + Integer.toHexString(extra.hashCode() & 0xfff).toUpperCase());
            a.clave = clave;
            a.tipo = tipo; a.severidad = sev; a.cuartel = c.id; a.estacion = c.estacion;
            a.titulo = titulo; a.valor = valor; a.umbral = umbral; a.detectada = Instant.now();
            a.estado = "Sin atención";
            repo.save(a);
            eventos.registrar("ALERTA", tipo, "Alerta detectada: " + titulo,
                    "Cuartel " + c.id + " · " + c.estacion + " · " + valor, sev);
            // Avisa por SMS o llamada a quienes lo pidieron (en segundo plano, no frena el simulador).
            notificaciones.notificarAlerta(a);
        }
    }

    // ---------------------------------------------------------------- atención

    public Dto.Alerta atender(String id, String usuario, Dto.AtencionRequest req) {
        if (req == null || req.nota() == null || req.nota().isBlank())
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La nota de la revisión es obligatoria");
        if (!ESTADOS.contains(req.estado()) || !TIPOS.contains(req.tipo()))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Tipo o estado no válido");
        synchronized (lock.mutex) {
            AlertaState a = repo.findByIdAndActivaTrue(id)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.CONFLICT, "La alerta ya no está activa"));
            a.estado = req.estado() + " · " + usuario;
            repo.save(a);
            eventos.registrar("ATENCION", a.tipo, req.tipo() + " · " + a.id,
                    usuario + ": " + req.nota().trim() + " (" + req.estado() + ")", "NORMAL");
            return toDto(a);
        }
    }

    // ---------------------------------------------------------------- consultas por perfil

    /** Alertas activas visibles para el perfil, críticas primero y luego por fecha descendente. */
    public List<AlertaState> activasParaRol(String rol) {
        List<AlertaState> lista = new ArrayList<>(repo.findByActivaTrue());
        lista.sort(Comparator.comparing((AlertaState a) -> a.severidad.equals("CRITICA") ? 0 : 1)
                .thenComparing(a -> a.detectada, Comparator.reverseOrder()));
        if (rol.equals("MAINTENANCE")) lista.removeIf(a -> !AlertaState.esEquipo(a.tipo));
        return lista;
    }

    public List<AlertaState> resueltasParaRol(String rol) {
        List<AlertaState> lista = new ArrayList<>(repo.findTop12ByActivaFalseOrderByResueltaEnDesc());
        if (rol.equals("MAINTENANCE")) lista.removeIf(a -> !AlertaState.esEquipo(a.tipo));
        return lista;
    }

    /** Todas las alertas activas, sin filtrar (para el resumen general). */
    public List<AlertaState> todasLasActivas() {
        return repo.findByActivaTrue();
    }

    public int totalActivas() {
        return (int) repo.countByActivaTrue();
    }

    public static Dto.Alerta toDto(AlertaState a) {
        return new Dto.Alerta(a.id, a.tipo, a.severidad, a.cuartel, a.estacion, a.titulo, a.valor,
                a.umbral, DM.format(a.detectada), a.estado, a.activa);
    }
}
