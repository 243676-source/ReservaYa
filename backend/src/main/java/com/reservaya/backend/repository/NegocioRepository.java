package com.reservaya.backend.repository;

import com.reservaya.backend.entity.Negocio;
import com.reservaya.backend.entity.Usuario;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface NegocioRepository extends JpaRepository<Negocio, Long> {

    Page<Negocio> findByPropietario(Usuario propietario, Pageable pageable);

    Optional<Negocio> findBySlug(String slug);

    boolean existsBySlug(String slug);

    List<Negocio> findBySlugIsNull();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select n from Negocio n where n.id = :id")
    Optional<Negocio> findByIdParaActualizar(@Param("id") Long id);
}