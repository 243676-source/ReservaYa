package com.reservaya.backend.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

@Schema(description = "Datos que se pueden modificar del perfil")
public record ActualizarPerfilRequest(

        @Schema(description = "Nuevo nombre completo", example = "Mariana López Hernández",
                requiredMode = Schema.RequiredMode.REQUIRED, minLength = 2, maxLength = 100)
        @NotBlank(message = "El nombre es obligatorio")
        @Size(min = 2, max = 100, message = "El nombre debe tener entre 2 y 100 caracteres")
        @Pattern(regexp = Patrones.NOMBRE_PERSONA,
                message = "El nombre solo puede contener letras, espacios, puntos, apóstrofes y guiones")
        String nombreCompleto
) {
}