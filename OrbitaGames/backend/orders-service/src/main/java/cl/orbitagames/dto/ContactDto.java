package cl.orbitagames.dto;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.List;

public record ContactDto(

        @NotBlank
        String name,

        @NotBlank
        String lastName,

        @NotBlank
        @Email
        String email,

        @NotBlank
        String street,

        @NotBlank
        String city,

        @NotBlank
        String region,

        String delivery,

        String notes

) {}
