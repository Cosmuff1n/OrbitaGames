package cl.orbitagames.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.util.List;

public record CheckoutRequest(

        @NotBlank
        String idempotencyKey,

        @NotNull
        @Valid
        ContactDto customer,

        @NotEmpty
        List<@Valid OrderLine> lines,

        boolean simulateFailure,

        String memberSub

) {

    public record OrderLine(

            @NotNull
            Long productId,

            @Positive
            int quantity,

            String reservationId

    ) {}
}
