package cl.asti.agroalerta.controller;

import cl.asti.agroalerta.config.SimulacionLock;
import cl.asti.agroalerta.dto.Dto;
import cl.asti.agroalerta.model.CuartelState;
import cl.asti.agroalerta.model.Roles;
import cl.asti.agroalerta.model.SensorState;
import cl.asti.agroalerta.model.Usuario;
import cl.asti.agroalerta.repository.CuartelRepository;
import cl.asti.agroalerta.repository.SensorRepository;
import cl.asti.agroalerta.service.AuthService;
import cl.asti.agroalerta.service.EventoService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;
import java.util.Set;

/** Endpoints de mantenimiento de sensores usados por la app Android (estado guardado en MySQL). */
@RestController
@RequestMapping("/api/cuarteles")
public class SensorController {

    /** Estados admitidos: OK (FUNCIONANDO), En mantención (NECESITA_MANTENIMIENTO) y ERROR. */
    private static final Set<String> ESTADOS_VALIDOS = Set.of(
            SensorState.OK, SensorState.MANTENCION, SensorState.ERROR
    );
    /** Nombres alternativos que se aceptan y se normalizan. */
    private static final Map<String, String> ALIAS = Map.of(
            "OK", SensorState.OK,
            "EN_MANTENCION", SensorState.MANTENCION
    );

    private final AuthService authService;
    private final CuartelRepository cuarteles;
    private final SensorRepository sensores;
    private final SimulacionLock lock;
    private final EventoService eventos;

    public SensorController(AuthService authService, CuartelRepository cuarteles, SensorRepository sensores,
                            SimulacionLock lock, EventoService eventos) {
        this.authService = authService;
        this.cuarteles = cuarteles;
        this.sensores = sensores;
        this.lock = lock;
        this.eventos = eventos;
    }

    /**
     * Actualiza el estado técnico de un sensor.
     * Ejemplo: PATCH /api/cuarteles/03/sensores/Temperatura/estado
     */
    @PatchMapping("/{cuartelId}/sensores/{sensorNombre}/estado")
    public ResponseEntity<Void> actualizarEstado(
            @RequestHeader(value = "Authorization", required = false) String header,
            @PathVariable String cuartelId,
            @PathVariable String sensorNombre,
            @RequestBody Dto.SensorEstadoRequest request) {

        Usuario usuario = authService.authenticate(header);
        authService.require(usuario, Roles.MAINTENANCE);

        String pedido = request == null || request.estadoMantenimiento() == null
                ? "" : request.estadoMantenimiento().trim().toUpperCase();
        String nuevoEstado = ALIAS.getOrDefault(pedido, pedido);
        if (!ESTADOS_VALIDOS.contains(nuevoEstado)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Estado inválido. Usa FUNCIONANDO, NECESITA_MANTENIMIENTO o ERROR");
        }

        synchronized (lock.mutex) {
            CuartelState cuartel = cuarteles.findById(cuartelId)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                            "No existe el cuartel " + cuartelId));
            SensorState sensor = sensores.findByCuartelIdAndNombre(cuartelId, sensorNombre)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                            "No existe el sensor '" + sensorNombre + "' en el cuartel " + cuartelId));

            String estadoAnterior = sensor.estadoMantenimiento;
            sensor.estadoMantenimiento = nuevoEstado;
            sensores.save(sensor);

            if (!nuevoEstado.equals(estadoAnterior)) {
                String detalle = "Cuartel " + cuartel.id + " · " + sensor.nombre
                        + " · " + estadoAnterior + " → " + nuevoEstado
                        + " · Técnico: " + usuario.getName();
                String severidad = nuevoEstado.equals(SensorState.ERROR) ? "CRITICA"
                        : nuevoEstado.equals(SensorState.MANTENCION) ? "ALTA" : "NORMAL";
                eventos.registrar("EQUIPO", null, "Estado de sensor actualizado", detalle, severidad);
            }
        }

        // Retrofit recibe un 204 sin contenido como éxito (Response<Unit>).
        return ResponseEntity.noContent().build();
    }
}
