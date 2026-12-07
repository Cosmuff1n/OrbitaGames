package cl.orbitagames.repository;

import cl.orbitagames.model.ProductEntity;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;
import java.util.Optional;

public interface ProductRepository extends JpaRepository<ProductEntity, Long> {

    Optional<ProductEntity> findBySkuIgnoreCase(String sku);

    long countByCategoryId(Long categoryId);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query(value = "UPDATE products SET available_stock = available_stock - :quantity WHERE id = :productId AND active = 1 AND available_stock >= :quantity", nativeQuery = true)
    int reserveStock(@Param("productId") Long productId, @Param("quantity") int quantity);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query(value = "UPDATE products SET available_stock = available_stock + :quantity WHERE id = :productId", nativeQuery = true)
    int restoreStock(@Param("productId") Long productId, @Param("quantity") int quantity);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query(value = "UPDATE products SET available_stock = available_stock + :delta WHERE id = :productId AND available_stock + :delta >= 0", nativeQuery = true)
    int adjustStock(@Param("productId") Long productId, @Param("delta") int delta);
}
