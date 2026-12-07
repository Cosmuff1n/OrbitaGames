package cl.orbitagames.repository;

import cl.orbitagames.model.ReservationStatus;
import cl.orbitagames.model.StockReservationEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.Instant;
import java.util.List;

public interface StockReservationRepository extends JpaRepository<StockReservationEntity, String> {

    List<StockReservationEntity> findAllByOperationIdOrderByIdAsc(String operationId);

    List<StockReservationEntity> findAllByStatusAndExpiresAtBefore(ReservationStatus status, Instant time);
}
