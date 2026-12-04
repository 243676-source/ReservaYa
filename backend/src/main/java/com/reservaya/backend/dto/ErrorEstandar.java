package com.reservaya.backend.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

@Schema(description = "Error estandarizado (Problem Details, RFC 7807) que devuelve el manejo global de excepciones")
public record ErrorEstandar(

        @Schema(description = "URI que identifica el tipo de error",
                example = "https://api.reservaya.com/errors/user-already-exists")
        String type,

        @Schema(description = "Resumen corto del error", example = "Recurso duplicado")
        String title,

        @Schema(description = "Código de estado HTTP", example = "409")
        int status,

        @Schema(description = "Explicación del error", example = "El correo electrónico ya está registrado.")
        String detail,

        @Schema(description = "Ruta que originó el error", example = "/api/v1/usuarios")
        String instance,

        @Schema(description = "Código interno del error", example = "USER_ALREADY_EXISTS")
        String code,

        @Schema(description = "Momento del error (UTC, ISO-8601)", example = "2026-11-20T01:24:15.220Z")
        String timestamp,

        @Schema(description = "Solo en errores de validación (400): campos que no cumplen las reglas")
        List<CampoInvalido> errors
) {

    @Schema(description = "Campo que no cumplió una validación")
    public record CampoInvalido(

            @Schema(description = "Nombre del campo", example = "password")
            String campo,

            @Schema(description = "Motivo del error", example = "La contraseña debe tener entre 12 y 72 caracteres")
            String mensaje
    ) {
    }
}