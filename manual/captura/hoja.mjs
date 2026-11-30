// Hoja de contactos de varias capturas, para revisarlas de un vistazo. Uso: node hoja.mjs <salida.png> <png> [png ...]
import { chromium } from 'playwright-core';
import { readFileSync } from 'node:fs';
import path from 'node:path';
const [salida, ...pngs] = process.argv.slice(2);
const EDGE = path.join(process.env['ProgramFiles(x86)'], 'Microsoft', 'Edge', 'Application', 'msedge.exe');
const celdas = pngs.map(p => `<figure><img src="data:image/png;base64,${readFileSync(p).toString('base64')}"><figcaption>${path.basename(p)}</figcaption></figure>`).join('');
const b = await chromium.launch({ executablePath: EDGE, headless: true });
const page = await b.newPage({ viewport: { width: 1600, height: 900 } });
await page.setContent(`<body style="margin:0;background:#888;font:14px Segoe UI"><div style="display:flex;flex-wrap:wrap;gap:8px;padding:8px">${celdas}</div>
<style>figure{margin:0;width:380px} img{width:380px;display:block} figcaption{background:#fff;padding:2px 4px}</style></body>`);
await page.screenshot({ path: salida, fullPage: true });
await b.close();
