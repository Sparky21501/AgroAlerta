package cl.asti.agroalerta.model;

import jakarta.persistence.*;

import java.time.Instant;

/** Alerta generada al superar un umbral. Tabla MySQL: alertas. */
@Entity
@Table(name = "alertas")
public class AlertaState {
    @Id
    @Column(length = 64)
    public String id;

    /** Clave de la condición (tipo|cuartel|sensor): identifica la alerta activa de esa condición. */
    @Column(nullable = false)
    public String clave;

    public String tipo, severidad, cuartel, estacion, titulo, valor, umbral;

    @Column(length = 500)
    public String estado;

    public Instant detectada;
    public Instant resueltaEn;
    public boolean activa = true;

    /** Las alertas de tipo FUGA y SENSOR son las que ve el técnico de mantención. */
    public static boolean esEquipo(String tipo) {
        return "FUGA".equals(tipo) || "SENSOR".equals(tipo);
    }
}
