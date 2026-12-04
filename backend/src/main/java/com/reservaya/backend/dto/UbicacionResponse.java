package com.reservaya.backend.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Resultado de geocodificar una dirección con Nominatim (OpenStreetMap)")
public record UbicacionResponse(

        @Schema(description = "Dirección que encontró Nominatim")
        String direccionEncontrada,

        @Schema(description = "Latitud", example = "16.7528")
        double latitud,

        @Schema(description = "Longitud", example = "-93.1152")
        double longitud
) {
}