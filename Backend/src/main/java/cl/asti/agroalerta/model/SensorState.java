package cl.asti.agroalerta.model;

import jakarta.persistence.*;

import java.time.Instant;

/** Sensor de campo de un cuartel. Tabla MySQL: sensores. */
@Entity
@Table(name = "sensores")
public class SensorState {
    public static final String OK = "FUNCIONANDO";
    public static final String MANTENCION = "NECESITA_MANTENIMIENTO";
    public static final String ERROR = "ERROR";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @Column(nullable = false, length = 16)
    public String cuartelId;

    @Column(nullable = false)
    public String nombre;

    public boolean conectado = true;

    /** Estado técnico que fija el técnico: FUNCIONANDO (OK), NECESITA_MANTENIMIENTO o ERROR. */
    @Column(nullable = false)
    public String estadoMantenimiento = OK;

    public int offlineTicks = 0;
    public double bateria;
    public int senal = 80;
    public Instant ultima = Instant.now();

    protected SensorState() {}

    public SensorState(String cuartelId, String nombre, double bateria) {
        this.cuartelId = cuartelId;
        this.nombre = nombre;
        this.bateria = bateria;
    }
}
