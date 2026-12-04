import { useEffect, useMemo, useState } from 'react';
import { Link } from 'react-router-dom';
import { api, get } from '../api.js';
import Alerta from '../components/Alerta.jsx';
import Cargando from '../components/Cargando.jsx';
import Mapa from '../components/Mapa.jsx';

const LIMITE = 12;

export default function Negocios() {
  const [pagina, setPagina] = useState(1);
  const [lista, setLista] = useState(null);
  const [paginacion, setPaginacion] = useState(null);
  const [filtro, setFiltro] = useState('');
  const [error, setError] = useState(null);

  // Búsqueda de cercanos
  const [direccion, setDireccion] = useState('');
  const [radioKm, setRadioKm] = useState(5);
  const [cercanos, setCercanos] = useState(null);
  const [origen, setOrigen] = useState(null);
  const [buscando, setBuscando] = useState(false);

  useEffect(() => {
    setError(null);
    api(`/api/v1/negocios?page=${pagina}&limit=${LIMITE}`)
      .then((r) => { setLista(r.data); setPaginacion(r.pagination); })
      .catch(setError);
  }, [pagina]);

  const buscarCercanos = async (e) => {
    e.preventDefault();
    setError(null);
    setBuscando(true);
    try {
      const ubicacion = await get(`/api/v1/ubicaciones/busqueda?direccion=${encodeURIComponent(direccion)}`);
      const encontrados = await get(`/api/v1/negocios/cercanos?latitud=${ubicacion.latitud}&longitud=${ubicacion.longitud}&radioKm=${radioKm}`);
      setOrigen({ lat: ubicacion.latitud, lng: ubicacion.longitud, texto: ubicacion.direccionEncontrada, radioKm });
      setCercanos(encontrados);
    } catch (err) {
      setError(err);
    } finally {
      setBuscando(false);
    }
  };

  const limpiar = () => { setCercanos(null); setOrigen(null); };

  const base = cercanos ?? lista;
  const visibles = useMemo(() => {
    if (!base) return null;
    const f = filtro.trim().toLowerCase();
    return f ? base.filter((n) => `${n.nombre} ${n.categoria} ${n.descripcion || ''}`.toLowerCase().includes(f)) : base;
  }, [base, filtro]);

  const puntos = useMemo(() => (visibles || []).map((n) => ({
    id: n.id, lat: n.latitud, lng: n.longitud, titulo: n.nombre, subtitulo: n.categoria, href: `/negocios/${n.id}`,
  })), [visibles]);

  return (
    <div className="pila">
      <header className="encabezado">
        <div>
          <h1>Negocios</h1>
          <p className="tenue">Elige un negocio para ver sus servicios y agendar.</p>
        </div>
      </header>

      <form className="buscador tarjeta" onSubmit={buscarCercanos}>
        <label className="campo crece">
          <span>Buscar cerca de una dirección</span>
          <input placeholder="Ej. Av. Central 123, Tuxtla Gutiérrez" required maxLength={250}
            value={direccion} onChange={(e) => setDireccion(e.target.value)} />
        </label>
        <label className="campo">
          <span>Radio</span>
          <select value={radioKm} onChange={(e) => setRadioKm(Number(e.target.value))}>
            {[1, 2, 5, 10, 25, 50, 100].map((r) => <option key={r} value={r}>{r} km</option>)}
          </select>
        </label>
        <button className="btn btn-primario" disabled={buscando}>{buscando ? 'Buscando…' : 'Buscar cercanos'}</button>
        {cercanos && <button type="button" className="btn btn-fantasma" onClick={limpiar}>Ver todos</button>}
      </form>

      <Alerta error={error} />
      {origen && cercanos && (
        <Alerta tipo="info">
          {cercanos.length} negocio(s) a menos de {origen.radioKm} km de <strong>{origen.texto}</strong>
        </Alerta>
      )}

      {visibles === null ? <Cargando /> : (
        <div className="negocios-layout">
          <div className="pila">
            <input className="filtro" placeholder="Filtrar por nombre o categoría…" value={filtro}
              onChange={(e) => setFiltro(e.target.value)} aria-label="Filtrar negocios" />
            {visibles.length === 0 && <p className="vacio">No hay negocios que coincidan.</p>}
            <div className="rejilla">
              {visibles.map((n) => (
                <Link key={n.id} to={`/negocios/${n.id}`} className="tarjeta tarjeta-negocio">
                  <span className="chip">{n.categoria}</span>
                  <h3>{n.nombre}</h3>
                  {n.descripcion && <p className="tenue">{n.descripcion}</p>}
                  <p className="chico">{n.direccion}</p>
                  <p className="chico tenue">
                    {n.horaApertura.slice(0, 5)} – {n.horaCierre.slice(0, 5)}
                    {n.distanciaKm != null && <> · <strong>{n.distanciaKm} km</strong></>}
                  </p>
                </Link>
              ))}
            </div>
            {!cercanos && paginacion && paginacion.totalPages > 1 && (
              <div className="paginacion">
                <button className="btn btn-fantasma btn-chico" disabled={pagina <= 1} onClick={() => setPagina(pagina - 1)}>Anterior</button>
                <span>Página {pagina} de {paginacion.totalPages}</span>
                <button className="btn btn-fantasma btn-chico" disabled={!paginacion.nextPage} onClick={() => setPagina(pagina + 1)}>Siguiente</button>
              </div>
            )}
          </div>
          <aside className="mapa-lateral">
            <Mapa puntos={puntos} origen={origen} radioKm={origen ? origen.radioKm : null} alto={460} />
          </aside>
        </div>
      )}
    </div>
  );
}
