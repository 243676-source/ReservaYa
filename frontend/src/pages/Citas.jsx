import { useCallback, useEffect, useState } from 'react';
import { Link, useSearchParams } from 'react-router-dom';
import { api, del, dinero, fechaLarga, get, hora, patch, put } from '../api.js';
import { useAuth } from '../auth.jsx';
import Alerta from '../components/Alerta.jsx';
import Cargando from '../components/Cargando.jsx';
import SelectorHorario from '../components/SelectorHorario.jsx';

const ETIQUETAS = { PENDIENTE: 'Pendiente', CONFIRMADA: 'Confirmada', RECHAZADA: 'Rechazada', CANCELADA: 'Cancelada' };
const FILTROS = ['TODAS', 'PENDIENTE', 'CONFIRMADA', 'RECHAZADA', 'CANCELADA'];

export default function Citas() {
  const { esProveedor } = useAuth();
  const [params] = useSearchParams();
  const [citas, setCitas] = useState(null);
  const [pagina, setPagina] = useState(1);
  const [paginacion, setPaginacion] = useState(null);
  const [filtro, setFiltro] = useState('TODAS');
  const [error, setError] = useState(null);
  const [aviso, setAviso] = useState(params.get('nueva') ? 'Tu cita quedó agendada. El negocio la confirmará pronto.' : null);
  const [reprogramando, setReprogramando] = useState(null);

  const cargar = useCallback(() => {
    api(`/api/v1/citas?page=${pagina}&limit=20`)
      .then((r) => { setCitas(r.data); setPaginacion(r.pagination); })
      .catch(setError);
  }, [pagina]);

  useEffect(cargar, [cargar]);

  const accion = async (fn, mensaje) => {
    setError(null);
    setAviso(null);
    try {
      await fn();
      setAviso(mensaje);
      cargar();
    } catch (err) {
      setError(err);
    }
  };

  const cambiarEstado = (cita, estado, mensaje) =>
    accion(() => patch(`/api/v1/citas/${cita.id}/estado`, { estado }), mensaje);

  if (citas === null && !error) return <Cargando />;
  const visibles = (citas || []).filter((c) => filtro === 'TODAS' || c.estado === filtro);

  return (
    <div className="pila">
      <header className="encabezado">
        <div>
          <h1>{esProveedor ? 'Citas recibidas' : 'Mis citas'}</h1>
          <p className="tenue">{esProveedor ? 'Confirma o rechaza las citas de tus negocios.' : 'Consulta, reprograma o cancela tus citas.'}</p>
        </div>
        {!esProveedor && <Link to="/negocios" className="btn btn-primario">Agendar otra cita</Link>}
      </header>

      <div className="pestanas" role="tablist">
        {FILTROS.map((f) => (
          <button key={f} role="tab" aria-selected={filtro === f} className={filtro === f ? 'activo' : ''} onClick={() => setFiltro(f)}>
            {f === 'TODAS' ? 'Todas' : ETIQUETAS[f]}
          </button>
        ))}
      </div>

      <Alerta tipo="exito">{aviso}</Alerta>
      <Alerta error={error} />

      {visibles.length === 0 && <p className="vacio">No hay citas {filtro !== 'TODAS' && `en estado “${ETIQUETAS[filtro].toLowerCase()}”`}.</p>}
      <ul className="lista-citas">
        {visibles.map((c) => (
          <li key={c.id} className="tarjeta cita">
            <div className="cita-fecha">
              <span className="cita-dia">{new Date(c.fechaHoraInicio).getDate()}</span>
              <span className="cita-mes">{new Date(c.fechaHoraInicio).toLocaleDateString('es-MX', { month: 'short' })}</span>
            </div>
            <div className="cita-info">
              <div className="cita-titulo">
                <strong>{c.servicioNombre}</strong>
                <span className={`estado estado-${c.estado.toLowerCase()}`}>{ETIQUETAS[c.estado]}</span>
              </div>
              <span>{fechaLarga(c.fechaHoraInicio)} · {hora(c.fechaHoraInicio)} – {hora(c.fechaHoraFin)}</span>
              <span className="tenue chico">
                {esProveedor ? <>Cliente: <strong>{c.clienteNombre}</strong> · {c.negocioNombre}</> : <><Link to={`/negocios/${c.negocioId}`}>{c.negocioNombre}</Link> · {c.negocioDireccion}</>}
                {' · '}{dinero(c.precio)}
              </span>
              {c.notas && <span className="nota">“{c.notas}”</span>}
            </div>
            <div className="cita-acciones">
              {esProveedor && c.estado === 'PENDIENTE' && (
                <>
                  <button className="btn btn-exito btn-chico" onClick={() => cambiarEstado(c, 'CONFIRMADA', 'Cita confirmada.')}>Confirmar</button>
                  <button className="btn btn-peligro-suave btn-chico" onClick={() => cambiarEstado(c, 'RECHAZADA', 'Cita rechazada.')}>Rechazar</button>
                </>
              )}
              {!esProveedor && ['PENDIENTE', 'CONFIRMADA'].includes(c.estado) && (
                <button className="btn btn-secundario btn-chico" onClick={() => setReprogramando(c)}>Reprogramar</button>
              )}
              {['PENDIENTE', 'CONFIRMADA'].includes(c.estado) && (
                <button className="btn btn-fantasma btn-chico"
                  onClick={() => window.confirm('¿Cancelar esta cita?') && cambiarEstado(c, 'CANCELADA', 'Cita cancelada.')}>Cancelar</button>
              )}
              {!esProveedor && c.estado !== 'CONFIRMADA' && (
                <button className="btn btn-fantasma btn-chico peligro"
                  onClick={() => window.confirm('¿Eliminar esta cita de tu historial? No se puede deshacer.')
                    && accion(() => del(`/api/v1/citas/${c.id}`), 'Cita eliminada.')}>Eliminar</button>
              )}
            </div>
          </li>
        ))}
      </ul>

      {paginacion && paginacion.totalPages > 1 && (
        <div className="paginacion">
          <button className="btn btn-fantasma btn-chico" disabled={pagina <= 1} onClick={() => setPagina(pagina - 1)}>Anterior</button>
          <span>Página {pagina} de {paginacion.totalPages}</span>
          <button className="btn btn-fantasma btn-chico" disabled={!paginacion.nextPage} onClick={() => setPagina(pagina + 1)}>Siguiente</button>
        </div>
      )}

      {reprogramando && (
        <Reprogramar cita={reprogramando} onCerrar={() => setReprogramando(null)}
          onListo={() => { setReprogramando(null); setAviso('Cita reprogramada. Vuelve a quedar pendiente de confirmación.'); cargar(); }} />
      )}
    </div>
  );
}

