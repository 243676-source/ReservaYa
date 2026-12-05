"""Genera la colección Postman de QA de ReservaYa (docs/testing/ReservaYa-QA.postman_collection.json).

Cada caso CP-XX lleva sus aserciones (pm.test). Además, la colección completa aplica tres reglas a TODAS
las respuestas: tiempo < 2000 ms, Content-Type JSON y, en errores 4xx/5xx, que no haya trazas ni datos internos.
Uso: python docs/testing/scripts/generar-coleccion.py
"""
import json
import os

AQUI = os.path.dirname(os.path.abspath(__file__))
SALIDA = os.path.join(AQUI, "..", "ReservaYa-QA.postman_collection.json")


def req(metodo, ruta, cuerpo=None, token=None, headers=None, raw=None):
    h = []
    if token:
        h.append({"key": "Authorization", "value": "Bearer {{" + token + "}}"})
    if cuerpo is not None or raw is not None:
        h.append({"key": "Content-Type", "value": "application/json"})
    for k, v in (headers or {}).items():
        h = [x for x in h if x["key"].lower() != k.lower()]
        h.append({"key": k, "value": v})
    r = {"method": metodo, "header": h, "url": "{{baseUrl}}" + ruta}
    if cuerpo is not None:
        r["body"] = {"mode": "raw", "raw": json.dumps(cuerpo, ensure_ascii=False, indent=2)}
    if raw is not None:
        r["body"] = {"mode": "raw", "raw": raw}
    return r


def caso(cp, nombre, request, tests, pre=None, categoria=""):
    eventos = [{"listen": "test", "script": {"type": "text/javascript", "exec": tests.strip().splitlines()}}]
    if pre:
        eventos.insert(0, {"listen": "prerequest", "script": {"type": "text/javascript", "exec": pre.strip().splitlines()}})
    return {"name": f"{cp} · {nombre}", "request": request, "event": eventos,
            "description": categoria}


def error(status, code=None):
    t = f'pm.test("Status {status}", () => pm.response.to.have.status({status}));\n'
    if code:
        t += f'pm.test("code = {code}", () => pm.expect(pm.response.json().code).to.eql("{code}"));\n'
    return t


ERR_FORMATO = 'pm.test("Error en formato RFC 7807 (type, title, status, detail)", () => { const j = pm.response.json(); pm.expect(j).to.include.keys("type","title","status","detail"); });\n'

items = []

# ---------------------------------------------------------------- 0. Preparación
prep = [
    caso("SETUP", "Login del proveedor demo (prepara token)", req("POST", "/api/v1/sesiones",
         {"correoElectronico": "{{proveedorEmail}}", "password": "{{demoPassword}}"}),
         """
pm.test("Status 200", () => pm.response.to.have.status(200));
pm.collectionVariables.set("tokenProveedor", pm.response.json().data.accessToken);
"""),
]

