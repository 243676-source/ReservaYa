package com.reservaya.backend.client;

import com.reservaya.backend.exception.ApiException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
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
    public static final int MAX_RESULTADOS = 5;

    private final WebClient webClient;
    private final String codigosPais;
    private final Map<String, List<NominatimResultado>> cache = new ConcurrentHashMap<>();
    private long ultimaLlamada = 0;

    public NominatimClient(WebClient nominatimWebClient,
                           @Value("${app.nominatim.country-codes:}") String codigosPais) {
        this.webClient = nominatimWebClient;
        this.codigosPais = codigosPais == null ? "" : codigosPais.trim();
    }

    /** Primera coincidencia (la más relevante según Nominatim). */
    public Optional<NominatimResultado> buscar(String direccion) {
        return buscarVarios(direccion).stream().findFirst();
    }

    /** Hasta {@value #MAX_RESULTADOS} coincidencias, de la más a la menos relevante. */
    public List<NominatimResultado> buscarVarios(String direccion) {
        String clave = direccion.trim().toLowerCase();

        List<NominatimResultado> guardado = cache.get(clave);
        if (guardado != null) {
            return guardado;
        }

        esperarTurno();
        log.info("Consultando Nominatim: {}", direccion.trim());

        List<NominatimResultado> resultados;
        try {
            resultados = webClient.get()
                    .uri(uri -> {
                        uri.path("/search")
                                .queryParam("q", "{q}")
                                .queryParam("format", "jsonv2")
                                .queryParam("limit", MAX_RESULTADOS)
                                .queryParam("accept-language", "es");
                        if (!codigosPais.isEmpty()) {
                            uri.queryParam("countrycodes", codigosPais);
                        }
                        return uri.build(direccion.trim());
                    })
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

        List<NominatimResultado> lista = resultados == null ? List.of() : List.copyOf(resultados);
        if (!lista.isEmpty()) {
            cache.put(clave, lista);
        }
        return lista;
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
