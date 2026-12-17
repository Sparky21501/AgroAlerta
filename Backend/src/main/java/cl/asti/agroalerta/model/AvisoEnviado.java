package cl.asti.agroalerta.model;

import jakarta.persistence.*;

import java.time.Instant;

/** Registro de cada SMS o llamada enviada (o simulada). Tabla MySQL: avisos_enviados. */
@Entity
@Table(name = "avisos_enviados")
public class AvisoEnviado {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    public String email, telefono;

    /** SMS o LLAMADA. */
    public String medio;
    public String alertaId;

    /** TWILIO o SIMULADO. */
    public String proveedor;

    /** ENVIADO, SIMULADO o ERROR. */
    public String resultado;

    @Column(length = 500)
    public String detalle;

    @Column(name = "momento")
    public Instant momento = Instant.now();

    protected AvisoEnviado() {}

    public AvisoEnviado(String email, String telefono, String medio, String alertaId,
                        String proveedor, String resultado, String detalle) {
        this.email = email;
        this.telefono = telefono;
        this.medio = medio;
        this.alertaId = alertaId;
        this.proveedor = proveedor;
        this.resultado = resultado;
        this.detalle = detalle;
    }
}
