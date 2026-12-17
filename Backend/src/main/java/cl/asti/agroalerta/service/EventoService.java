package cl.asti.agroalerta.service;

import cl.asti.agroalerta.config.SimulacionLock;
import cl.asti.agroalerta.dto.Dto;
import cl.asti.agroalerta.model.AlertaState;
import cl.asti.agroalerta.model.EventoState;
import cl.asti.agroalerta.repository.EventoRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import static cl.asti.agroalerta.util.Formato.DM;

/** Bitácora de eventos del sistema (tabla eventos de MySQL), con filtrado por perfil. */
@Service
public class EventoService {

    private static final int MAX_LECTURA = 300;

    private final EventoRepository repo;
    private final SimulacionLock lock;

    public EventoService(EventoRepository repo, SimulacionLock lock) {
        this.repo = repo;
        this.lock = lock;
    }

    public void registrar(String categoria, String tipoAlerta, String titulo, String detalle, String severidad) {
        EventoState e = new EventoState();
        e.t = Instant.now();
        e.categoria = categoria;
        e.tipoAlerta = tipoAlerta;
        e.titulo = titulo;
        e.detalle = detalle != null && detalle.length() > 1000 ? detalle.substring(0, 1000) : detalle;
        e.severidad = severidad;
        synchronized (lock.mutex) {
            repo.save(e);
        }
    }

    /** Eventos que el perfil puede ver, más recientes primero. */
    public List<Dto.Evento> listarVisibles(String rol, int limite) {
        List<Dto.Evento> out = new ArrayList<>();
        for (EventoState e : repo.findAllByOrderByIdDesc(PageRequest.of(0, MAX_LECTURA))) {
            if (!visible(rol, e)) continue;
            out.add(new Dto.Evento(DM.format(e.t), e.titulo, e.detalle, e.categoria, e.severidad));
            if (out.size() >= limite) break;
        }
        return out;
    }

    public int total() {
        return (int) repo.count();
    }

    private static boolean visible(String rol, EventoState e) {
        return switch (rol) {
            case "SUPERVISOR", "MANAGEMENT" -> e.categoria.equals("ALERTA") || e.categoria.equals("ATENCION");
            case "MAINTENANCE" -> e.categoria.equals("EQUIPO")
                    || (e.categoria.equals("ALERTA") && e.tipoAlerta != null && AlertaState.esEquipo(e.tipoAlerta));
            default -> true; // ADMIN y ASTI: todo, incluida la auditoría del sistema
        };
    }
}
