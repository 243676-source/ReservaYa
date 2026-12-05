import { useEffect, useRef } from 'react';
import L from 'leaflet';

const icono = (color) => L.divIcon({
  className: '',
  html: `<span class="pin" style="--pin:${color}"></span>`,
  iconSize: [26, 26],
  iconAnchor: [13, 26],
  popupAnchor: [0, -24],
});

/**
 * Mapa con teselas de OpenStreetMap.
 * puntos: [{ id, lat, lng, titulo, subtitulo, href }]; origen: { lat, lng, titulo? } opcional (ubicación buscada)
 * onElegir(lat, lng): si se pasa, un clic en el mapa o arrastrar el pin azul fija esa posición.
 */
export default function Mapa({ puntos = [], origen = null, radioKm = null, alto = 320, onElegir = null }) {
  const div = useRef(null);
  const mapa = useRef(null);
  const capa = useRef(null);
  const elegir = useRef(onElegir);
  elegir.current = onElegir;
  const elegible = onElegir != null;

  useEffect(() => {
    mapa.current = L.map(div.current, { scrollWheelZoom: false }).setView([16.7531, -93.1156], 13);
    L.tileLayer('https://tile.openstreetmap.org/{z}/{x}/{y}.png', {
      maxZoom: 19,
      attribution: '&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a>',
    }).addTo(mapa.current);
    capa.current = L.layerGroup().addTo(mapa.current);
    mapa.current.on('click', (e) => elegir.current?.(redondear(e.latlng.lat), redondear(e.latlng.lng)));
    return () => mapa.current.remove();
  }, []);

  useEffect(() => {
    const grupo = capa.current;
    grupo.clearLayers();
    const limites = [];
    puntos.forEach((p) => {
      const m = L.marker([p.lat, p.lng], { icon: icono('#c2502e') }).addTo(grupo);
      const enlace = p.href ? `<br><a href="${p.href}">Ver negocio</a>` : '';
      m.bindPopup(`<strong>${escapar(p.titulo)}</strong>${p.subtitulo ? `<br>${escapar(p.subtitulo)}` : ''}${enlace}`);
      limites.push([p.lat, p.lng]);
    });
    if (origen) {
      const pin = L.marker([origen.lat, origen.lng], { icon: icono('#2f5d8a'), draggable: elegible })
        .addTo(grupo).bindPopup(escapar(origen.titulo || 'Tu ubicación'));
      pin.on('dragend', () => {
        const { lat, lng } = pin.getLatLng();
        elegir.current?.(redondear(lat), redondear(lng));
      });
      limites.push([origen.lat, origen.lng]);
      if (radioKm) {
        L.circle([origen.lat, origen.lng], { radius: radioKm * 1000, color: '#2f5d8a', weight: 1, fillOpacity: 0.06 }).addTo(grupo);
      }
    }
    if (limites.length === 1) {
      // Si el punto ya se ve (p. ej. el usuario lo acaba de mover), no cambiamos el zoom que eligió.
      const m = mapa.current;
      if (!(m.getZoom() >= 15 && m.getBounds().contains(limites[0]))) m.setView(limites[0], Math.max(m.getZoom(), 16));
    }
    else if (limites.length > 1) mapa.current.fitBounds(limites, { padding: [30, 30], maxZoom: 15 });
  }, [puntos, origen, radioKm, elegible]);

  return <div ref={div} className={`mapa${elegible ? ' mapa-elegible' : ''}`} style={{ height: alto }} />;
}

function redondear(n) {
  return Math.round(n * 1e6) / 1e6;
}

function escapar(t) {
  return String(t).replace(/[&<>"']/g, (c) => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
}
