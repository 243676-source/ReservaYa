package com.reservaya.backend.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

@Schema(description = "Solicitud para recuperar la contraseña")
public record RecuperacionPasswordRequest(
        @Schema(description = "Correo de la cuenta", example = "mariana@ejemplo.com")
        @NotBlank(message = "El correo es obligatorio")
        @Size(max = 150, message = "El correo no puede pasar de 150 caracteres")
        @Pattern(regexp = Patrones.CORREO, message = "El correo no tiene un formato válido")
        String correoElectronico
) {
}
