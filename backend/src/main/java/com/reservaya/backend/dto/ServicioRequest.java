package com.reservaya.backend.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

@Schema(description = "Datos para crear o actualizar un servicio de un negocio")
public record ServicioRequest(

        @Schema(description = "Nombre del servicio", example = "Corte de cabello")
        @NotBlank(message = "El nombre es obligatorio")
        @Size(max = 100, message = "El nombre no puede pasar de 100 caracteres")
        @Pattern(regexp = Patrones.NOMBRE_NEGOCIO,
                message = "El nombre solo puede contener letras, números y los signos . , ' & ( ) # -")
        String nombre,

        @Schema(description = "Descripción corta", example = "Corte clásico con máquina y tijera")
        @Size(max = 300, message = "La descripción no puede pasar de 300 caracteres")
        @Pattern(regexp = Patrones.TEXTO_LIBRE, message = "La descripción no puede contener los signos < ni >")
        String descripcion,

        @Schema(description = "Duración en minutos (de 5 a 480)", example = "30")
        @NotNull(message = "La duración es obligatoria")
        @Min(value = 5, message = "La duración mínima es de 5 minutos")
        @Max(value = 480, message = "La duración máxima es de 480 minutos")
        Integer duracionMinutos,

        @Schema(description = "Precio en pesos (de 0.01 a 100,000.00)", example = "150.00")
        @NotNull(message = "El precio es obligatorio")
        @DecimalMin(value = "0.01", message = "El precio debe ser mayor a 0")
        @DecimalMax(value = "100000.00", message = "El precio no puede pasar de 100,000 pesos")
        @Digits(integer = 6, fraction = 2, message = "El precio admite hasta 2 decimales")
        BigDecimal precio
) {
}