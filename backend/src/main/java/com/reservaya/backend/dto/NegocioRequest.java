package com.reservaya.backend.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalTime;

@Schema(description = "Datos para crear o actualizar un negocio")
public record NegocioRequest(

        @Schema(description = "Nombre del negocio", example = "Barbería El Corte")
        @NotBlank(message = "El nombre es obligatorio")
        @Size(max = 120, message = "El nombre no puede pasar de 120 caracteres")
        @Pattern(regexp = Patrones.NOMBRE_NEGOCIO,
                message = "El nombre solo puede contener letras, números y los signos . , ' & ( ) # -")
        String nombre,

        @Schema(description = "Descripción corta", example = "Cortes clásicos y modernos")
        @Size(max = 500, message = "La descripción no puede pasar de 500 caracteres")
        @Pattern(regexp = Patrones.TEXTO_LIBRE, message = "La descripción no puede contener los signos < ni >")
        String descripcion,

        @Schema(description = "Categoría del negocio (solo letras)", example = "barbería")
        @NotBlank(message = "La categoría es obligatoria")
        @Size(max = 60, message = "La categoría no puede pasar de 60 caracteres")
        @Pattern(regexp = Patrones.CATEGORIA, message = "La categoría solo puede contener letras, espacios y guiones")
        String categoria,

        @Schema(description = "Dirección completa", example = "Av. Central 123, Tuxtla Gutiérrez, Chiapas")
        @NotBlank(message = "La dirección es obligatoria")
        @Size(max = 250, message = "La dirección no puede pasar de 250 caracteres")
        @Pattern(regexp = Patrones.DIRECCION,
                message = "La dirección solo puede contener letras, números y los signos . , # / -")
        String direccion,

        @Schema(description = "Opcional. Si no se envía, se obtiene con Nominatim a partir de la dirección",
                example = "16.7528")
        @DecimalMin(value = "-90.0", message = "La latitud debe estar entre -90 y 90")
        @DecimalMax(value = "90.0", message = "La latitud debe estar entre -90 y 90")
        Double latitud,

        @Schema(description = "Opcional. Debe enviarse junto con la latitud", example = "-93.1152")
        @DecimalMin(value = "-180.0", message = "La longitud debe estar entre -180 y 180")
        @DecimalMax(value = "180.0", message = "La longitud debe estar entre -180 y 180")
        Double longitud,

        @Schema(description = "Teléfono de 10 dígitos, sin espacios ni signos", example = "9611234567")
        @Pattern(regexp = Patrones.TELEFONO, message = "El teléfono debe tener exactamente 10 dígitos")
        String telefono,

        @Schema(type = "string", description = "Hora de apertura (por defecto 09:00)", example = "09:00")
        LocalTime horaApertura,

        @Schema(type = "string", description = "Hora de cierre (por defecto 18:00)", example = "19:00")
        LocalTime horaCierre
) {
}