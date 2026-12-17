package cl.asti.agroalerta.controller;

import cl.asti.agroalerta.dto.Dto;
import cl.asti.agroalerta.model.Roles;
import cl.asti.agroalerta.model.Usuario;
import cl.asti.agroalerta.service.AuthService;
import cl.asti.agroalerta.service.UsuarioService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/usuarios")
public class UsuarioController {

    private final AuthService authService;
    private final UsuarioService usuarioService;

    public UsuarioController(AuthService authService, UsuarioService usuarioService) {
        this.authService = authService;
        this.usuarioService = usuarioService;
    }

    @GetMapping
    public List<Dto.Usuario> listar(@RequestHeader(value = "Authorization", required = false) String header) {
        authService.require(authService.authenticate(header), Roles.ADMIN);
        return usuarioService.listar();
    }

    @PatchMapping("/{id}")
    public Dto.Usuario actualizar(@RequestHeader(value = "Authorization", required = false) String header,
                                  @PathVariable long id,
                                  @RequestBody Dto.UsuarioUpdate req) {
        Usuario actor = authService.authenticate(header);
        authService.require(actor, Roles.ADMIN);
        return usuarioService.actualizar(id, req, actor);
    }
}
