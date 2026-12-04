package com.reservaya.backend.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Respuesta con un mensaje informativo")
public record MensajeResponse(
        @Schema(example = "Si el correo está registrado, te enviamos un código.") String mensaje
) {
}
