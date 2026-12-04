package com.reservaya.backend.dto;

import com.reservaya.backend.entity.EstadoCita;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

@Schema(description = "Nuevo estado de una cita")
public record CambioEstadoRequest(

        @Schema(description = "CONFIRMADA o RECHAZADA (solo el dueño del negocio); CANCELADA (cliente o dueño)",
                example = "CONFIRMADA", allowableValues = {"CONFIRMADA", "RECHAZADA", "CANCELADA"})
        @NotNull(message = "El estado es obligatorio")
        EstadoCita estado
) {
}