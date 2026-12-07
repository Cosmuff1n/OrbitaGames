package cl.orbitagames.dto;

import java.time.Instant;
import java.util.List;

public record OrderDto(

        Long id,

        String reference,

        String status,

        String technicalStatus,

        Instant createdAt,

        ContactDto customer,

        List<OrderLine> lines,

        int total,

        String message

) {

    public record OrderLine(

            Long productId,

            String productName,

            int quantity,

            int finalUnitPrice,

            int subtotal

    ) {}
}
