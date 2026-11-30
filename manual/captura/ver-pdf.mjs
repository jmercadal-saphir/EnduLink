// Fotos de las páginas de un PDF, para revisarlo sin visor. Uso: node ver-pdf.mjs <pdf> <carpeta> [paginas]
import { chromium } from 'playwright-core';
import { pathToFileURL } from 'node:url';
import { mkdirSync } from 'node:fs';
import path from 'node:path';
const [pdf, out, n = '4'] = process.argv.slice(2);
mkdirSync(out, { recursive: true });
const EDGE = path.join(process.env['ProgramFiles(x86)'], 'Microsoft', 'Edge', 'Application', 'msedge.exe');
const browser = await chromium.launch({ executablePath: EDGE, headless: false, args: ['--window-position=-2400,0'] });
const page = await browser.newPage();
await page.setViewportSize({ width: 1100, height: 1500 });
for (let i = 1; i <= +n; i++) {
  await page.goto(pathToFileURL(path.resolve(pdf)).href + `?v=${i}#page=${i}&toolbar=0&view=FitH`);
  await page.waitForTimeout(2500);
  await page.screenshot({ path: path.join(out, `pag-${String(i).padStart(2, '0')}.png`) });
}
await browser.close();
