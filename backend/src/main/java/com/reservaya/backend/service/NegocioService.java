package com.reservaya.backend.service;

import com.reservaya.backend.dto.NegocioRequest;
import com.reservaya.backend.dto.NegocioResponse;
import com.reservaya.backend.dto.UbicacionResponse;
import com.reservaya.backend.entity.Negocio;
import com.reservaya.backend.entity.Usuario;
import com.reservaya.backend.exception.ApiException;
import com.reservaya.backend.repository.CitaRepository;
import com.reservaya.backend.repository.NegocioRepository;
import com.reservaya.backend.repository.UsuarioRepository;
import com.reservaya.backend.util.GeoUtil;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Service
public class NegocioService {

    private static final LocalTime APERTURA_POR_DEFECTO = LocalTime.of(9, 0);
    private static final LocalTime CIERRE_POR_DEFECTO = LocalTime.of(18, 0);

    private final NegocioRepository negocioRepository;
    private final UsuarioRepository usuarioRepository;
    private final CitaRepository citaRepository;
    private final UbicacionService ubicacionService;
    private final SlugNegocioService slugNegocioService;

    public NegocioService(NegocioRepository negocioRepository,
                          UsuarioRepository usuarioRepository,
                          CitaRepository citaRepository,
                          UbicacionService ubicacionService,
                          SlugNegocioService slugNegocioService) {
        this.negocioRepository = negocioRepository;
        this.usuarioRepository = usuarioRepository;
        this.citaRepository = citaRepository;
        this.ubicacionService = ubicacionService;
        this.slugNegocioService = slugNegocioService;
    }

    @Transactional(readOnly = true)
    public Page<NegocioResponse> listar(int page, int limit) {
        Pageable pageable = PageRequest.of(page - 1, limit, Sort.by("nombre"));
        return negocioRepository.findAll(pageable).map(NegocioResponse::de);
    }

    @Transactional(readOnly = true)
    public Page<NegocioResponse> listarMios(String correo, int page, int limit) {
        Usuario propietario = buscarUsuario(correo);
        Pageable pageable = PageRequest.of(page - 1, limit, Sort.by("nombre"));
        return negocioRepository.findByPropietario(propietario, pageable).map(NegocioResponse::de);
    }

    @Transactional(readOnly = true)
    public NegocioResponse obtener(Long id) {
        return NegocioResponse.de(buscarNegocio(id));
    }

    /** Página pública del negocio (sin iniciar sesión), a la que lleva el link o QR que comparte el dueño. */
    @Transactional(readOnly = true)
    public NegocioResponse obtenerPorSlug(String slug) {
        return negocioRepository.findBySlug(slug)
                .map(NegocioResponse::de)
                .orElseThrow(() -> ApiException.noEncontrado("BUSINESS_NOT_FOUND", "El negocio no existe."));
    }

    @Transactional(readOnly = true)
    public List<NegocioResponse> cercanos(double latitud, double longitud, double radioKm) {
        // Hallazgo de QA (CP-13): NaN no cumple ninguna comparación, así que se colaba como coordenada válida.
        if (!Double.isFinite(latitud) || !Double.isFinite(longitud)
                || latitud < -90 || latitud > 90 || longitud < -180 || longitud > 180) {
            throw ApiException.solicitudInvalida("INVALID_COORDINATES", "Las coordenadas están fuera de rango.");
        }
        if (!Double.isFinite(radioKm) || radioKm <= 0 || radioKm > 100) {
            throw ApiException.solicitudInvalida("INVALID_RADIUS", "El radio debe ser mayor a 0 y máximo 100 km.");
        }

        List<NegocioResponse> resultado = new ArrayList<>();
        for (Negocio negocio : negocioRepository.findAll()) {
            double distancia = GeoUtil.distanciaKm(latitud, longitud, negocio.getLatitud(), negocio.getLongitud());
            if (distancia <= radioKm) {
                resultado.add(NegocioResponse.conDistancia(negocio, distancia));
            }
        }
        resultado.sort(Comparator.comparing(NegocioResponse::distanciaKm));
        return resultado;
    }

    @Transactional
    public NegocioResponse crear(String correo, NegocioRequest req) {
        Negocio negocio = new Negocio();
        negocio.setPropietario(buscarUsuario(correo));
        aplicarDatos(negocio, req);
        negocio.setSlug(slugNegocioService.slugDisponible(negocio.getNombre()));
        return NegocioResponse.de(negocioRepository.save(negocio));
    }

    @Transactional
    public NegocioResponse actualizar(Long id, String correo, NegocioRequest req) {
        Negocio negocio = buscarNegocioDelPropietario(id, correo);
        aplicarDatos(negocio, req);
        return NegocioResponse.de(negocioRepository.save(negocio));
    }

    @Transactional
    public void eliminar(Long id, String correo) {
        Negocio negocio = buscarNegocioDelPropietario(id, correo);
        if (citaRepository.existsByServicio_Negocio_Id(id)) {
            throw ApiException.conflicto("BUSINESS_HAS_APPOINTMENTS", "Negocio con citas",
                    "No se puede eliminar un negocio que ya tiene citas registradas.");
        }
        negocioRepository.delete(negocio);
    }


    private void aplicarDatos(Negocio negocio, NegocioRequest req) {
        LocalTime apertura = req.horaApertura() != null ? req.horaApertura() : APERTURA_POR_DEFECTO;
        LocalTime cierre = req.horaCierre() != null ? req.horaCierre() : CIERRE_POR_DEFECTO;
        if (!apertura.isBefore(cierre)) {
            throw ApiException.solicitudInvalida("INVALID_BUSINESS_HOURS",
                    "La hora de apertura debe ser anterior a la hora de cierre.");
        }
        if ((req.latitud() == null) != (req.longitud() == null)) {
            throw ApiException.solicitudInvalida("INVALID_COORDINATES",
                    "La latitud y la longitud deben enviarse juntas o ninguna.");
        }

        String direccion = req.direccion().trim();
        boolean mandaCoordenadas = req.latitud() != null;

        if (mandaCoordenadas) {
            negocio.setLatitud(req.latitud());
            negocio.setLongitud(req.longitud());
        } else if (negocio.getLatitud() == null || !direccion.equals(negocio.getDireccion())) {
            UbicacionResponse ubicacion = ubicacionService.geocodificar(direccion);
            negocio.setLatitud(ubicacion.latitud());
            negocio.setLongitud(ubicacion.longitud());
        }

        negocio.setNombre(req.nombre().trim());
        negocio.setDescripcion(req.descripcion());
        negocio.setCategoria(req.categoria().trim());
        negocio.setDireccion(direccion);
        negocio.setTelefono(req.telefono());
        negocio.setHoraApertura(apertura);
        negocio.setHoraCierre(cierre);
    }

    private Usuario buscarUsuario(String correo) {
        return usuarioRepository.findByCorreoElectronico(correo)
                .orElseThrow(() -> ApiException.noEncontrado("USER_NOT_FOUND", "El usuario no existe."));
    }

    private Negocio buscarNegocio(Long id) {
        return negocioRepository.findById(id)
                .orElseThrow(() -> ApiException.noEncontrado("BUSINESS_NOT_FOUND", "El negocio no existe."));
    }

    private Negocio buscarNegocioDelPropietario(Long id, String correo) {
        Negocio negocio = buscarNegocio(id);
        if (!negocio.getPropietario().getCorreoElectronico().equals(correo)) {
            throw ApiException.prohibido("No eres el propietario de este negocio.");
        }
        return negocio;
    }
}