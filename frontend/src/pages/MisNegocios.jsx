import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { get } from '../api.js';
import Alerta from '../components/Alerta.jsx';
import Cargando from '../components/Cargando.jsx';

export default function MisNegocios() {
  const [negocios, setNegocios] = useState(null);
  const [error, setError] = useState(null);

  useEffect(() => { get('/api/v1/negocios/mis-negocios?limit=100').then(setNegocios).catch(setError); }, []);

  return (
    <div className="pila">
      <header className="encabezado">
        <div>
          <h1>Mis negocios</h1>
          <p className="tenue">Administra tus negocios, sus servicios y precios.</p>
        </div>
        <Link to="/mis-negocios/nuevo" className="btn btn-primario">Nuevo negocio</Link>
      </header>
      <Alerta error={error} />
      {negocios === null && !error && <Cargando />}
      {negocios?.length === 0 && (
        <div className="vacio tarjeta">
          <p>Todavía no registras ningún negocio.</p>
          <Link to="/mis-negocios/nuevo" className="btn btn-primario">Registrar mi primer negocio</Link>
        </div>
      )}
      <div className="rejilla">
        {negocios?.map((n) => (
          <Link key={n.id} to={`/mis-negocios/${n.id}`} className="tarjeta tarjeta-negocio">
            <span className="chip">{n.categoria}</span>
            <h3>{n.nombre}</h3>
            <p className="chico">{n.direccion}</p>
            <p className="chico tenue">{n.horaApertura.slice(0, 5)} – {n.horaCierre.slice(0, 5)}</p>
          </Link>
        ))}
      </div>
    </div>
  );
}
