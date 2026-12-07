package cl.orbitagames.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import java.time.Instant;

public record UserProfileDto(

        Long id,

        // Lo define Cognito al editar el perfil propio; lo aporta ADMIN en administración.
        String cognitoSub,

        @NotBlank
        String name,

        @NotBlank
        @Email
        String email,

        Instant createdAt

) {}
