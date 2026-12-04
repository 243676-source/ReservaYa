package com.reservaya.backend.controller;

import com.reservaya.backend.dto.ErrorEstandar;
import com.reservaya.backend.dto.LoginRequest;
import com.reservaya.backend.dto.RespuestaApi;
import com.reservaya.backend.dto.TokenResponse;
import com.reservaya.backend.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/sesiones")
@Tag(name = "Sesiones", description = "Inicio de sesión y emisión del token JWT")
public class SesionController {

    private static final String PROBLEMA = "application/problem+json";

    private final AuthService authService;

    public SesionController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping
    @Operation(summary = "Iniciar sesión",
            description = "Valida el correo y la contraseña y devuelve un access token JWT (Bearer) que dura "
                    + "15 minutos y un refresh token para renovarlo. Endpoint público: no requiere token.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Inicio de sesión correcto", useReturnTypeSchema = true),
            @ApiResponse(responseCode = "400", description = "Datos de entrada no válidos",
                    content = @Content(mediaType = PROBLEMA, schema = @Schema(implementation = ErrorEstandar.class))),
            @ApiResponse(responseCode = "401", description = "Correo o contraseña incorrectos",
                    content = @Content(mediaType = PROBLEMA, schema = @Schema(implementation = ErrorEstandar.class))),
            @ApiResponse(responseCode = "403", description = "La cuenta no está activa",
                    content = @Content(mediaType = PROBLEMA, schema = @Schema(implementation = ErrorEstandar.class))),
            @ApiResponse(responseCode = "500", description = "Error interno del servidor",
                    content = @Content(mediaType = PROBLEMA, schema = @Schema(implementation = ErrorEstandar.class)))
    })
    public RespuestaApi<TokenResponse> iniciarSesion(@Valid @RequestBody LoginRequest req) {
        return RespuestaApi.ok(authService.login(req));
    }

    @DeleteMapping("/actual")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Cerrar sesión",
            description = "Invalida el access token actual y revoca todos los refresh tokens del usuario.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Sesión cerrada", content = @Content),
            @ApiResponse(responseCode = "401", description = "Token ausente, inválido o vencido",
                    content = @Content(mediaType = PROBLEMA, schema = @Schema(implementation = ErrorEstandar.class)))
    })
    public void cerrarSesion(Authentication authentication, HttpServletRequest request) {
        String encabezado = request.getHeader(HttpHeaders.AUTHORIZATION);
        String token = encabezado != null && encabezado.startsWith("Bearer ") ? encabezado.substring(7) : null;
        authService.cerrarSesion(authentication.getName(), token);
    }
}
