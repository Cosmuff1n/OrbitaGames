package cl.orbitagames.dto;

public record ApiError(

        String code,

        String message,

        java.time.Instant timestamp

) {}