# ---------------------------------------------------------------- 1. Funcionales
func = [
    caso("CP-01", "Iniciar sesión con credenciales válidas", req("POST", "/api/v1/sesiones",
         {"correoElectronico": "{{clienteEmail}}", "password": "{{demoPassword}}"}), """
pm.test("Status 200 OK", () => pm.response.to.have.status(200));
const d = pm.response.json().data;
pm.test("Devuelve accessToken, refreshToken y tipo Bearer", () => {
  pm.expect(d.accessToken).to.be.a("string").and.not.empty;
  pm.expect(d.refreshToken).to.be.a("string").and.not.empty;
  pm.expect(d.tokenType).to.eql("Bearer");
  pm.expect(d.expiraEn).to.eql(900);
});
pm.test("No devuelve la contraseña ni su hash", () => pm.expect(pm.response.text()).to.not.match(/password/i));
pm.collectionVariables.set("tokenCliente", d.accessToken);
pm.collectionVariables.set("refreshCliente", d.refreshToken);
""", categoria="Funcional"),
    caso("CP-02", "Crear un negocio (proveedor)", req("POST", "/api/v1/negocios", {
        "nombre": "QA Barbería {{$timestamp}}", "descripcion": "Negocio creado por la colección de QA",
        "categoria": "barbería", "direccion": "Av. Central 123, Tuxtla Gutiérrez, Chiapas",
        "latitud": 16.7528, "longitud": -93.1152, "telefono": "9611234567",
        "horaApertura": "09:00", "horaCierre": "18:00"}, token="tokenProveedor"), """
pm.test("Status 201 Created", () => pm.response.to.have.status(201));
const n = pm.response.json().data;
pm.test("El negocio tiene id y los datos enviados", () => {
  pm.expect(n.id).to.be.a("number");
  pm.expect(n.categoria).to.eql("barbería");
  pm.expect(n.horaApertura).to.match(/^09:00/);
});
pm.collectionVariables.set("negocioId", n.id);
""", categoria="Funcional"),
    caso("CP-03", "Agregar un servicio al negocio", req("POST", "/api/v1/negocios/{{negocioId}}/servicios", {
        "nombre": "Corte QA", "descripcion": "Servicio de prueba", "duracionMinutos": 30, "precio": 120.00},
        token="tokenProveedor"), """
pm.test("Status 201 Created", () => pm.response.to.have.status(201));
const s = pm.response.json().data;
pm.test("Servicio ligado al negocio con precio y duración", () => {
  pm.expect(s.negocioId).to.eql(Number(pm.collectionVariables.get("negocioId")));
  pm.expect(s.duracionMinutos).to.eql(30);
  pm.expect(Number(s.precio)).to.eql(120);
});
pm.collectionVariables.set("servicioId", s.id);
""", categoria="Funcional"),
    caso("CP-04", "Listar negocios con paginación", req("GET", "/api/v1/negocios?page=1&limit=5", token="tokenCliente"), """
pm.test("Status 200 OK", () => pm.response.to.have.status(200));
const j = pm.response.json();
pm.test("Envelope success/data/pagination", () => {
  pm.expect(j.success).to.eql(true);
  pm.expect(j.data).to.be.an("array");
  pm.expect(j.data.length).to.be.at.most(5);
  pm.expect(j.pagination).to.include.keys("page", "limit", "totalPages");
});
""", categoria="Funcional"),
    caso("CP-05", "Agendar una cita (cliente)", req("POST", "/api/v1/citas", {
        "servicioId": "{{servicioId}}", "fechaHoraInicio": "{{fechaCita}}", "notas": "Cita creada por QA"},
        token="tokenCliente"), """
pm.test("Status 201 Created", () => pm.response.to.have.status(201));
const c = pm.response.json().data;
pm.test("La cita nace en estado PENDIENTE", () => pm.expect(c.estado).to.eql("PENDIENTE"));
pm.test("Fin = inicio + duración del servicio (30 min)", () => {
  pm.expect(new Date(c.fechaHoraFin) - new Date(c.fechaHoraInicio)).to.eql(30 * 60 * 1000);
});
pm.collectionVariables.set("citaId", c.id);
""", pre="""
// Fecha válida: dentro de 7 días a las 10:00 (horario del negocio 09:00-18:00).
const f = new Date(Date.now() + 7 * 864e5);
const p = (n) => String(n).padStart(2, "0");
pm.collectionVariables.set("fechaCita", `${f.getFullYear()}-${p(f.getMonth() + 1)}-${p(f.getDate())}T10:00:00`);
""".replace('"servicioId": "{{servicioId}}"', ''), categoria="Funcional"),
    caso("CP-06", "Confirmar la cita (dueño del negocio)", req("PATCH", "/api/v1/citas/{{citaId}}/estado",
         {"estado": "CONFIRMADA"}, token="tokenProveedor"), """
pm.test("Status 200 OK", () => pm.response.to.have.status(200));
pm.test("Estado cambia a CONFIRMADA", () => pm.expect(pm.response.json().data.estado).to.eql("CONFIRMADA"));
""", categoria="Funcional"),
    caso("CP-07", "Actualizar el precio del servicio (PUT)", req("PUT", "/api/v1/servicios/{{servicioId}}", {
        "nombre": "Corte QA", "descripcion": "Servicio de prueba actualizado", "duracionMinutos": 30, "precio": 150.00},
        token="tokenProveedor"), """
pm.test("Status 200 OK", () => pm.response.to.have.status(200));
pm.test("El precio quedó en 150", () => pm.expect(Number(pm.response.json().data.precio)).to.eql(150));
""", categoria="Funcional"),
]
# servicioId must be numeric in JSON body
func[4]["request"]["body"]["raw"] = func[4]["request"]["body"]["raw"].replace('"{{servicioId}}"', "{{servicioId}}")

