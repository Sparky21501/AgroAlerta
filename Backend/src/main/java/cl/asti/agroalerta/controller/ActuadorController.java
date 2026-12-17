package cl.asti.agroalerta.controller;

import cl.asti.agroalerta.config.SimulacionLock;
import cl.asti.agroalerta.dto.Dto;
import cl.asti.agroalerta.model.ActuadorState;
import cl.asti.agroalerta.model.CuartelState;
import cl.asti.agroalerta.model.Roles;
import cl.asti.agroalerta.model.Usuario;
import cl.asti.agroalerta.repository.ActuadorRepository;
import cl.asti.agroalerta.repository.CuartelRepository;
import cl.asti.agroalerta.service.AuthService;
import cl.asti.agroalerta.service.EventoService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

/** El supervisor activa o desactiva actuadores; el estado queda guardado en MySQL. */
@RestController
@RequestMapping("/api/cuarteles")
public class ActuadorController {

    private final AuthService authService;
    private final CuartelRepository cuarteles;
    private final ActuadorRepository actuadores;
    private final SimulacionLock lock;
    private final EventoService eventos;

    public ActuadorController(AuthService authService, CuartelRepository cuarteles, ActuadorRepository actuadores,
                              SimulacionLock lock, EventoService eventos) {
        this.authService = authService;
        this.cuarteles = cuarteles;
        this.actuadores = actuadores;
        this.lock = lock;
        this.eventos = eventos;
    }

    /**
     * Ejemplo: PATCH /api/cuarteles/03/actuadores/Electroválvula/estado  con {"activo": false}
     * {"automatico": true} devuelve el actuador al control automático.
     */
    @PatchMapping("/{cuartelId}/actuadores/{nombre}/estado")
    public ResponseEntity<Void> cambiar(
            @RequestHeader(value = "Authorization", required = false) String header,
            @PathVariable String cuartelId,
            @PathVariable String nombre,
            @RequestBody Dto.ActuadorEstadoRequest req) {

        Usuario usuario = authService.authenticate(header);
        authService.require(usuario, Roles.SUPERVISOR);

        boolean volverAuto = req != null && Boolean.TRUE.equals(req.automatico());
        if (req == null || (req.activo() == null && !volverAuto)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Indica activo (true o false) o automatico (true)");
        }

        synchronized (lock.mutex) {
            CuartelState cuartel = cuarteles.findById(cuartelId)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                            "No existe el cuartel " + cuartelId));
            ActuadorState a = actuadores.findByCuartelIdAndNombre(cuartelId, nombre)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                            "No existe el actuador '" + nombre + "' en el cuartel " + cuartelId));

            String accion;
            if (volverAuto) {
                a.manual = false;      // el simulador recalcula el estado en el próximo ciclo
                accion = "modo automático";
            } else {
                a.manual = true;
                a.encendido = req.activo();
                if (ActuadorState.VALVULA.equals(a.tipo)) {
                    cuartel.valvula = a.encendido;   // efecto inmediato sobre el riego
                    cuarteles.save(cuartel);
                }
                accion = a.textoEstado() + " (manual)";
            }
            actuadores.save(a);
            eventos.registrar("ATENCION", null, "Actuador accionado",
                    "Cuartel " + cuartel.id + " · " + a.nombre + " · " + accion
                            + " · Supervisor: " + usuario.getName(), "NORMAL");
        }
        return ResponseEntity.noContent().build();
    }
}
