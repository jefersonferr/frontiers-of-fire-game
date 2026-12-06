/**
 * O Playwright, de onde houver: o do projeto (npm install playwright, como
 * no CI) ou o instalado globalmente no ambiente de desenvolvimento.
 */
let pw;
try {
  pw = await import('playwright');
} catch {
  pw = await import('/opt/node22/lib/node_modules/playwright/index.mjs');
}
export const chromium = pw.chromium;
