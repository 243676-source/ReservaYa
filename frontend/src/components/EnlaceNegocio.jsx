import { useEffect, useState } from 'react';
import QRCode from 'qrcode';

/**
 * Link directo y código QR de un negocio, para que el dueño los comparta (WhatsApp, redes, un QR impreso en
 * el local). Quien lo abre llega directo a la página del negocio, sin tener que buscarlo dentro de ReservaYa.
 * El QR se genera en el navegador: no se manda el link a ningún servicio externo.
 */
export default function EnlaceNegocio({ negocio }) {
  const url = `${window.location.origin}/b/${negocio.slug}`;
  const [qr, setQr] = useState(null);
  const [copiado, setCopiado] = useState(false);

  useEffect(() => {
    let vigente = true;
    QRCode.toDataURL(url, { width: 640, margin: 2, errorCorrectionLevel: 'M', color: { dark: '#1f2328', light: '#ffffff' } })
      .then((d) => vigente && setQr(d))
      .catch(() => vigente && setQr(null));
    return () => { vigente = false; };
  }, [url]);

  const copiar = async () => {
    try {
      await navigator.clipboard.writeText(url);
      setCopiado(true);
      setTimeout(() => setCopiado(false), 2000);
    } catch {
      window.prompt('Copia el link de tu negocio:', url);
    }
  };

  return (
    <section className="tarjeta pila enlace-negocio">
      <h2>Link para tus clientes</h2>
      <p className="tenue chico">
        Compártelo o imprime el QR: tus clientes llegan directo a tu negocio y agendan sin buscarte.
      </p>
      <div className="enlace-url">
        <input readOnly value={url} aria-label="Link público del negocio" onFocus={(e) => e.target.select()} />
        <button type="button" className="btn btn-secundario btn-chico" onClick={copiar}>
          {copiado ? '¡Copiado!' : 'Copiar'}
        </button>
      </div>
      {qr && <img className="enlace-qr" src={qr} alt={`Código QR de ${negocio.nombre}`} width={200} height={200} />}
      <div className="acciones">
        {qr && <a className="btn btn-primario btn-chico" href={qr} download={`qr-${negocio.slug}.png`}>Descargar QR</a>}
        <a className="btn btn-fantasma btn-chico" href={url} target="_blank" rel="noopener noreferrer">Abrir página pública</a>
      </div>
    </section>
  );
}
