# Plan y documentación de pruebas de servicios web — ReservaYa API

Matriz de pruebas de la API REST de ReservaYa (Spring Boot 4 + JWT), con evidencia de ejecución por caso,
bugs reales encontrados durante las pruebas y cómo se corrigieron.

| Dato | Valor |
|---|---|
| API bajo prueba | ReservaYa API v1.0.0, `http://localhost:8080/api/v1` |
| Documentación de referencia | Swagger UI en `/swagger-ui.html` · especificación en [`backend/docs/openapi.yaml`](../../backend/docs/openapi.yaml) (37 operaciones) |
| Herramientas | Postman (colección v2.1) + Newman 6 con reportes `json` y `htmlextra` |
| Casos | **35** (CP-01 … CP-35) en 5 categorías, más 1 paso de preparación y 1 de verificación |
| Resultado final | **40 peticiones · 191 aserciones · 0 fallos** · tiempo promedio 49 ms |
| Reporte completo | [`reporte/reporte-newman.html`](reporte/reporte-newman.html) |

## Contenido de esta carpeta

| Archivo | Para qué sirve |
|---|---|
| `ReservaYa-QA.postman_collection.json` | La colección: un request por caso, con sus aserciones `pm.test` |
| `ReservaYa-QA-local.postman_environment.json` | Variables del entorno local (URL, cuentas demo) |
| `evidencias/CP-XX.png` | Una captura por caso: petición enviada, código HTTP, tiempo, cuerpo JSON y aserciones |
| `reporte/reporte-newman.html` | Reporte de la corrida final (todo en verde) |
| `reporte/corrida-1-con-hallazgo-CP-16.html` | Reporte de la primera corrida, con el fallo de CP-16 antes de corregirlo |
| `scripts/generar-coleccion.py` | Genera la colección (fuente de verdad de los casos) |
| `scripts/generar-evidencias.mjs` | Convierte el resultado JSON de Newman en las capturas `CP-XX.png` |

## Aserciones globales (se aplican a las 40 peticiones)

Además de las pruebas propias de cada caso, la colección ejecuta en **todas** las respuestas:

1. **Tiempo de respuesta < 2000 ms** (buenas prácticas: tiempos de respuesta).
2. **`Content-Type` JSON** (`application/json` o `application/problem+json`), salvo en `OPTIONS` y `204 No Content`.
3. **Errores sin información interna**: en toda respuesta 4xx/5xx se verifica que el cuerpo no contenga trazas
   (`stack`, `exception`, `at org.`), nombres de librerías (`hibernate`, `jdbc`), columnas sensibles
   (`password_hash`) ni sentencias SQL.

## Matriz de pruebas

Columnas: **Endpoint** y **operationId** coinciden con la documentación Swagger/OpenAPI. "Obtenido" es el
código real de la corrida final. Cada ID enlaza a su evidencia.

### 1. Funcionales — camino feliz (200 / 201 / 204)