# ---------------------------------------------------------------- 2. Validación de tipos y esquemas
val = [
    caso("CP-08", "Texto en un parámetro numérico (id = abc)", req("GET", "/api/v1/negocios/abc", token="tokenCliente"),
         error(400, "INVALID_PARAMETER") + ERR_FORMATO + """
pm.test("No repite el valor recibido en el mensaje", () => pm.expect(pm.response.json().detail).to.not.include("abc"));
""", categoria="Validación"),
    caso("CP-09", "Fecha inválida en el cuerpo (mes 13, hora 25)", req("POST", "/api/v1/citas",
         raw='{\n  "servicioId": {{servicioId}},\n  "fechaHoraInicio": "2027-13-45T25:00:00"\n}', token="tokenCliente"),
         error(400, "INVALID_REQUEST_BODY") + ERR_FORMATO, categoria="Validación"),
    caso("CP-10", "Registro con correo mal formado y campos vacíos/null", req("POST", "/api/v1/usuarios", {
        "nombreCompleto": "", "correoElectronico": "correo-sin-arroba", "password": None, "rol": "cliente"}),
         error(400, "VALIDATION_ERROR") + """
pm.test("Detalla un error por cada campo inválido", () => {
  const e = pm.response.json().errors;
  pm.expect(e).to.be.an("array");
  pm.expect(e.length).to.be.at.least(3);
});
""", categoria="Validación"),
    caso("CP-11", "JSON mal estructurado (cuerpo cortado)", req("POST", "/api/v1/citas",
         raw='{ "servicioId": 1, "fechaHoraInicio": ', token="tokenCliente"),
         error(400, "INVALID_REQUEST_BODY") + ERR_FORMATO, categoria="Validación"),
    caso("CP-12", "Parámetro obligatorio faltante (fecha)", req("GET", "/api/v1/negocios/{{negocioId}}/horarios-ocupados", token="tokenCliente"),
         error(400, "MISSING_PARAMETER") + ERR_FORMATO, categoria="Validación"),
    caso("CP-13", "Coordenadas NaN en búsqueda de cercanos", req("GET", "/api/v1/negocios/cercanos?latitud=NaN&longitud=NaN&radioKm=5", token="tokenCliente"),
         error(400, "INVALID_COORDINATES") + ERR_FORMATO, categoria="Validación"),
]

# ---------------------------------------------------------------- 3. Lógica de negocio
neg = [
    caso("CP-14", "Agendar en un horario ya ocupado", req("POST", "/api/v1/citas",
         raw='{\n  "servicioId": {{servicioId}},\n  "fechaHoraInicio": "{{fechaCita}}"\n}', token="tokenCliente"),
         error(409, "TIME_SLOT_TAKEN") + ERR_FORMATO, categoria="Lógica de negocio"),
    caso("CP-15", "Agendar una cita en el pasado", req("POST", "/api/v1/citas",
         raw='{\n  "servicioId": {{servicioId}},\n  "fechaHoraInicio": "2020-01-10T10:00:00"\n}', token="tokenCliente"),
         error(400, "APPOINTMENT_IN_PAST") + ERR_FORMATO, categoria="Lógica de negocio"),
    caso("CP-16", "Registrar un correo duplicado", req("POST", "/api/v1/usuarios", {
        "nombreCompleto": "Cliente Duplicado", "correoElectronico": "{{clienteEmail}}",
        "password": "OtraClave123!", "rol": "cliente"}),
         error(409, "USER_ALREADY_EXISTS") + ERR_FORMATO, categoria="Lógica de negocio"),
    caso("CP-17", "Consultar un negocio inexistente", req("GET", "/api/v1/negocios/999999", token="tokenCliente"),
         error(404, "BUSINESS_NOT_FOUND") + ERR_FORMATO, categoria="Lógica de negocio"),
    caso("CP-18", "Eliminar una cita confirmada sin cancelarla", req("DELETE", "/api/v1/citas/{{citaId}}", token="tokenCliente"),
         error(409, "INVALID_STATE_TRANSITION") + ERR_FORMATO, categoria="Lógica de negocio"),
]

