package cl.asti.agroalerta.repository;

import cl.asti.agroalerta.model.LecturaSensor;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Repository
public interface LecturaRepository extends JpaRepository<LecturaSensor, Long> {
    /** Las 36 lecturas más recientes (la más nueva primero). */
    List<LecturaSensor> findTop36ByCuartelIdOrderByIdDesc(String cuartelId);

    @Transactional
    void deleteByMomentoBefore(Instant limite);
}
