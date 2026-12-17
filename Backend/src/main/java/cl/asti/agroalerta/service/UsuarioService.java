package cl.asti.agroalerta.service;

import cl.asti.agroalerta.dto.Dto;
import cl.asti.agroalerta.model.Roles;
import cl.asti.agroalerta.model.Usuario;
import cl.asti.agroalerta.repository.SesionRepository;
import cl.asti.agroalerta.repository.UsuarioRepository;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

/** Administración de usuarios (solo perfil ADMIN). */
@Service
public class UsuarioService {

    private final UsuarioRepository usuarios;
    private final SesionRepository sesiones;
    private final EventoService eventos;

    public UsuarioService(UsuarioRepository usuarios, SesionRepository sesiones, EventoService eventos) {
        this.usuarios = usuarios;
        this.sesiones = sesiones;
        this.eventos = eventos;
    }

    public List<Dto.Usuario> listar() {
        return usuarios.findAll(Sort.by("id")).stream().map(UsuarioService::toDto).toList();
    }

    public Dto.Usuario actualizar(long id, Dto.UsuarioUpdate req, Usuario actor) {
        Usuario u = usuarios.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuario no encontrado"));
        if (u.getEmail().equals(actor.getEmail())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "No puedes modificar tu propia cuenta");
        }
        if (req.role() != null) {
            if (!Roles.TODOS.contains(req.role())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Rol inválido");
            }
            u.setRole(req.role());
        }
        if (req.activo() != null) {
            u.setActivo(req.activo());
            if (!u.isActivo()) sesiones.deleteByEmail(u.getEmail());
        }
        usuarios.save(u);
        Dto.Usuario r = toDto(u);
        eventos.registrar("SISTEMA", null, "Usuario modificado",
                actor.getName() + " → " + r.email() + " · rol " + r.role() + " · "
                        + (r.activo() ? "activo" : "desactivado"), "NORMAL");
        return r;
    }

    public long total() { return usuarios.count(); }
    public long activos() { return usuarios.countByActivoTrue(); }

    private static Dto.Usuario toDto(Usuario u) {
        return new Dto.Usuario(u.getId(), u.getEmail(), u.getName(), u.getRole(), u.isActivo());
    }
}
