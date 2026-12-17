package cl.asti.agroalerta.repository;

import cl.asti.agroalerta.model.ActuadorState;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ActuadorRepository extends JpaRepository<ActuadorState, Long> {
    List<ActuadorState> findByCuartelIdOrderByIdAsc(String cuartelId);
    Optional<ActuadorState> findByCuartelIdAndNombre(String cuartelId, String nombre);
}
