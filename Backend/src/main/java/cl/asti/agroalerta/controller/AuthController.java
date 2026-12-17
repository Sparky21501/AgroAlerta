package cl.asti.agroalerta.controller;

import cl.asti.agroalerta.dto.Dto;
import cl.asti.agroalerta.service.AuthService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    public Dto.LoginResponse login(@RequestBody Dto.LoginRequest req) {
        return authService.login(req.email(), req.password());
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public Dto.LoginResponse register(@RequestBody Dto.RegisterRequest req) {
        return authService.register(req.name(), req.email(), req.password());
    }
}
