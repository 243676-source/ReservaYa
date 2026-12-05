package com.reservaya.backend.security;

import com.reservaya.backend.entity.Usuario;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.MalformedJwtException;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.Date;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class JwtService {

    private final SecretKey clave;
    private final long minutosExpiracion;

    /** jti de access tokens invalidados al cerrar sesión, con el momento en que expiran. */
    private final Map<String, Instant> revocados = new ConcurrentHashMap<>();

    public JwtService(@Value("${app.jwt.secret}") String secreto,
                      @Value("${app.jwt.expiration-minutes}") long minutosExpiracion) {
        byte[] bytes = secreto.getBytes(StandardCharsets.UTF_8);
        if (bytes.length < 32) {
            throw new IllegalStateException("JWT_SECRET debe tener al menos 32 caracteres");
        }
        this.clave = Keys.hmacShaKeyFor(bytes);
        this.minutosExpiracion = minutosExpiracion;
    }

    public String generarToken(Usuario usuario) {
        Instant ahora = Instant.now();
        return Jwts.builder()
                .id(UUID.randomUUID().toString())
                .subject(usuario.getCorreoElectronico())
                .claim("rol", usuario.getRol().name())
                .issuedAt(Date.from(ahora))
                .expiration(Date.from(ahora.plus(minutosExpiracion, ChronoUnit.MINUTES)))
                .signWith(clave)
                .compact();
    }

    public Claims leer(String token) {
        validarFormatoCanonico(token);
        return Jwts.parser()
                .verifyWith(clave)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    /**
     * Hallazgo de QA (CP-21): el decodificador Base64URL de la librería ignora los bits sobrantes, así que
     * un token con un carácter extra al final de la firma se aceptaba. Aquí se exige que cada parte del
     * token esté en Base64URL canónico (decodificar y volver a codificar debe dar exactamente lo mismo).
     */
    private static void validarFormatoCanonico(String token) {
        String[] partes = token == null ? new String[0] : token.split("\\.", -1);
        if (partes.length != 3) {
            throw new MalformedJwtException("El token no tiene tres partes.");
        }
        for (String parte : partes) {
            try {
                byte[] bytes = Base64.getUrlDecoder().decode(parte);
                if (!Base64.getUrlEncoder().withoutPadding().encodeToString(bytes).equals(parte)) {
                    throw new MalformedJwtException("El token no está en Base64URL canónico.");
                }
            } catch (IllegalArgumentException e) {
                throw new MalformedJwtException("El token no está en Base64URL válido.", e);
            }
        }
    }

    public String extraerCorreo(String token) {
        return leer(token).getSubject();
    }

    /** Invalida un access token hasta que expire (cerrar sesión). */
    public void revocar(String token) {
        Claims claims = leer(token);
        if (claims.getId() != null && claims.getExpiration() != null) {
            revocados.put(claims.getId(), claims.getExpiration().toInstant());
        }
        Instant ahora = Instant.now();
        revocados.entrySet().removeIf(e -> e.getValue().isBefore(ahora));
    }

    public boolean estaRevocado(Claims claims) {
        return claims.getId() != null && revocados.containsKey(claims.getId());
    }

    public long getSegundosExpiracion() {
        return minutosExpiracion * 60;
    }
}
