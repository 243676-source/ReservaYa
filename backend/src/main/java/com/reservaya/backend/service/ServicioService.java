package com.reservaya.backend.service;

import com.reservaya.backend.dto.ServicioRequest;
import com.reservaya.backend.dto.ServicioResponse;
import com.reservaya.backend.entity.Negocio;
import com.reservaya.backend.entity.Servicio;
import com.reservaya.backend.exception.ApiException;
import com.reservaya.backend.repository.NegocioRepository;
import com.reservaya.backend.repository.ServicioRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.reservaya.backend.repository.CitaRepository;

import java.util.List;

@Service
public class ServicioService {

       private final ServicioRepository servicioRepository;
    private final NegocioRepository negocioRepository;
    private final CitaRepository citaRepository;

    public ServicioService(ServicioRepository servicioRepository,
                           NegocioRepository negocioRepository,
                           CitaRepository citaRepository) {
        this.servicioRepository = servicioRepository;
        this.negocioRepository = negocioRepository;
        this.citaRepository = citaRepository;
    }

    @Transactional(readOnly = true)
    public List<ServicioResponse> listarPorNegocio(Long negocioId) {
        if (!negocioRepository.existsById(negocioId)) {
            throw ApiException.noEncontrado("BUSINESS_NOT_FOUND", "El negocio no existe.");
        }
        return servicioRepository.findByNegocioIdOrderByNombreAsc(negocioId).stream()
                .map(ServicioResponse::de)
                .toList();
    }

    @Transactional
    public ServicioResponse crear(Long negocioId, String correo, ServicioRequest req) {
        Negocio negocio = negocioRepository.findById(negocioId)
                .orElseThrow(() -> ApiException.noEncontrado("BUSINESS_NOT_FOUND", "El negocio no existe."));
        validarPropietario(negocio, correo);

        Servicio servicio = new Servicio();
        servicio.setNegocio(negocio);
        aplicarDatos(servicio, req);
        return ServicioResponse.de(servicioRepository.save(servicio));
    }

    @Transactional
    public ServicioResponse actualizar(Long id, String correo, ServicioRequest req) {
        Servicio servicio = buscarServicio(id);
        validarPropietario(servicio.getNegocio(), correo);
        aplicarDatos(servicio, req);
        return ServicioResponse.de(servicioRepository.save(servicio));
    }

        @Transactional
    public void eliminar(Long id, String correo) {
        Servicio servicio = buscarServicio(id);
        validarPropietario(servicio.getNegocio(), correo);
        if (citaRepository.existsByServicio_Id(id)) {
            throw ApiException.conflicto("SERVICE_HAS_APPOINTMENTS", "Servicio con citas",
                    "No se puede eliminar un servicio que ya tiene citas registradas.");
        }
        servicioRepository.delete(servicio);
    }


    private void aplicarDatos(Servicio servicio, ServicioRequest req) {
        servicio.setNombre(req.nombre().trim());
        servicio.setDescripcion(req.descripcion());
        servicio.setDuracionMinutos(req.duracionMinutos());
        servicio.setPrecio(req.precio());
    }

    private Servicio buscarServicio(Long id) {
        return servicioRepository.findById(id)
                .orElseThrow(() -> ApiException.noEncontrado("SERVICE_NOT_FOUND", "El servicio no existe."));
    }

    private void validarPropietario(Negocio negocio, String correo) {
        if (!negocio.getPropietario().getCorreoElectronico().equals(correo)) {
            throw ApiException.prohibido("No eres el propietario de este negocio.");
        }
    }
}