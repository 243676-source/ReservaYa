# ReservaYa – Frontend (React + Vite)

Cliente web que consume la API REST de ReservaYa (`../backend`).

## Cómo correrlo

1. Arranca el backend (puerto 8080):
   ```powershell
   cd ..\backend; mvn spring-boot:run
   ```
2. Instala y arranca el frontend (puerto 5173, ya permitido en CORS):
   ```powershell
   npm install; npm run dev
   ```
3. Abre http://localhost:5173

La URL de la API se configura en `.env` con `VITE_API_URL` (ver `.env.example`).

## Cuentas demo (con `app.seed.enabled=true` en el backend)

- Cliente: `cliente.demo@reservaya.com`
- Proveedor: `proveedor.demo@reservaya.com`
- Contraseña de ambas: la de `DatosDemo.java`

## Qué incluye

| Pantalla | Endpoints que usa |
|---|---|
| Registro, verificación OTP, login, recuperar contraseña | `/usuarios`, `/codigos-otp`, `/codigos-otp/verificacion`, `/sesiones`, `/contrasenas/*` |
| Login con huella / rostro / PIN (WebAuthn) | `/biometria/autenticacion/*`, `/biometria/registro/*` |
| Negocios, búsqueda de cercanos y mapa | `/negocios`, `/ubicaciones/busqueda`, `/negocios/cercanos` |
| Detalle y reserva con horarios disponibles | `/negocios/{id}`, `/negocios/{id}/servicios`, `/negocios/{id}/horarios-ocupados`, `POST /citas` |
| Mis citas / Citas recibidas | `GET /citas`, `PUT /citas/{id}`, `PATCH /citas/{id}/estado`, `DELETE /citas/{id}` |
| Mis negocios (proveedor) | `/negocios/mis-negocios`, `POST/PUT/DELETE /negocios`, `/servicios` |
| Perfil | `/usuarios/perfil`, `DELETE /sesiones/actual` |

El access token se renueva solo con el refresh token cuando vence (15 min).

**Códigos OTP en desarrollo:** si no configuras SMTP (`MAIL_HOST` en el `.env` del backend), el código
de 6 dígitos aparece en la consola del backend.

Los mapas usan teselas de OpenStreetMap y la geocodificación se hace siempre desde el backend con
Nominatim; la atribución a OpenStreetMap aparece en el pie de página y en cada mapa.
