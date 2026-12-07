package cl.orbitagames.dto;

import java.util.List;

public record ClaimDto(

        String operationId,

        String status,

        List<ClaimedLine> lines

) {

    public record ClaimedLine(

            Long productId,

            String productName,

            int quantity,

            int finalUnitPrice

    ) {}
}
