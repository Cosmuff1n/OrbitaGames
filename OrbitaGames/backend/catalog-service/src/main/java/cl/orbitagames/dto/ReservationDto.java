package cl.orbitagames.dto;

public record ReservationDto(

        String reservationId,

        Long productId,

        int quantity,

        String status,

        java.time.Instant expiresAt

) {}
