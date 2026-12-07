package cl.orbitagames.repository;

import cl.orbitagames.model.InventoryOperationEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface InventoryOperationRepository extends JpaRepository<InventoryOperationEntity, String> {
}
