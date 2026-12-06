import { useEffect, useMemo, useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import { conVolver, dinero, fechaLarga, get, hora, post } from '../api.js';
import { useAuth } from '../auth.jsx';
import Alerta from '../components/Alerta.jsx';
import Cargando from '../components/Cargando.jsx';
import EnlaceNegocio from '../components/EnlaceNegocio.jsx';
import Mapa from '../components/Mapa.jsx';
import SelectorHorario from '../components/SelectorHorario.jsx';

/**
 * Detalle de un negocio. Se usa en dos rutas:
 *  - /negocios/:id  dentro de la app (usuario con sesión);
 *  - /b/:slug       link público que comparte el dueño: se ve sin cuenta y, para agendar, pide iniciar
 *                   sesión o registrarse y luego regresa aquí mismo.
 */
export default function NegocioDetalle() {
  const { id, slug } = useParams();
  const { autenticado, cargando, esProveedor, usuario } = useAuth();
  const navigate = useNavigate();
  const [negocio, setNegocio] = useState(null);
  const [servicios, setServicios] = useState([]);
  const [error, setError] = useState(null);
  const [servicio, setServicio] = useState(null);
  const [inicio, setInicio] = useState(null);
  const [notas, setNotas] = useState('');
  const [errorReserva, setErrorReserva] = useState(null);
  const [reservando, setReservando] = useState(false);

  useEffect(() => {
    const carga = slug
      ? get(`/api/v1/negocios/publicos/${encodeURIComponent(slug)}`, { auth: false }).then((d) => [d.negocio, d.servicios])
      : Promise.all([get(`/api/v1/negocios/${id}`), get(`/api/v1/negocios/${id}/servicios`)]);
    carga.then(([n, s]) => {
      setNegocio(n);
      setServicios(s);
      // Si el visitante eligió un servicio antes de iniciar sesión, se conserva al regresar.
      const pendiente = slug && sessionStorage.getItem(`reservaya.servicio.${slug}`);
      if (pendiente) setServicio(s.find((x) => String(x.id) === pendiente) || null);
    }).catch(setError);
  }, [id, slug]);

  // Título de la pestaña con el nombre del negocio ("Barbería La Marimba | ReservaYa").
  useEffect(() => {
    if (!negocio) return undefined;
    const anterior = document.title;
    document.title = `${negocio.nombre} | ReservaYa`;
    return () => { document.title = anterior; };
  }, [negocio]);

  const puntos = useMemo(() => negocio
    ? [{ id: negocio.id, lat: negocio.latitud, lng: negocio.longitud, titulo: negocio.nombre, subtitulo: negocio.direccion }]
    : [], [negocio]);

  if (error) {
    return error.code === 'BUSINESS_NOT_FOUND' && slug
      ? <div className="tarjeta pila"><h1>Este negocio no existe</h1><p className="tenue">Revisa el link o búscalo en <Link to="/negocios">ReservaYa</Link>.</p></div>
      : <Alerta error={error} />;
  }
  if (!negocio || cargando) return <Cargando />;

  const esMio = esProveedor && negocio.propietarioId === usuario?.id;
  const aquiMismo = `/b/${negocio.slug}`;

  const reservar = async () => {
    setErrorReserva(null);
    setReservando(true);
    try {
      await post('/api/v1/citas', { servicioId: servicio.id, fechaHoraInicio: inicio, notas: notas.trim() || null });
      if (slug) sessionStorage.removeItem(`reservaya.servicio.${slug}`);
      navigate('/citas?nueva=1');
    } catch (err) {
      setErrorReserva(err);
      if (err.code === 'TIME_SLOT_TAKEN') setInicio(null);
    } finally {
      setReservando(false);
    }
  };

  return (
    <div className="pila">
      {autenticado && <Link to="/negocios" className="volver">← Negocios</Link>}
      <div className="detalle">
        <div className="pila">
          <header>
            <span className="chip">{negocio.categoria}</span>
            <h1>{negocio.nombre}</h1>
            {negocio.descripcion && <p className="tenue">{negocio.descripcion}</p>}
            <ul className="datos">
              <li><span>Dirección</span>{negocio.direccion}</li>
              <li><span>Horario</span>{negocio.horaApertura.slice(0, 5)} – {negocio.horaCierre.slice(0, 5)}</li>
              {negocio.telefono && <li><span>Teléfono</span><a href={`tel:${negocio.telefono}`}>{negocio.telefono}</a></li>}
            </ul>
            {esMio && <Link to={`/mis-negocios/${negocio.id}`} className="btn btn-secundario btn-chico">Administrar este negocio</Link>}
          </header>

          <section>
            <h2>Servicios</h2>
            {servicios.length === 0 && <p className="vacio">Este negocio todavía no publica servicios.</p>}
            {servicios.length > 0 && !esProveedor && !servicio && <p className="tenue chico">Elige un servicio para agendar tu cita.</p>}
            <div className="lista-servicios">
              {servicios.map((s) => (
                <button key={s.id} type="button" disabled={esProveedor}
                  className={`servicio ${servicio?.id === s.id ? 'activo' : ''}`}
                  onClick={() => {
                    setServicio(s); setInicio(null); setErrorReserva(null);
                    if (slug) sessionStorage.setItem(`reservaya.servicio.${slug}`, String(s.id));
                  }}>
                  <div>
                    <strong>{s.nombre}</strong>
                    {s.descripcion && <span className="tenue chico">{s.descripcion}</span>}
                  </div>
                  <div className="servicio-precio">
                    <strong>{dinero(s.precio)}</strong>
                    <span className="tenue chico">{s.duracionMinutos} min</span>
                  </div>
                </button>
              ))}
            </div>
            {esProveedor && servicios.length > 0 && (
              <p className="tenue chico">Las cuentas de proveedor no pueden agendar citas.</p>
            )}
          </section>
        </div>

        <aside className="pila">
          <Mapa puntos={puntos} alto={240} />
          {esMio && !slug && negocio.slug && <EnlaceNegocio negocio={negocio} />}
          {servicio && !autenticado && (
            <section className="tarjeta pila">
              <h2>Agendar: {servicio.nombre}</h2>
              <p className="tenue">
                {servicio.duracionMinutos} min · {dinero(servicio.precio)}. Para elegir tu horario inicia sesión o crea
                tu cuenta gratis; al terminar regresas aquí para confirmar.
              </p>
              <Link to={conVolver('/login', aquiMismo)} className="btn btn-primario btn-bloque">Iniciar sesión y agendar</Link>
              <Link to={conVolver('/registro', aquiMismo)} className="btn btn-secundario btn-bloque">Crear cuenta</Link>
            </section>
          )}
          {servicio && autenticado && (
            <section className="tarjeta pila">
              <h2>Agendar: {servicio.nombre}</h2>
              <SelectorHorario negocio={negocio} duracion={servicio.duracionMinutos} valor={inicio} onCambio={setInicio} />
              <label className="campo">
                <span>Notas para el negocio (opcional)</span>
                <textarea maxLength={300} rows={2} value={notas} onChange={(e) => setNotas(e.target.value.replace(/[<>]/g, ''))} />
              </label>
              {inicio && (
                <p className="resumen">
                  {fechaLarga(inicio)} a las <strong>{hora(inicio)}</strong> · {servicio.duracionMinutos} min · {dinero(servicio.precio)}
                </p>
              )}
              <Alerta error={errorReserva} />
              <button className="btn btn-primario btn-bloque" disabled={!inicio || reservando} onClick={reservar}>
                {reservando ? 'Agendando…' : 'Confirmar reserva'}
              </button>
            </section>
          )}
        </aside>
      </div>
    </div>
  );
}
