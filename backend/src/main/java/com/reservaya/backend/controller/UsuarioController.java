package com.reservaya.backend.controller;

import com.reservaya.backend.dto.ActualizarPerfilRequest;
import com.reservaya.backend.dto.ErrorEstandar;
import com.reservaya.backend.dto.RegistroUsuarioRequest;
import com.reservaya.backend.dto.RespuestaApi;
import com.reservaya.backend.dto.UsuarioResponse;
import com.reservaya.backend.service.UsuarioService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/usuarios")
@Tag(name = "Usuarios", description = "Registro de cuenta y gestión del perfil del usuario autenticado")
public class UsuarioController {

    private static final String PROBLEMA = "application/problem+json";

    private final UsuarioService usuarioService;

    public UsuarioController(UsuarioService usuarioService) {
        this.usuarioService = usuarioService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Registro de un nuevo usuario",
            description = "Crea una cuenta de cliente o de proveedor. Endpoint público: no requiere token. "
                    + "La contraseña se guarda cifrada con BCrypt.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Usuario creado correctamente",
                    useReturnTypeSchema = true),
            @ApiResponse(responseCode = "400", description = "Datos de entrada no válidos",
                    content = @Content(mediaType = PROBLEMA, schema = @Schema(implementation = ErrorEstandar.class))),
            @ApiResponse(responseCode = "409", description = "El correo ya está registrado",
                    content = @Content(mediaType = PROBLEMA, schema = @Schema(implementation = ErrorEstandar.class))),
            @ApiResponse(responseCode = "500", description = "Error interno del servidor",
                    content = @Content(mediaType = PROBLEMA, schema = @Schema(implementation = ErrorEstandar.class)))
    })
    public RespuestaApi<UsuarioResponse> registrar(@Valid @RequestBody RegistroUsuarioRequest request) {
        return RespuestaApi.ok(usuarioService.registrar(request));
    }

    @GetMapping("/perfil")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Consultar el perfil del usuario autenticado",
            description = "Devuelve los datos del usuario dueño del token. Requiere Authorization: Bearer.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Perfil del usuario", useReturnTypeSchema = true),
            @ApiResponse(responseCode = "401", description = "Token ausente, inválido o vencido",
                    content = @Content(mediaType = PROBLEMA, schema = @Schema(implementation = ErrorEstandar.class))),
            @ApiResponse(responseCode = "404", description = "El usuario ya no existe",
                    content = @Content(mediaType = PROBLEMA, schema = @Schema(implementation = ErrorEstandar.class))),
            @ApiResponse(responseCode = "500", description = "Error interno del servidor",
                    content = @Content(mediaType = PROBLEMA, schema = @Schema(implementation = ErrorEstandar.class)))
    })
    public RespuestaApi<UsuarioResponse> perfil(Authentication authentication) {
        return RespuestaApi.ok(usuarioService.obtenerPerfil(authentication.getName()));
    }

    @PutMapping("/perfil")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Actualizar el perfil del usuario autenticado",
            description = "Modifica el nombre completo. Requiere Authorization: Bearer.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Perfil actualizado", useReturnTypeSchema = true),
            @ApiResponse(responseCode = "400", description = "Datos de entrada no válidos",
                    content = @Content(mediaType = PROBLEMA, schema = @Schema(implementation = ErrorEstandar.class))),
            @ApiResponse(responseCode = "401", description = "Token ausente, inválido o vencido",
                    content = @Content(mediaType = PROBLEMA, schema = @Schema(implementation = ErrorEstandar.class))),
            @ApiResponse(responseCode = "500", description = "Error interno del servidor",
                    content = @Content(mediaType = PROBLEMA, schema = @Schema(implementation = ErrorEstandar.class)))
    })
    public RespuestaApi<UsuarioResponse> actualizarPerfil(Authentication authentication,
                                                          @Valid @RequestBody ActualizarPerfilRequest req) {
        return RespuestaApi.ok(usuarioService.actualizarPerfil(authentication.getName(), req));
    }

    @DeleteMapping("/perfil")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Eliminar la cuenta del usuario autenticado",
            description = "Borrado lógico: la cuenta queda inactiva y ya no puede iniciar sesión.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Cuenta desactivada (sin cuerpo)", content = @Content),
            @ApiResponse(responseCode = "401", description = "Token ausente, inválido o vencido",
                    content = @Content(mediaType = PROBLEMA, schema = @Schema(implementation = ErrorEstandar.class))),
            @ApiResponse(responseCode = "500", description = "Error interno del servidor",
                    content = @Content(mediaType = PROBLEMA, schema = @Schema(implementation = ErrorEstandar.class)))
    })
    public void eliminarCuenta(Authentication authentication) {
        usuarioService.eliminarCuenta(authentication.getName());
    }
}