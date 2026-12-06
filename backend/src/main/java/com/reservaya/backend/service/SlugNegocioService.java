package com.reservaya.backend.service;

import com.reservaya.backend.entity.Negocio;
import com.reservaya.backend.repository.NegocioRepository;
import com.reservaya.backend.util.SlugUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Asigna a cada negocio el slug de su link público (/b/{slug}). El slug se genera una sola vez y no cambia
 * aunque el negocio se renombre, para que los links y códigos QR ya impresos sigan funcionando.
 */
@Service
public class SlugNegocioService {

    private static final Logger log = LoggerFactory.getLogger(SlugNegocioService.class);

    private final NegocioRepository negocioRepository;

    public SlugNegocioService(NegocioRepository negocioRepository) {
        this.negocioRepository = negocioRepository;
    }

    /** Slug libre a partir del nombre: "barberia-la-marimba", y si ya existe "barberia-la-marimba-2", etc. */
    public String slugDisponible(String nombre) {
        String base = SlugUtil.base(nombre);
        String candidato = base;
        for (int n = 2; negocioRepository.existsBySlug(candidato); n++) {
            candidato = base + "-" + n;
        }
        return candidato;
    }

    /** Negocios creados antes de existir el link público (o por los datos demo): se les asigna su slug. */
    @EventListener(ApplicationReadyEvent.class)
    @Transactional
    public void asignarFaltantes() {
        List<Negocio> sinSlug = negocioRepository.findBySlugIsNull();
        for (Negocio negocio : sinSlug) {
            negocio.setSlug(slugDisponible(negocio.getNombre()));
            negocioRepository.saveAndFlush(negocio);
        }
        if (!sinSlug.isEmpty()) {
            log.info("Se asignó link público a {} negocio(s).", sinSlug.size());
        }
    }
}