| ID | Caso | Endpoint · operationId | Entrada | Esperado | Obtenido | Estado |
|---|---|---|---|---|---|---|
| [CP-01](evidencias/CP-01.png) | Iniciar sesión con credenciales válidas | `POST /sesiones` · iniciarSesion | Correo y contraseña del cliente demo | 200; `accessToken`, `refreshToken`, tipo `Bearer`; sin contraseña ni hash | 200 | ✅ Pasa |
| [CP-02](evidencias/CP-02.png) | Crear un negocio (proveedor) | `POST /negocios` · crear | Nombre, categoría, dirección, coordenadas | 201 con `id` y los datos enviados | 201 | ✅ Pasa |
| [CP-03](evidencias/CP-03.png) | Agregar un servicio al negocio | `POST /negocios/{negocioId}/servicios` · crear_1 | Nombre, duración 30 min, precio 120 | 201, servicio ligado al negocio | 201 | ✅ Pasa |
| [CP-04](evidencias/CP-04.png) | Listar negocios con paginación | `GET /negocios?page=1&limit=5` · listar | Token de cliente | 200 con envelope `success` / `data` / `pagination` | 200 | ✅ Pasa |
| [CP-05](evidencias/CP-05.png) | Agendar una cita (cliente) | `POST /citas` · crear_2 | `servicioId`, fecha a 7 días 10:00 | 201, estado `PENDIENTE`, fin = inicio + 30 min | 201 | ✅ Pasa |
| [CP-06](evidencias/CP-06.png) | Confirmar la cita (dueño del negocio) | `PATCH /citas/{id}/estado` · cambiarEstado | `{"estado":"CONFIRMADA"}` | 200, estado `CONFIRMADA` | 200 | ✅ Pasa |
| [CP-07](evidencias/CP-07.png) | Actualizar el precio del servicio | `PUT /servicios/{id}` · actualizar | Servicio completo con precio 150 | 200, precio = 150 | 200 | ✅ Pasa |
| [CP-32](evidencias/CP-32.png) | Cancelar la cita (cliente) | `PATCH /citas/{id}/estado` · cambiarEstado | `{"estado":"CANCELADA"}` | 200, estado `CANCELADA` | 200 | ✅ Pasa |
| [CP-33](evidencias/CP-33.png) | Eliminar la cita cancelada | `DELETE /citas/{id}` · eliminar_2 | — | 204 sin cuerpo | 204 | ✅ Pasa |
| [CP-34](evidencias/CP-34.png) | Eliminar el servicio | `DELETE /servicios/{id}` · eliminar | — | 204 | 204 | ✅ Pasa |
| [CP-35](evidencias/CP-35.png) | Eliminar el negocio | `DELETE /negocios/{id}` · eliminar_1 | — | 204; un GET posterior responde 404 `BUSINESS_NOT_FOUND` | 204 / 404 | ✅ Pasa |

> CP-32 a CP-35 se ejecutan al final (carpeta "6 · Limpieza") para dejar la base de datos como estaba.

### 2. Validación de tipos de datos y esquemas (400)

