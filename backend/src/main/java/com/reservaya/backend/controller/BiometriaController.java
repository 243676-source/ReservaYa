package com.reservaya.backend.controller;

import com.reservaya.backend.dto.ConfirmarRegistroBiometricoRequest;
import com.reservaya.backend.dto.CredencialBiometricaResponse;
import com.reservaya.backend.dto.DesafioAutenticacionBiometricaRequest;
import com.reservaya.backend.dto.DesafioAutenticacionBiometricaResponse;
import com.reservaya.backend.dto.DesafioRegistroBiometricoResponse;
import com.reservaya.backend.dto.RespuestaApi;
import com.reservaya.backend.dto.TokenResponse;
import com.reservaya.backend.dto.ValidarBiometriaRequest;
import com.reservaya.backend.service.BiometriaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/biometria")
@Tag(name = "Biometría", description = "Inicio de sesión con huella, rostro o PIN del dispositivo (WebAuthn / passkeys). "
        + "El dato biométrico nunca sale del dispositivo: solo se guarda la clave pública.")
public class BiometriaController {

    private final BiometriaService biometriaService;

    public BiometriaController(BiometriaService biometriaService) {
        this.biometriaService = biometriaService;
    }

    @PostMapping("/registro/desafio")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Obtener el desafío para registrar biometría en este dispositivo")
    public RespuestaApi<DesafioRegistroBiometricoResponse> desafioRegistro(Authentication authentication) {
        return RespuestaApi.ok(biometriaService.desafioRegistro(authentication.getName()));
    }

    @PostMapping("/registro/confirmacion")
    @ResponseStatus(HttpStatus.CREATED)
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Confirmar el registro biométrico (guarda la clave pública de la credencial)")
    public RespuestaApi<CredencialBiometricaResponse> confirmarRegistro(Authentication authentication,
                                                                        @Valid @RequestBody ConfirmarRegistroBiometricoRequest req) {
        return RespuestaApi.ok(biometriaService.confirmarRegistro(authentication.getName(), req));
    }

    @GetMapping("/credenciales")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Listar los dispositivos con biometría registrada")
    public RespuestaApi<List<CredencialBiometricaResponse>> listar(Authentication authentication) {
        return RespuestaApi.ok(biometriaService.listar(authentication.getName()));
    }

    @DeleteMapping("/credenciales/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Eliminar un dispositivo con biometría registrada")
    public void eliminar(Authentication authentication, @PathVariable Long id) {
        biometriaService.eliminar(authentication.getName(), id);
    }

    @PostMapping("/autenticacion/desafio")
    @Operation(summary = "Obtener el desafío para iniciar sesión con biometría (público)")
    public RespuestaApi<DesafioAutenticacionBiometricaResponse> desafioAutenticacion(
            @Valid @RequestBody(required = false) DesafioAutenticacionBiometricaRequest req) {
        return RespuestaApi.ok(biometriaService.desafioAutenticacion(req == null ? null : req.correoElectronico()));
    }

    @PostMapping("/autenticacion/validacion")
    @Operation(summary = "Validar la firma biométrica e iniciar sesión (público)",
            description = "Verifica la firma del dispositivo con la clave pública guardada y devuelve los tokens.")
    public RespuestaApi<TokenResponse> validar(@Valid @RequestBody ValidarBiometriaRequest req) {
        return RespuestaApi.ok(biometriaService.validar(req));
    }
}
