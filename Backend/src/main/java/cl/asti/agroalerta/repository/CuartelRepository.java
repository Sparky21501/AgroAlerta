package cl.asti.agroalerta.repository;

import cl.asti.agroalerta.model.CuartelState;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface CuartelRepository extends JpaRepository<CuartelState, String> {
}
