package com.reservaya.backend.service;

import com.reservaya.backend.dto.CitaRequest;
import com.reservaya.backend.dto.CitaResponse;
import com.reservaya.backend.dto.ReprogramarCitaRequest;
import com.reservaya.backend.entity.Cita;
import com.reservaya.backend.entity.EstadoCita;
import com.reservaya.backend.entity.Negocio;
import com.reservaya.backend.entity.Rol;
import com.reservaya.backend.entity.Servicio;
import com.reservaya.backend.entity.Usuario;
import com.reservaya.backend.exception.ApiException;
import com.reservaya.backend.repository.CitaRepository;
import com.reservaya.backend.repository.ServicioRepository;
import com.reservaya.backend.repository.UsuarioRepository;
import com.reservaya.backend.repository.NegocioRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

@Service
public class CitaService {

    private static final List<EstadoCita> ESTADOS_ACTIVOS = List.of(EstadoCita.PENDIENTE, EstadoCita.CONFIRMADA);
    private static final int DIAS_MAXIMOS_ANTICIPACION = 90;

    private final CitaRepository citaRepository;
    private final UsuarioRepository usuarioRepository;
    private final ServicioRepository servicioRepository;
    private final NegocioRepository negocioRepository;
    private final ZoneId zona;

    public CitaService(CitaRepository citaRepository,
                       UsuarioRepository usuarioRepository,
                       ServicioRepository servicioRepository,
                       NegocioRepository negocioRepository,
                       @Value("${app.timezone:America/Mexico_City}") String zona) {
        this.citaRepository = citaRepository;
        this.usuarioRepository = usuarioRepository;
        this.servicioRepository = servicioRepository;
        this.negocioRepository = negocioRepository;
        this.zona = ZoneId.of(zona);
    }

    @Transactional
    public CitaResponse crear(String correo, CitaRequest req) {
        Usuario usuario = buscarUsuario(correo);
        Servicio servicio = servicioRepository.findById(req.servicioId())
                .orElseThrow(() -> ApiException.noEncontrado("SERVICE_NOT_FOUND", "El servicio no existe."));

        LocalDateTime inicio = req.fechaHoraInicio();
        LocalDateTime fin = inicio.plusMinutes(servicio.getDuracionMinutos());
        validarDisponibilidad(bloquearNegocio(servicio.getNegocio()), inicio, fin, -1L);
        
        Cita cita = new Cita();
        cita.setUsuario(usuario);
        cita.setServicio(servicio);
        cita.setFechaHoraInicio(inicio);
        cita.setFechaHoraFin(fin);
        cita.setEstado(EstadoCita.PENDIENTE);
        cita.setNotas(req.notas());
        return CitaResponse.de(citaRepository.save(cita));
    }

    @Transactional(readOnly = true)
    public Page<CitaResponse> listar(String correo, int page, int limit) {
        Usuario usuario = buscarUsuario(correo);
        Pageable pageable = PageRequest.of(page - 1, limit, Sort.by(Sort.Direction.DESC, "fechaHoraInicio"));

        Page<Cita> citas = usuario.getRol() == Rol.ROLE_ADMIN
                ? citaRepository.findByPropietarioDelNegocio(usuario, pageable)
                : citaRepository.findByUsuario(usuario, pageable);
        return citas.map(CitaResponse::de);
    }

    @Transactional(readOnly = true)
    public CitaResponse obtener(Long id, String correo) {
        Cita cita = buscarCita(id);
        if (!esCliente(cita, correo) && !esDueno(cita, correo)) {
            throw ApiException.prohibido("No tienes acceso a esta cita.");
        }
        return CitaResponse.de(cita);
    }

    @Transactional
    public CitaResponse reprogramar(Long id, String correo, ReprogramarCitaRequest req) {
        Cita cita = buscarCita(id);
        if (!esCliente(cita, correo)) {
            throw ApiException.prohibido("Solo quien agendó la cita puede reprogramarla.");
        }
        if (!ESTADOS_ACTIVOS.contains(cita.getEstado())) {
            throw ApiException.conflicto("INVALID_STATE_TRANSITION", "Estado no válido",
                    "No se puede reprogramar una cita " + cita.getEstado().name().toLowerCase() + ".");
        }

        LocalDateTime inicio = req.fechaHoraInicio();
        LocalDateTime fin = inicio.plusMinutes(cita.getServicio().getDuracionMinutos());
        validarDisponibilidad(bloquearNegocio(cita.getServicio().getNegocio()), inicio, fin, cita.getId());

        cita.setFechaHoraInicio(inicio);
        cita.setFechaHoraFin(fin);
        cita.setEstado(EstadoCita.PENDIENTE);
        return CitaResponse.de(citaRepository.save(cita));
    }

