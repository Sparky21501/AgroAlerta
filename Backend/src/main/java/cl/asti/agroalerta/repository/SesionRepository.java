package cl.asti.agroalerta.repository;

import cl.asti.agroalerta.model.Sesion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Optional;

@Repository
public interface SesionRepository extends JpaRepository<Sesion, String> {
    Optional<Sesion> findByToken(String token);

    @Transactional
    void deleteByEmail(String email);

    @Transactional
    void deleteByExpiraBefore(Instant limite);
}
