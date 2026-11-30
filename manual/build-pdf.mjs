// Genera el PDF de un manual de EnduLink: <carpeta>/manual.md + manual.json → manual/pdf/<salida>.pdf
// Uso: node build-pdf.mjs <carpeta> [<carpeta> ...]
// La carpeta de salida se cambia con la variable de entorno MANUALES_DESTINO.
//
// manual.json: { "titulo", "area", "perfil", "empresa", "salida", "version" }
// manual.md:   "#" capítulo (página nueva), "##"/"###", listas, **Campo**, ![Pie.](shots/x.png),
//              > [!NOTE] / > [!TIP] / > [!IMPORTANT] / > [!WARNING] para cajas de aviso.
import { readFileSync, existsSync, mkdirSync } from 'node:fs';
import { fileURLToPath, pathToFileURL } from 'node:url';
import path from 'node:path';
import { chromium } from './captura/node_modules/playwright-core/index.mjs';
import { marked } from './captura/node_modules/marked/lib/marked.esm.js';

const AQUI = path.dirname(fileURLToPath(import.meta.url));
const EDGE = path.join(process.env['ProgramFiles(x86)'], 'Microsoft', 'Edge', 'Application', 'msedge.exe');
const LOGO = 'data:image/png;base64,' + readFileSync(path.join(AQUI, '..', 'iosApp', 'iosApp', 'Assets.xcassets', 'AppIcon.appiconset', 'AppIcon.png')).toString('base64');
const ROJO = '#FF6B00'; // Naranja Trail de la app (Theme.kt)
const DESTINO = process.env.MANUALES_DESTINO ?? path.join(AQUI, 'pdf');

const AVISOS = {
  NOTE: ['Nota', '#0969da', '#ddf4ff'],
  TIP: ['Consejo', '#1a7f37', '#dafbe1'],
  IMPORTANT: ['Importante', '#8250df', '#fbefff'],
  WARNING: ['Atención', '#9a6700', '#fff8c5'],
};

const slug = t => t.toLowerCase().normalize('NFD').replace(/[̀-ͯ]/g, '').replace(/[^a-z0-9]+/g, '-').replace(/^-|-$/g, '');
const esc = t => t.replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;');

