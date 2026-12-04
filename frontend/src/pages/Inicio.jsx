import { Link } from 'react-router-dom';

export default function Inicio() {
  return (
    <section className="portada">
      <div className="portada-texto">
        <p className="etiqueta">Barberías · Spas · Consultorios · Talleres</p>
        <h1>Agenda tu cita sin llamadas ni mensajes.</h1>
        <p className="portada-sub">
          Encuentra negocios cerca de ti, revisa sus servicios y precios, y reserva en el horario que te
          convenga. Si tienes un negocio, publica tus servicios y confirma tus citas en un solo lugar.
        </p>
        <div className="acciones">
          <Link to="/registro" className="btn btn-primario">Crear cuenta</Link>
          <Link to="/login" className="btn btn-secundario">Ya tengo cuenta</Link>
        </div>
      </div>
      <ul className="portada-puntos">
        <li><strong>Sin empalmes</strong><span>El sistema no deja reservar un horario que ya está ocupado.</span></li>
        <li><strong>Cerca de ti</strong><span>Escribe tu dirección y te mostramos los negocios dentro del radio que elijas.</span></li>
        <li><strong>Para dueños</strong><span>Administra tus negocios y servicios, y confirma o rechaza cada cita.</span></li>
      </ul>
    </section>
  );
}
