import { useEffect, useMemo, useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import { get, post, put } from '../api.js';
import Alerta from '../components/Alerta.jsx';
import Cargando from '../components/Cargando.jsx';
import Mapa from '../components/Mapa.jsx';
import Sugerencias from '../components/Sugerencias.jsx';

const VACIO = { nombre: '', descripcion: '', categoria: '', direccion: '', telefono: '', horaApertura: '09:00', horaCierre: '18:00', latitud: '', longitud: '' };
const CATEGORIAS = ['barbería', 'spa', 'consultorio', 'taller', 'estética', 'veterinaria', 'gimnasio'];

export default function NegocioForm() {
  const { id } = useParams();
  const editando = !!id;
  const navigate = useNavigate();
  const [form, setForm] = useState(editando ? null : VACIO);
  const [manual, setManual] = useState(false);
  const [encontrada, setEncontrada] = useState(null);
  const [opciones, setOpciones] = useState(null);
  const [fijadaEnMapa, setFijadaEnMapa] = useState(false);
  const [error, setError] = useState(null);
  const [ubicando, setUbicando] = useState(false);
  const [guardando, setGuardando] = useState(false);

  useEffect(() => {
    if (!editando) return;
    get(`/api/v1/negocios/${id}`).then((n) => setForm({
      nombre: n.nombre, descripcion: n.descripcion || '', categoria: n.categoria, direccion: n.direccion,
      telefono: n.telefono || '', horaApertura: n.horaApertura.slice(0, 5), horaCierre: n.horaCierre.slice(0, 5),
      latitud: String(n.latitud), longitud: String(n.longitud),
    })).catch(setError);
  }, [editando, id]);

  const posicion = useMemo(() => (form?.latitud !== '' && form?.longitud !== '' && form?.latitud != null
    && !Number.isNaN(Number(form.latitud)) && !Number.isNaN(Number(form.longitud))
    ? { lat: Number(form.latitud), lng: Number(form.longitud), titulo: form.nombre || 'Mi negocio' }
    : null), [form]);

  if (!form) return error ? <Alerta error={error} /> : <Cargando />;

  const cambiar = (e) => {
    const { name, value } = e.target;
    const siguiente = { ...form, [name]: value };
    // Si cambia la dirección, las coordenadas anteriores ya no sirven (salvo captura manual).
    // Si el usuario marcó el punto en el mapa, lo respetamos aunque ajuste el texto de la dirección.
    if (name === 'direccion' && !manual && !fijadaEnMapa) {
      siguiente.latitud = ''; siguiente.longitud = ''; setEncontrada(null); setOpciones(null);
    }
    setForm(siguiente);
  };

  const ubicar = async () => {
    setError(null);
    setUbicando(true);
    try {
      const sugerencias = await get(`/api/v1/ubicaciones/sugerencias?direccion=${encodeURIComponent(form.direccion)}`);
      setOpciones(sugerencias);
      elegirSugerencia(sugerencias[0]);
    } catch (err) {
      setError(err);
      if (err.status === 502 || err.status === 503) setManual(true);
    } finally {
      setUbicando(false);
    }
  };

  const elegirSugerencia = (u) => {
    setForm((f) => ({ ...f, latitud: String(u.latitud), longitud: String(u.longitud) }));
    setEncontrada(u.direccionEncontrada);
    setFijadaEnMapa(false);
  };

  const elegirEnMapa = (lat, lng) => {
    setForm((f) => ({ ...f, latitud: String(lat), longitud: String(lng) }));
    setEncontrada('el punto que marcaste en el mapa');
    setFijadaEnMapa(true);
  };

  const guardar = async (e) => {
    e.preventDefault();
    setError(null);
    setGuardando(true);
    const hayCoordenadas = form.latitud !== '' && form.longitud !== '';
    const cuerpo = {
      nombre: form.nombre.trim(),
      descripcion: form.descripcion.trim() || null,
      categoria: form.categoria.trim(),
      direccion: form.direccion.trim(),
      latitud: hayCoordenadas ? Number(form.latitud) : null,
      longitud: hayCoordenadas ? Number(form.longitud) : null,
      telefono: form.telefono.trim() || null,
      horaApertura: form.horaApertura,
      horaCierre: form.horaCierre,
    };
    try {
      const n = editando ? await put(`/api/v1/negocios/${id}`, cuerpo) : await post('/api/v1/negocios', cuerpo);
      navigate(`/mis-negocios/${n.id}`);
    } catch (err) {
      setError(err);
      if (err.status === 502 || err.status === 503) setManual(true);
    } finally {
      setGuardando(false);
    }
  };

  return (
    <div className="pila">
      <Link to={editando ? `/mis-negocios/${id}` : '/mis-negocios'} className="volver">← Volver</Link>
      <h1>{editando ? 'Editar negocio' : 'Nuevo negocio'}</h1>
      <form className="detalle" onSubmit={guardar}>
        <div className="tarjeta form">
          <label className="campo">
            <span>Nombre</span>
            <input name="nombre" required maxLength={120} value={form.nombre} onChange={cambiar} />
          </label>
          <label className="campo">
            <span>Categoría</span>
            <input name="categoria" required maxLength={60} list="categorias" value={form.categoria} onChange={cambiar} />
            <datalist id="categorias">{CATEGORIAS.map((c) => <option key={c} value={c} />)}</datalist>
          </label>
          <label className="campo">
            <span>Descripción (opcional)</span>
            <textarea name="descripcion" rows={3} maxLength={500} value={form.descripcion} onChange={cambiar} />
          </label>
          <label className="campo">
            <span>Teléfono (10 dígitos, opcional)</span>
            <input name="telefono" inputMode="numeric" pattern="[0-9]{10}" maxLength={10} value={form.telefono}
              onChange={(e) => cambiar({ target: { name: 'telefono', value: e.target.value.replace(/\D/g, '') } })} />
          </label>
          <div className="fila-form">
            <label className="campo crece">
              <span>Abre</span>
              <input type="time" name="horaApertura" required value={form.horaApertura} onChange={cambiar} />
            </label>
            <label className="campo crece">
              <span>Cierra</span>
              <input type="time" name="horaCierre" required value={form.horaCierre} onChange={cambiar} />
            </label>
          </div>
        </div>

        <div className="tarjeta form">
          <label className="campo">
            <span>Dirección</span>
            <input name="direccion" required maxLength={250} placeholder="Calle y número, colonia, ciudad, estado"
              value={form.direccion} onChange={cambiar} />
          </label>
          <button type="button" className="btn btn-secundario" onClick={ubicar} disabled={!form.direccion.trim() || ubicando}>
            {ubicando ? 'Buscando…' : 'Ubicar en el mapa'}
          </button>
          {encontrada && <p className="chico tenue">Ubicación: {encontrada}</p>}
          <Sugerencias opciones={opciones} elegida={posicion} onElegir={elegirSugerencia} />
          <p className="chico tenue">
            Para el lugar exacto, haz clic en el mapa o arrastra el pin azul hasta tu negocio.
            {!posicion && !manual && ' Si no marcas nada, el sistema buscará la dirección al guardar.'}
          </p>
          <Mapa origen={posicion} alto={280} onElegir={elegirEnMapa} />
          <label className="check">
            <input type="checkbox" checked={manual} onChange={(e) => setManual(e.target.checked)} />
            Capturar coordenadas manualmente
          </label>
          {manual && (
            <div className="fila-form">
              <label className="campo crece">
                <span>Latitud</span>
                <input name="latitud" type="number" step="any" min={-90} max={90} required value={form.latitud} onChange={cambiar} />
              </label>
              <label className="campo crece">
                <span>Longitud</span>
                <input name="longitud" type="number" step="any" min={-180} max={180} required value={form.longitud} onChange={cambiar} />
              </label>
            </div>
          )}
          <Alerta error={error} />
          <button className="btn btn-primario btn-bloque" disabled={guardando}>
            {guardando ? 'Guardando…' : editando ? 'Guardar cambios' : 'Crear negocio'}
          </button>
        </div>
      </form>
    </div>
  );
}
