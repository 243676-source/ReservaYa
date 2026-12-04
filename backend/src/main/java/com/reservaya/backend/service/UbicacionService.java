package com.reservaya.backend.service;

import com.reservaya.backend.client.NominatimClient;
import com.reservaya.backend.client.NominatimResultado;
import com.reservaya.backend.dto.UbicacionResponse;
import com.reservaya.backend.exception.ApiException;
import org.springframework.stereotype.Service;

@Service
public class UbicacionService {

    private final NominatimClient nominatimClient;

    public UbicacionService(NominatimClient nominatimClient) {
        this.nominatimClient = nominatimClient;
    }

    public UbicacionResponse geocodificar(String direccion) {
        if (direccion == null || direccion.isBlank()) {
            throw ApiException.solicitudInvalida("INVALID_ADDRESS", "La dirección es obligatoria.");
        }

        NominatimResultado resultado = nominatimClient.buscar(direccion)
                .orElseThrow(() -> ApiException.noEncontrado("ADDRESS_NOT_FOUND",
                        "No se encontró ninguna ubicación para la dirección indicada."));

        if (resultado.lat() == null || resultado.lon() == null) {
            throw ApiException.servicioExterno("GEOCODING_INVALID_RESPONSE",
                    "El servicio de geocodificación devolvió una respuesta incompleta.");
        }
        try {
            return new UbicacionResponse(
                    resultado.displayName(),
                    Double.parseDouble(resultado.lat()),
                    Double.parseDouble(resultado.lon()));
        } catch (NumberFormatException e) {
            throw ApiException.servicioExterno("GEOCODING_INVALID_RESPONSE",
                    "El servicio de geocodificación devolvió una respuesta inesperada.");
        }
    }
}