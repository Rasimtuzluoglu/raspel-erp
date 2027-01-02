import { describe, it, expect } from 'vitest'
import { readFileSync } from 'node:fs'
import { join } from 'node:path'

/**
 * Hizli Satis — tek filtreleme kaynagi.
 *
 * Komut kutusuna urun adi yazildiginda yalnizca alttaki katalog izgarasi
 * sunucudan filtrelenir (`katalogAramaGuncelle`). Ust oneri listesi ve
 * `stokAPI.satisOnerileri` cagrisi urun aramasinda KULLANILMAZ. `@musteri`
 * modundaki musteri onerileri ve Enter akisi korunur.
 */

const KOK = join(process.cwd(), 'src')
const posKod = readFileSync(join(KOK, 'views/HizliSatis.vue'), 'utf8')

const yorumsuz = (s) =>
  s
    .replace(/<!--[\s\S]*?-->/g, '')
    .replace(/\/\*[\s\S]*?\*\//g, '')
    .split(/\r?\n/)
    .map((satir) => satir.replace(/(^|\s)\/\/.*$/, ''))
    .join('\n')

const scriptKodu = (s) => {
  const bas = s.indexOf('<script setup>')
  const son = s.lastIndexOf('</script>')
  return bas === -1 || son <= bas ? '' : yorumsuz(s.slice(bas, son))
}

const sablonKodu = (s) => yorumsuz(s.slice(0, s.indexOf('<script setup>')))

const blokBul = (kod, anchor) => {
  const bas = kod.indexOf(anchor)
  if (bas === -1) return ''
  const suAc = kod.indexOf('{', bas)
  if (suAc === -1) return ''
  let derinlik = 0
  for (let i = suAc; i < kod.length; i++) {
    if (kod[i] === '{') derinlik++
    else if (kod[i] === '}') {
      derinlik--
      if (derinlik === 0) return kod.slice(bas, i + 1)
    }
  }
  return kod.slice(bas)
}

const script = scriptKodu(posKod)
const sablon = sablonKodu(posKod)

describe('Hizli Satis — tek filtreleme: urun aramasi', () => {
  it('urun aramasinda yalnizca katalogArama guncellenir', () => {
    const blok = blokBul(script, 'const komutAraGecikmeli =')
    expect(blok).toContain('katalogAramaGuncelle(q)')
    expect(blok).not.toContain('urunOneriAra')
    expect(blok).not.toContain('satisOnerileri')
    expect(blok).not.toContain('urunOnerileri')
  })

  it('urun onerileri / urunOneriAra kodu tamamen kaldirildi', () => {
    expect(script).not.toContain('urunOnerileri')
    expect(script).not.toContain('const urunOneriAra')
    // satisOnerileri yalnizca sepet satirindaki urun degistirme aramasinda kalir.
    expect(script.match(/stokAPI\.satisOnerileri/g)?.length || 0).toBe(1)
  })

  it('ust oneri listesi yalniz musteri modunda dolar', () => {
    const blok = blokBul(script, 'const komutOnerileri =')
    expect(blok).toContain('t.startsWith(\'@\') ? musteriOnerileri.value : []')
    expect(sablon).not.toContain('urunOnerileri')
    expect(sablon).toContain('v-if="komutOnerileriAcik && komutOnerileri.length"')
    expect(sablon).toContain('class="komut-oneriler"')
  })

  it('komutTemizle katalog aramasini sifirlar', () => {
    const blok = blokBul(script, 'const komutTemizle =')
    expect(blok).toContain("katalogArama.value = ''")
    expect(blok).toContain('komutOnerileriAcik.value = false')
  })
})

describe('Hizli Satis — tek filtreleme: Enter akisi', () => {
  it('ad aramasinda Enter ilk izgara urununu ekler, sunucu aramasi yedektir', () => {
    const blok = blokBul(script, 'const barkodTarandi =')
    expect(blok).toContain('const ilkIzgara = aramaGuncel ? gorunenUrunler.value[0] : null')
    expect(blok).toContain('sepeteEkle(ilkIzgara, adet)')
    expect(blok).toContain('stokAPI.ara(barkod)')
    expect(blok).toContain('const ilk = liste[0]')
    expect(blok).not.toContain('urunOnerileri')
  })

  it('barkod/stok kodu tam eslesmesi ve barkodCozumle akisi korunur', () => {
    const blok = blokBul(script, 'const barkodTarandi =')
    expect(blok).toContain('s.barkod === barkod || s.seriNo === barkod || s.stokKodu === barkod')
    expect(blok).toContain('stokAPI.barkodCozumle(barkod)')
    expect(blok).toContain('stokAPI.ara(barkod)')
  })

  it('basarili ekleme sonrasi komutTemizle cagrilir', () => {
    const blok = blokBul(script, 'const barkodTarandi =')
    expect(blok.match(/komutTemizle\(\)/g)?.length || 0).toBeGreaterThanOrEqual(3)
  })
})

describe('Hizli Satis — @musteri akisi korunur', () => {
  it('yazarken musteri onerileri aranir', () => {
    const blok = blokBul(script, 'const komutAraGecikmeli =')
    expect(blok).toContain('musteriAra(q.slice(1))')
    const oneri = blokBul(script, 'const komutOnerileri =')
    expect(oneri).toContain('musteriOnerileri.value')
  })

  it('Enter musteri komutunu musteri aramasina yonlendirir', () => {
    const blok = blokBul(script, 'const globalBarkodEkle =')
    expect(blok).toContain('komut.tip === KOMUT_TIP.MUSTERI')
    expect(blok).toContain('musteriAra(komut.metin)')
  })

  it('musteri onerisine tiklamak musteriSec cagirir', () => {
    expect(sablon).toContain('@mousedown.prevent="komutSec(o)"')
    const blok = blokBul(script, 'const komutSec =')
    expect(blok).toContain('musteriSec({ value: o })')
  })

  it('musteri onerisi secilince (Enter/fare) mod musteri olur ve secili musteri gorunur kalir', () => {
    // Regresyon: komutSec yalniz musteriSec cagiriyordu; musteriModu
    // 'perakende' kaldigi icin seciliMusteri dolsada panelde musteri chip'i
    // gorunmuyor ve satis perakende gibi davraniyordu.
    const blok = blokBul(script, 'const komutSec =')
    const modIdx = blok.indexOf("musteriModu.value = 'musteri'")
    const secIdx = blok.indexOf('musteriSec({ value: o })')
    expect(modIdx).toBeGreaterThan(-1)
    expect(secIdx).toBeGreaterThan(-1)
    // Mod, seciliMusteri yazilmadan once musteri olmali (perakende watcher'i
    // secimi temizlemesin).
    expect(modIdx).toBeLessThan(secIdx)

    // Secim seciliMusteri'yi doldurur ve panel bu iki durumu baglar; musteri
    // modunda secili musteri chip'i gorunur.
    expect(blokBul(script, 'const musteriSec =')).toContain('seciliMusteri.value = secilen')
    expect(sablon).toContain('v-model:musteri-modu="musteriModu"')
    expect(sablon).toContain(':secili-musteri="seciliMusteri"')
    const panel = readFileSync(join(KOK, 'components/PosMusteriPaneli.vue'), 'utf8')
    expect(panel).toMatch(
      /v-if="musteriModu === 'musteri'"[\s\S]*v-if="seciliMusteri"[\s\S]*secili-musteri-chip/
    )
  })
})

describe('Hizli Satis — @musteri onerilerinde klavye secimi (kaynak sozlesmesi)', () => {
  it('komut kutusu combobox/listbox ARIA iliskisini kurar', () => {
    expect(sablon).toContain('role="combobox"')
    expect(sablon).toContain('aria-autocomplete="list"')
    expect(sablon).toContain(":aria-expanded=\"komutOnerileriGorunur ? 'true' : 'false'\"")
    expect(sablon).toContain(':aria-controls="komutOnerileriGorunur ? komutListeId : undefined"')
    expect(sablon).toContain(
      ':aria-activedescendant="komutAktifOneri ? komutOneriDomId(komutAktifIndeks) : undefined"'
    )
    expect(sablon).toContain('role="listbox"')
    expect(sablon).toContain('role="option"')
    expect(sablon).toContain(':aria-selected="i === komutAktifIndeks ? \'true\' : \'false\'"')
  })

  it('ok tuslari gezinir, Enter aktif oneriyi secer, Escape kapatir', () => {
    expect(sablon).toContain('@keydown.down.prevent="komutGezin(1)"')
    expect(sablon).toContain('@keydown.up.prevent="komutGezin(-1)"')
    expect(sablon).toContain('@keydown.enter.prevent="komutEnter"')
    expect(sablon).toContain('@keydown.esc="komutKapat"')
    // Klavye mantigi ayri composable'da (davranis testleri orada).
    expect(script).toContain('usePosKomutOnerileri(')
    expect(script).toContain('aktifIndeks: komutAktifIndeks')
  })

  it('aktif oneri vurgusu tema token i ile tanimlidir', () => {
    const css = readFileSync(join(KOK, 'assets/pos-hizli-satis.css'), 'utf8')
    expect(css).toMatch(/\.komut-oneriler li\.komut-oneri-aktif\s*\{[^}]*background:\s*var\(--accent-soft/)
  })
})
