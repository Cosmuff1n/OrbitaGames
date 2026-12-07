package cl.orbitagames.repository;

import cl.orbitagames.model.PriceTierEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface PriceTierRepository extends JpaRepository<PriceTierEntity, Long> {

    Optional<PriceTierEntity> findByCode(String code);
}
