package com.reservaya.backend.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

@Schema(description = "Datos para agendar una cita")
public record CitaRequest(

        @Schema(description = "Id del servicio que se quiere reservar", example = "1")
        @NotNull(message = "El servicio es obligatorio")
        @Positive(message = "El id del servicio debe ser mayor a 0")
        Long servicioId,

        @Schema(type = "string", description = "Fecha y hora de inicio (hora local del negocio)",
                example = "2026-12-01T10:00:00")
        @NotNull(message = "La fecha y hora de inicio son obligatorias")
        LocalDateTime fechaHoraInicio,

        @Schema(description = "Notas para el negocio", example = "Prefiero corte a tijera")
        @Size(max = 300, message = "Las notas no pueden pasar de 300 caracteres")
        @Pattern(regexp = Patrones.TEXTO_LIBRE, message = "Las notas no pueden contener los signos < ni >")
        String notas
) {
}