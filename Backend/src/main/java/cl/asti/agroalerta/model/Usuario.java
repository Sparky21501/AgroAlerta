package cl.asti.agroalerta.model;

import jakarta.persistence.*;

/** Entidad JPA: cuenta de usuario de la plataforma. */
@Entity
@Table(name = "usuarios")
public class Usuario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(nullable = false)
    private String name;

    /** Hash BCrypt de la contraseña (nunca se guarda en claro). */
    @Column(nullable = false)
    private String hash;

    @Column(nullable = false)
    private String role;

    @Column(nullable = false)
    private boolean activo = true;

    protected Usuario() {}

    public Usuario(String email, String name, String hash, String role) {
        this.email = email;
        this.name = name;
        this.hash = hash;
        this.role = role;
    }

    public Long getId() { return id; }
    public String getEmail() { return email; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getHash() { return hash; }
    public void setHash(String hash) { this.hash = hash; }
    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }
    public boolean isActivo() { return activo; }
    public void setActivo(boolean activo) { this.activo = activo; }
}
