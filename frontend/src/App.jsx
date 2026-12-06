import { Navigate, Route, Routes, useSearchParams } from 'react-router-dom';
import { destinoSeguro } from './api.js';
import { useAuth } from './auth.jsx';
import Layout from './components/Layout.jsx';
import Cargando from './components/Cargando.jsx';
import Inicio from './pages/Inicio.jsx';
import Login from './pages/Login.jsx';
import Registro from './pages/Registro.jsx';
import Verificar from './pages/Verificar.jsx';
import Recuperar from './pages/Recuperar.jsx';
import Negocios from './pages/Negocios.jsx';
import NegocioDetalle from './pages/NegocioDetalle.jsx';
import Citas from './pages/Citas.jsx';
import Perfil from './pages/Perfil.jsx';
import MisNegocios from './pages/MisNegocios.jsx';
import NegocioForm from './pages/NegocioForm.jsx';
import NegocioAdmin from './pages/NegocioAdmin.jsx';

function Privada({ children, soloProveedor = false }) {
  const { autenticado, cargando, esProveedor } = useAuth();
  if (cargando) return <Cargando />;
  if (!autenticado) return <Navigate to="/login" replace />;
  if (soloProveedor && !esProveedor) return <Navigate to="/negocios" replace />;
  return children;
}

function SoloInvitado({ children }) {
  const { autenticado, cargando } = useAuth();
  const volver = useSearchParams()[0].get('volver');
  if (cargando) return <Cargando />;
  return autenticado ? <Navigate to={destinoSeguro(volver)} replace /> : children;
}

export default function App() {
  return (
    <Layout>
      <Routes>
        <Route path="/" element={<SoloInvitado><Inicio /></SoloInvitado>} />
        <Route path="/login" element={<SoloInvitado><Login /></SoloInvitado>} />
        <Route path="/registro" element={<SoloInvitado><Registro /></SoloInvitado>} />
        <Route path="/verificar" element={<SoloInvitado><Verificar /></SoloInvitado>} />
        <Route path="/recuperar" element={<SoloInvitado><Recuperar /></SoloInvitado>} />

        <Route path="/negocios" element={<Privada><Negocios /></Privada>} />
        <Route path="/negocios/:id" element={<Privada><NegocioDetalle /></Privada>} />
        {/* Link público del negocio (el que el dueño comparte o imprime como QR): no pide iniciar sesión. */}
        <Route path="/b/:slug" element={<NegocioDetalle />} />
        <Route path="/citas" element={<Privada><Citas /></Privada>} />
        <Route path="/perfil" element={<Privada><Perfil /></Privada>} />

        <Route path="/mis-negocios" element={<Privada soloProveedor><MisNegocios /></Privada>} />
        <Route path="/mis-negocios/nuevo" element={<Privada soloProveedor><NegocioForm /></Privada>} />
        <Route path="/mis-negocios/:id" element={<Privada soloProveedor><NegocioAdmin /></Privada>} />
        <Route path="/mis-negocios/:id/editar" element={<Privada soloProveedor><NegocioForm /></Privada>} />

        <Route path="*" element={<Navigate to="/" replace />} />
      </Routes>
    </Layout>
  );
}
