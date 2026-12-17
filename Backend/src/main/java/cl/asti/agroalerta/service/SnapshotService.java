package cl.asti.agroalerta.service;

import cl.asti.agroalerta.dto.Dto;
import cl.asti.agroalerta.model.ActuadorState;
import cl.asti.agroalerta.model.AlertaState;
import cl.asti.agroalerta.model.CuartelState;
import cl.asti.agroalerta.model.LecturaSensor;
import cl.asti.agroalerta.model.SensorState;
import cl.asti.agroalerta.repository.ActuadorRepository;
import cl.asti.agroalerta.repository.CuartelRepository;
import cl.asti.agroalerta.repository.LecturaRepository;
import cl.asti.agroalerta.repository.SensorRepository;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.*;

import static cl.asti.agroalerta.util.Formato.HM;
import static cl.asti.agroalerta.util.Formato.r1;

/**
 * Construye lo que cada perfil debe ver. TODOS los datos se leen de MySQL.
 * El filtrado se hace AQUÍ (servidor), no solo en la app.
 */
@Service
public class SnapshotService {

    private final CuartelRepository cuartelRepo;
    private final SensorRepository sensorRepo;
    private final ActuadorRepository actuadorRepo;
    private final LecturaRepository lecturaRepo;
    private final AlertaService alertas;
    private final EventoService eventos;
    private final UsuarioService usuarios;
    private final SimulatorService simulador;

    public SnapshotService(CuartelRepository cuartelRepo, SensorRepository sensorRepo,
                           ActuadorRepository actuadorRepo, LecturaRepository lecturaRepo,
                           AlertaService alertas, EventoService eventos, UsuarioService usuarios,
                           SimulatorService simulador) {
        this.cuartelRepo = cuartelRepo;
        this.sensorRepo = sensorRepo;
        this.actuadorRepo = actuadorRepo;
        this.lecturaRepo = lecturaRepo;
        this.alertas = alertas;
        this.eventos = eventos;
        this.usuarios = usuarios;
        this.simulador = simulador;
    }

    public Dto.Snapshot snapshot(String rol) {
        boolean tecnico = rol.equals("MAINTENANCE");
        boolean supervisor = rol.equals("SUPERVISOR");
        boolean asti = rol.equals("ASTI");
        boolean admin = rol.equals("ADMIN");

        List<AlertaState> visibles = alertas.activasParaRol(rol);
        List<Dto.Alerta> listaAlertas = new ArrayList<>();
        visibles.forEach(a -> listaAlertas.add(AlertaService.toDto(a)));
        alertas.resueltasParaRol(rol).stream().limit(5).forEach(a -> listaAlertas.add(AlertaService.toDto(a)));

        String hm = HM.format(simulador.getUltima());
        boolean lecturas = supervisor || asti;
        boolean equipos = tecnico || asti;

        List<Dto.Cuartel> cs = new ArrayList<>();
        for (CuartelState c : cuartelRepo.findAll()) {
            String sev = "NORMAL";
            for (AlertaState a : visibles) {
                if (!a.cuartel.equals(c.id)) continue;
                if (a.severidad.equals("CRITICA")) { sev = "CRITICA"; break; }
                sev = "ALTA";
            }
            cs.add(new Dto.Cuartel(c.id, c.estacion, sev, hm,
                    lecturas ? lecturasDto(c) : List.of(),
                    (equipos || supervisor) ? actuadoresDto(c) : List.of(),
                    equipos ? sensoresDto(c) : List.of(),
                    lecturas ? serie(c) : List.of()));
        }

        List<Dto.Evento> evs = eventos.listarVisibles(rol, 80);
        Dto.Resumen resumen = tecnico ? null : resumen();
        Dto.SistemaInfo sistema = (admin || asti) ? sistema() : null;
        return new Dto.Snapshot(hm, cs, listaAlertas, evs, resumen, sistema);
    }

