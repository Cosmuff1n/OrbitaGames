package cl.orbitagames.repository;

import cl.orbitagames.model.OrderEntity;
import cl.orbitagames.model.OrderStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;

public interface OrderRepository extends JpaRepository<OrderEntity, Long> {

    Optional<OrderEntity> findByIdempotencyKey(String idempotencyKey);

    List<OrderEntity> findAllByMemberSubOrderByCreatedAtDesc(String memberSub);

    List<OrderEntity> findAllByStatusIn(List<OrderStatus> statuses);
}
