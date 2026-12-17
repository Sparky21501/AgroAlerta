package cl.asti.agroalerta.controller;

import cl.asti.agroalerta.dto.Dto;
import cl.asti.agroalerta.model.Usuario;
import cl.asti.agroalerta.service.AuthService;
import cl.asti.agroalerta.service.NotificacionService;
import org.springframework.web.bind.annotation.*;

/** Preferencias de aviso por SMS o llamada. Todos los perfiles administran las suyas. */
@RestController
@RequestMapping("/api/notificaciones")
public class NotificacionController {

    private final AuthService authService;
    private final NotificacionService notificaciones;

    public NotificacionController(AuthService authService, NotificacionService notificaciones) {
        this.authService = authService;
        this.notificaciones = notificaciones;
    }

    @GetMapping("/preferencias")
    public Dto.PreferenciasAlerta obtener(@RequestHeader(value = "Authorization", required = false) String header) {
        Usuario u = authService.authenticate(header);
        return notificaciones.obtener(u.getEmail());
    }

    @PutMapping("/preferencias")
    public Dto.PreferenciasAlerta guardar(@RequestHeader(value = "Authorization", required = false) String header,
                                          @RequestBody Dto.PreferenciasAlerta req) {
        Usuario u = authService.authenticate(header);
        return notificaciones.guardar(u.getEmail(), req);
    }

    /** Envía un aviso de prueba al teléfono guardado del usuario autenticado. */
    @PostMapping("/prueba")
    public Dto.PruebaAvisoResponse prueba(@RequestHeader(value = "Authorization", required = false) String header) {
        Usuario u = authService.authenticate(header);
        return new Dto.PruebaAvisoResponse(notificaciones.enviarPrueba(u));
    }
}
