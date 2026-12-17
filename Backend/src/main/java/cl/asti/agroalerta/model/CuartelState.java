package cl.asti.agroalerta.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Cuartel (estación de monitoreo) con su última lectura. Tabla MySQL: cuarteles. */
@Entity
@Table(name = "cuarteles")
public class CuartelState {
    @Id
    @Column(length = 16)
    public String id;
    public String estacion;

    // Parámetros del modelo de simulación de cada cuartel.
    public double tempBase, tempAmp, fase;
    public int offsetRiego;

    // Última lectura de los sensores.
    public double temp, humSuelo, humRel, rad, nivel, caudal;

    // Valores de referencia para calcular la tendencia (hace ~5 min).
    public double refHumSuelo, refTemp, refHumRel, refRad, refNivel, refCaudal;

    public boolean refrescando = false;
    public boolean valvula = true;
    public int fugaTicks = 0;

    protected CuartelState() {}

    public CuartelState(String id, String estacion, double tempBase, double tempAmp, double fase,
                        double nivel, int offsetRiego) {
        this.id = id;
        this.estacion = estacion;
        this.tempBase = tempBase;
        this.tempAmp = tempAmp;
        this.fase = fase;
        this.nivel = nivel;
        this.offsetRiego = offsetRiego;
        this.temp = tempBase;
        this.humSuelo = 38;
        this.humRel = 80;
        this.rad = 120;
        this.caudal = 12;
        tomarReferencia();
    }

    /** Guarda los valores actuales como referencia para calcular la tendencia. */
    public void tomarReferencia() {
        refHumSuelo = humSuelo;
        refTemp = temp;
        refHumRel = humRel;
        refRad = rad;
        refNivel = nivel;
        refCaudal = caudal;
    }

    /** Orden: humedad de suelo, temperatura, humedad relativa, radiación, nivel, caudal. */
    public double ref(int i) {
        return switch (i) {
            case 0 -> refHumSuelo;
            case 1 -> refTemp;
            case 2 -> refHumRel;
            case 3 -> refRad;
            case 4 -> refNivel;
            default -> refCaudal;
        };
    }
}
