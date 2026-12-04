package com.reservaya.backend.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

@Schema(description = "Intervalo ocupado en la agenda de un negocio (sin datos del cliente)")
public record HorarioOcupadoResponse(
        @Schema(type = "string", example = "2026-12-01T10:00:00") LocalDateTime inicio,
        @Schema(type = "string", example = "2026-12-01T10:30:00") LocalDateTime fin
) {
}
