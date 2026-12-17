package cl.asti.agroalerta.model;

import jakarta.persistence.*;

/** Teléfono, canal y tipos de alerta que cada usuario quiere recibir. Tabla MySQL: preferencias_alerta. */
@Entity
@Table(name = "preferencias_alerta")
public class PreferenciaAlerta {
    @Id
    public String email;

    public String telefono = "";
    public String canal = "SMS";
    public boolean helada = true, fuga = true, agua = true, sensores = true, sistema = true;

    protected PreferenciaAlerta() {}

    public PreferenciaAlerta(String email) {
        this.email = email;
    }

    public boolean acepta(String tipoAlerta) {
        return switch (tipoAlerta) {
            case "HELADA" -> helada;
            case "FUGA" -> fuga;
            case "AGUA" -> agua;
            case "SENSOR" -> sensores;
            default -> sistema;
        };
    }
}
