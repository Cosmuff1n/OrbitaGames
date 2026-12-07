package cl.orbitagames.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

public record ProductDto(

        Long id,

        @NotBlank
        String sku,

        @NotBlank
        String name,

        @NotBlank
        String description,

        @NotBlank
        String category,

        @NotBlank
        String priceTier,

        // Campo de salida, definido por el servidor.
        Integer price,

        // Campo de salida, definido por el servidor.
        Integer stock,

        @Min(0)
        @Max(99)
        int discount,

        boolean featured,

        String imageUrl

) {}
