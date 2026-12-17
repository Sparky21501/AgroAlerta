package cl.asti.agroalerta.repository;

import cl.asti.agroalerta.model.EventoState;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface EventoRepository extends JpaRepository<EventoState, Long> {
    /** Eventos más recientes primero. */
    List<EventoState> findAllByOrderByIdDesc(Pageable pageable);
}
