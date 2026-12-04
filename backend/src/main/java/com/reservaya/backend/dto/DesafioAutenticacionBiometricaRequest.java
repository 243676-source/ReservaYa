package com.reservaya.backend.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

@Schema(description = "Solicitud de desafío para iniciar sesión con biometría")
public record DesafioAutenticacionBiometricaRequest(
        @Schema(description = "Opcional. Si se envía, se limitan las credenciales a las de esa cuenta",
                example = "mariana@ejemplo.com")
        @Size(max = 150, message = "El correo no puede pasar de 150 caracteres")
        @Pattern(regexp = Patrones.CORREO, message = "El correo no tiene un formato válido")
        String correoElectronico
) {
}
