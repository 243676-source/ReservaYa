package com.reservaya.backend.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

@Schema(description = "Respuesta exitosa estándar de la API: { success, data, meta }")
public record RespuestaApi<T>(

        @Schema(description = "Indica si la operación fue exitosa", example = "true")
        boolean success,

        @Schema(description = "Datos que devuelve la operación")
        T data,

        @Schema(description = "Metadatos de la respuesta")
        Meta meta
) {

    @Schema(description = "Metadatos de la respuesta")
    public record Meta(

            @Schema(description = "Versión de la API", example = "1.0.0")
            String version,

            @Schema(description = "Momento de la respuesta (UTC, ISO-8601)", example = "2026-11-20T01:12:08.629Z")
            String timestamp
    ) {
    }

    public static <T> RespuestaApi<T> ok(T data) {
        return new RespuestaApi<>(true, data, new Meta("1.0.0", Instant.now().toString()));
    }
}