package com.reservaya.backend.service;

import com.reservaya.backend.client.NominatimClient;
import com.reservaya.backend.client.NominatimResultado;
import com.reservaya.backend.dto.UbicacionResponse;
import com.reservaya.backend.exception.ApiException;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;

@Service
public class UbicacionService {

    private final NominatimClient nominatimClient;

    public UbicacionService(NominatimClient nominatimClient) {
        this.nominatimClient = nominatimClient;
    }

    /** La coincidencia más relevante. */
    public UbicacionResponse geocodificar(String direccion) {
        return sugerencias(direccion).get(0);
    }

    /** Todas las coincidencias (máx. 5) para que el usuario elija la correcta. */
    public List<UbicacionResponse> sugerencias(String direccion) {
        if (direccion == null || direccion.isBlank()) {
            throw ApiException.solicitudInvalida("INVALID_ADDRESS", "La dirección es obligatoria.");
        }

        List<UbicacionResponse> lista = nominatimClient.buscarVarios(direccion).stream()
                .map(this::convertir)
                .filter(Objects::nonNull)
                .toList();

        if (lista.isEmpty()) {
            throw ApiException.noEncontrado("ADDRESS_NOT_FOUND",
                    "No se encontró ninguna ubicación para la dirección indicada.");
        }
        return lista;
    }

    private UbicacionResponse convertir(NominatimResultado r) {
        if (r.lat() == null || r.lon() == null) {
            return null;
        }
        try {
            return new UbicacionResponse(r.displayName(), Double.parseDouble(r.lat()), Double.parseDouble(r.lon()));
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
