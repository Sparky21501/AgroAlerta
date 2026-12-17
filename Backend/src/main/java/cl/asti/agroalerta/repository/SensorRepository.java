package cl.asti.agroalerta.repository;

import cl.asti.agroalerta.model.SensorState;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface SensorRepository extends JpaRepository<SensorState, Long> {
    List<SensorState> findByCuartelIdOrderByIdAsc(String cuartelId);
    Optional<SensorState> findByCuartelIdAndNombre(String cuartelId, String nombre);
}
