package com.reservaya.backend.client;

import com.reservaya.backend.exception.ApiException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class NominatimClient {

    private static final Logger log = LoggerFactory.getLogger(NominatimClient.class);
    private static final long INTERVALO_MINIMO_MS = 1100;

    private final WebClient webClient;
    private final Map<String, NominatimResultado> cache = new ConcurrentHashMap<>();
    private long ultimaLlamada = 0;

    public NominatimClient(WebClient nominatimWebClient) {
        this.webClient = nominatimWebClient;
    }

    public Optional<NominatimResultado> buscar(String direccion) {
        String clave = direccion.trim().toLowerCase();

        NominatimResultado guardado = cache.get(clave);
        if (guardado != null) {
            return Optional.of(guardado);
        }

        esperarTurno();
        log.info("Consultando Nominatim: {}", direccion.trim());

        List<NominatimResultado> resultados;
        try {
            resultados = webClient.get()
                    .uri(uri -> uri.path("/search")
                            .queryParam("q", "{q}")
                            .queryParam("format", "jsonv2")
                            .queryParam("limit", 1)
                            .build(direccion.trim()))
                    .retrieve()
                    .bodyToMono(new ParameterizedTypeReference<List<NominatimResultado>>() {
                    })
                    .timeout(Duration.ofSeconds(8))
                    .block();
        } catch (RuntimeException e) {
            log.warn("Falló la consulta a Nominatim: {}", e.getMessage());
            throw ApiException.servicioExterno("GEOCODING_UNAVAILABLE",
                    "No se pudo consultar el servicio de geocodificación. Intenta más tarde o envía las coordenadas manualmente.");
        }

        if (resultados == null || resultados.isEmpty()) {
            return Optional.empty();
        }
        NominatimResultado primero = resultados.get(0);
        cache.put(clave, primero);
        return Optional.of(primero);
    }

    private synchronized void esperarTurno() {
        long espera = INTERVALO_MINIMO_MS - (System.currentTimeMillis() - ultimaLlamada);
        if (espera > 0) {
            try {
                Thread.sleep(espera);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
        ultimaLlamada = System.currentTimeMillis();
    }
}