package cl.asti.agroalerta.repository;

import cl.asti.agroalerta.model.AlertaState;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AlertaRepository extends JpaRepository<AlertaState, String> {
    Optional<AlertaState> findFirstByClaveAndActivaTrue(String clave);
    Optional<AlertaState> findByIdAndActivaTrue(String id);
    List<AlertaState> findByActivaTrue();
    List<AlertaState> findTop12ByActivaFalseOrderByResueltaEnDesc();
    long countByActivaTrue();
    long countByClave(String clave);
}