function render(carpeta, meta) {
  // [NOVEDAD] en el texto = etiqueta naranja de lo nuevo en esta versión
  let md = readFileSync(path.join(carpeta, 'manual.md'), 'utf8').replace(/\[NOVEDAD\]/g, '<span class="novedad">NOVEDAD</span>');
  const faltan = [];
  let nFig = 0;
  const indice = [];

  const renderer = new marked.Renderer();
  renderer.heading = function ({ tokens, depth, text }) {
    const html = this.parser.parseInline(tokens);
    const id = slug(text.replace(/<[^>]+>/g, '').replace(/NOVEDAD/g, ''));
    if (depth <= 2) indice.push({ depth, text: html, id });
    return `<h${depth} id="${id}">${html}</h${depth}>\n`;
  };
  renderer.image = ({ href, text }) => {
    const ruta = path.join(carpeta, href);
    if (!existsSync(ruta)) { faltan.push(href); return `<div class="falta">Falta la captura ${esc(href)}</div>`; }
    nFig++;
    // Capturas del móvil (verticales): estrechas y centradas, como se ven en el teléfono
    const png = readFileSync(ruta);
    const vertical = png.readUInt32BE(20) > png.readUInt32BE(16);
    return `<figure${vertical ? ' class="movil"' : ''}><img src="${pathToFileURL(ruta).href}"><figcaption>Figura ${nFig}. ${esc(text)}</figcaption></figure>`;
  };
  renderer.blockquote = function ({ tokens }) {
    const cuerpo = this.parser.parse(tokens);
    const m = cuerpo.match(/^<p>\[!(NOTE|TIP|IMPORTANT|WARNING)\]\s*/);
    if (!m) return `<blockquote>${cuerpo}</blockquote>`;
    const [titulo, color, fondo] = AVISOS[m[1]];
    return `<div class="aviso" style="border-color:${color};background:${fondo}"><div class="aviso-t" style="color:${color}">${titulo}</div>${cuerpo.replace(m[0], '<p>')}</div>`;
  };
  // Una imagen sola en su párrafo no debe quedar dentro de <p>
  renderer.paragraph = function ({ tokens }) {
    const html = this.parser.parseInline(tokens);
    return html.startsWith('<figure') || html.startsWith('<div class="falta"') ? html + '\n' : `<p>${html}</p>\n`;
  };

  // Dos capturas del móvil seguidas van una al lado de la otra (si no, cada una ocupa casi una página)
  const cuerpo = marked.parse(md, { renderer })
    .replace(/(<figure class="movil">(?:(?!<\/figure>)[\s\S])*<\/figure>)\s*(<figure class="movil">(?:(?!<\/figure>)[\s\S])*<\/figure>)/g, '<div class="fila-movil">$1$2</div>');
  const toc = indice.map(e => `<li class="n${e.depth}"><a href="#${e.id}">${e.text}</a></li>`).join('');
  const fecha = new Date().toLocaleDateString('es-ES', { day: 'numeric', month: 'long', year: 'numeric' });

  const html = `<!doctype html><html lang="es"><head><meta charset="utf-8"><title>${esc(meta.titulo)}</title><style>
@page { size: A4; margin: 24mm 16mm 18mm; }
body { font-family: 'Segoe UI', Arial, sans-serif; font-size: 10.5pt; color: #1f2328; line-height: 1.5; margin: 0; }
.portada { height: 245mm; display: flex; flex-direction: column; justify-content: space-between; break-after: page; }
.portada img { width: 70mm; }
.portada .kicker { color: ${ROJO}; font-weight: 600; letter-spacing: .08em; text-transform: uppercase; font-size: 10pt; margin-top: 50mm; }
.portada h1 { font-size: 28pt; line-height: 1.15; margin: 4mm 0 6mm; border: 0; }
.portada .area { font-size: 13pt; color: #57606a; }
.portada table { width: auto; font-size: 9.5pt; color: #57606a; }
.portada td { border: 0; padding: 1mm 6mm 1mm 0; }
.indice { break-after: page; } .indice h2 { border: 0; margin-top: 0; }
.indice ul { list-style: none; padding: 0; } .indice li.n1 { font-weight: 600; margin-top: 3mm; } .indice li.n2 { margin-left: 6mm; }
.indice a { color: inherit; text-decoration: none; }
h1 { font-size: 19pt; color: ${ROJO}; margin: 0 0 5mm; break-before: page; }
h2 { font-size: 14pt; margin-top: 8mm; padding-bottom: 1mm; border-bottom: 1px solid #d0d7de; break-after: avoid; }
h3 { font-size: 11.5pt; margin-top: 5mm; break-after: avoid; }
p, li { orphans: 3; widows: 3; } li { margin: 1mm 0; }
table { border-collapse: collapse; width: 100%; margin: 3mm 0; font-size: 9.5pt; }
th, td { border: 1px solid #d0d7de; padding: 3px 6px; vertical-align: top; text-align: left; } th { background: #f3f4f6; }
tr { break-inside: avoid; }
figure { margin: 4mm 0; break-inside: avoid; } img { width: 100%; border: 1px solid #d0d7de; }
figure.movil { text-align: center; } figure.movil img { width: 52mm; border-radius: 3mm; } figure.movil figcaption { text-align: center; }
.fila-movil { display: flex; justify-content: center; align-items: flex-start; gap: 10mm; break-inside: avoid; } .fila-movil figure { width: 60mm; }
figcaption { font-size: 9pt; color: #57606a; font-style: italic; margin-top: 1mm; }
.aviso { border-left: 4px solid; border-radius: 4px; padding: 2mm 4mm; margin: 4mm 0; break-inside: avoid; }
.aviso-t { font-weight: 700; font-size: 9.5pt; } .aviso p { margin: 1mm 0; }
.falta { border: 2px dashed ${ROJO}; color: ${ROJO}; padding: 8mm; text-align: center; margin: 4mm 0; }
kbd { border: 1px solid #c8ccd0; border-bottom-width: 2px; border-radius: 3px; padding: 0 4px; font-size: 9pt; background: #f6f8fa; }
.novedad { display: inline-block; background: ${ROJO}; color: #fff; font-size: 7.5pt; font-weight: 700; letter-spacing: .06em; padding: .3mm 1.8mm; border-radius: 1.5mm; vertical-align: middle; margin-left: 1.5mm; }
.indice .novedad { font-size: 6.5pt; }
</style></head><body>
<section class="portada">
  <div><img src="${LOGO}" style="width:38mm;border-radius:8mm;border:0"></div>
  <div>
    <div class="kicker">Manual de usuario</div>
    <h1 style="color:#1f2328;break-before:auto">${esc(meta.titulo)}</h1>
    <div class="area">${esc(meta.area)}</div>
  </div>
  <table>
    <tr><td>Para</td><td>${esc(meta.perfil)}</td></tr>
    <tr><td>Versión</td><td>${esc(meta.version ?? '')}</td></tr>
    <tr><td>Capturas</td><td>${esc(meta.empresa)}</td></tr>
    <tr><td>Fecha</td><td>${fecha}</td></tr>
  </table>
</section>
<section class="indice"><h2>Contenido</h2><ul>${toc}</ul></section>
${cuerpo}
</body></html>`;
  return { html, faltan, nFig };
}

