package com.reservaya.backend.unit;

import com.reservaya.backend.util.SlugUtil;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SlugUtilTest {

    @Test
    void quitaAcentosEspaciosYSimbolos() {
        assertEquals("barberia-la-marimba", SlugUtil.base("Barbería La Marimba"));
        assertEquals("spa-zen-chiapas", SlugUtil.base("  Spa  Zen — Chiapas!! "));
        assertEquals("cafe-nino", SlugUtil.base("Café Niño"));
    }

    @Test
    void noDejaPasarCaracteresPeligrososParaUnaUrl() {
        assertEquals("script-alert-1-script", SlugUtil.base("<script>alert(1)</script>"));
        assertEquals("etc-passwd", SlugUtil.base("../../etc/passwd"));
    }

    @Test
    void nombreSinLetrasNiNumerosUsaUnValorPorDefecto() {
        assertEquals("negocio", SlugUtil.base("¡¿?!"));
        assertEquals("negocio", SlugUtil.base(null));
    }

    @Test
    void respetaElLargoMaximo() {
        String slug = SlugUtil.base("a".repeat(200));
        assertTrue(slug.length() <= SlugUtil.LARGO_MAXIMO);
    }
}
