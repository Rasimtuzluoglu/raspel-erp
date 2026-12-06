#!/usr/bin/env node
/**
 * Tasarim token nobetcisi.
 *
 * Amac: yeni kodda ham renk / ham font-size / ham radius kullanimini
 * durdurmak. Mevcut borc `design-token-baseline.json` icinde tutulur;
 * metrikler bu tabanin ustune cikarsa CI kirmizi olur. Borc azaldikca
 * `--update` ile taban dusurulur (ratchet).
 *
 * Kapsam disi: src/locales, testler, app.css (token kaynagi).
 */
import fs from 'node:fs'
import path from 'node:path'

const ROOT = path.resolve(path.dirname(new URL(import.meta.url).pathname.replace(/^\/([A-Za-z]:)/, '$1')), '..')
const SRC = path.join(ROOT, 'frontend', 'src')
const BASELINE = path.join(ROOT, 'scripts', 'design-token-baseline.json')
const UPDATE = process.argv.includes('--update')

const HARIC = [
  `${path.sep}locales${path.sep}`,
  `${path.sep}__tests__${path.sep}`,
  `${path.sep}assets${path.sep}app.css`
]

const METRIKLER = {
  hex: /#[0-9a-fA-F]{3,8}\b/g,
  rgb: /rgba?\(/g,
  fontPxRem: /font-size\s*:\s*[0-9]*\.?[0-9]+(?:px|rem)/g,
  radiusPx: /border-radius\s*:\s*[0-9]+px/g
}

function dosyalar(dir, acc = []) {
  for (const e of fs.readdirSync(dir, { withFileTypes: true })) {
    const p = path.join(dir, e.name)
    if (HARIC.some((h) => p.includes(h))) continue
    if (e.isDirectory()) dosyalar(p, acc)
    else if (/\.(vue|css|js)$/.test(e.name)) acc.push(p)
  }
  return acc
}

const sayim = Object.fromEntries(Object.keys(METRIKLER).map((k) => [k, 0]))
const dosyaSayimi = []
for (const f of dosyalar(SRC)) {
  const metin = fs.readFileSync(f, 'utf8')
  const yerel = {}
  let toplam = 0
  for (const [ad, re] of Object.entries(METRIKLER)) {
    const n = (metin.match(re) || []).length
    yerel[ad] = n
    sayim[ad] += n
    toplam += n
  }
  if (toplam > 0) dosyaSayimi.push({ dosya: path.relative(ROOT, f), ...yerel, toplam })
}

dosyaSayimi.sort((a, b) => b.toplam - a.toplam)

if (UPDATE || !fs.existsSync(BASELINE)) {
  fs.mkdirSync(path.dirname(BASELINE), { recursive: true })
  fs.writeFileSync(BASELINE, JSON.stringify({ olusturma: new Date().toISOString(), sayim }, null, 2) + '\n', 'utf8')
  console.log(`Tasarim token tabani yazildi: ${path.relative(ROOT, BASELINE)}`)
  console.log(JSON.stringify(sayim))
  process.exit(0)
}

const taban = JSON.parse(fs.readFileSync(BASELINE, 'utf8'))
const asimlar = []
for (const [ad, deger] of Object.entries(sayim)) {
  const onceki = taban.sayim?.[ad] ?? 0
  if (deger > onceki) asimlar.push(`${ad}: ${onceki} -> ${deger} (+${deger - onceki})`)
  else if (deger < onceki) console.log(`[iyilesme] ${ad}: ${onceki} -> ${deger}`)
}

if (asimlar.length) {
  console.error('TASARIM TOKEN IHLALI (ham deger artti):')
  for (const a of asimlar) console.error(`  - ${a}`)
  console.error('\nEn cok ham deger iceren dosyalar:')
  for (const d of dosyaSayimi.slice(0, 10)) console.error(`  ${d.toplam}\t${d.dosya}`)
  console.error('\nCozum: token kullanin (var(--font-*), var(--radius-*), semantik renk).')
  process.exit(1)
}

console.log('Tasarim token kontrolu temiz:', JSON.stringify(sayim))
if (Object.values(sayim).some((v, i) => v < (Object.values(taban.sayim || {})[i] ?? 0))) {
  console.log('Borclar azaldi; tabani dusurmek icin: npm run design:update')
}