# ---------------------------------------------------------------- 4. Seguridad
seg = [
    caso("CP-19", "Endpoint protegido sin token", req("GET", "/api/v1/negocios"),
         error(401) + ERR_FORMATO, categoria="Seguridad · control de acceso"),
    caso("CP-20", "Token con el payload alterado (rol ADMIN)", req("GET", "/api/v1/negocios", token="tokenAlterado"),
         error(401) + ERR_FORMATO, pre="""
// Cambia el rol del payload por ROLE_ADMIN y conserva la firma original.
const [h, p, s] = pm.collectionVariables.get("tokenCliente").split(".");
const payload = JSON.parse(atob(p.replace(/-/g, "+").replace(/_/g, "/")));
payload.rol = "ROLE_ADMIN";
const nuevo = btoa(JSON.stringify(payload)).replace(/\\+/g, "-").replace(/\\//g, "_").replace(/=+$/, "");
pm.collectionVariables.set("tokenAlterado", `${h}.${nuevo}.${s}`);
""", categoria="Seguridad · control de acceso"),
    caso("CP-21", "Token con un carácter extra en la firma", req("GET", "/api/v1/negocios", token="tokenExtra"),
         error(401) + ERR_FORMATO, pre="""
pm.collectionVariables.set("tokenExtra", pm.collectionVariables.get("tokenCliente") + "x");
""", categoria="Seguridad · control de acceso"),
    caso("CP-22", "Rol cliente intenta crear un negocio", req("POST", "/api/v1/negocios", {
        "nombre": "Negocio no autorizado", "categoria": "spa", "direccion": "Av. Central 1, Tuxtla Gutiérrez",
        "latitud": 16.75, "longitud": -93.11}, token="tokenCliente"),
         error(403, "FORBIDDEN") + ERR_FORMATO, categoria="Seguridad · control de acceso"),
    caso("CP-23", "Reutilizar un refresh token ya usado", req("POST", "/api/v1/tokens/renovacion",
         raw='{\n  "refreshToken": "{{refreshCliente}}"\n}'), error(401) + ERR_FORMATO, pre="""
// Primero se usa el refresh token una vez (rotación); la petición del caso lo reutiliza.
pm.sendRequest({
  url: pm.environment.get("baseUrl") + "/api/v1/tokens/renovacion",
  method: "POST",
  header: { "Content-Type": "application/json" },
  body: { mode: "raw", raw: JSON.stringify({ refreshToken: pm.collectionVariables.get("refreshCliente") }) }
}, (err, res) => { pm.collectionVariables.set("tokenCliente", res.json().data.accessToken); });
""", categoria="Seguridad · control de acceso"),
    caso("CP-24", "Inyección SQL en el login ( ' OR 1=1 -- )", req("POST", "/api/v1/sesiones",
         {"correoElectronico": "' OR 1=1 --", "password": "' OR '1'='1"}),
         error(400, "VALIDATION_ERROR") + """
pm.test("No expone errores de SQL ni nombres de tablas", () => pm.expect(pm.response.text()).to.not.match(/sql|syntax|usuarios|select|hibernate|jdbc/i));
""", categoria="Seguridad · inyección"),
    caso("CP-25", "Etiqueta <script> en el nombre del perfil", req("PUT", "/api/v1/usuarios/perfil",
         {"nombreCompleto": "<script>alert('xss')</script>"}, token="tokenCliente"),
         error(400, "VALIDATION_ERROR") + """
pm.test("La respuesta no refleja el script", () => pm.expect(pm.response.text()).to.not.include("<script>"));
""", categoria="Seguridad · inyección"),
    caso("CP-26", "Ruta inexistente: el error no expone detalles internos", req("GET", "/api/v1/ruta-que-no-existe", token="tokenCliente"),
         error(404, "ROUTE_NOT_FOUND") + ERR_FORMATO + """
pm.test("Sin trazas, clases Java ni 'static resource'", () => pm.expect(pm.response.text()).to.not.match(/exception|at org\\.|at java\\.|static resource|trace/i));
""", categoria="Seguridad · exposición de información"),
]

