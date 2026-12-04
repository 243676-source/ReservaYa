package com.reservaya.backend.repository;

import com.reservaya.backend.entity.Servicio;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ServicioRepository extends JpaRepository<Servicio, Long> {

    List<Servicio> findByNegocioIdOrderByNombreAsc(Long negocioId);
}