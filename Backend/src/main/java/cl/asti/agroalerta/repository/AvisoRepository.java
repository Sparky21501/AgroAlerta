package cl.asti.agroalerta.repository;

import cl.asti.agroalerta.model.AvisoEnviado;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface AvisoRepository extends JpaRepository<AvisoEnviado, Long> {
}