    @Transactional
    public CitaResponse cambiarEstado(Long id, String correo, EstadoCita nuevoEstado) {
        Cita cita = buscarCita(id);
        boolean cliente = esCliente(cita, correo);
        boolean dueno = esDueno(cita, correo);
        if (!cliente && !dueno) {
            throw ApiException.prohibido("No tienes acceso a esta cita.");
        }

        EstadoCita actual = cita.getEstado();
        switch (nuevoEstado) {
            case CONFIRMADA, RECHAZADA -> {
                if (!dueno) {
                    throw ApiException.prohibido("Solo el dueño del negocio puede confirmar o rechazar una cita.");
                }
                if (actual != EstadoCita.PENDIENTE) {
                    throw transicionInvalida(actual, nuevoEstado);
                }
            }
            case CANCELADA -> {
                if (actual != EstadoCita.PENDIENTE && actual != EstadoCita.CONFIRMADA) {
                    throw transicionInvalida(actual, nuevoEstado);
                }
            }
            case PENDIENTE -> throw ApiException.solicitudInvalida("INVALID_STATE",
                    "Una cita no puede regresar al estado PENDIENTE. Para cambiar la fecha, reprográmala.");
            default -> throw transicionInvalida(actual, nuevoEstado);
        }

        cita.setEstado(nuevoEstado);
        return CitaResponse.de(citaRepository.save(cita));
    }

    @Transactional
    public void eliminar(Long id, String correo) {
        Cita cita = buscarCita(id);
        if (!esCliente(cita, correo)) {
            throw ApiException.prohibido("Solo quien agendó la cita puede eliminarla.");
        }
        if (cita.getEstado() == EstadoCita.CONFIRMADA) {
            throw ApiException.conflicto("INVALID_STATE_TRANSITION", "Estado no válido",
                    "Cancela la cita antes de eliminarla.");
        }
        citaRepository.delete(cita);
    }


    @Transactional(readOnly = true)
    public List<com.reservaya.backend.dto.HorarioOcupadoResponse> horariosOcupados(Long negocioId, java.time.LocalDate fecha) {
        if (!negocioRepository.existsById(negocioId)) {
            throw ApiException.noEncontrado("BUSINESS_NOT_FOUND", "El negocio no existe.");
        }
        return citaRepository.findOcupadas(negocioId, ESTADOS_ACTIVOS,
                        fecha.atStartOfDay(), fecha.plusDays(1).atStartOfDay()).stream()
                .map(c -> new com.reservaya.backend.dto.HorarioOcupadoResponse(c.getFechaHoraInicio(), c.getFechaHoraFin()))
                .toList();
    }

    private void validarDisponibilidad(Negocio negocio, LocalDateTime inicio, LocalDateTime fin, Long excluirId) {
        if (!inicio.isAfter(LocalDateTime.now(zona))) {
            throw ApiException.solicitudInvalida("APPOINTMENT_IN_PAST",
                    "No se pueden agendar citas en fechas pasadas.");
        }
        
        if (inicio.isAfter(LocalDateTime.now(zona).plusDays(DIAS_MAXIMOS_ANTICIPACION))) {
            throw ApiException.solicitudInvalida("APPOINTMENT_TOO_FAR",
                    "Solo se pueden agendar citas con un máximo de " + DIAS_MAXIMOS_ANTICIPACION + " días de anticipación.");
        }

        boolean mismoDia = inicio.toLocalDate().equals(fin.toLocalDate());
        boolean dentroDeHorario = mismoDia
                && !inicio.toLocalTime().isBefore(negocio.getHoraApertura())
                && !fin.toLocalTime().isAfter(negocio.getHoraCierre());
        if (!dentroDeHorario) {
            throw ApiException.solicitudInvalida("OUTSIDE_BUSINESS_HOURS",
                    "La cita debe quedar dentro del horario de atención del negocio ("
                            + negocio.getHoraApertura() + " - " + negocio.getHoraCierre() + ").");
        }

        long traslapes = citaRepository.contarTraslapes(negocio.getId(), ESTADOS_ACTIVOS, inicio, fin, excluirId);
        if (traslapes > 0) {
            throw ApiException.conflicto("TIME_SLOT_TAKEN", "Horario no disponible",
                    "Ya existe una cita en ese horario para este negocio.");
        }
    }

    private ApiException transicionInvalida(EstadoCita actual, EstadoCita nuevo) {
        return ApiException.conflicto("INVALID_STATE_TRANSITION", "Estado no válido",
                "No se puede cambiar una cita de " + actual + " a " + nuevo + ".");
    }

    private boolean esCliente(Cita cita, String correo) {
        return cita.getUsuario().getCorreoElectronico().equals(correo);
    }

    private boolean esDueno(Cita cita, String correo) {
        return cita.getServicio().getNegocio().getPropietario().getCorreoElectronico().equals(correo);
    }

    private Usuario buscarUsuario(String correo) {
        return usuarioRepository.findByCorreoElectronico(correo)
                .orElseThrow(() -> ApiException.noEncontrado("USER_NOT_FOUND", "El usuario no existe."));
    }

    private Cita buscarCita(Long id) {
        return citaRepository.findById(id)
                .orElseThrow(() -> ApiException.noEncontrado("APPOINTMENT_NOT_FOUND", "La cita no existe."));
    }

    private Negocio bloquearNegocio(Negocio negocio) {
        return negocioRepository.findByIdParaActualizar(negocio.getId())
                .orElseThrow(() -> ApiException.noEncontrado("BUSINESS_NOT_FOUND", "El negocio no existe."));
    }
}