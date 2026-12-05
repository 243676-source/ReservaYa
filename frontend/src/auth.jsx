import { createContext, useCallback, useContext, useEffect, useState } from 'react';
import { del, get, guardarSesion, leerSesion } from './api.js';

const AuthContext = createContext(null);

export function AuthProvider({ children }) {
  const [sesion, setSesion] = useState(leerSesion);
  const [usuario, setUsuario] = useState(null);
  const [cargando, setCargando] = useState(!!leerSesion());

  useEffect(() => {
    const sync = () => setSesion(leerSesion());
    window.addEventListener('reservaya:sesion', sync);
    window.addEventListener('storage', sync);
    return () => {
      window.removeEventListener('reservaya:sesion', sync);
      window.removeEventListener('storage', sync);
    };
  }, []);

  const recargarPerfil = useCallback(async () => {
    if (!leerSesion()) {
      setUsuario(null);
      setCargando(false);
      return;
    }
    try {
      setUsuario(await get('/api/v1/usuarios/perfil'));
    } catch {
      setUsuario(null);
    } finally {
      setCargando(false);
    }
  }, []);

  const tieneSesion = !!sesion?.accessToken;
  useEffect(() => {
    recargarPerfil();
  }, [tieneSesion, recargarPerfil]);

  const entrar = useCallback((tokens) => {
    setCargando(true);
    guardarSesion(tokens);
  }, []);

  const salir = useCallback(async () => {
    try {
      await del('/api/v1/sesiones/actual');
    } catch {
      /* la sesión local se borra de todos modos */
    }
    guardarSesion(null);
    setUsuario(null);
  }, []);

  const valor = {
    usuario,
    cargando,
    autenticado: tieneSesion && !!usuario,
    esProveedor: usuario?.rol === 'proveedor',
    entrar,
    salir,
    recargarPerfil,
  };
  return <AuthContext.Provider value={valor}>{children}</AuthContext.Provider>;
}

// El hook vive junto al proveedor a propósito (patrón habitual de Context).
// eslint-disable-next-line react-refresh/only-export-components
export const useAuth = () => useContext(AuthContext);