function Reprogramar({ cita, onCerrar, onListo }) {
  const [negocio, setNegocio] = useState(null);
  const [inicio, setInicio] = useState(null);
  const [error, setError] = useState(null);
  const duracion = (new Date(cita.fechaHoraFin) - new Date(cita.fechaHoraInicio)) / 60000;

  useEffect(() => { get(`/api/v1/negocios/${cita.negocioId}`).then(setNegocio).catch(setError); }, [cita.negocioId]);

  const guardar = async () => {
    setError(null);
    try {
      await put(`/api/v1/citas/${cita.id}`, { fechaHoraInicio: inicio });
      onListo();
    } catch (err) {
      setError(err);
    }
  };

  return (
    <div className="modal-fondo" onClick={onCerrar}>
      <div className="modal tarjeta pila" role="dialog" aria-modal="true" onClick={(e) => e.stopPropagation()}>
        <h2>Reprogramar {cita.servicioNombre}</h2>
        <p className="tenue chico">Actual: {fechaLarga(cita.fechaHoraInicio)} a las {hora(cita.fechaHoraInicio)}</p>
        {negocio ? (
          <SelectorHorario negocio={negocio} duracion={duracion} valor={inicio} onCambio={setInicio}
            propia={{ inicio: cita.fechaHoraInicio, fin: cita.fechaHoraFin }} />
        ) : <Cargando />}
        <Alerta error={error} />
        <div className="acciones">
          <button className="btn btn-fantasma" onClick={onCerrar}>Cerrar</button>
          <button className="btn btn-primario" disabled={!inicio} onClick={guardar}>Guardar nuevo horario</button>
        </div>
      </div>
    </div>
  );
}
