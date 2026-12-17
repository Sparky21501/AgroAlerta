package cl.asti.agroalerta.service;

import cl.asti.agroalerta.dto.Dto;
import cl.asti.agroalerta.model.AlertaState;
import cl.asti.agroalerta.model.AvisoEnviado;
import cl.asti.agroalerta.model.PreferenciaAlerta;
import cl.asti.agroalerta.model.Roles;
import cl.asti.agroalerta.model.Usuario;
import cl.asti.agroalerta.repository.AvisoRepository;
import cl.asti.agroalerta.repository.PreferenciaRepository;
import cl.asti.agroalerta.repository.UsuarioRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Preferencias de aviso por usuario (MySQL) y envío de SMS / llamadas cuando se abre una alerta.
 * Con las variables TWILIO_ACCOUNT_SID, TWILIO_AUTH_TOKEN y TWILIO_FROM el envío es real (API REST de Twilio).
 * Sin ellas el envío queda SIMULADO: se registra igual en la tabla avisos_enviados y en la bitácora.
 */
@Service
public class NotificacionService {

    private static final Logger log = LoggerFactory.getLogger(NotificacionService.class);
    private static final Set<String> CANALES = Set.of("SMS", "LLAMADA", "AMBOS");

    private final PreferenciaRepository prefs;
    private final AvisoRepository avisos;
    private final UsuarioRepository usuarios;
    private final EventoService eventos;