# ---------------------------------------------------------------- 5. Buenas prácticas REST
bp = [
    caso("CP-27", "Verbo HTTP no permitido (PATCH sobre la colección)", req("PATCH", "/api/v1/negocios", token="tokenCliente"),
         error(405, "METHOD_NOT_ALLOWED") + """
pm.test("Indica los métodos permitidos en el encabezado Allow", () => pm.expect(pm.response.headers.get("Allow")).to.include("GET"));
""", categoria="Buenas prácticas REST"),
    caso("CP-28", "Content-Type distinto de JSON (XML)", req("POST", "/api/v1/citas", raw="<cita><servicioId>1</servicioId></cita>",
         token="tokenCliente", headers={"Content-Type": "application/xml"}),
         error(415, "UNSUPPORTED_MEDIA_TYPE") + ERR_FORMATO, categoria="Buenas prácticas REST"),
    caso("CP-29", "CORS: preflight desde el frontend permitido", req("OPTIONS", "/api/v1/negocios",
         headers={"Origin": "{{origenPermitido}}", "Access-Control-Request-Method": "GET"}), """
pm.test("Status 200", () => pm.response.to.have.status(200));
pm.test("Access-Control-Allow-Origin = origen del frontend", () => pm.expect(pm.response.headers.get("Access-Control-Allow-Origin")).to.eql(pm.environment.get("origenPermitido")));
""", categoria="Buenas prácticas REST"),
    caso("CP-30", "CORS: preflight desde un origen no permitido", req("OPTIONS", "/api/v1/negocios",
         headers={"Origin": "https://sitio-malicioso.example", "Access-Control-Request-Method": "GET"}), """
pm.test("Status 403", () => pm.response.to.have.status(403));
pm.test("No devuelve Access-Control-Allow-Origin", () => pm.expect(pm.response.headers.has("Access-Control-Allow-Origin")).to.eql(false));
""", categoria="Buenas prácticas REST"),
    caso("CP-31", "Límite de peticiones en el login (rate limiting)", req("POST", "/api/v1/sesiones",
         {"correoElectronico": "{{clienteEmail}}", "password": "ClaveIncorrecta1!"}), """
// Se repite la petición hasta recibir 429 (máximo 8 intentos).
const n = Number(pm.collectionVariables.get("intentosLogin") || 0) + 1;
pm.collectionVariables.set("intentosLogin", n);
if (pm.response.code !== 429 && n < 8) {
  pm.execution.setNextRequest(pm.info.requestName);
} else {
  pm.test("Status 429 Too Many Requests", () => pm.response.to.have.status(429));
  pm.test("Incluye Retry-After y encabezados RateLimit", () => {
    pm.expect(pm.response.headers.has("Retry-After")).to.eql(true);
    pm.expect(pm.response.headers.get("RateLimit-Limit")).to.eql("5");
  });
  pm.test("code = RATE_LIMIT_EXCEEDED", () => pm.expect(pm.response.json().code).to.eql("RATE_LIMIT_EXCEEDED"));
  pm.collectionVariables.set("intentosLogin", 0);
}
""", categoria="Buenas prácticas REST"),
]

