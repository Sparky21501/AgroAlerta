package cl.asti.agroalerta.model;

import jakarta.persistence.*;

/** Actuador de un cuartel (válvula, bomba, antiheladas). Tabla MySQL: actuadores. */
@Entity
@Table(name = "actuadores")
public class ActuadorState {
    public static final String VALVULA = "VALVULA";
    public static final String BOMBA = "BOMBA";
    public static final String ANTIHELADA = "ANTIHELADA";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @Column(nullable = false, length = 16)
    public String cuartelId;

    @Column(nullable = false)
    public String nombre;

    @Column(nullable = false, length = 16)
    public String tipo;

    /** true = abierta / en marcha / activo. */
    public boolean encendido;

    /** true = el supervisor lo fijó a mano; false = lo gobierna la automatización. */
    public boolean manual;

    protected ActuadorState() {}

    public ActuadorState(String cuartelId, String nombre, String tipo, boolean encendido) {
        this.cuartelId = cuartelId;
        this.nombre = nombre;
        this.tipo = tipo;
        this.encendido = encendido;
    }

    public String textoEstado() {
        return switch (tipo) {
            case VALVULA -> encendido ? "Abierta" : "Cerrada";
            case BOMBA -> encendido ? "En marcha" : "Detenida";
            default -> encendido ? "Activo" : "En espera";
        };
    }
}
