package com.reservaya.backend.config;

import com.reservaya.backend.entity.EstadoUsuario;
import com.reservaya.backend.entity.Negocio;
import com.reservaya.backend.entity.Rol;
import com.reservaya.backend.entity.Servicio;
import com.reservaya.backend.entity.Usuario;
import com.reservaya.backend.repository.NegocioRepository;
import com.reservaya.backend.repository.ServicioRepository;
import com.reservaya.backend.repository.UsuarioRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalTime;

@Component
public class DatosDemo implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DatosDemo.class);

    private static final String CORREO_PROVEEDOR = "proveedor.demo@reservaya.com";
    private static final String CORREO_CLIENTE = "cliente.demo@reservaya.com";
    private static final String PASSWORD_DEMO = "DemoPassword123!";

    private final UsuarioRepository usuarioRepository;
    private final NegocioRepository negocioRepository;
    private final ServicioRepository servicioRepository;
    private final PasswordEncoder passwordEncoder;
    private final boolean habilitado;

    public DatosDemo(UsuarioRepository usuarioRepository,
                     NegocioRepository negocioRepository,
                     ServicioRepository servicioRepository,
                     PasswordEncoder passwordEncoder,
                     @Value("${app.seed.enabled:false}") boolean habilitado) {
        this.usuarioRepository = usuarioRepository;
        this.negocioRepository = negocioRepository;
        this.servicioRepository = servicioRepository;
        this.passwordEncoder = passwordEncoder;
        this.habilitado = habilitado;
    }

    @Override
    public void run(String... args) {
        if (!habilitado) {
            return;
        }
        if (usuarioRepository.existsByCorreoElectronico(CORREO_PROVEEDOR)) {
            log.info("Los datos de demostración ya estaban cargados.");
            return;
        }

        Usuario proveedor = crearUsuario("Proveedor Demo", CORREO_PROVEEDOR, Rol.ROLE_ADMIN);
        crearUsuario("Cliente Demo", CORREO_CLIENTE, Rol.ROLE_USER);

        Negocio barberia = crearNegocio(proveedor, "Barbería La Marimba", "barbería",
                "Cortes clásicos y modernos", "Av. Central 123, Tuxtla Gutiérrez, Chiapas",
                16.7532, -93.1158, "9611234567", 9, 19);
        crearServicio(barberia, "Corte de cabello", "Corte clásico con máquina y tijera", 30, "150.00");
        crearServicio(barberia, "Arreglo de barba", "Perfilado y recorte de barba", 20, "80.00");
        crearServicio(barberia, "Corte y barba", "Combo completo", 45, "200.00");

        Negocio spa = crearNegocio(proveedor, "Spa Zen Chiapas", "spa",
                "Masajes y relajación", "Blvd. Belisario Domínguez 1500, Tuxtla Gutiérrez, Chiapas",
                16.7601, -93.1204, "9619876543", 10, 20);
        crearServicio(spa, "Masaje relajante", "Masaje de cuerpo completo", 60, "450.00");
        crearServicio(spa, "Facial hidratante", "Limpieza e hidratación facial", 45, "320.00");

        Negocio consultorio = crearNegocio(proveedor, "Consultorio Dental Sonrisa", "consultorio",
                "Odontología general", "Calle Central Sur 456, Tuxtla Gutiérrez, Chiapas",
                16.7455, -93.1103, "9615551234", 9, 18);
        crearServicio(consultorio, "Limpieza dental", "Profilaxis y revisión", 40, "500.00");
        crearServicio(consultorio, "Consulta general", "Valoración y diagnóstico", 30, "300.00");

        Negocio taller = crearNegocio(proveedor, "Taller Mecánico Rápido", "taller",
                "Servicio y mantenimiento de autos", "Libramiento Norte 800, Tuxtla Gutiérrez, Chiapas",
                16.7712, -93.1301, "9612223344", 8, 17);
        crearServicio(taller, "Cambio de aceite", "Aceite y filtro", 45, "650.00");
        crearServicio(taller, "Revisión de frenos", "Diagnóstico y ajuste", 60, "400.00");

        log.info("Datos de demostración cargados. Usuarios: {} (proveedor) y {} (cliente).",
                CORREO_PROVEEDOR, CORREO_CLIENTE);
    }

    private Usuario crearUsuario(String nombre, String correo, Rol rol) {
        Usuario usuario = new Usuario();
        usuario.setNombreCompleto(nombre);
        usuario.setCorreoElectronico(correo);
        usuario.setPasswordHash(passwordEncoder.encode(PASSWORD_DEMO));
        usuario.setRol(rol);
        usuario.setEstado(EstadoUsuario.ACTIVO);
        return usuarioRepository.save(usuario);
    }

    private Negocio crearNegocio(Usuario propietario, String nombre, String categoria, String descripcion,
                                 String direccion, double latitud, double longitud, String telefono,
                                 int horaApertura, int horaCierre) {
        Negocio negocio = new Negocio();
        negocio.setPropietario(propietario);
        negocio.setNombre(nombre);
        negocio.setCategoria(categoria);
        negocio.setDescripcion(descripcion);
        negocio.setDireccion(direccion);
        negocio.setLatitud(latitud);
        negocio.setLongitud(longitud);
        negocio.setTelefono(telefono);
        negocio.setHoraApertura(LocalTime.of(horaApertura, 0));
        negocio.setHoraCierre(LocalTime.of(horaCierre, 0));
        return negocioRepository.save(negocio);
    }

    private void crearServicio(Negocio negocio, String nombre, String descripcion, int minutos, String precio) {
        Servicio servicio = new Servicio();
        servicio.setNegocio(negocio);
        servicio.setNombre(nombre);
        servicio.setDescripcion(descripcion);
        servicio.setDuracionMinutos(minutos);
        servicio.setPrecio(new BigDecimal(precio));
        servicioRepository.save(servicio);
    }
}