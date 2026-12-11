// Test yardımcıları: paylaşılan klasik scriptleri globalThis'e yükler ve DOM sağlar.
import { DOMParser } from 'linkedom';
import { readFileSync } from 'node:fs';
import { fileURLToPath } from 'node:url';
import path from 'node:path';

const here = path.dirname(fileURLToPath(import.meta.url));
export const root = path.resolve(here, '..');
export const ext = path.join(root, 'extension');

globalThis.DOMParser = globalThis.DOMParser || DOMParser;
await import(path.join(ext, 'src/shared/price.js'));
await import(path.join(ext, 'src/shared/extract.js'));

export const IA = globalThis.IA;
export function parse(html) {
  return new DOMParser().parseFromString(html, 'text/html');
}
export function fixture(name) {
  return readFileSync(path.join(here, 'fixtures', name), 'utf8');
}
