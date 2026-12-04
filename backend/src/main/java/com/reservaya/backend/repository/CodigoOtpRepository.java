package com.reservaya.backend.repository;

import com.reservaya.backend.entity.CodigoOtp;
import com.reservaya.backend.entity.PropositoOtp;
import com.reservaya.backend.entity.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface CodigoOtpRepository extends JpaRepository<CodigoOtp, Long> {

    Optional<CodigoOtp> findFirstByUsuarioAndPropositoAndUsadoFalseOrderByIdDesc(Usuario usuario, PropositoOtp proposito);

    @Modifying
    @Query("update CodigoOtp c set c.usado = true where c.usuario = :usuario and c.proposito = :proposito and c.usado = false")
    void invalidarPendientes(@Param("usuario") Usuario usuario, @Param("proposito") PropositoOtp proposito);

    @Modifying
    @Query("delete from CodigoOtp c where c.usuario = :usuario")
    void borrarDeUsuario(@Param("usuario") Usuario usuario);
}
