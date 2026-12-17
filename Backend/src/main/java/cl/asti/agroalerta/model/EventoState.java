package cl.asti.agroalerta.model;

import jakarta.persistence.*;

import java.time.Instant;

/** Bitácora de eventos y auditoría. Tabla MySQL: eventos. */
@Entity
@Table(name = "eventos")
public class EventoState {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @Column(name = "momento", nullable = false)
    public Instant t;

    public String titulo;

    @Column(length = 1000)
    public String detalle;

    public String categoria, severidad, tipoAlerta;
}