    private final String sid;
    private final String token;
    private final String from;

    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8)).build();
    private final ExecutorService pool = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "avisos-alerta");
        t.setDaemon(true);
        return t;
    });

    public NotificacionService(PreferenciaRepository prefs, AvisoRepository avisos, UsuarioRepository usuarios,
                               EventoService eventos,
                               @Value("${twilio.account-sid:}") String sid,
                               @Value("${twilio.auth-token:}") String token,
                               @Value("${twilio.from:}") String from) {
        this.prefs = prefs;
        this.avisos = avisos;
        this.usuarios = usuarios;
        this.eventos = eventos;
        this.sid = sid;
        this.token = token;
        this.from = from;
    }

    public boolean proveedorReal() {
        return !sid.isBlank() && !token.isBlank() && !from.isBlank();
    }

    // ---------------------------------------------------------------- preferencias

    public Dto.PreferenciasAlerta obtener(String email) {
        PreferenciaAlerta p = prefs.findById(email).orElseGet(() -> new PreferenciaAlerta(email));
        return toDto(p);
    }

    public Dto.PreferenciasAlerta guardar(String email, Dto.PreferenciasAlerta req) {
        if (req == null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Faltan los datos");
        String telefono = req.telefono() == null ? "" : req.telefono().trim();
        int digitos = telefono.replaceAll("\\D", "").length();
        if (digitos < 8 || digitos > 15) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Ingresa un teléfono válido con código de país. Ejemplo: +56912345678");
        }
        String canal = req.canal() == null ? "" : req.canal().trim().toUpperCase();
        if (!CANALES.contains(canal)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Canal inválido. Usa SMS, LLAMADA o AMBOS");
        }
        PreferenciaAlerta p = prefs.findById(email).orElseGet(() -> new PreferenciaAlerta(email));
        p.telefono = telefono;
        p.canal = canal;
        p.helada = req.helada();
        p.fuga = req.fuga();
        p.agua = req.agua();
        p.sensores = req.sensores();
        p.sistema = req.sistema();
        prefs.save(p);
        return toDto(p);
    }

    private static Dto.PreferenciasAlerta toDto(PreferenciaAlerta p) {
        return new Dto.PreferenciasAlerta(p.telefono, p.canal, p.helada, p.fuga, p.agua, p.sensores, p.sistema);
    }

    // ---------------------------------------------------------------- envío

    /** Se llama al abrirse una alerta nueva. Trabaja en otro hilo para no frenar el simulador. */
    public void notificarAlerta(AlertaState a) {
        final String tipo = a.tipo, id = a.id;
        final String texto = "AgroAlerta " + a.severidad + ": " + a.titulo + ". Cuartel " + a.cuartel
                + ", estación " + a.estacion + ". Valor " + a.valor + ".";
        pool.submit(() -> {
            try {
                for (PreferenciaAlerta p : prefs.findAll()) {
                    if (p.telefono == null || p.telefono.isBlank() || !p.acepta(tipo)) continue;
                    Usuario u = usuarios.findByEmail(p.email).orElse(null);
                    if (u == null || !u.isActivo()) continue;
                    // El técnico solo recibe avisos de equipos, igual que en la app.
                    if (Roles.MAINTENANCE.equals(u.getRole()) && !AlertaState.esEquipo(tipo)) continue;
                    enviarSegunCanal(u, p, id, texto);
                }
            } catch (Exception e) {
                log.warn("No se pudieron procesar los avisos de la alerta {}: {}", id, e.toString());
            }
        });
    }

    /** Aviso de prueba del propio usuario (usa sus preferencias guardadas). Devuelve un mensaje para mostrar. */
    public String enviarPrueba(Usuario u) {
        PreferenciaAlerta p = prefs.findById(u.getEmail()).orElse(null);
        if (p == null || p.telefono == null || p.telefono.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Primero guarda tu teléfono y tus preferencias.");
        }
        String texto = "AgroAlerta: aviso de prueba para " + u.getName() + ".";
        List<String> r = enviarSegunCanal(u, p, "PRUEBA", texto);
        long errores = r.stream().filter("ERROR"::equals).count();
        if (errores > 0) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                    "Twilio rechazó " + errores + " de " + r.size()
                            + " envíos. Revisa la tabla avisos_enviados (columna detalle).");
        }
        String modo = proveedorReal() ? "enviado por Twilio" : "simulado (sin proveedor configurado)";
        return "Aviso de prueba " + modo + " · " + r.size() + (r.size() == 1 ? " mensaje" : " mensajes") + ".";
    }

    private List<String> enviarSegunCanal(Usuario u, PreferenciaAlerta p, String alertaId, String texto) {
        List<String> r = new ArrayList<>();
        if ("SMS".equals(p.canal) || "AMBOS".equals(p.canal)) r.add(enviar(u, p, "SMS", alertaId, texto));
        if ("LLAMADA".equals(p.canal) || "AMBOS".equals(p.canal)) r.add(enviar(u, p, "LLAMADA", alertaId, texto));
        return r;
    }

    private String enviar(Usuario u, PreferenciaAlerta p, String medio, String alertaId, String texto) {
        String proveedor, resultado, detalle;
        if (proveedorReal()) {
            proveedor = "TWILIO";
            try {
                detalle = llamarTwilio(medio, e164(p.telefono), texto);
                resultado = "ENVIADO";
            } catch (Exception e) {
                resultado = "ERROR";
                detalle = recortar(e.getMessage());
                log.warn("Fallo el aviso {} a {}: {}", medio, enmascarar(p.telefono), detalle);
            }
        } else {
            proveedor = "SIMULADO";
            resultado = "SIMULADO";
            detalle = texto;
        }
        avisos.save(new AvisoEnviado(u.getEmail(), p.telefono, medio, alertaId, proveedor, resultado, recortar(detalle)));
        eventos.registrar("SISTEMA", null,
                "Aviso por " + (medio.equals("SMS") ? "SMS" : "llamada") + " · " + resultado,
                u.getName() + " · " + enmascarar(p.telefono) + " · " + alertaId, "NORMAL");
        return resultado;
    }

    private String llamarTwilio(String medio, String to, String texto) throws IOException, InterruptedException {
        String base = "https://api.twilio.com/2010-04-01/Accounts/" + sid;
        String url, body;
        if (medio.equals("SMS")) {
            url = base + "/Messages.json";
            body = form("To", to, "From", from, "Body", texto);
        } else {
            url = base + "/Calls.json";
            String twiml = "<Response><Say language=\"es-MX\">" + xml(texto) + "</Say></Response>";
            body = form("To", to, "From", from, "Twiml", twiml);
        }
        String auth = Base64.getEncoder().encodeToString((sid + ":" + token).getBytes(StandardCharsets.UTF_8));
        HttpRequest req = HttpRequest.newBuilder(URI.create(url))
                .timeout(Duration.ofSeconds(15))
                .header("Authorization", "Basic " + auth)
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();
        HttpResponse<String> r = http.send(req, HttpResponse.BodyHandlers.ofString());
        if (r.statusCode() / 100 != 2) {
            throw new IOException("Twilio respondió HTTP " + r.statusCode() + ": " + recortar(r.body()));
        }
        return "Twilio HTTP " + r.statusCode();
    }

    // ---------------------------------------------------------------- utilidades

    private static String form(String... kv) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < kv.length; i += 2) {
            if (i > 0) sb.append('&');
            sb.append(URLEncoder.encode(kv[i], StandardCharsets.UTF_8)).append('=')
                    .append(URLEncoder.encode(kv[i + 1], StandardCharsets.UTF_8));
        }
        return sb.toString();
    }

    private static String xml(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    /** Número en formato E.164. Un móvil chileno de 9 dígitos que empieza con 9 se completa con +56. */
    private static String e164(String telefono) {
        String d = telefono.replaceAll("\\D", "");
        if (telefono.trim().startsWith("+")) return "+" + d;
        if (d.length() == 9 && d.startsWith("9")) return "+56" + d;
        return "+" + d;
    }

    private static String enmascarar(String telefono) {
        String d = telefono.replaceAll("\\s", "");
        return d.length() <= 4 ? "****" : "****" + d.substring(d.length() - 4);
    }

    private static String recortar(String s) {
        if (s == null) return "";
        return s.length() > 480 ? s.substring(0, 480) : s;
    }
}
