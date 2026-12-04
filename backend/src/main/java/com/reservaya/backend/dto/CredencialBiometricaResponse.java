package com.reservaya.backend.dto;

import com.reservaya.backend.entity.CredencialBiometrica;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

@Schema(description = "Credencial biométrica registrada (sin la clave pública)")
public record CredencialBiometricaResponse(Long id, String nombreDispositivo, Instant creadoEn) {
    public static CredencialBiometricaResponse de(CredencialBiometrica c) {
        return new CredencialBiometricaResponse(c.getId(), c.getNombreDispositivo(), c.getCreadoEn());
    }
}
