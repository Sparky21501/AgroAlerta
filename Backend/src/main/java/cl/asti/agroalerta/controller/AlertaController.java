package cl.asti.agroalerta.controller;

import cl.asti.agroalerta.dto.Dto;
import cl.asti.agroalerta.model.Roles;
import cl.asti.agroalerta.model.Usuario;
import cl.asti.agroalerta.service.AlertaService;
import cl.asti.agroalerta.service.AuthService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/alertas")
public class AlertaController {

    private final AuthService authService;
    private final AlertaService alertaService;

    public AlertaController(AuthService authService, AlertaService alertaService) {
        this.authService = authService;
        this.alertaService = alertaService;
    }

    /** Registra la atención de una alerta (perfiles SUPERVISOR y ADMIN). */
    @PostMapping("/{id}/atencion")
    public Dto.Alerta atender(@RequestHeader(value = "Authorization", required = false) String header,
                              @PathVariable String id,
                              @RequestBody Dto.AtencionRequest req) {
        Usuario u = authService.authenticate(header);
        authService.require(u, Roles.SUPERVISOR, Roles.ADMIN);
        return alertaService.atender(id, u.getName(), req);
    }
}
