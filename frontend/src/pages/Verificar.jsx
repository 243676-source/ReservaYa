import { useState } from 'react';
import { useNavigate, useSearchParams } from 'react-router-dom';
import { destinoSeguro, post } from '../api.js';
import { useAuth } from '../auth.jsx';
import Alerta from '../components/Alerta.jsx';

export default function Verificar() {
  const [params] = useSearchParams();
  const { entrar } = useAuth();
  const navigate = useNavigate();
  const [correo, setCorreo] = useState(params.get('correo') || '');
  const [codigo, setCodigo] = useState('');
  const [error, setError] = useState(null);
  const [aviso, setAviso] = useState(params.get('nuevo')
    ? 'Te enviamos un código de 6 dígitos a tu correo. Vence en 10 minutos.'
    : 'Tu cuenta aún no está verificada. Escribe el código que te enviamos o pide uno nuevo.');
  const [enviando, setEnviando] = useState(false);

  const verificar = async (e) => {
    e.preventDefault();
    setError(null);
    setEnviando(true);
    try {
      entrar(await post('/api/v1/codigos-otp/verificacion', { correoElectronico: correo, codigo }, { auth: false }));
      navigate(destinoSeguro(params.get('volver')));
    } catch (err) {
      setError(err);
    } finally {
      setEnviando(false);
    }
  };

  const reenviar = async () => {
    setError(null);
    try {
      const r = await post('/api/v1/codigos-otp', { correoElectronico: correo, proposito: 'verificacion' }, { auth: false });
      setAviso(r.mensaje);
    } catch (err) {
      setError(err);
    }
  };

  return (
    <div className="tarjeta tarjeta-form">
      <h1>Verifica tu cuenta</h1>
      <Alerta tipo="info">{aviso}</Alerta>
      <form onSubmit={verificar} className="form">
        <label className="campo">
          <span>Correo electrónico</span>
          <input type="email" required value={correo} onChange={(e) => setCorreo(e.target.value)} />
        </label>
        <label className="campo">
          <span>Código</span>
          <input className="input-codigo" inputMode="numeric" autoComplete="one-time-code" pattern="[0-9]{6}"
            maxLength={6} required value={codigo} onChange={(e) => setCodigo(e.target.value.replace(/\D/g, ''))} />
        </label>
        <Alerta error={error} />
        <button className="btn btn-primario btn-bloque" disabled={enviando}>Verificar</button>
      </form>
      <div className="enlaces-form">
        <span>¿No te llegó?</span>
        <button className="enlace" type="button" onClick={reenviar} disabled={!correo}>Enviar otro código</button>
      </div>
    </div>
  );
}
