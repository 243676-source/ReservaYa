import { useEffect, useMemo, useState } from 'react';
import { get, hoyISO, pad } from '../api.js';
import Alerta from './Alerta.jsx';

const PASO_MIN = 15;
const aMin = (hhmm) => Number(hhmm.slice(0, 2)) * 60 + Number(hhmm.slice(3, 5));
const aHHMM = (m) => `${pad(Math.floor(m / 60))}:${pad(m % 60)}`;

/**
 * Muestra los horarios del día dentro del horario del negocio, marcando como no disponibles
 * los ya ocupados y los que ya pasaron. "propia" = cita que se está reprogramando (no cuenta como ocupada).
 */
export default function SelectorHorario({ negocio, duracion, valor, onCambio, propia = null }) {
  const [fecha, setFecha] = useState(valor ? valor.slice(0, 10) : hoyISO());
  const [ocupados, setOcupados] = useState([]);
  const [error, setError] = useState(null);

  useEffect(() => {
    let vigente = true;
    setError(null);
    get(`/api/v1/negocios/${negocio.id}/horarios-ocupados?fecha=${fecha}`)
      .then((d) => vigente && setOcupados(d))
      .catch((e) => vigente && setError(e));
    return () => { vigente = false; };
  }, [negocio.id, fecha]);

  const horarios = useMemo(() => {
    const apertura = aMin(negocio.horaApertura);
    const cierre = aMin(negocio.horaCierre);
    const ahora = new Date();
    const esHoy = fecha === hoyISO();
    const minAhora = ahora.getHours() * 60 + ahora.getMinutes();
    const intervalos = ocupados
      .filter((o) => !(propia && o.inicio === propia.inicio && o.fin === propia.fin))
      .map((o) => [o.inicio.slice(0, 10) < fecha ? 0 : aMin(o.inicio.slice(11, 16)),
        o.fin.slice(0, 10) > fecha ? 24 * 60 : aMin(o.fin.slice(11, 16))]);

    const lista = [];
    for (let m = apertura; m + duracion <= cierre; m += PASO_MIN) {
      const fin = m + duracion;
      const pasado = esHoy && m <= minAhora;
      const ocupado = intervalos.some(([a, b]) => m < b && fin > a);
      lista.push({ hhmm: aHHMM(m), disponible: !pasado && !ocupado, motivo: pasado ? 'Ya pasó' : ocupado ? 'Ocupado' : '' });
    }
    return lista;
  }, [negocio, duracion, ocupados, fecha, propia]);

  const seleccion = valor && valor.slice(0, 10) === fecha ? valor.slice(11, 16) : null;
  const maxFecha = (() => { const d = new Date(); d.setDate(d.getDate() + 90); return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`; })();

  return (
    <div className="selector-horario">
      <label className="campo">
        <span>Fecha</span>
        <input type="date" value={fecha} min={hoyISO()} max={maxFecha}
          onChange={(e) => { setFecha(e.target.value); onCambio(null); }} />
      </label>
      <Alerta error={error} />
      <div className="horarios" role="listbox" aria-label="Horarios disponibles">
        {horarios.length === 0 && <p className="tenue">El servicio no cabe en el horario de atención.</p>}
        {horarios.map((h) => (
          <button key={h.hhmm} type="button" role="option" aria-selected={seleccion === h.hhmm}
            className={`horario ${seleccion === h.hhmm ? 'activo' : ''}`}
            disabled={!h.disponible} title={h.motivo}
            onClick={() => onCambio(`${fecha}T${h.hhmm}:00`)}>
            {h.hhmm}
          </button>
        ))}
      </div>
      <p className="tenue chico">Horario de atención: {negocio.horaApertura.slice(0, 5)} – {negocio.horaCierre.slice(0, 5)}. Los horarios tachados ya están ocupados.</p>
    </div>
  );
}