const carpetas = process.argv.slice(2);
if (!carpetas.length) { console.error('Uso: node build-pdf.mjs <carpeta> [<carpeta> ...]'); process.exit(1); }

const browser = await chromium.launch({ executablePath: EDGE, headless: true });
try {
  for (const c of carpetas) {
    const carpeta = path.resolve(c);
    const meta = JSON.parse(readFileSync(path.join(carpeta, 'manual.json'), 'utf8'));
    const { html, faltan, nFig } = render(carpeta, meta);
    const page = await browser.newPage();
    // file:// para que carguen las capturas locales
    const tmp = path.join(carpeta, '.manual.html');
    (await import('node:fs')).writeFileSync(tmp, html, 'utf8');
    await page.goto(pathToFileURL(tmp).href, { waitUntil: 'load' });
    mkdirSync(DESTINO, { recursive: true });
    // Nunca se sobrescribe un manual ya publicado: si el nombre existe, se añade la fecha y hora
    let salida = path.join(DESTINO, meta.salida);
    if (existsSync(salida) && !process.env.MANUALES_SOBRESCRIBIR) {
      const sello = new Date().toISOString().slice(0, 16).replace(/[-:]/g, '').replace('T', '-');
      salida = salida.replace(/\.pdf$/i, `-${sello}.pdf`);
      console.log('Ya existe un PDF con ese nombre: el nuevo se guarda aparte');
    }
    await page.pdf({
      path: salida, format: 'A4', printBackground: true, displayHeaderFooter: true,
      margin: { top: '24mm', bottom: '18mm', left: '16mm', right: '16mm' },
      headerTemplate: `<div style="width:100%;margin:0 16mm;display:flex;justify-content:space-between;align-items:center;font-family:Segoe UI,Arial;font-size:8pt;color:#57606a;border-bottom:1px solid #d0d7de;padding-bottom:2mm">
        <span style="display:flex;align-items:center;gap:2mm"><img src="${LOGO}" style="height:7mm;border-radius:1.5mm"><b style="color:#1f2328">EnduLink</b></span><span>${esc(meta.titulo)}</span></div>`,
      footerTemplate: `<div style="width:100%;margin:0 16mm;display:flex;justify-content:space-between;font-family:Segoe UI,Arial;font-size:8pt;color:#57606a">
        <span>EnduLink · Manual de usuario</span><span><span class="pageNumber"></span> / <span class="totalPages"></span></span></div>`,
    });
    await page.close();
    (await import('node:fs')).rmSync(tmp, { force: true });
    console.log('PDF:', salida, `(${nFig} capturas${faltan.length ? `, FALTAN ${faltan.length}: ${faltan.join(', ')}` : ''})`);
  }
} finally {
  await browser.close();
}
