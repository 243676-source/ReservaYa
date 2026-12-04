import { useCallback, useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { del, get, guardarSesion, put } from '../api.js';
import { useAuth } from '../auth.jsx';
import { biometriaDisponible, registrarBiometria } from '../webauthn.js';
import Alerta from '../components/Alerta.jsx';

export default function Perfil() {
  const { usuario, recargarPerfil } = useAuth();
  const navigate = useNavigate();
  const [nombre, setNombre] = useState(usuario.nombreCompleto);
  const [aviso, setAviso] = useState(null);
  const [error, setError] = useState(null);
  const [dispositivos, setDispositivos] = useState([]);
  const [nombreDispositivo, setNombreDispositivo] = useState('');

  const cargarDispositivos = useCallback(() => {
    get('/api/v1/biometria/credenciales').then(setDispositivos).catch(() => setDispositivos([]));
  }, []);
  useEffect(cargarDispositivos, [cargarDispositivos]);

  const ejecutar = async (fn, mensaje) => {
    setError(null);
    setAviso(null);
    try {
      await fn();
      setAviso(mensaje);
    } catch (err) {
      setError(err.name === 'NotAllowedError' ? new Error('Se canceló la verificación en el dispositivo.')
        : err.name === 'InvalidStateError' ? new Error('Este dispositivo ya está registrado.') : err);
    }
  };

  const guardarNombre = (e) => {
    e.preventDefault();
    ejecutar(async () => { await put('/api/v1/usuarios/perfil', { nombreCompleto: nombre }); await recargarPerfil(); }, 'Perfil actualizado.');
  };

  const activarBiometria = () => ejecutar(async () => {
    await registrarBiometria(nombreDispositivo.trim() || navigator.platform || 'Este dispositivo');
    setNombreDispositivo('');
    cargarDispositivos();
  }, 'Listo. Ya puedes iniciar sesión con la huella, el rostro o el PIN de este dispositivo.');

  const eliminarCuenta = async () => {
    if (!window.confirm('¿Eliminar tu cuenta? Ya no podrás iniciar sesión.')) return;
    try {
      await del('/api/v1/usuarios/perfil');
      guardarSesion(null);
      navigate('/');
    } catch (err) {
      setError(err);
    }
  };

  return (
    <div className="pila angosto">
      <h1>Mi perfil</h1>
      <Alerta tipo="exito">{aviso}</Alerta>
      <Alerta error={error} />

      <section className="tarjeta pila">
        <ul className="datos">
          <li><span>Correo</span>{usuario.correoElectronico}</li>
          <li><span>Tipo de cuenta</span>{usuario.rol === 'proveedor' ? 'Dueño de negocio' : 'Cliente'}</li>
          <li><span>Miembro desde</span>{new Date(usuario.creadoEn).toLocaleDateString('es-MX', { dateStyle: 'long' })}</li>
        </ul>
        <form className="form fila-form" onSubmit={guardarNombre}>
          <label className="campo crece">
            <span>Nombre completo</span>
            <input required minLength={2} maxLength={100} value={nombre} onChange={(e) => setNombre(e.target.value)} />
          </label>
          <button className="btn btn-primario" disabled={nombre.trim() === usuario.nombreCompleto}>Guardar</button>
        </form>
      </section>

      <section className="tarjeta pila">
        <h2>Inicio de sesión con biometría</h2>
        <p className="tenue">Usa la huella, el rostro o el PIN de tu dispositivo para entrar sin contraseña.
          Tu dato biométrico nunca sale del dispositivo: ReservaYa solo guarda una clave pública.</p>
        {dispositivos.length > 0 && (
          <ul className="dispositivos">
            {dispositivos.map((d) => (
              <li key={d.id}>
                <span><strong>{d.nombreDispositivo}</strong> <span className="tenue chico">· desde {new Date(d.creadoEn).toLocaleDateString('es-MX')}</span></span>
                <button className="btn btn-fantasma btn-chico peligro"
                  onClick={() => ejecutar(async () => { await del(`/api/v1/biometria/credenciales/${d.id}`); cargarDispositivos(); }, 'Dispositivo eliminado.')}>Quitar</button>
              </li>
            ))}
          </ul>
        )}
        {biometriaDisponible() ? (
          <div className="fila-form">
            <label className="campo crece">
              <span>Nombre del dispositivo</span>
              <input maxLength={100} placeholder="Ej. Mi laptop" value={nombreDispositivo} onChange={(e) => setNombreDispositivo(e.target.value)} />
            </label>
            <button className="btn btn-secundario" onClick={activarBiometria}>Activar en este dispositivo</button>
          </div>
        ) : <p className="tenue chico">Tu navegador no soporta WebAuthn o la página no se abrió desde un origen seguro (https o localhost).</p>}
      </section>

      <section className="tarjeta pila zona-peligro">
        <h2>Eliminar cuenta</h2>
        <p className="tenue">Tu cuenta quedará desactivada y se cerrarán todas tus sesiones.</p>
        <button className="btn btn-peligro" onClick={eliminarCuenta}>Eliminar mi cuenta</button>
      </section>
    </div>
  );
}
