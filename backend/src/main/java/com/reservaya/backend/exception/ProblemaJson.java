package com.reservaya.backend.exception;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;

import java.io.IOException;
import java.time.Instant;

public final class ProblemaJson {

    private ProblemaJson() {
    }

    public static void escribir(HttpServletRequest request, HttpServletResponse response,
                                HttpStatus status, String titulo, String detalle, String code) throws IOException {
        String json = "{"
                + "\"type\":\"https://api.reservaya.com/errors/" + code.toLowerCase().replace('_', '-') + "\","
                + "\"title\":\"" + escapar(titulo) + "\","
                + "\"status\":" + status.value() + ","
                + "\"detail\":\"" + escapar(detalle) + "\","
                + "\"instance\":\"" + escapar(request.getRequestURI()) + "\","
                + "\"code\":\"" + code + "\","
                + "\"timestamp\":\"" + Instant.now() + "\""
                + "}";

        response.setStatus(status.value());
        response.setContentType("application/problem+json");
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write(json);
    }

    private static String escapar(String texto) {
        return texto.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}