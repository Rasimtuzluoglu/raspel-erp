/**
 * Bilgi Bankasi icin guvenli mini Markdown render edici.
 *
 * Harici paket kullanmaz. Tum girdi ONCE HTML kacisindan gecirilir; ardindan
 * yalnizca desteklenen sozdizimi (baslik, paragraf, satir sonu, kalin, italik,
 * satir ici kod, kod blogu, liste, alinti, http(s) baglantisi) guvenli
 * etiketlere cevrilir. `javascript:` / `data:` gibi semalar link olmaz.
 */
const kacis = (metin) =>
  String(metin ?? '')
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
    .replace(/'/g, '&#39;')

const satirBasiBlok = (satir) =>
  /^(#{1,6})\s+/.test(satir) ||
  /^\s*```/.test(satir) ||
  /^\s*(?:-{3,}|\*{3,}|_{3,})\s*$/.test(satir) ||
  /^\s*(?:[-*+]|\d+[.)])\s+/.test(satir) ||
  /^\s*&gt;\s?/.test(satir)

const YER_TUTUCU = '\uE000'

const satirIci = (metin) => {
  const kodlar = []
  let s = metin.replace(/`([^`]+)`/g, (_, kod) => {
    kodlar.push(kod)
    return `${YER_TUTUCU}${kodlar.length - 1}${YER_TUTUCU}`
  })
  s = s.replace(
    /\[([^\]]+)\]\((https?:\/\/[^\s)]+)\)/gi,
    '<a href="$2" target="_blank" rel="noopener noreferrer">$1</a>'
  )
  s = s.replace(/\*\*([^*]+)\*\*/g, '<strong>$1</strong>')
  s = s.replace(/__([^_]+)__/g, '<strong>$1</strong>')
  s = s.replace(/(^|[^*])\*([^*\n]+)\*/g, '$1<em>$2</em>')
  s = s.replace(/(^|[^_\w])_([^_\n]+)_/g, '$1<em>$2</em>')
  s = s.replace(new RegExp(`${YER_TUTUCU}(\\d+)${YER_TUTUCU}`, 'g'), (_, sira) => `<code>${kodlar[Number(sira)]}</code>`)
  return s
}

export function markdownGuvenli(metin) {
  const ham = String(metin ?? '')
    .split(YER_TUTUCU)
    .join('')
    .replace(/\r\n?/g, '\n')
  const satirlar = kacis(ham).split('\n')
  const cikti = []
  let i = 0

  while (i < satirlar.length) {
    const satir = satirlar[i]

    if (/^\s*```/.test(satir)) {
      const kod = []
      i += 1
      while (i < satirlar.length && !/^\s*```/.test(satirlar[i])) {
        kod.push(satirlar[i])
        i += 1
      }
      if (i < satirlar.length) i += 1
      cikti.push(`<pre><code>${kod.join('\n')}</code></pre>`)
      continue
    }

    if (!satir.trim()) {
      i += 1
      continue
    }

    const baslik = satir.match(/^(#{1,6})\s+(.+?)\s*#*\s*$/)
    if (baslik) {
      const seviye = baslik[1].length
      cikti.push(`<h${seviye}>${satirIci(baslik[2])}</h${seviye}>`)
      i += 1
      continue
    }

    if (/^\s*(?:-{3,}|\*{3,}|_{3,})\s*$/.test(satir)) {
      cikti.push('<hr />')
      i += 1
      continue
    }

    if (/^\s*&gt;\s?/.test(satir)) {
      const parcalar = []
      while (i < satirlar.length && /^\s*&gt;\s?/.test(satirlar[i])) {
        parcalar.push(satirlar[i].replace(/^\s*&gt;\s?/, ''))
        i += 1
      }
      cikti.push(`<blockquote>${parcalar.map(satirIci).join('<br />')}</blockquote>`)
      continue
    }

    if (/^\s*[-*+]\s+/.test(satir)) {
      const ogeler = []
      while (i < satirlar.length && /^\s*[-*+]\s+/.test(satirlar[i])) {
        ogeler.push(satirlar[i].replace(/^\s*[-*+]\s+/, ''))
        i += 1
      }
      cikti.push(`<ul>${ogeler.map((o) => `<li>${satirIci(o)}</li>`).join('')}</ul>`)
      continue
    }

    if (/^\s*\d+[.)]\s+/.test(satir)) {
      const ogeler = []
      while (i < satirlar.length && /^\s*\d+[.)]\s+/.test(satirlar[i])) {
        ogeler.push(satirlar[i].replace(/^\s*\d+[.)]\s+/, ''))
        i += 1
      }
      cikti.push(`<ol>${ogeler.map((o) => `<li>${satirIci(o)}</li>`).join('')}</ol>`)
      continue
    }

    const parca = []
    while (i < satirlar.length && satirlar[i].trim() && !satirBasiBlok(satirlar[i])) {
      parca.push(satirlar[i])
      i += 1
    }
    if (!parca.length) {
      // Beklenmeyen blok basi: sonsuz donguye girmemek icin duz metin olarak al.
      parca.push(satirlar[i])
      i += 1
    }
    cikti.push(`<p>${parca.map(satirIci).join('<br />')}</p>`)
  }

  return cikti.join('\n')
}

export default markdownGuvenli
