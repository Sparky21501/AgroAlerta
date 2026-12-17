package cl.asti.agroalerta.dto;

import java.util.List;

/** Contratos JSON de la API. Los nombres de campo deben coincidir con los de Models.kt en la app. */
public final class Dto {
    private Dto() {}

    public record LoginRequest(String email, String password) {}
    public record RegisterRequest(String name, String email, String password) {}
    public record LoginResponse(String token, String email, String name, String role) {}

    public record Lectura(String clave, String etiqueta, double valor, String unidad, double tendencia, boolean enAlerta) {}
    public record Actuador(String nombre, String estado, boolean encendido, boolean manual) {}
    public record Sensor(String nombre, boolean conectado, int bateria, int senal,
                         String ultimaLectura, String estadoMantenimiento) {}

    public record Cuartel(String id, String estacion, String severidad, String ultimaLectura,
                          List<Lectura> lecturas, List<Actuador> actuadores,
                          List<Sensor> sensores, List<Double> serie) {}

    public record Alerta(String id, String tipo, String severidad, String cuartel, String estacion,
                         String titulo, String valor, String umbral, String detectada,
                         String estado, boolean activa) {}

    public record Evento(String hora, String titulo, String detalle, String categoria, String severidad) {}

    public record Resumen(int cuartelesTotal, int cuartelesConAlertas, int alertasCriticas, int alertasAltas,
                          int sensoresConectados, int sensoresTotal, double temperaturaPromedio,
                          double humedadSueloPromedio, double nivelEstanquePromedio, String ultimaActualizacion) {}

    public record SistemaInfo(String version, long uptimeMin, int usuarios, int usuariosActivos,
                              int sensoresTotal, int sensoresConectados, int alertasActivas,
                              int eventosRegistrados, String ultimaActualizacion, int intervaloSegundos) {}

    public record Snapshot(String generado, List<Cuartel> cuarteles, List<Alerta> alertas,
                           List<Evento> eventos, Resumen resumen, SistemaInfo sistema) {}

    public record AtencionRequest(String tipo, String estado, String nota) {}
    public record SensorEstadoRequest(String estadoMantenimiento) {}
    /** activo = fija el actuador a mano; automatico = true lo devuelve al control automático. */
    public record ActuadorEstadoRequest(Boolean activo, Boolean automatico) {}
    public record Usuario(long id, String email, String name, String role, boolean activo) {}
    public record UsuarioUpdate(String role, Boolean activo) {}

    public record PreferenciasAlerta(String telefono, String canal, boolean helada, boolean fuga,
                                     boolean agua, boolean sensores, boolean sistema) {}
    public record PruebaAvisoResponse(String mensaje) {}
}
