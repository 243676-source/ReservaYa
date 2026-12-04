// Biometría con WebAuthn (passkeys): la huella o el rostro nunca salen del dispositivo.
import { post } from './api.js';

const aBytes = (b64url) => {
  const b64 = b64url.replace(/-/g, '+').replace(/_/g, '/');
  const bin = atob(b64 + '==='.slice((b64.length + 3) % 4));
  return Uint8Array.from(bin, (c) => c.charCodeAt(0));
};

const aB64url = (buffer) => {
  const bytes = new Uint8Array(buffer);
  let bin = '';
  bytes.forEach((b) => (bin += String.fromCharCode(b)));
  return btoa(bin).replace(/\+/g, '-').replace(/\//g, '_').replace(/=+$/, '');
};

export const biometriaDisponible = () =>
  typeof window !== 'undefined' && !!window.PublicKeyCredential && window.isSecureContext;

export async function registrarBiometria(nombreDispositivo) {
  const d = await post('/api/v1/biometria/registro/desafio');
  const credencial = await navigator.credentials.create({
    publicKey: {
      challenge: aBytes(d.challenge),
      rp: { id: d.rpId, name: d.rpNombre },
      user: { id: aBytes(d.usuarioId), name: d.nombreUsuario, displayName: d.nombreVisible },
      pubKeyCredParams: [
        { type: 'public-key', alg: -7 },
        { type: 'public-key', alg: -257 },
        { type: 'public-key', alg: -8 },
      ],
      authenticatorSelection: { userVerification: 'required', residentKey: 'preferred' },
      excludeCredentials: d.credencialesExcluidas.map((id) => ({ type: 'public-key', id: aBytes(id) })),
      attestation: 'none',
      timeout: d.timeoutMs,
    },
  });
  const clave = credencial.response.getPublicKey?.();
  if (!clave) throw new Error('Tu navegador no permite leer la clave pública. Usa una versión reciente de Chrome, Edge, Firefox o Safari.');

  return post('/api/v1/biometria/registro/confirmacion', {
    credencialId: aB64url(credencial.rawId),
    clientDataJSON: aB64url(credencial.response.clientDataJSON),
    clavePublica: aB64url(clave),
    algoritmo: credencial.response.getPublicKeyAlgorithm(),
    nombreDispositivo: nombreDispositivo || null,
  });
}

export async function iniciarSesionBiometrica(correoElectronico) {
  const d = await post('/api/v1/biometria/autenticacion/desafio',
    { correoElectronico: correoElectronico || null }, { auth: false });
  const credencial = await navigator.credentials.get({
    publicKey: {
      challenge: aBytes(d.challenge),
      rpId: d.rpId,
      allowCredentials: d.credencialesPermitidas.map((id) => ({ type: 'public-key', id: aBytes(id) })),
      userVerification: 'required',
      timeout: d.timeoutMs,
    },
  });
  return post('/api/v1/biometria/autenticacion/validacion', {
    credencialId: aB64url(credencial.rawId),
    clientDataJSON: aB64url(credencial.response.clientDataJSON),
    authenticatorData: aB64url(credencial.response.authenticatorData),
    firma: aB64url(credencial.response.signature),
  }, { auth: false });
}
