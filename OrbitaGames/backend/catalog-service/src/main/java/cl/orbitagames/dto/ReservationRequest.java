package cl.orbitagames.dto;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.List;

public record ReservationRequest(

        @NotNull
        Long productId,

        @Positive
        int quantity,

        @NotBlank
        String memberSub

) {}
