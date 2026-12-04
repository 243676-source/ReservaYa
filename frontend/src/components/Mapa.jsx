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
 * puntos: [{ id, lat, lng, titulo, subtitulo, href }]; origen: { lat, lng } opcional (ubicación buscada)
 */
export default function Mapa({ puntos = [], origen = null, radioKm = null, alto = 320 }) {
  const div = useRef(null);
  const mapa = useRef(null);
  const capa = useRef(null);

  useEffect(() => {
    mapa.current = L.map(div.current, { scrollWheelZoom: false }).setView([16.7531, -93.1156], 13);
    L.tileLayer('https://tile.openstreetmap.org/{z}/{x}/{y}.png', {
      maxZoom: 19,
      attribution: '&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a>',
    }).addTo(mapa.current);
    capa.current = L.layerGroup().addTo(mapa.current);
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
      L.marker([origen.lat, origen.lng], { icon: icono('#2f5d8a') }).addTo(grupo).bindPopup('Tu ubicación');
      limites.push([origen.lat, origen.lng]);
      if (radioKm) {
        L.circle([origen.lat, origen.lng], { radius: radioKm * 1000, color: '#2f5d8a', weight: 1, fillOpacity: 0.06 }).addTo(grupo);
      }
    }
    if (limites.length === 1) mapa.current.setView(limites[0], 15);
    else if (limites.length > 1) mapa.current.fitBounds(limites, { padding: [30, 30], maxZoom: 15 });
  }, [puntos, origen, radioKm]);

  return <div ref={div} className="mapa" style={{ height: alto }} />;
}

function escapar(t) {
  return String(t).replace(/[&<>"']/g, (c) => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
}
