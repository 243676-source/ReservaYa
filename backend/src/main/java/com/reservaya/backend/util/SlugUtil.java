package com.reservaya.backend.util;

import java.text.Normalizer;
import java.util.Locale;

/** Convierte un nombre en un identificador apto para URL: "Barbería La Marimba" → "barberia-la-marimba". */
public final class SlugUtil {

    /** Largo máximo de la base del slug; se deja espacio para el sufijo "-2", "-3"… si se repite. */
    public static final int LARGO_MAXIMO = 80;

    private SlugUtil() {
    }

    public static String base(String texto) {
        String sinAcentos = Normalizer.normalize(texto == null ? "" : texto, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");
        String slug = sinAcentos.toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("(^-+)|(-+$)", "");
        if (slug.length() > LARGO_MAXIMO) {
            slug = slug.substring(0, LARGO_MAXIMO).replaceAll("-+$", "");
        }
        return slug.isEmpty() ? "negocio" : slug;
    }
}