    private Dto.Resumen resumen() {
        int criticas = 0, altas = 0, sc = 0, st = 0;
        Set<String> cuartelesAlerta = new HashSet<>();
        for (AlertaState a : alertas.todasLasActivas()) {
            if (a.severidad.equals("CRITICA")) criticas++; else altas++;
            cuartelesAlerta.add(a.cuartel);
        }
        double t = 0, h = 0, n = 0;
        List<CuartelState> cuarteles = cuartelRepo.findAll();
        for (CuartelState c : cuarteles) {
            t += c.temp; h += c.humSuelo; n += c.nivel;
        }
        for (SensorState s : sensorRepo.findAll()) { st++; if (s.conectado) sc++; }
        int k = Math.max(1, cuarteles.size());
        return new Dto.Resumen(cuarteles.size(), cuartelesAlerta.size(), criticas, altas, sc, st,
                r1(t / k), r1(h / k), r1(n / k), HM.format(simulador.getUltima()));
    }

    private Dto.SistemaInfo sistema() {
        int sc = 0, st = 0;
        for (SensorState s : sensorRepo.findAll()) { st++; if (s.conectado) sc++; }
        long min = (Instant.now().getEpochSecond() - simulador.getInicio().getEpochSecond()) / 60;
        return new Dto.SistemaInfo("1.1.0", min, (int) usuarios.total(), (int) usuarios.activos(), st, sc,
                alertas.totalActivas(), eventos.total(), HM.format(simulador.getUltima()),
                SimulatorService.INTERVALO_SEG);
    }

    // ---------------------------------------------------------------- conversiones

    private List<Dto.Lectura> lecturasDto(CuartelState c) {
        double[] v = {c.humSuelo, c.temp, c.humRel, c.rad, c.nivel, c.caudal};
        String[] etiquetas = {"Humedad de suelo", "Temperatura", "Humedad relativa", "Radiación solar", "Nivel de estanque", "Caudal"};
        String[] claves = {"humSuelo", "temp", "humRel", "rad", "nivel", "caudal"};
        String[] unidades = {"%", "°C", "%", "W/m²", "%", "m³/h"};
        boolean[] alerta = {false, c.temp < 2.0, false, false, c.nivel < 15, c.valvula && c.caudal < 10};
        List<Dto.Lectura> out = new ArrayList<>();
        for (int i = 0; i < v.length; i++) {
            out.add(new Dto.Lectura(claves[i], etiquetas[i], r1(v[i]), unidades[i], r1(v[i] - c.ref(i)), alerta[i]));
        }
        return out;
    }

    /** Serie de temperatura para el gráfico: las últimas 36 lecturas guardadas en MySQL. */
    private List<Double> serie(CuartelState c) {
        List<LecturaSensor> ult = new ArrayList<>(lecturaRepo.findTop36ByCuartelIdOrderByIdDesc(c.id));
        Collections.reverse(ult);
        List<Double> out = new ArrayList<>();
        for (LecturaSensor l : ult) out.add(Math.round(l.temp * 100) / 100.0);
        return out;
    }

    private List<Dto.Actuador> actuadoresDto(CuartelState c) {
        List<Dto.Actuador> out = new ArrayList<>();
        for (ActuadorState a : actuadorRepo.findByCuartelIdOrderByIdAsc(c.id)) {
            out.add(new Dto.Actuador(a.nombre, a.textoEstado(), a.encendido, a.manual));
        }
        return out;
    }

    private List<Dto.Sensor> sensoresDto(CuartelState c) {
        List<Dto.Sensor> out = new ArrayList<>();
        for (SensorState s : sensorRepo.findByCuartelIdOrderByIdAsc(c.id)) {
            out.add(new Dto.Sensor(s.nombre, s.conectado, (int) Math.round(s.bateria),
                    s.conectado ? s.senal : 0, HM.format(s.ultima), s.estadoMantenimiento));
        }
        return out;
    }
}
