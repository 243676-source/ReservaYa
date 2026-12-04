// Muestra un error de la API (formato RFC 7807) o un mensaje.
export default function Alerta({ error, tipo = 'error', children }) {
  if (!error && !children) return null;
  const errores = error?.errors || [];
  return (
    <div className={`alerta alerta-${tipo}`} role={tipo === 'error' ? 'alert' : 'status'}>
      {error ? <strong>{error.message}</strong> : children}
      {errores.length > 0 && (
        <ul>{errores.map((e, i) => <li key={i}>{e.mensaje}</li>)}</ul>
      )}
    </div>
  );
}
