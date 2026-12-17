package cl.asti.agroalerta.model;

import jakarta.persistence.*;

import java.time.Instant;

/** Histórico de lecturas de cada cuartel (una fila por ciclo de 5 s). Tabla MySQL: lecturas_sensor. */
@Entity
@Table(name = "lecturas_sensor")
public class LecturaSensor {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @Column(nullable = false, length = 16)
    public String cuartelId;

    @Column(name = "momento", nullable = false)
    public Instant momento;

    public double temp, humSuelo, humRel, rad, nivel, caudal;

    protected LecturaSensor() {}

    public LecturaSensor(String cuartelId, Instant momento, double temp, double humSuelo, double humRel,
                         double rad, double nivel, double caudal) {
        this.cuartelId = cuartelId;
        this.momento = momento;
        this.temp = temp;
        this.humSuelo = humSuelo;
        this.humRel = humRel;
        this.rad = rad;
        this.nivel = nivel;
        this.caudal = caudal;
    }
}
