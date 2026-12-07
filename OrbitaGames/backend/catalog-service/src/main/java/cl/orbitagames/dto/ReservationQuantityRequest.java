package cl.orbitagames.dto;
import jakarta.validation.constraints.Positive;

public record ReservationQuantityRequest(

        @Positive
        int quantity

) {}
