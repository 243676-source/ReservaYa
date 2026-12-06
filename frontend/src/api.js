export const API_URL = (import.meta.env.VITE_API_URL || 'http://localhost:8080').replace(/\/$/, '');

const CLAVE = 'reservaya.sesion';

export function leerSesion() {
  try {
    return JSON.parse(localStorage.getItem(CLAVE)) || null;
  } catch {
    return null;
  }
}

export function guardarSesion(tokens) {
  if (!tokens) {
    localStorage.removeItem(CLAVE);
  } else {
    localStorage.setItem(CLAVE, JSON.stringify({
      accessToken: tokens.accessToken,
      refreshToken: tokens.refreshToken,
      rol: tokens.rol,
    }));
  }
  window.dispatchEvent(new Event('reservaya:sesion'));
}

export class ApiError extends Error {
  constructor(status, problema) {
    super(problema?.detail || problema?.title || 'Ocurrió un error inesperado.');
    this.status = status;
    this.code = problema?.code;
    this.title = problema?.title;
    this.errors = problema?.errors || [];
  }
}

let renovando = null;

async function renovarTokens() {
  const sesion = leerSesion();
  if (!sesion?.refreshToken) return false;
  if (!renovando) {
    renovando = fetch(`${API_URL}/api/v1/tokens/renovacion`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ refreshToken: sesion.refreshToken }),
    })
      .then(async (r) => {
        if (!r.ok) {
          guardarSesion(null);
          return false;
        }
        const json = await r.json();
        guardarSesion(json.data);
        return true;
      })
      .catch(() => false)
      .finally(() => {
        renovando = null;
      });
  }
  return renovando;
}

export async function api(ruta, { method = 'GET', body, auth = true, reintento = true } = {}) {
  const headers = { Accept: 'application/json' };
  if (body !== undefined) headers['Content-Type'] = 'application/json';
  const sesion = leerSesion();
  if (auth && sesion?.accessToken) headers.Authorization = `Bearer ${sesion.accessToken}`;

  let respuesta;
  try {
    respuesta = await fetch(`${API_URL}${ruta}`, {
      method,
      headers,
      body: body === undefined ? undefined : JSON.stringify(body),
    });
  } catch {
    throw new ApiError(0, { detail: 'No se pudo conectar con el servidor. ¿Está encendido el backend?' });
  }

  if (respuesta.status === 401 && auth && reintento && sesion?.refreshToken) {
    if (await renovarTokens()) {
      return api(ruta, { method, body, auth, reintento: false });
    }
  }

  if (respuesta.status === 204) return null;

  const texto = await respuesta.text();
  let json = null;
  try {
    json = texto ? JSON.parse(texto) : null;
  } catch {
    json = null;
  }

  if (!respuesta.ok) {
    if (respuesta.status === 401 && auth) guardarSesion(null);
    throw new ApiError(respuesta.status, json);
  }
  return json;
}

// Atajos que devuelven directamente "data"
export const get = async (ruta, opciones) => (await api(ruta, opciones))?.data;
export const post = async (ruta, body, opciones) => (await api(ruta, { ...opciones, method: 'POST', body }))?.data;
export const put = async (ruta, body) => (await api(ruta, { method: 'PUT', body }))?.data;
export const patch = async (ruta, body, opciones) => (await api(ruta, { ...opciones, method: 'PATCH', body }))?.data;
export const del = (ruta) => api(ruta, { method: 'DELETE' });

/**
 * Destino al que se regresa después de iniciar sesión (?volver=/b/mi-negocio). Solo se aceptan rutas internas
 * simples: así un link manipulado (?volver=https://sitio-falso.com o //sitio-falso.com) no puede usarse
 * para mandar al usuario a otra página después de escribir su contraseña (open redirect).
 */
export const destinoSeguro = (volver) => (
  typeof volver === 'string' && /^\/[A-Za-z0-9/_-]*$/.test(volver) && !volver.startsWith('//') ? volver : '/negocios'
);

/** Agrega ?volver=... a una ruta solo si hay un destino válido. */
export const conVolver = (ruta, volver) => (
  volver && destinoSeguro(volver) === volver ? `${ruta}${ruta.includes('?') ? '&' : '?'}volver=${encodeURIComponent(volver)}` : ruta
);

// Utilidades de fechas: el backend usa LocalDateTime sin zona ("2026-12-05T10:00:00").
export const pad = (n) => String(n).padStart(2, '0');
export const hoyISO = () => {
  const d = new Date();
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`;
};
export const fechaLarga = (iso) =>
  new Date(iso).toLocaleDateString('es-MX', { weekday: 'long', day: 'numeric', month: 'long', year: 'numeric' });
export const hora = (iso) => (iso || '').slice(11, 16);
export const dinero = (n) =>
  Number(n).toLocaleString('es-MX', { style: 'currency', currency: 'MXN' });