# ---------------------------------------------------------------- 6. Limpieza (también camino feliz 200/204)
fin = [
    caso("CP-32", "Cancelar la cita (cliente)", req("PATCH", "/api/v1/citas/{{citaId}}/estado", {"estado": "CANCELADA"}, token="tokenCliente"), """
pm.test("Status 200 OK", () => pm.response.to.have.status(200));
pm.test("Estado CANCELADA", () => pm.expect(pm.response.json().data.estado).to.eql("CANCELADA"));
""", categoria="Funcional"),
    caso("CP-33", "Eliminar la cita cancelada", req("DELETE", "/api/v1/citas/{{citaId}}", token="tokenCliente"), """
pm.test("Status 204 No Content", () => pm.response.to.have.status(204));
pm.test("Sin cuerpo", () => pm.expect(pm.response.text()).to.eql(""));
""", categoria="Funcional"),
    caso("CP-34", "Eliminar el servicio", req("DELETE", "/api/v1/servicios/{{servicioId}}", token="tokenProveedor"), """
pm.test("Status 204 No Content", () => pm.response.to.have.status(204));
""", categoria="Funcional"),
    caso("CP-35", "Eliminar el negocio", req("DELETE", "/api/v1/negocios/{{negocioId}}", token="tokenProveedor"), """
pm.test("Status 204 No Content", () => pm.response.to.have.status(204));
""", categoria="Funcional"),
    caso("VERIF", "El negocio eliminado ya no existe (404)", req("GET", "/api/v1/negocios/{{negocioId}}", token="tokenProveedor"),
         error(404, "BUSINESS_NOT_FOUND")),
]

GLOBAL_TESTS = r"""
// Reglas comunes a TODOS los casos.
pm.test("[Global] Tiempo de respuesta < 2000 ms", () => pm.expect(pm.response.responseTime).to.be.below(2000));
const ct = pm.response.headers.get("Content-Type") || "";
if (pm.request.method !== "OPTIONS" && pm.response.code !== 204) {
  pm.test("[Global] Content-Type JSON", () => pm.expect(ct).to.match(/application\/(problem\+)?json/));
}
if (pm.response.code >= 400 && pm.request.method !== "OPTIONS") {
  pm.test("[Global] El error no expone trazas, clases Java ni SQL", () =>
    pm.expect(pm.response.text()).to.not.match(/stack|exception|at (org|java)\.|hibernate|jdbc|password_hash|select .* from/i));
}
"""

coleccion = {
    "info": {
        "name": "ReservaYa · Plan de pruebas QA",
        "description": "35 casos de prueba (CP-01 a CP-35) de la API REST de ReservaYa, trazables a los endpoints documentados en Swagger (/v3/api-docs). Ejecutar en orden con el entorno 'ReservaYa QA · local'.",
        "schema": "https://schema.getpostman.com/json/collection/v2.1.0/collection.json",
    },
    "event": [{"listen": "test", "script": {"type": "text/javascript", "exec": GLOBAL_TESTS.strip().splitlines()}}],
    "variable": [{"key": k, "value": ""} for k in [
        "tokenProveedor", "tokenCliente", "refreshCliente", "negocioId", "servicioId", "citaId", "fechaCita",
        "tokenAlterado", "tokenExtra", "intentosLogin"]],
    "item": [
        {"name": "0 · Preparación", "item": prep},
        {"name": "1 · Funcionales (camino feliz)", "item": func},
        {"name": "2 · Validación de tipos y esquemas", "item": val},
        {"name": "3 · Lógica de negocio", "item": neg},
        {"name": "4 · Seguridad", "item": seg},
        {"name": "5 · Buenas prácticas REST", "item": bp},
        {"name": "6 · Limpieza (camino feliz 200/204)", "item": fin},
    ],
}
with open(SALIDA, "w", encoding="utf-8") as f:
    json.dump(coleccion, f, ensure_ascii=False, indent=2)
print("Colección escrita en", os.path.normpath(SALIDA))
