package com.reservaya.backend.security;

import com.reservaya.backend.exception.ProblemaJson;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class RateLimitFilter extends OncePerRequestFilter {

    private static final long VENTANA_MS = 60_000;
    private static final int MAX_CLAVES = 10_000;
    private static final long TAMANO_MAXIMO_BYTES = 20_000;

    private record Ventana(long inicio, int contador) {
    }

    private record Politica(String nombre, int limite) {
    }

    private final RateLimitSettings settings;
    private final Map<String, Ventana> ventanas = new ConcurrentHashMap<>();

    public RateLimitFilter(RateLimitSettings settings) {
        this.settings = settings;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !request.getRequestURI().startsWith("/api/")
                || "OPTIONS".equalsIgnoreCase(request.getMethod());
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        if (request.getContentLengthLong() > TAMANO_MAXIMO_BYTES) {
            ProblemaJson.escribir(request, response, HttpStatus.valueOf(413), "Cuerpo demasiado grande",
                    "La petición supera el tamaño máximo permitido.", "PAYLOAD_TOO_LARGE");
            return;
        }

        Politica politica = elegirPolitica(request);
        String clave = politica.nombre() + "|" + request.getRemoteAddr();
        long ahora = System.currentTimeMillis();

        Ventana ventana = ventanas.compute(clave, (k, actual) ->
                (actual == null || ahora - actual.inicio() >= VENTANA_MS)
                        ? new Ventana(ahora, 1)
                        : new Ventana(actual.inicio(), actual.contador() + 1));
        limpiarSiHaceFalta(ahora);

        int restantes = Math.max(0, politica.limite() - ventana.contador());
        long segundosParaReinicio = Math.max(1, (ventana.inicio() + VENTANA_MS - ahora + 999) / 1000);

        response.setHeader("RateLimit-Limit", String.valueOf(politica.limite()));
        response.setHeader("RateLimit-Remaining", String.valueOf(restantes));
        response.setHeader("RateLimit-Reset", String.valueOf(segundosParaReinicio));

        if (ventana.contador() > politica.limite()) {
            response.setHeader("Retry-After", String.valueOf(segundosParaReinicio));
            ProblemaJson.escribir(request, response, HttpStatus.TOO_MANY_REQUESTS,
                    "Límite de peticiones excedido",
                    "Has superado el límite de " + politica.limite() + " peticiones por minuto. "
                            + "Inténtalo de nuevo en " + segundosParaReinicio + " segundos.",
                    "RATE_LIMIT_EXCEEDED");
            return;
        }
        filterChain.doFilter(request, response);
    }

    private Politica elegirPolitica(HttpServletRequest request) {
        String ruta = request.getRequestURI().replaceAll("/+$", "");
        boolean esPost = "POST".equalsIgnoreCase(request.getMethod());
        if (esPost && ruta.equals("/api/v1/sesiones")) {
            return new Politica("login", settings.getLogin());
        }
        if (esPost && ruta.equals("/api/v1/usuarios")) {
            return new Politica("registro", settings.getRegistro());
        }
        if (ruta.startsWith("/api/v1/codigos-otp") || ruta.startsWith("/api/v1/contrasenas")) {
            return new Politica("otp", settings.getOtp());
        }
        if (ruta.startsWith("/api/v1/biometria/autenticacion") || ruta.equals("/api/v1/tokens/renovacion")) {
            return new Politica("autenticacion", settings.getLogin() * 2);
        }
        return new Politica("general", settings.getGeneral());
    }

    private void limpiarSiHaceFalta(long ahora) {
        if (ventanas.size() > MAX_CLAVES) {
            ventanas.entrySet().removeIf(e -> ahora - e.getValue().inicio() >= VENTANA_MS);
        }
    }
}