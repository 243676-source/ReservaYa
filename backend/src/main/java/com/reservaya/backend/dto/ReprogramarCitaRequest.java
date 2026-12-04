package com.reservaya.backend.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;

@Schema(description = "Nueva fecha y hora para una cita existente")
public record ReprogramarCitaRequest(

        @Schema(type = "string", description = "Nueva fecha y hora de inicio (hora local del negocio)",
                example = "2026-12-02T11:00:00")
        @NotNull(message = "La nueva fecha y hora de inicio son obligatorias")
        LocalDateTime fechaHoraInicio
) {
}