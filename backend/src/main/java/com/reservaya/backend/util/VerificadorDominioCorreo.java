package com.reservaya.backend.util;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import javax.naming.Context;
import javax.naming.NameNotFoundException;
import javax.naming.NamingException;
import javax.naming.directory.Attribute;
import javax.naming.directory.Attributes;
import javax.naming.directory.DirContext;
import javax.naming.directory.InitialDirContext;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Hashtable;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Comprueba en DNS que el dominio de un correo exista y pueda recibir correo
 * (registro MX, o en su defecto A/AAAA, como indica el RFC 5321).
 * Si el DNS no responde (sin internet, timeout), deja pasar el correo para no bloquear el registro:
 * la verificación con el código OTP sigue confirmando que el buzón es real.
 */
@Component
public class VerificadorDominioCorreo {

    private static final Logger log = LoggerFactory.getLogger(VerificadorDominioCorreo.class);
    private static final int MAX_CACHE = 5_000;

    private record Resultado(boolean valido, Instant expira) {
    }

    private final Map<String, Resultado> cache = new ConcurrentHashMap<>();

    public boolean puedeRecibirCorreo(String correo) {
        int arroba = correo.lastIndexOf('@');
        if (arroba < 0 || arroba == correo.length() - 1) {
            return false;
        }
        String dominio = correo.substring(arroba + 1).trim().toLowerCase();

        Resultado guardado = cache.get(dominio);
        if (guardado != null && guardado.expira().isAfter(Instant.now())) {
            return guardado.valido();
        }

        Boolean consultado = consultar(dominio);
        if (cache.size() > MAX_CACHE) {
            cache.clear();
        }
        if (consultado == null) {
            // DNS no disponible: se deja pasar. Hallazgo de QA (CP-16): antes no se guardaba en caché y cada
            // registro con ese dominio volvía a esperar el timeout (~2 s). Ahora se recuerda 10 minutos.
            cache.put(dominio, new Resultado(true, Instant.now().plus(10, ChronoUnit.MINUTES)));
            return true;
        }
        cache.put(dominio, new Resultado(consultado, Instant.now().plus(consultado ? 24 : 1, ChronoUnit.HOURS)));
        return consultado;
    }

    /** true = acepta correo, false = no existe o no acepta correo, null = no se pudo consultar. */
    private Boolean consultar(String dominio) {
        Hashtable<String, String> env = new Hashtable<>();
        env.put(Context.INITIAL_CONTEXT_FACTORY, "com.sun.jndi.dns.DnsContextFactory");
        env.put("com.sun.jndi.dns.timeout.initial", "1000");
        env.put("com.sun.jndi.dns.timeout.retries", "1");

        DirContext ctx = null;
        try {
            ctx = new InitialDirContext(env);
            Attributes mx = ctx.getAttributes(dominio, new String[]{"MX"});
            Attribute registrosMx = mx.get("MX");
            if (registrosMx != null && registrosMx.size() > 0) {
                // "0 ." es un MX nulo (RFC 7505): el dominio declara que no recibe correo.
                return !(registrosMx.size() == 1 && registrosMx.get().toString().trim().endsWith(" ."));
            }
            Attributes ip = ctx.getAttributes(dominio, new String[]{"A", "AAAA"});
            return ip.get("A") != null || ip.get("AAAA") != null;
        } catch (NameNotFoundException e) {
            return false;
        } catch (NamingException e) {
            log.warn("No se pudo consultar el DNS de {}: {}", dominio, e.getMessage());
            return null;
        } finally {
            if (ctx != null) {
                try {
                    ctx.close();
                } catch (NamingException ignorado) {
                    // nada que hacer
                }
            }
        }
    }
}
