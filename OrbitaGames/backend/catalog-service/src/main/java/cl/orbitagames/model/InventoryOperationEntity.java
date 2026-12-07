package cl.orbitagames.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

@Entity
@Getter
@Setter
@NoArgsConstructor
@Table(name = "inventory_operations")
public class InventoryOperationEntity {

    @Id
    @Column(length = 40)
    private String id;

    @Column(nullable = false, length = 64)
    private String requestHash;

    @Column(nullable = false, length = 32)
    private String status;

    @Column(nullable = false)
    private java.time.Instant createdAt;

}
