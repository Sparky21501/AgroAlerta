package cl.asti.agroalerta.service;

import cl.asti.agroalerta.dto.Dto;
import cl.asti.agroalerta.model.Roles;
import cl.asti.agroalerta.model.Sesion;
import cl.asti.agroalerta.model.Usuario;
import cl.asti.agroalerta.repository.SesionRepository;
import cl.asti.agroalerta.repository.UsuarioRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.UUID;

/** Login, registro y autenticación por token opaco (Bearer) con expiración de 12 horas. */
@Service
public class AuthService {

    private static final long DURACION_SESION_SEG = 12 * 3600L;

    private final UsuarioRepository usuarios;
    private final SesionRepository sesiones;
    private final PasswordEncoder encoder;
    private final EventoService eventos;

    public AuthService(UsuarioRepository usuarios, SesionRepository sesiones,
                       PasswordEncoder encoder, EventoService eventos) {
        this.usuarios = usuarios;
        this.sesiones = sesiones;
        this.encoder = encoder;
        this.eventos = eventos;
    }

    public Dto.LoginResponse login(String email, String password) {
        Usuario u = email == null ? null : usuarios.findByEmail(email.trim().toLowerCase()).orElse(null);
        if (u == null || password == null || !encoder.matches(password, u.getHash())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Correo o contraseña incorrectos");
        }
        if (!u.isActivo()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Cuenta desactivada. Contacta al administrador.");
        }
        Dto.LoginResponse r = nuevaSesion(u);
        eventos.registrar("SISTEMA", null, "Inicio de sesión", u.getName() + " · " + u.getRole(), "NORMAL");
        return r;
    }

    public Dto.LoginResponse register(String name, String email, String password) {
        if (name == null || name.isBlank() || email == null || !email.contains("@")
                || password == null || password.length() < 6) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Datos de registro inválidos (contraseña mínimo 6 caracteres)");
        }
        String key = email.trim().toLowerCase();
        if (usuarios.existsByEmail(key)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ese correo ya está registrado");
        }
        Usuario nuevo = new Usuario(key, name.trim(), encoder.encode(password), Roles.SUPERVISOR);
        try {
            usuarios.save(nuevo);
        } catch (DataIntegrityViolationException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ese correo ya está registrado");
        }
        Dto.LoginResponse r = nuevaSesion(nuevo);
        eventos.registrar("SISTEMA", null, "Cuenta creada", key + " · perfil SUPERVISOR", "NORMAL");
        return r;
    }

    private Dto.LoginResponse nuevaSesion(Usuario u) {
        String token = UUID.randomUUID().toString().replace("-", "") + UUID.randomUUID().toString().replace("-", "");
        sesiones.save(new Sesion(token, u.getEmail(), Instant.now().plusSeconds(DURACION_SESION_SEG)));
        return new Dto.LoginResponse(token, u.getEmail(), u.getName(), u.getRole());
    }

    /** Resuelve el usuario a partir de la cabecera Authorization: Bearer ... */
    public Usuario authenticate(String header) {
        if (header == null || !header.startsWith("Bearer ")) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Falta autenticación");
        }
        Sesion s = sesiones.findByToken(header.substring(7).trim()).orElse(null);
        if (s == null || s.expira().isBefore(Instant.now())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Sesión expirada");
        }
        Usuario u = usuarios.findByEmail(s.email()).orElse(null);
        if (u == null || !u.isActivo()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Cuenta no disponible");
        }
        return u;
    }

    public void require(Usuario u, String... roles) {
        for (String r : roles) if (r.equals(u.getRole())) return;
        throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Tu perfil no tiene permiso para esta acción");
    }
}
