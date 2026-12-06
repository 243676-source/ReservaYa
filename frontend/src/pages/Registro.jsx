import { useState } from 'react';
import { Link, useNavigate, useSearchParams } from 'react-router-dom';
import { conVolver, post } from '../api.js';
import Alerta from '../components/Alerta.jsx';

export default function Registro() {
  const navigate = useNavigate();
  const volver = useSearchParams()[0].get('volver');
  const [form, setForm] = useState({ nombreCompleto: '', correoElectronico: '', password: '', rol: 'cliente' });
  const [error, setError] = useState(null);
  const [enviando, setEnviando] = useState(false);

  const cambiar = (e) => setForm({ ...form, [e.target.name]: e.target.value });

  const enviar = async (e) => {
    e.preventDefault();
    setError(null);
    setEnviando(true);
    try {
      await post('/api/v1/usuarios', form, { auth: false });
      navigate(conVolver(`/verificar?correo=${encodeURIComponent(form.correoElectronico.trim().toLowerCase())}&nuevo=1`, volver));
    } catch (err) {
      setError(err);
    } finally {
      setEnviando(false);
    }
  };

  return (
    <div className="tarjeta tarjeta-form">
      <h1>Crear cuenta</h1>
      <form onSubmit={enviar} className="form">
        <fieldset className="selector-rol">
          <legend>¿Cómo vas a usar ReservaYa?</legend>
          <label className={form.rol === 'cliente' ? 'activo' : ''}>
            <input type="radio" name="rol" value="cliente" checked={form.rol === 'cliente'} onChange={cambiar} />
            <strong>Soy cliente</strong><span>Quiero agendar citas</span>
          </label>
          <label className={form.rol === 'proveedor' ? 'activo' : ''}>
            <input type="radio" name="rol" value="proveedor" checked={form.rol === 'proveedor'} onChange={cambiar} />
            <strong>Tengo un negocio</strong><span>Quiero recibir citas</span>
          </label>
        </fieldset>
        <label className="campo">
          <span>Nombre completo</span>
          <input name="nombreCompleto" required minLength={2} maxLength={100} autoComplete="name"
            value={form.nombreCompleto} onChange={cambiar} />
        </label>
        <label className="campo">
          <span>Correo electrónico</span>
          <input name="correoElectronico" type="email" required maxLength={150} autoComplete="email"
            value={form.correoElectronico} onChange={cambiar} />
        </label>
        <label className="campo">
          <span>Contraseña</span>
          <input name="password" type="password" required minLength={12} maxLength={72} autoComplete="new-password"
            value={form.password} onChange={cambiar} />
          <small>De 12 a 72 caracteres, con una mayúscula, un número y un carácter especial.</small>
        </label>
        <Alerta error={error} />
        <button className="btn btn-primario btn-bloque" disabled={enviando}>
          {enviando ? 'Creando cuenta…' : 'Crear cuenta'}
        </button>
      </form>
      <div className="enlaces-form"><span>¿Ya tienes cuenta?</span><Link to={conVolver('/login', volver)}>Inicia sesión</Link></div>
    </div>
  );
}
