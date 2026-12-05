// Genera una captura PNG por caso de prueba (CP-XX.png) a partir del resultado JSON de Newman.
// Cada imagen muestra la petición enviada, el código HTTP, el tiempo, el cuerpo JSON de respuesta y las aserciones.
//
// Uso:
//   newman run ReservaYa-QA.postman_collection.json -e ReservaYa-QA-local.postman_environment.json \
//          -r json --reporter-json-export resultado.json
//   node scripts/generar-evidencias.mjs resultado.json
//
// Requiere Microsoft Edge o Google Chrome instalado (se usa en modo headless para tomar la captura).
import { readFileSync, writeFileSync, mkdirSync, existsSync, rmSync } from 'node:fs';
import { execFileSync } from 'node:child_process';
import { dirname, join, resolve } from 'node:path';
import { fileURLToPath, pathToFileURL } from 'node:url';
import { tmpdir } from 'node:os';

const aqui = dirname(fileURLToPath(import.meta.url));
const salida = resolve(aqui, '..', 'evidencias');
const temporal = join(tmpdir(), 'reservaya-evidencias');
mkdirSync(salida, { recursive: true });
mkdirSync(temporal, { recursive: true });

const navegador = [
  'C:/Program Files (x86)/Microsoft/Edge/Application/msedge.exe',
  'C:/Program Files/Microsoft/Edge/Application/msedge.exe',
  'C:/Program Files/Google/Chrome/Application/chrome.exe',
].find(existsSync);
if (!navegador) throw new Error('No se encontró Edge ni Chrome para tomar las capturas.');

const run = JSON.parse(readFileSync(process.argv[2], 'utf8')).run;

// Una ejecución por caso: si un caso se repitió (CP-31 hasta recibir 429) se usa la última.
const porCaso = new Map();
for (const ex of run.executions) {
  const m = ex.item.name.match(/^(CP-\d{2})/);
  if (m) porCaso.set(m[1], ex);
}

