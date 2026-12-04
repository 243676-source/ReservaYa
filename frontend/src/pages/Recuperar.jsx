import { useState } from 'react';
import { Link } from 'react-router-dom';
import { patch, post } from '../api.js';
import Alerta from '../components/Alerta.jsx';

export default function Recuperar() {
  const [paso, setPaso] = useState(1);
  const [correo, setCorreo] = useState('');
  const [codigo, setCodigo] = useState('');
  const [nuevaPassword, setNuevaPassword] = useState('');
  const [error, setError] = useState(null);
  const [aviso, setAviso] = useState(null);
  const [enviando, setEnviando] = useState(false);

  const solicitar = async (e) => {
    e?.preventDefault();
    setError(null);
    setEnviando(true);
    try {
      const r = await post('/api/v1/contrasenas/recuperacion', { correoElectronico: correo }, { auth: false });
      setAviso(r.mensaje);
      setPaso(2);
    } catch (err) {
      setError(err);
    } finally {
      setEnviando(false);
    }
  };

  const restablecer = async (e) => {
    e.preventDefault();
    setError(null);
    setEnviando(true);
    try {
      const r = await patch('/api/v1/contrasenas/restablecimiento',
        { correoElectronico: correo, codigo, nuevaPassword }, { auth: false });
      setAviso(r.mensaje);
      setPaso(3);
    } catch (err) {
      setError(err);
    } finally {
      setEnviando(false);
    }
  };

  return (
    <div className="tarjeta tarjeta-form">
      <h1>Recuperar contraseña</h1>
      {paso === 1 && (
        <form onSubmit={solicitar} className="form">
          <p className="tenue">Te enviaremos un código a tu correo para crear una contraseña nueva.</p>
          <label className="campo">
            <span>Correo electrónico</span>
            <input type="email" required value={correo} onChange={(e) => setCorreo(e.target.value)} />
          </label>
          <Alerta error={error} />
          <button className="btn btn-primario btn-bloque" disabled={enviando}>Enviar código</button>
        </form>
      )}
      {paso === 2 && (
        <form onSubmit={restablecer} className="form">
          <Alerta tipo="info">{aviso}</Alerta>
          <label className="campo">
            <span>Código</span>
            <input className="input-codigo" inputMode="numeric" autoComplete="one-time-code" maxLength={6} required
              value={codigo} onChange={(e) => setCodigo(e.target.value.replace(/\D/g, ''))} />
          </label>
          <label className="campo">
            <span>Nueva contraseña</span>
            <input type="password" required minLength={12} maxLength={72} autoComplete="new-password"
              value={nuevaPassword} onChange={(e) => setNuevaPassword(e.target.value)} />
            <small>De 12 a 72 caracteres, con una mayúscula, un número y un carácter especial.</small>
          </label>
          <Alerta error={error} />
          <button className="btn btn-primario btn-bloque" disabled={enviando}>Cambiar contraseña</button>
          <button type="button" className="enlace" onClick={solicitar}>Enviar otro código</button>
        </form>
      )}
      {paso === 3 && (
        <>
          <Alerta tipo="exito">{aviso}</Alerta>
          <Link to="/login" className="btn btn-primario btn-bloque">Iniciar sesión</Link>
        </>
      )}
      {paso !== 3 && <div className="enlaces-form"><Link to="/login">Volver a iniciar sesión</Link></div>}
    </div>
  );
}
