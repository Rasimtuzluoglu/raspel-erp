#!/usr/bin/env node
/**
 * Ilk yuk (entry + modulepreload + stylesheet) gzip butcesi.
 * Build sonrasi calisir; regresyonu CI'da yakalar.
 */
import fs from 'node:fs'
import path from 'node:path'
import zlib from 'node:zlib'

const DIST = path.resolve('dist')
const html = fs.readFileSync(path.join(DIST, 'index.html'), 'utf8')

const varliklar = new Set()
for (const eslesme of html.matchAll(/(?:src|href)="(\/assets\/[^"]+\.(?:js|css))"/g)) {
  varliklar.add(eslesme[1].replace(/^\//, ''))
}
for (const eslesme of html.matchAll(/href="(\/assets\/[^"]+\.js)"[^>]*rel="modulepreload"/g)) {
  varliklar.add(eslesme[1].replace(/^\//, ''))
}

const boyut = (dosya) => {
  const icerik = fs.readFileSync(path.join(DIST, dosya))
  return zlib.gzipSync(icerik).length / 1024
}

let js = 0
let css = 0
for (const varlik of varliklar) {
  const kb = boyut(varlik)
  if (varlik.endsWith('.js')) js += kb
  else if (varlik.endsWith('.css')) css += kb
}

const butce = { js: Number(process.env.BUNDLE_JS_KB || 220), css: Number(process.env.BUNDLE_CSS_KB || 30) }
const entry = [...varliklar].find((v) => v.endsWith('.js') && new RegExp(`src="/${v.replace(/[.*+?^${}()|[\]\\]/g, '\\$&')}"`).test(html))
const satirlar = [
  `Ilk yuk JS: ${js.toFixed(1)} KB gzip (butce ${butce.js})`,
  `Ilk yuk CSS: ${css.toFixed(1)} KB gzip (butce ${butce.css})`
]
for (const varlik of [...varliklar].sort()) {
  const kb = boyut(varlik)
  satirlar.push(`  - ${varlik}: ${kb.toFixed(1)} KB gzip${varlik === entry ? ' (entry)' : ''}`)
}
console.log(satirlar.join('\n'))

if (js > butce.js || css > butce.css) {
  console.error('BUNDLE BUTCESI ASILDI')
  process.exit(1)
}