| ID | Caso | Endpoint · operationId | Entrada | Esperado | Obtenido | Estado |
|---|---|---|---|---|---|---|
| [CP-08](evidencias/CP-08.png) | Texto en un parámetro numérico | `GET /negocios/abc` · obtener | `id = "abc"` | 400 `INVALID_PARAMETER` en RFC 7807, sin repetir el valor | 400 | ✅ Pasa · 🐞 [BUG-02](#bug-02--errores-del-framework-en-inglés-sin-code-y-con-detalles-internos) |
| [CP-09](evidencias/CP-09.png) | Fecha inválida en el cuerpo | `POST /citas` · crear_2 | `"2027-13-45T25:00:00"` | 400 `INVALID_REQUEST_BODY` | 400 | ✅ Pasa |
| [CP-10](evidencias/CP-10.png) | Registro con correo mal formado y campos vacíos / null | `POST /usuarios` · registrar | Nombre `""`, correo sin `@`, password `null` | 400 `VALIDATION_ERROR` con un error por campo | 400 | ✅ Pasa |
| [CP-11](evidencias/CP-11.png) | JSON mal estructurado (cuerpo cortado) | `POST /citas` · crear_2 | `{ "servicioId": 1, "fechaHoraInicio":` | 400 `INVALID_REQUEST_BODY` | 400 | ✅ Pasa |
| [CP-12](evidencias/CP-12.png) | Parámetro obligatorio faltante | `GET /negocios/{id}/horarios-ocupados` · horariosOcupados | Sin `fecha` | 400 `MISSING_PARAMETER` | 400 | ✅ Pasa · 🐞 [BUG-02](#bug-02--errores-del-framework-en-inglés-sin-code-y-con-detalles-internos) |
| [CP-13](evidencias/CP-13.png) | Coordenadas `NaN` en búsqueda de cercanos | `GET /negocios/cercanos` · cercanos | `latitud=NaN&longitud=NaN` | 400 `INVALID_COORDINATES` | 400 | ✅ Pasa · 🐞 [BUG-03](#bug-03--coordenadas-nan-aceptadas-como-válidas) |

### 3. Lógica de negocio (404 / 409 / reglas)

| ID | Caso | Endpoint · operationId | Entrada | Esperado | Obtenido | Estado |
|---|---|---|---|---|---|---|
| [CP-14](evidencias/CP-14.png) | Agendar en un horario ya ocupado | `POST /citas` · crear_2 | Mismo servicio y hora que CP-05 | 409 `TIME_SLOT_TAKEN` | 409 | ✅ Pasa |
| [CP-15](evidencias/CP-15.png) | Agendar una cita en el pasado | `POST /citas` · crear_2 | `"2020-01-10T10:00:00"` | 400 `APPOINTMENT_IN_PAST` | 400 | ✅ Pasa |
| [CP-16](evidencias/CP-16.png) | Registrar un correo duplicado | `POST /usuarios` · registrar | Correo del cliente demo | 409 `USER_ALREADY_EXISTS` en < 2 s | 409 | ✅ Pasa · 🐞 [BUG-04](#bug-04--registro-lento-más-de-2-s-por-consulta-dns-sin-caché) |
| [CP-17](evidencias/CP-17.png) | Consultar un negocio inexistente | `GET /negocios/999999` · obtener | — | 404 `BUSINESS_NOT_FOUND` | 404 | ✅ Pasa |
| [CP-18](evidencias/CP-18.png) | Eliminar una cita confirmada sin cancelarla | `DELETE /citas/{id}` · eliminar_2 | Cita en estado `CONFIRMADA` | 409 `INVALID_STATE_TRANSITION` | 409 | ✅ Pasa |

### 4. Seguridad (401 / 403 / inyección / fuga de información)

| ID | Caso | Endpoint · operationId | Entrada | Esperado | Obtenido | Estado |
|---|---|---|---|---|---|---|
| [CP-19](evidencias/CP-19.png) | Endpoint protegido sin token | `GET /negocios` · listar | Sin `Authorization` | 401 en RFC 7807 | 401 | ✅ Pasa |
| [CP-20](evidencias/CP-20.png) | Token con el payload alterado | `GET /negocios` · listar | Payload cambiado a `ROLE_ADMIN`, firma original | 401 (firma no coincide) | 401 | ✅ Pasa |
| [CP-21](evidencias/CP-21.png) | Token con un carácter extra en la firma | `GET /negocios` · listar | Token válido + `"x"` al final | 401 | 401 | ✅ Pasa · 🐞 [BUG-01](#bug-01--se-aceptaba-un-jwt-con-un-carácter-extra-en-la-firma) |
| [CP-22](evidencias/CP-22.png) | Rol cliente intenta crear un negocio | `POST /negocios` · crear | Token de `CLIENTE` | 403 `FORBIDDEN` | 403 | ✅ Pasa |
| [CP-23](evidencias/CP-23.png) | Reutilizar un refresh token ya usado | `POST /tokens/renovacion` · renovar | Refresh token consumido una vez antes | 401 `INVALID_REFRESH_TOKEN` (rotación) | 401 | ✅ Pasa |
| [CP-24](evidencias/CP-24.png) | Inyección SQL en el login | `POST /sesiones` · iniciarSesion | `' OR 1=1 --` / `' OR '1'='1` | 400 `VALIDATION_ERROR`, sin errores SQL ni nombres de tablas | 400 | ✅ Pasa |
| [CP-25](evidencias/CP-25.png) | Etiqueta `<script>` en el nombre del perfil | `PUT /usuarios/perfil` · actualizarPerfil | `<script>alert('xss')</script>` | 400 `VALIDATION_ERROR`, la respuesta no refleja el script | 400 | ✅ Pasa |
| [CP-26](evidencias/CP-26.png) | Ruta inexistente sin detalles internos | `GET /ruta-que-no-existe` | — | 404 `ROUTE_NOT_FOUND`, sin trazas ni "static resource" | 404 | ✅ Pasa · 🐞 [BUG-02](#bug-02--errores-del-framework-en-inglés-sin-code-y-con-detalles-internos) |

### 5. Buenas prácticas REST (verbos, Content-Type, CORS, tiempos)

| ID | Caso | Endpoint · operationId | Entrada | Esperado | Obtenido | Estado |
|---|---|---|---|---|---|---|
| [CP-27](evidencias/CP-27.png) | Verbo HTTP no permitido | `PATCH /negocios` | — | 405 `METHOD_NOT_ALLOWED` + encabezado `Allow: GET, POST` | 405 | ✅ Pasa · 🐞 [BUG-02](#bug-02--errores-del-framework-en-inglés-sin-code-y-con-detalles-internos) |
| [CP-28](evidencias/CP-28.png) | Content-Type distinto de JSON | `POST /citas` · crear_2 | Cuerpo XML con `Content-Type: application/xml` | 415 `UNSUPPORTED_MEDIA_TYPE` | 415 | ✅ Pasa · 🐞 [BUG-02](#bug-02--errores-del-framework-en-inglés-sin-code-y-con-detalles-internos) |
| [CP-29](evidencias/CP-29.png) | CORS: preflight desde el frontend | `OPTIONS /negocios` | `Origin: http://localhost:5173` | 200 con `Access-Control-Allow-Origin` = ese origen | 200 | ✅ Pasa |
| [CP-30](evidencias/CP-30.png) | CORS: preflight desde un origen no permitido | `OPTIONS /negocios` | `Origin: https://sitio-malicioso.example` | 403, sin `Access-Control-Allow-Origin` | 403 | ✅ Pasa |
| [CP-31](evidencias/CP-31.png) | Límite de peticiones en el login | `POST /sesiones` · iniciarSesion | Contraseña incorrecta repetida hasta el límite (5/min) | 429 `RATE_LIMIT_EXCEEDED` con `Retry-After` y `RateLimit-*` | 429 | ✅ Pasa |

Los **tiempos de respuesta** se verifican en los 40 requests con la aserción global (< 2000 ms). En la corrida
final el promedio fue de 49 ms y el máximo de 708 ms.

## Bugs encontrados y corregidos

Durante las pruebas aparecieron **4 bugs reales**. Cada uno se corrigió en el código, se cubrió con una prueba
automática en `backend/src/test` y se volvió a ejecutar la colección completa.

### BUG-01 · Se aceptaba un JWT con un carácter extra en la firma

- **Caso:** CP-21 · **Severidad:** alta (seguridad)
- **Antes:** al añadir un carácter al final de un token válido (`<token>x`) la API respondía **200** y entregaba
  los datos. El decodificador Base64URL de la librería JJWT descarta los bits sobrantes del último carácter,
  así que la firma alterada se seguía considerando válida.
- **Corrección:** `JwtService.validarFormatoCanonico()` exige que cada una de las tres partes del token esté en
  Base64URL canónico: decodificarla y volver a codificarla debe dar exactamente el mismo texto. Si no, el
  token se rechaza antes de verificar la firma.
- **Después:** 401 en RFC 7807. Prueba: `JwtServiceTest.rechazaUnTokenConUnCaracterExtraEnLaFirma`.

### BUG-02 · Errores del framework en inglés, sin `code` y con detalles internos

- **Casos:** CP-08, CP-12, CP-26, CP-27, CP-28 · **Severidad:** media (consistencia y fuga de información)
- **Antes:** los errores que Spring genera por su cuenta no pasaban por el formato de la API:
  - venían en inglés ("Failed to convert 'id' with value: 'abc'");
  - no traían el campo `code`;
  - la ruta inexistente respondía "No static resource api/v1/ruta-que-no-existe", lo que revela cómo está
    montado el servidor.
- **Corrección:** `GlobalExceptionHandler.handleExceptionInternal()` traduce cada excepción del framework a un
  `ProblemDetail` con mensaje en español y `code` propio:

  | Excepción | Código |
  |---|---|
  | `MethodArgumentTypeMismatchException` | `INVALID_PARAMETER` |
  | `MissingServletRequestParameterException` | `MISSING_PARAMETER` |
  | `HttpRequestMethodNotSupportedException` | `METHOD_NOT_ALLOWED` |
  | `HttpMediaTypeNotSupportedException` | `UNSUPPORTED_MEDIA_TYPE` |
  | `NoResourceFoundException` | `ROUTE_NOT_FOUND` |
- **Después:** las respuestas siguen el contrato de errores documentado. Prueba:
  `ApiIntegracionTest.losErroresDelFrameworkUsanElFormatoDeLaApi`.

### BUG-03 · Coordenadas `NaN` aceptadas como válidas

- **Caso:** CP-13 · **Severidad:** media (validación)
- **Antes:** `GET /negocios/cercanos?latitud=NaN&longitud=NaN` respondía **200**. `NaN` hace falsa cualquier
  comparación, así que pasaba la validación de rango (`latitud < -90 || latitud > 90`).
- **Corrección:** `NegocioService.cercanos()` rechaza los valores no finitos con `Double.isFinite(...)` en latitud,
  longitud y radio.
- **Después:** 400 `INVALID_COORDINATES`. Prueba: `ApiIntegracionTest.losErroresDelFrameworkUsanElFormatoDeLaApi`.

### BUG-04 · Registro lento (más de 2 s) por consulta DNS sin caché

- **Caso:** CP-16 · **Severidad:** baja (rendimiento)
- **Antes:** la primera corrida de la colección falló en CP-16 porque la respuesta tardó **2038 ms** y no cumplió
  la aserción global de < 2000 ms. Evidencia: [`reporte/corrida-1-con-hallazgo-CP-16.html`](reporte/corrida-1-con-hallazgo-CP-16.html)
  (187 aserciones, 1 fallo).
  - El registro verifica por DNS (registro MX) que el dominio del correo exista.
  - Cuando el DNS no respondía se esperaba el timeout completo de 2 s.
  - El resultado no se guardaba en caché, así que cada registro volvía a esperar.
- **Corrección:** `VerificadorDominioCorreo` baja el timeout a 1 s y, si el DNS no está disponible, guarda en caché
  ese resultado durante 10 minutos. El registro no se bloquea por una falla de red ajena al usuario.
- **Después:** primera consulta en 1.36 s y las siguientes en 0.015 s. En la corrida final CP-16 tardó 10 ms.

## Cómo ejecutar las pruebas

1. Levantar el backend en local con las cuentas demo, que `DatosDemo` crea al arrancar. Se desactiva el
   servidor SMTP para no enviar correos reales:

   ```powershell
   cd backend; .\mvnw spring-boot:run "-Dspring-boot.run.arguments=--spring.mail.host="
   ```

2. Correr la colección con Newman (o importarla junto con el entorno en Postman y usar *Run collection*):

   ```powershell
   npx newman run docs/testing/ReservaYa-QA.postman_collection.json -e docs/testing/ReservaYa-QA-local.postman_environment.json -r cli,json,htmlextra --reporter-json-export resultado.json --reporter-htmlextra-export docs/testing/reporte/reporte-newman.html
   ```

   El reporte `htmlextra` requiere `npm i -g newman-reporter-htmlextra`.

3. Regenerar las capturas de evidencia, una por caso. Requiere Edge o Chrome:

   ```powershell
   node docs/testing/scripts/generar-evidencias.mjs resultado.json
   ```

Notas:

- **CP-31** agota el límite de 5 intentos de login por minuto de la IP. Si se vuelve a correr la colección enseguida,
  el login de preparación recibirá 429; hay que esperar un minuto entre corridas.
- **Credenciales:** las contraseñas de la colección son las de las cuentas demo del proyecto
  (`DatosDemo.java`), no credenciales reales. En las capturas la contraseña se muestra como `••••••••` y los
  tokens aparecen truncados.
- **Pruebas automáticas del backend:** `cd backend; .\mvnw verify` ejecuta las pruebas unitarias y de integración
  (incluidas las que cubren los 4 bugs) y Checkstyle. Estas mismas pruebas corren en el pipeline de GitHub Actions.
