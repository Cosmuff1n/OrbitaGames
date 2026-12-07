package cl.orbitagames.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record PriceTierDto(

        String code,

        @NotNull
        @Min(1)
        Integer amount

) {}
