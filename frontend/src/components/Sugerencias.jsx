/** Lista de coincidencias de Nominatim para que el usuario elija la correcta. */
export default function Sugerencias({ opciones, elegida, onElegir }) {
  if (!opciones || opciones.length < 2) return null;
  return (
    <div className="sugerencias">
      <p className="chico tenue">¿No es el lugar correcto? Elige otra coincidencia o marca el punto en el mapa:</p>
      <ul>
        {opciones.map((o, i) => {
          const activa = elegida && o.latitud === elegida.lat && o.longitud === elegida.lng;
          return (
            <li key={`${o.latitud},${o.longitud},${i}`}>
              <button type="button" className={`sugerencia${activa ? ' activa' : ''}`} onClick={() => onElegir(o)}>
                {o.direccionEncontrada}
              </button>
            </li>
          );
        })}
      </ul>
    </div>
  );
}
