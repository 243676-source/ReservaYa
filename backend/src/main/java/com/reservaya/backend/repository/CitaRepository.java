package com.reservaya.backend.repository;

import com.reservaya.backend.entity.Cita;
import com.reservaya.backend.entity.EstadoCita;
import com.reservaya.backend.entity.Usuario;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Collection;

public interface CitaRepository extends JpaRepository<Cita, Long> {

    Page<Cita> findByUsuario(Usuario usuario, Pageable pageable);

    @Query("select c from Cita c where c.servicio.negocio.propietario = :propietario")
    Page<Cita> findByPropietarioDelNegocio(@Param("propietario") Usuario propietario, Pageable pageable);

       @Query("select count(c) from Cita c "
            + "where c.servicio.negocio.id = :negocioId "
            + "and c.estado in :estados "
            + "and c.fechaHoraInicio < :fin "
            + "and c.fechaHoraFin > :inicio "
            + "and c.id <> :excluirId")
    long contarTraslapes(@Param("negocioId") Long negocioId,
                         @Param("estados") Collection<EstadoCita> estados,
                         @Param("inicio") LocalDateTime inicio,
                         @Param("fin") LocalDateTime fin,
                         @Param("excluirId") Long excluirId);

    @Query("select c from Cita c "
            + "where c.servicio.negocio.id = :negocioId "
            + "and c.estado in :estados "
            + "and c.fechaHoraInicio < :hasta "
            + "and c.fechaHoraFin > :desde "
            + "order by c.fechaHoraInicio")
    java.util.List<Cita> findOcupadas(@Param("negocioId") Long negocioId,
                                      @Param("estados") Collection<EstadoCita> estados,
                                      @Param("desde") LocalDateTime desde,
                                      @Param("hasta") LocalDateTime hasta);

    boolean existsByServicio_Id(Long servicioId);

    boolean existsByServicio_Negocio_Id(Long negocioId);
}