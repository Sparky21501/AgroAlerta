package cl.asti.agroalerta.config;

import org.springframework.stereotype.Component;

/**
 * Monitor compartido: el simulador (hilo @Scheduled) y las peticiones HTTP leen/escriben
 * los mismos repositorios en memoria, así que todos sincronizan sobre este objeto.
 */
@Component
public class SimulacionLock {
    public final Object mutex = new Object();
}
