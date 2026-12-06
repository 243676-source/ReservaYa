import { useState } from 'react';
import { Link, useNavigate, useSearchParams } from 'react-router-dom';
import { conVolver, destinoSeguro, post } from '../api.js';
import { useAuth } from '../auth.jsx';
import { biometriaDisponible, iniciarSesionBiometrica } from '../webauthn.js';
import Alerta from '../components/Alerta.jsx';

export default function Login() {
  const { entrar } = useAuth();
  const navigate = useNavigate();
  const volver = useSearchParams()[0].get('volver');
  const [form, setForm] = useState({ correoElectronico: '', password: '' });
  const [error, setError] = useState(null);
  const [enviando, setEnviando] = useState(false);

  const cambiar = (e) => setForm({ ...form, [e.target.name]: e.target.value });

  const enviar = async (e) => {
    e.preventDefault();
    setError(null);
    setEnviando(true);
    try {
      entrar(await post('/api/v1/sesiones', form, { auth: false }));
      navigate(destinoSeguro(volver));
    } catch (err) {
      if (err.code === 'ACCOUNT_NOT_VERIFIED') {
        navigate(conVolver(`/verificar?correo=${encodeURIComponent(form.correoElectronico)}`, volver));
        return;
      }
      setError(err);
    } finally {
      setEnviando(false);
    }
  };

  const conBiometria = async () => {
    setError(null);
    setEnviando(true);
    try {
      entrar(await iniciarSesionBiometrica(form.correoElectronico.trim()));
      navigate(destinoSeguro(volver));
    } catch (err) {
      setError(err.name === 'NotAllowedError'
        ? new Error('Se canceló la verificación o no hay una huella/passkey registrada para esta cuenta en este dispositivo.')
        : err);
    } finally {
      setEnviando(false);
    }
  };

  return (
    <div className="tarjeta tarjeta-form">
      <h1>Iniciar sesión</h1>
      {volver && <p className="tenue">Inicia sesión para terminar de agendar tu cita.</p>}
      <form onSubmit={enviar} className="form">
        <label className="campo">
          <span>Correo electrónico</span>
          <input name="correoElectronico" type="email" autoComplete="username webauthn" required
            value={form.correoElectronico} onChange={cambiar} />
        </label>
        <label className="campo">
          <span>Contraseña</span>
          <input name="password" type="password" autoComplete="current-password" required
            value={form.password} onChange={cambiar} />
        </label>
        <Alerta error={error} />
        <button className="btn btn-primario btn-bloque" disabled={enviando}>
          {enviando ? 'Entrando…' : 'Entrar'}
        </button>
      </form>
      {biometriaDisponible() && (
        <>
          <div className="separador"><span>o</span></div>
          <button type="button" className="btn btn-secundario btn-bloque" onClick={conBiometria} disabled={enviando}>
            Entrar con huella, rostro o PIN
          </button>
          <p className="tenue chico centro">Primero actívalo desde tu perfil en este dispositivo.</p>
        </>
      )}
      <div className="enlaces-form">
        <Link to="/recuperar">¿Olvidaste tu contraseña?</Link>
        <Link to={conVolver('/registro', volver)}>Crear cuenta</Link>
      </div>
    </div>
  );
}
