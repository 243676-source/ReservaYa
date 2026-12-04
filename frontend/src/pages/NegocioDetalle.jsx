import { useEffect, useMemo, useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import { dinero, fechaLarga, get, hora, post } from '../api.js';
import { useAuth } from '../auth.jsx';
import Alerta from '../components/Alerta.jsx';
import Cargando from '../components/Cargando.jsx';
import Mapa from '../components/Mapa.jsx';
import SelectorHorario from '../components/SelectorHorario.jsx';

export default function NegocioDetalle() {
  const { id } = useParams();
  const { esProveedor, usuario } = useAuth();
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
    Promise.all([get(`/api/v1/negocios/${id}`), get(`/api/v1/negocios/${id}/servicios`)])
      .then(([n, s]) => { setNegocio(n); setServicios(s); })
      .catch(setError);
  }, [id]);

  const puntos = useMemo(() => negocio
    ? [{ id: negocio.id, lat: negocio.latitud, lng: negocio.longitud, titulo: negocio.nombre, subtitulo: negocio.direccion }]
    : [], [negocio]);

  if (error) return <Alerta error={error} />;
  if (!negocio) return <Cargando />;

  const esMio = esProveedor && negocio.propietarioId === usuario.id;

  const reservar = async () => {
    setErrorReserva(null);
    setReservando(true);
    try {
      await post('/api/v1/citas', { servicioId: servicio.id, fechaHoraInicio: inicio, notas: notas.trim() || null });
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
      <Link to="/negocios" className="volver">← Negocios</Link>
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
            <div className="lista-servicios">
              {servicios.map((s) => (
                <button key={s.id} type="button" disabled={esProveedor}
                  className={`servicio ${servicio?.id === s.id ? 'activo' : ''}`}
                  onClick={() => { setServicio(s); setInicio(null); setErrorReserva(null); }}>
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
          {servicio && (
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