const esc = (t) => String(t ?? '').replace(/[&<>"]/g, (c) => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;' }[c]));
const ocultar = (texto) => texto
  .replace(/("password"\s*:\s*")[^"]*(")/g, '$1••••••••$2')
  .replace(/("refreshToken"\s*:\s*")([^"]{12})[^"]*(")/g, '$1$2…$3')
  .replace(/("accessToken"\s*:\s*")([^"]{16})[^"]*(")/g, '$1$2…$3');
const bonito = (texto) => { try { return JSON.stringify(JSON.parse(texto), null, 2); } catch { return texto; } };
const recortar = (texto, max) => {
  const lineas = texto.split('\n');
  return lineas.length <= max ? texto : lineas.slice(0, max).join('\n') + `\n… (${lineas.length - max} líneas más)`;
};
const colorStatus = (c) => (c < 300 ? '#1a7f37' : c < 500 ? '#bf8700' : '#cf222e');

for (const [cp, ex] of porCaso) {
  const rq = ex.request;
  const rs = ex.response;
  const url = typeof rq.url === 'string' ? rq.url
    : `${rq.url.protocol}://${rq.url.host.join('.')}${rq.url.port ? ':' + rq.url.port : ''}/${rq.url.path.join('/')}`
      + (rq.url.query?.length ? '?' + rq.url.query.filter((q) => !q.disabled).map((q) => `${q.key}=${q.value}`).join('&') : '');
  const headersReq = (rq.header || []).filter((h) => !h.disabled && !/^(user-agent|accept|cache-control|postman-token|host|accept-encoding|connection|content-length)$/i.test(h.key))
    .map((h) => `${h.key}: ${/authorization/i.test(h.key) ? h.value.slice(0, 26) + '…' : h.value}`);
  const cuerpoReq = rq.body?.raw ? recortar(ocultar(bonito(rq.body.raw)), 22) : '(sin cuerpo)';
  const textoRes = rs?.stream ? Buffer.from(rs.stream.data).toString('utf8') : '';
  const cuerpoRes = textoRes ? recortar(ocultar(bonito(textoRes)), 30) : '(sin cuerpo)';
  const headersRes = (rs?.header || []).filter((h) => /^(content-type|allow|retry-after|ratelimit-limit|access-control-allow-origin|location)$/i.test(h.key))
    .map((h) => `${h.key}: ${h.value}`);
  const aserciones = (ex.assertions || []).map((a) => ({ ok: !a.error, nombre: a.assertion }));
  const todoOk = aserciones.every((a) => a.ok);
  const lineas = Math.max(cuerpoReq.split('\n').length + headersReq.length, cuerpoRes.split('\n').length + headersRes.length);
  const alto = 250 + lineas * 19 + Math.ceil(aserciones.length / 2) * 26;

  const html = `<!doctype html><html><head><meta charset="utf-8"><style>
  body{margin:0;font-family:"Segoe UI",system-ui,sans-serif;background:#f6f8fa;color:#1f2328}
  .top{background:#24292f;color:#fff;padding:14px 22px;display:flex;justify-content:space-between;align-items:center}
  .top h1{font-size:19px;margin:0}.top span{font-size:13px;opacity:.85}
  .grid{display:grid;grid-template-columns:1fr 1fr;gap:14px;padding:14px 22px}
  .card{background:#fff;border:1px solid #d0d7de;border-radius:8px;overflow:hidden}
  .card h2{font-size:13px;margin:0;padding:8px 12px;background:#eaeef2;border-bottom:1px solid #d0d7de;text-transform:uppercase;letter-spacing:.04em}
  .line{padding:8px 12px;font-family:Consolas,monospace;font-size:13px;border-bottom:1px solid #eaeef2;word-break:break-all}
  .m{font-weight:700;color:#0550ae;margin-right:6px}
  pre{margin:0;padding:10px 12px;font:12.5px/1.4 Consolas,monospace;white-space:pre-wrap;word-break:break-all}
  .h{color:#57606a}
  .st{display:inline-block;color:#fff;border-radius:6px;padding:2px 9px;font-weight:700;margin-right:8px}
  .tests{margin:0 22px 18px;background:#fff;border:1px solid #d0d7de;border-radius:8px;padding:8px 12px;columns:2;font-size:13px}
  .ok{color:#1a7f37}.bad{color:#cf222e}.t{break-inside:avoid;padding:2px 0}
  </style></head><body>
  <div class="top"><h1>${esc(ex.item.name)}</h1><span>ReservaYa · Plan de pruebas QA · ${esc(new Date(run.timings.started).toLocaleString('es-MX'))}</span></div>
  <div class="grid">
    <div class="card"><h2>Petición enviada</h2>
      <div class="line"><span class="m">${esc(rq.method)}</span>${esc(url)}</div>
      ${headersReq.length ? `<pre class="h">${esc(headersReq.join('\n'))}</pre>` : ''}
      <pre>${esc(cuerpoReq)}</pre></div>
    <div class="card"><h2>Respuesta recibida</h2>
      <div class="line"><span class="st" style="background:${colorStatus(rs?.code)}">${esc(rs?.code)} ${esc(rs?.status)}</span>${esc(rs?.responseTime)} ms</div>
      ${headersRes.length ? `<pre class="h">${esc(headersRes.join('\n'))}</pre>` : ''}
      <pre>${esc(cuerpoRes)}</pre></div>
  </div>
  <div class="tests"><b class="${todoOk ? 'ok' : 'bad'}">${todoOk ? '✔ Todas las aserciones pasaron' : '✘ Hay aserciones fallidas'} (${aserciones.filter((a) => a.ok).length}/${aserciones.length})</b>
    ${aserciones.map((a) => `<div class="t ${a.ok ? 'ok' : 'bad'}">${a.ok ? '✔' : '✘'} ${esc(a.nombre)}</div>`).join('')}</div>
  </body></html>`;

  const archivoHtml = join(temporal, `${cp}.html`);
  writeFileSync(archivoHtml, html);
  const png = join(salida, `${cp}.png`);
  if (existsSync(png)) rmSync(png);
  execFileSync(navegador, ['--headless=new', '--disable-gpu', '--hide-scrollbars', '--force-device-scale-factor=1',
    `--window-size=1280,${alto}`, `--screenshot=${png}`, pathToFileURL(archivoHtml).href], { stdio: 'ignore' });
  console.log(`${cp}.png  ${rs?.code}  ${todoOk ? 'OK' : 'FALLA'}`);
}
