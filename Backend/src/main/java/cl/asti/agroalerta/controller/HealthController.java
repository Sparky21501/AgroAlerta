package cl.asti.agroalerta.controller;

import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api")
public class HealthController {

    private final JdbcTemplate jdbc;

    public HealthController(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /** Comprueba tanto el proceso de Spring Boot como la conexión real con MySQL. */
    @GetMapping("/health")
    public ResponseEntity<Map<String, Object>> health() {
        try {
            jdbc.queryForObject("SELECT 1", Integer.class);
            return ResponseEntity.ok(Map.of(
                    "status", "UP",
                    "servicio", "agroalerta-backend",
                    "version", "1.0.0",
                    "database", "MySQL",
                    "databaseStatus", "CONNECTED"
            ));
        } catch (DataAccessException ex) {
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(Map.of(
                    "status", "DOWN",
                    "servicio", "agroalerta-backend",
                    "database", "MySQL",
                    "databaseStatus", "DISCONNECTED",
                    "message", "Spring Boot está iniciado, pero no puede conectarse a MySQL. Revisa DB_URL, DB_USERNAME y DB_PASSWORD."
            ));
        }
    }
}
