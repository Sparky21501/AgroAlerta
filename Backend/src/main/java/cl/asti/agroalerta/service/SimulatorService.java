package cl.asti.agroalerta.service;

import cl.asti.agroalerta.config.SimulacionLock;
import cl.asti.agroalerta.model.ActuadorState;
import cl.asti.agroalerta.model.CuartelState;
import cl.asti.agroalerta.model.LecturaSensor;
import cl.asti.agroalerta.model.SensorState;
import cl.asti.agroalerta.repository.*;
import jakarta.annotation.PostConstruct;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.Random;

import static cl.asti.agroalerta.util.Formato.clamp;

/**
 * Simula la plataforma central de telemetría (datos ficticios de "Agrícola FRUTIS").
 * Cada 5 s calcula nuevas lecturas, las GUARDA EN MySQL (cuarteles, sensores, actuadores y el histórico
 * lecturas_sensor) y delega en AlertaService la evaluación de umbrales.
 * En producción aquí se leería el SCADA / Grafana / base de series de tiempo.
 */
@Service
public class SimulatorService {

    public static final int INTERVALO_SEG = 5;

    private final CuartelRepository cuartelRepo;
    private final SensorRepository sensorRepo;
    private final ActuadorRepository actuadorRepo;
    private final LecturaRepository lecturaRepo;
    private final SesionRepository sesionRepo;
    private final AlertaService alertas;
    private final EventoService eventos;
    private final SimulacionLock lock;

    private final Random rnd = new Random();
    private final Instant inicio = Instant.now();
    private volatile Instant ultima = Instant.now();
    private long tick = 0;

    public SimulatorService(CuartelRepository cuartelRepo, SensorRepository sensorRepo,
                            ActuadorRepository actuadorRepo, LecturaRepository lecturaRepo,
                            SesionRepository sesionRepo, AlertaService alertas,
                            EventoService eventos, SimulacionLock lock) {
        this.cuartelRepo = cuartelRepo;
        this.sensorRepo = sensorRepo;
        this.actuadorRepo = actuadorRepo;
        this.lecturaRepo = lecturaRepo;
        this.sesionRepo = sesionRepo;
        this.alertas = alertas;
        this.eventos = eventos;
        this.lock = lock;
    }

    @PostConstruct
    void iniciar() {
        eventos.registrar("SISTEMA", null, "Plataforma iniciada",
                "Simulador de telemetría activo (datos ficticios guardados en MySQL)", "NORMAL");
    }

    public Instant getInicio() { return inicio; }
    public Instant getUltima() { return ultima; }

    @Scheduled(fixedRate = INTERVALO_SEG * 1000L)
    public void tick() {
        synchronized (lock.mutex) {
            tick++;
            ultima = Instant.now();
            for (CuartelState c : cuartelRepo.findAll()) {
                List<SensorState> sensores = sensorRepo.findByCuartelIdOrderByIdAsc(c.id);
                List<ActuadorState> actuadores = actuadorRepo.findByCuartelIdOrderByIdAsc(c.id);
                avanzar(c, sensores, actuadores);
                cuartelRepo.save(c);
                sensorRepo.saveAll(sensores);
                actuadorRepo.saveAll(actuadores);
                lecturaRepo.save(new LecturaSensor(c.id, ultima, c.temp, c.humSuelo, c.humRel, c.rad, c.nivel, c.caudal));
                alertas.evaluar(c, sensores);
            }
            if (tick % 120 == 0) {
                // Limpieza periódica: lecturas de más de 24 h y sesiones vencidas.
                lecturaRepo.deleteByMomentoBefore(ultima.minusSeconds(24 * 3600L));
                sesionRepo.deleteByExpiraBefore(Instant.now());
            }
        }
    }

    private static ActuadorState tipo(List<ActuadorState> lista, String tipo) {
        for (ActuadorState a : lista) if (a.tipo.equals(tipo)) return a;
        return null;
    }

    private void avanzar(CuartelState c, List<SensorState> sensores, List<ActuadorState> actuadores) {
        double objetivo = c.tempBase + c.tempAmp * Math.sin(tick / 45.0 + c.fase);
        c.temp += (objetivo - c.temp) * 0.15 + rnd.nextGaussian() * 0.12;

        // Electroválvula: sigue el horario de riego salvo que el supervisor la haya fijado a mano.
        ActuadorState valv = tipo(actuadores, ActuadorState.VALVULA);
        boolean abierta = (valv != null && valv.manual) ? valv.encendido
                : ((tick + c.offsetRiego) % 120) < 90;
        if (abierta != c.valvula) {
            c.valvula = abierta;
            eventos.registrar("EQUIPO", null, abierta ? "Riego iniciado" : "Riego detenido",
                    "Electroválvula · Cuartel " + c.id + " · " + c.estacion, "NORMAL");
        }
        if (valv != null) valv.encendido = c.valvula;

        ActuadorState bomba = tipo(actuadores, ActuadorState.BOMBA);
        if (bomba != null && !bomba.manual) bomba.encendido = c.valvula;
        ActuadorState anti = tipo(actuadores, ActuadorState.ANTIHELADA);
        if (anti != null && !anti.manual) anti.encendido = c.temp < 2.0;

        c.humSuelo = clamp(c.humSuelo + rnd.nextGaussian() * 0.15 + (c.valvula ? 0.05 : -0.03), 20, 60);
        c.humRel = clamp(80 - (c.temp - 4) * 2 + rnd.nextGaussian() * 0.5, 40, 98);
        c.rad = clamp(150 + 120 * Math.sin(tick / 90.0 + c.fase) + rnd.nextGaussian() * 5, 0, 600);

        // Estanque: baja mientras riega y se recarga cuando queda muy bajo.
        if (c.refrescando) {
            c.nivel += 2.5;
            if (c.nivel > 45) c.refrescando = false;
        } else {
            c.nivel -= c.valvula ? 0.08 + rnd.nextDouble() * 0.1 : 0.01;
            if (c.nivel < 9) c.refrescando = true;
        }
        c.nivel = clamp(c.nivel, 0, 100);

        // Caudal: normal 10-14 m3/h; ocasionalmente una fuga lo baja a ~3.
        if (!c.valvula) {
            c.caudal = 0;
            c.fugaTicks = 0;
        } else if (c.fugaTicks > 0) {
            c.caudal = clamp(3 + rnd.nextGaussian() * 0.3, 0, 20);
            c.fugaTicks--;
        } else {
            c.caudal = clamp(12 + rnd.nextGaussian() * 0.5, 0, 20);
            if (rnd.nextDouble() < 0.004) c.fugaTicks = 25;
        }

        if (tick % 60 == 0) c.tomarReferencia();

        for (SensorState s : sensores) {
            if (s.conectado) {
                s.bateria = Math.max(0, s.bateria - 0.002);
                s.senal = (int) clamp(s.senal + rnd.nextInt(5) - 2, 55, 95);
                s.ultima = ultima;
                if (rnd.nextDouble() < 0.002) {
                    s.conectado = false;
                    s.offlineTicks = 15 + rnd.nextInt(15);
                }
            } else if (--s.offlineTicks <= 0) {
                s.conectado = true;
                eventos.registrar("EQUIPO", null, "Sensor reconectado",
                        s.nombre + " · Cuartel " + c.id + " · " + c.estacion, "NORMAL");
            }
        }
    }
}
