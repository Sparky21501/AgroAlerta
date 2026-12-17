package cl.asti.agroalerta.model;

import jakarta.persistence.*;

import java.time.Instant;

/** Sesión activa asociada a un token opaco. Tabla MySQL: sesiones. */
@Entity
@Table(name = "sesiones")
public class Sesion {
    @Id
    @Column(length = 128)
    private String token;

    @Column(nullable = false)
    private String email;

    @Column(nullable = false)
    private Instant expira;

    protected Sesion() {}

    public Sesion(String token, String email, Instant expira) {
        this.token = token;
        this.email = email;
        this.expira = expira;
    }

    public String token() { return token; }
    public String email() { return email; }
    public Instant expira() { return expira; }
}
