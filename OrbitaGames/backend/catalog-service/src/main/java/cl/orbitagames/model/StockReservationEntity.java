package cl.orbitagames.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

@Entity
@Getter
@Setter
@NoArgsConstructor
@Table(name = "stock_reservations", indexes = {
    @Index(name = "idx_reservation_expiry", columnList = "status, expires_at"),
    @Index(name = "idx_reservation_operation", columnList = "operation_id")
})
public class StockReservationEntity {

    @Id
    @Column(length = 40)
    private String id;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    private ProductEntity product;

    @Column(nullable = false)
    private Integer quantity;

    @Column(length = 150)
    private String memberSub;

    @Column(length = 40)
    private String operationId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 24)
    private ReservationStatus status;

    @Column(nullable = false)
    private java.time.Instant createdAt;

    @Column(nullable = false)
    private java.time.Instant expiresAt;

    @Column(length = 150)
    private String productNameSnapshot;

    private Integer finalUnitPriceSnapshot;

}
