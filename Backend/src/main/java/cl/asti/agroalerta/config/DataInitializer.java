package cl.asti.agroalerta.config;

import cl.asti.agroalerta.model.*;
import cl.asti.agroalerta.repository.*;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/** Carga en MySQL las cuentas de demostración y los 4 cuarteles con sus sensores y actuadores si las tablas están vacías. */
@Component
public class DataInitializer implements CommandLineRunner {

    private static final String[] SENSORES = {"Temperatura", "Humedad de suelo", "Humedad relativa",
            "Radiación solar", "Nivel de estanque", "Caudal"};
    private static final double[] BATERIAS = {92, 71, 64, 88, 55, 97};

    private final UsuarioRepository usuarios;
    private final PasswordEncoder encoder;
    private final CuartelRepository cuarteles;
    private final SensorRepository sensores;
    private final ActuadorRepository actuadores;
    private final LecturaRepository lecturas;
    private final SimulacionLock lock;

    public DataInitializer(UsuarioRepository usuarios, PasswordEncoder encoder, CuartelRepository cuarteles,
                           SensorRepository sensores, ActuadorRepository actuadores,
                           LecturaRepository lecturas, SimulacionLock lock) {
        this.usuarios = usuarios;
        this.encoder = encoder;
        this.cuarteles = cuarteles;
        this.sensores = sensores;
        this.actuadores = actuadores;
        this.lecturas = lecturas;
        this.lock = lock;
    }

    @Override
    public void run(String... args) {
        if (usuarios.count() == 0) {
            seed("admin@frutis.cl", "Admin123", "Administrador", Roles.ADMIN);
            seed("supervisor@frutis.cl", "Supervisor123", "Supervisor agrícola", Roles.SUPERVISOR);
            seed("mantencion@frutis.cl", "Mantencion123", "Técnico de mantenimiento", Roles.MAINTENANCE);
            seed("gerencia@frutis.cl", "Gerencia123", "Gerencia de la explotación", Roles.MANAGEMENT);
            seed("asti@frutis.cl", "Asti123", "Equipo técnico ASTI", Roles.ASTI);
        }
        synchronized (lock.mutex) {
            if (cuarteles.count() == 0) {
                seedCuartel(new CuartelState("03", "E-03", 2.6, 1.8, 0.0, 34, 0));
                seedCuartel(new CuartelState("02", "E-02", 5.0, 1.5, 1.2, 55, 40));
                seedCuartel(new CuartelState("04", "E-04", 5.4, 1.2, 2.1, 19, 80));
                seedCuartel(new CuartelState("01", "E-01", 4.8, 1.4, 3.0, 68, 20));
            }
        }
    }

    private void seed(String email, String pass, String name, String role) {
        usuarios.save(new Usuario(email, name, encoder.encode(pass), role));
    }

    private void seedCuartel(CuartelState c) {
        cuarteles.save(c);
        List<SensorState> ss = new ArrayList<>();
        for (int i = 0; i < SENSORES.length; i++) ss.add(new SensorState(c.id, SENSORES[i], BATERIAS[i]));
        sensores.saveAll(ss);
        actuadores.saveAll(List.of(
                new ActuadorState(c.id, "Electroválvula", ActuadorState.VALVULA, true),
                new ActuadorState(c.id, "Bomba de impulsión", ActuadorState.BOMBA, true),
                new ActuadorState(c.id, "Sistema antiheladas", ActuadorState.ANTIHELADA, false)));
        // Historial inicial para que el gráfico de temperatura tenga datos desde el primer minuto.
        List<LecturaSensor> hist = new ArrayList<>();
        Instant ahora = Instant.now();
        for (int i = 30; i >= 1; i--) {
            hist.add(new LecturaSensor(c.id, ahora.minusSeconds(5L * i), c.temp, c.humSuelo, c.humRel,
                    c.rad, c.nivel, c.caudal));
        }
        lecturas.saveAll(hist);
    }
}
