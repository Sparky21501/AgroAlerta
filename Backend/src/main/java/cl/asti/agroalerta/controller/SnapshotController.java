package cl.asti.agroalerta.controller;

import cl.asti.agroalerta.dto.Dto;
import cl.asti.agroalerta.model.Usuario;
import cl.asti.agroalerta.service.AuthService;
import cl.asti.agroalerta.service.SnapshotService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class SnapshotController {

    private final AuthService authService;
    private final SnapshotService snapshotService;

    public SnapshotController(AuthService authService, SnapshotService snapshotService) {
        this.authService = authService;
        this.snapshotService = snapshotService;
    }

    /** Todo lo que la app necesita en una sola llamada, ya filtrado según el perfil del token. */
    @GetMapping("/snapshot")
    public Dto.Snapshot snapshot(@RequestHeader(value = "Authorization", required = false) String header) {
        Usuario u = authService.authenticate(header);
        return snapshotService.snapshot(u.getRole());
    }
}
