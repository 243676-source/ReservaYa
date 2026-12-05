package com.reservaya.backend.unit;

import com.reservaya.backend.entity.Rol;
import com.reservaya.backend.entity.Usuario;
import com.reservaya.backend.security.JwtService;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Pruebas unitarias del servicio de tokens JWT. */
class JwtServiceTest {

    private static final String SECRETO = "clave-de-pruebas-ci-no-usar-en-produccion-1234567890";

    private Usuario usuario() {
        Usuario u = new Usuario();
        u.setCorreoElectronico("cliente@reservaya.com");
        u.setRol(Rol.ROLE_USER);
        return u;
    }

    @Test
    void generaUnTokenConCorreoRolYJti() {
        JwtService jwt = new JwtService(SECRETO, 15);
        Claims claims = jwt.leer(jwt.generarToken(usuario()));

        assertThat(claims.getSubject()).isEqualTo("cliente@reservaya.com");
        assertThat(claims.get("rol", String.class)).isEqualTo("ROLE_USER");
        assertThat(claims.getId()).isNotBlank();
        assertThat(jwt.getSegundosExpiracion()).isEqualTo(900);
    }

    @Test
    void unTokenRevocadoQuedaMarcado() {
        JwtService jwt = new JwtService(SECRETO, 15);
        String token = jwt.generarToken(usuario());
        assertThat(jwt.estaRevocado(jwt.leer(token))).isFalse();

        jwt.revocar(token);

        assertThat(jwt.estaRevocado(jwt.leer(token))).isTrue();
    }

    @Test
    void rechazaTokensFirmadosConOtraClave() {
        String ajeno = new JwtService("otra-clave-distinta-de-al-menos-32-caracteres!!", 15).generarToken(usuario());
        JwtService jwt = new JwtService(SECRETO, 15);

        assertThatThrownBy(() -> jwt.leer(ajeno)).isInstanceOf(JwtException.class);
    }

    @Test
    void exigeUnSecretoDeAlMenos32Caracteres() {
        assertThatThrownBy(() -> new JwtService("corto", 15)).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void rechazaUnTokenConUnCaracterExtraEnLaFirma() {
        // Hallazgo de QA (CP-17): antes este token se aceptaba.
        JwtService jwt = new JwtService(SECRETO, 15);
        String token = jwt.generarToken(usuario());

        assertThatThrownBy(() -> jwt.leer(token + "x")).isInstanceOf(JwtException.class);
    }
}
