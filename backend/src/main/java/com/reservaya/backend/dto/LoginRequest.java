package com.reservaya.backend.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

@Schema(description = "Credenciales para iniciar sesión")
public record LoginRequest(

        @Schema(description = "Correo con el que se registró el usuario", example = "mariana@ejemplo.com",
                requiredMode = Schema.RequiredMode.REQUIRED)
        @NotBlank(message = "El correo es obligatorio")
        @Email(message = "El correo no tiene un formato válido")
        String correoElectronico,

        @Schema(description = "Contraseña de la cuenta", example = "PasswordSegura123!",
                requiredMode = Schema.RequiredMode.REQUIRED, format = "password")
        @NotBlank(message = "La contraseña es obligatoria")
        String password
) {
}