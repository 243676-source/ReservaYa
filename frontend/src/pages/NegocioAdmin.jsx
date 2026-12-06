import { useCallback, useEffect, useMemo, useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import { del, dinero, get, post, put } from '../api.js';
import Alerta from '../components/Alerta.jsx';
import Cargando from '../components/Cargando.jsx';
import EnlaceNegocio from '../components/EnlaceNegocio.jsx';
import Mapa from '../components/Mapa.jsx';

const SERVICIO_VACIO = { nombre: '', descripcion: '', duracionMinutos: 30, precio: '' };

export default function NegocioAdmin() {
  const { id } = useParams();
  const navigate = useNavigate();
  const [negocio, setNegocio] = useState(null);
  const [servicios, setServicios] = useState([]);
  const [error, setError] = useState(null);
  const [aviso, setAviso] = useState(null);
  const [editando, setEditando] = useState(null); // null | 'nuevo' | id
  const [form, setForm] = useState(SERVICIO_VACIO);

  const cargarServicios = useCallback(() => get(`/api/v1/negocios/${id}/servicios`).then(setServicios).catch(setError), [id]);

  useEffect(() => {
    get(`/api/v1/negocios/${id}`).then(setNegocio).catch(setError);
    cargarServicios();
  }, [id, cargarServicios]);

  const puntos = useMemo(() => negocio ? [{ id: negocio.id, lat: negocio.latitud, lng: negocio.longitud, titulo: negocio.nombre }] : [], [negocio]);

  if (!negocio) return error ? <Alerta error={error} /> : <Cargando />;

  const abrir = (s) => {
    setError(null);
    setEditando(s ? s.id : 'nuevo');
    setForm(s ? { nombre: s.nombre, descripcion: s.descripcion || '', duracionMinutos: s.duracionMinutos, precio: String(s.precio) } : SERVICIO_VACIO);
  };

  const guardar = async (e) => {
    e.preventDefault();
    setError(null);
    const cuerpo = {
      nombre: form.nombre.trim(),
      descripcion: form.descripcion.trim() || null,
      duracionMinutos: Number(form.duracionMinutos),
      precio: Number(form.precio),
    };
    try {
      if (editando === 'nuevo') await post(`/api/v1/negocios/${id}/servicios`, cuerpo);
      else await put(`/api/v1/servicios/${editando}`, cuerpo);
      setAviso(editando === 'nuevo' ? 'Servicio creado.' : 'Servicio actualizado.');
      setEditando(null);
      cargarServicios();
    } catch (err) {
      setError(err);
    }
  };

  const borrarServicio = async (s) => {
    if (!window.confirm(`¿Eliminar el servicio “${s.nombre}”?`)) return;
    setError(null);
    try {
      await del(`/api/v1/servicios/${s.id}`);
      setAviso('Servicio eliminado.');
      cargarServicios();
    } catch (err) {
      setError(err);
    }
  };

  const borrarNegocio = async () => {
    if (!window.confirm(`¿Eliminar “${negocio.nombre}” y todos sus servicios? No se puede deshacer.`)) return;
    try {
      await del(`/api/v1/negocios/${id}`);
      navigate('/mis-negocios');
    } catch (err) {
      setError(err);
    }
  };

  const cambiar = (e) => setForm({ ...form, [e.target.name]: e.target.value });

  return (
    <div className="pila">
      <Link to="/mis-negocios" className="volver">← Mis negocios</Link>
      <div className="detalle">
        <div className="pila">
          <header className="encabezado">
            <div>
              <span className="chip">{negocio.categoria}</span>
              <h1>{negocio.nombre}</h1>
              <p className="tenue">{negocio.direccion} · {negocio.horaApertura.slice(0, 5)} – {negocio.horaCierre.slice(0, 5)}</p>
            </div>
          </header>
          <div className="acciones">
            <Link to={`/mis-negocios/${id}/editar`} className="btn btn-secundario btn-chico">Editar datos</Link>
            {negocio.slug
              ? <a href={`/b/${negocio.slug}`} target="_blank" rel="noopener noreferrer" className="btn btn-fantasma btn-chico">Ver como cliente ↗</a>
              : <Link to={`/negocios/${id}`} className="btn btn-fantasma btn-chico">Ver como cliente</Link>}
            <Link to="/citas" className="btn btn-fantasma btn-chico">Ver citas</Link>
            <button className="btn btn-fantasma btn-chico peligro" onClick={borrarNegocio}>Eliminar negocio</button>
          </div>

          <Alerta tipo="exito">{aviso}</Alerta>
          <Alerta error={error} />

          <section className="pila">
            <div className="encabezado">
              <h2>Servicios</h2>
              {editando === null && <button className="btn btn-primario btn-chico" onClick={() => abrir(null)}>Agregar servicio</button>}
            </div>
            {editando !== null && (
              <form className="tarjeta form" onSubmit={guardar}>
                <h3>{editando === 'nuevo' ? 'Nuevo servicio' : 'Editar servicio'}</h3>
                <label className="campo">
                  <span>Nombre</span>
                  <input name="nombre" required maxLength={100} value={form.nombre} onChange={cambiar} />
                </label>
                <label className="campo">
                  <span>Descripción (opcional)</span>
                  <input name="descripcion" maxLength={300} value={form.descripcion} onChange={cambiar} />
                </label>
                <div className="fila-form">
                  <label className="campo crece">
                    <span>Duración (min)</span>
                    <input name="duracionMinutos" type="number" min={5} max={480} step={5} required value={form.duracionMinutos} onChange={cambiar} />
                  </label>
                  <label className="campo crece">
                    <span>Precio (MXN)</span>
                    <input name="precio" type="number" min={0.01} max={100000} step={0.01} required value={form.precio} onChange={cambiar} />
                  </label>
                </div>
                <div className="acciones">
                  <button type="button" className="btn btn-fantasma" onClick={() => setEditando(null)}>Cancelar</button>
                  <button className="btn btn-primario">Guardar</button>
                </div>
              </form>
            )}
            {servicios.length === 0 && editando === null && <p className="vacio">Agrega tu primer servicio para empezar a recibir citas.</p>}
            <ul className="lista-servicios">
              {servicios.map((s) => (
                <li key={s.id} className="servicio">
                  <div>
                    <strong>{s.nombre}</strong>
                    <span className="tenue chico">{s.descripcion || 'Sin descripción'} · {s.duracionMinutos} min</span>
                  </div>
                  <div className="servicio-precio fila">
                    <strong>{dinero(s.precio)}</strong>
                    <button className="btn btn-fantasma btn-chico" onClick={() => abrir(s)}>Editar</button>
                    <button className="btn btn-fantasma btn-chico peligro" onClick={() => borrarServicio(s)}>Eliminar</button>
                  </div>
                </li>
              ))}
            </ul>
          </section>
        </div>
        <aside className="pila">
          {negocio.slug && <EnlaceNegocio negocio={negocio} />}
          <Mapa puntos={puntos} alto={260} />
        </aside>
      </div>
    </div>
  );
}
