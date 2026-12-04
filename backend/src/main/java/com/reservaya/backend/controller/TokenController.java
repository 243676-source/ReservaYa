package com.reservaya.backend.controller;

import com.reservaya.backend.dto.RenovarTokenRequest;
import com.reservaya.backend.dto.RespuestaApi;
import com.reservaya.backend.dto.TokenResponse;
import com.reservaya.backend.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/tokens")
@Tag(name = "Sesiones", description = "Inicio de sesión y emisión del token JWT")
public class TokenController {

    private final AuthService authService;

    public TokenController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/renovacion")
    @Operation(summary = "Renovar el access token con un refresh token",
            description = "El refresh token es de un solo uso: se revoca y se devuelve uno nuevo (rotación). "
                    + "Si se reutiliza un refresh token ya revocado, se cierran todas las sesiones del usuario.")
    public RespuestaApi<TokenResponse> renovar(@Valid @RequestBody RenovarTokenRequest req) {
        return RespuestaApi.ok(authService.renovar(req.refreshToken()));
    }
}
