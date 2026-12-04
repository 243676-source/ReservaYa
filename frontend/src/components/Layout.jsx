import { Link, NavLink, useNavigate } from 'react-router-dom';
import { useAuth } from '../auth.jsx';

export default function Layout({ children }) {
  const { autenticado, usuario, esProveedor, salir } = useAuth();
  const navigate = useNavigate();

  const cerrar = async () => {
    await salir();
    navigate('/login');
  };

  return (
    <div className="app">
      <header className="barra">
        <div className="contenedor barra-interior">
          <Link to={autenticado ? '/negocios' : '/'} className="logo">
            <span className="logo-marca">✓</span> ReservaYa
          </Link>
          {autenticado ? (
            <nav className="nav">
              <NavLink to="/negocios">Negocios</NavLink>
              {esProveedor && <NavLink to="/mis-negocios">Mis negocios</NavLink>}
              <NavLink to="/citas">{esProveedor ? 'Citas recibidas' : 'Mis citas'}</NavLink>
              <NavLink to="/perfil" className="nav-usuario" title="Mi perfil">
                <span className="avatar">{usuario.nombreCompleto.charAt(0)}</span>
                <span className="solo-escritorio">{usuario.nombreCompleto.split(' ')[0]}</span>
              </NavLink>
              <button className="btn btn-fantasma btn-chico" onClick={cerrar}>Salir</button>
            </nav>
          ) : (
            <nav className="nav">
              <NavLink to="/login">Iniciar sesión</NavLink>
              <Link to="/registro" className="btn btn-primario btn-chico">Crear cuenta</Link>
            </nav>
          )}
        </div>
      </header>
      <main className="contenedor principal">{children}</main>
      <footer className="pie">
        <div className="contenedor">
          ReservaYa · Leonardo Ventura Ozuna · Ubicaciones con{' '}
          <a href="https://nominatim.openstreetmap.org/" target="_blank" rel="noreferrer">Nominatim</a> ·
          Datos de mapas ©{' '}
          <a href="https://www.openstreetmap.org/copyright" target="_blank" rel="noreferrer">colaboradores de OpenStreetMap</a>
        </div>
      </footer>
    </div>
  );
}
