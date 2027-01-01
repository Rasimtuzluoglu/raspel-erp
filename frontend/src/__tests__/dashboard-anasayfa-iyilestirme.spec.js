import { describe, it, expect } from 'vitest'
import { readFileSync, readdirSync } from 'node:fs'
import { join } from 'node:path'

/**
 * Ana Sayfa (/) denetim raporu (Faz 1-5) sozlesmesi:
 * kontrast, dokunma hedefleri, iskelet/CLS, bolum ritmi, CTA hiyerarsisi,
 * token-only stil ve etkilesim kurallari.
 */
const SRC = join(process.cwd(), 'src')
const oku = (...parca) => readFileSync(join(SRC, ...parca), 'utf8')

const appCss = oku('assets/app.css')
const dashboard = oku('views/Dashboard.vue')
const filtre = oku('components/dashboard/kokpit/KokpitGlobalFiltre.vue')
const donut = oku('components/dashboard/kokpit/DonutHalka.vue')
const akis = oku('components/dashboard/kokpit/KokpitAkis.vue')
const bekleyen = oku('components/dashboard/kokpit/KokpitBekleyenIsler.vue')
const ozellestirme = oku('components/dashboard/kokpit/KokpitOzellestirme.vue')
const hizli = oku('components/dashboard/kokpit/KokpitHizliIslemler.vue')
const finans = oku('components/dashboard/kokpit/FinansOzetBandi.vue')
const kpiKart = oku('components/KpiKart.vue')
const nakitSerit = oku('components/dashboard/kokpit/KokpitNakitSerit.vue')
const grafikler = oku('components/dashboard/kokpit/KokpitGrafikler.vue')
const buyukGrafik = oku('components/dashboard/kokpit/BuyukGrafik.vue')
const panelKart = oku('components/PanelKart.vue')
const takvim = oku('components/dashboard/kokpit/KokpitNakitTakvimi.vue')
const kritikSerit = oku('components/dashboard/kokpit/KritikDurumSeridi.vue')

// Not: `[data-theme='light']` yorum satirlarinda da gecebilir; tema blogunu
// secici satirindan (satir basi + suslu parantez) bul.
const acikBaslangic = appCss.search(/\n\[data-theme='light'\]\s*\{/)
const koyuBlok = appCss.slice(0, acikBaslangic)
const acikBlok = appCss.slice(acikBaslangic)

const tokenHex = (blok, token) => {
  const eslesme = blok.match(new RegExp(`${token}:\\s*(#[0-9a-fA-F]{6})`))
  return eslesme ? eslesme[1] : null
}
const tokenRgba = (blok, token) => {
  const eslesme = blok.match(new RegExp(`${token}:\\s*rgba\\((\\d+),\\s*(\\d+),\\s*(\\d+),\\s*([0-9.]+)\\)`))
  return eslesme ? { rgb: [eslesme[1], eslesme[2], eslesme[3]].map(Number), a: Number(eslesme[4]) } : null
}
const hexDizi = (hex) => {
  const h = String(hex).replace('#', '')
  return [0, 2, 4].map((i) => parseInt(h.slice(i, i + 2), 16))
}
const parlaklik = (rgb) => {
  const kanal = (v) => {
    const s = v / 255
    return s <= 0.03928 ? s / 12.92 : Math.pow((s + 0.055) / 1.055, 2.4)
  }
  return 0.2126 * kanal(rgb[0]) + 0.7152 * kanal(rgb[1]) + 0.0722 * kanal(rgb[2])
}
const kontrast = (a, b) => {
  const [l1, l2] = [parlaklik(a), parlaklik(b)].sort((x, y) => y - x)
  return (l1 + 0.05) / (l2 + 0.05)
}
const karistir = (katman, zemin) => katman.rgb.map((v, i) => Math.round(v * katman.a + zemin[i] * (1 - katman.a)))

describe('Ana Sayfa iyilestirme — kontrast (WCAG AA)', () => {
  it('koyu temada danger/warning soft zemin uzerindeki metin >= 4.5:1', () => {
    const kart = hexDizi(tokenHex(koyuBlok, '--bg-card'))
    for (const [onSoft, soft] of [
      ['--danger-on-soft', '--danger-soft'],
      ['--warning-on-soft', '--warning-soft'],
      ['--info-on-soft', '--info-soft'],
      ['--success-on-soft', '--success-soft']
    ]) {
      const metin = hexDizi(tokenHex(koyuBlok, onSoft))
      const zemin = karistir(tokenRgba(koyuBlok, soft), kart)
      expect(kontrast(metin, zemin), `${onSoft} / ${soft}`).toBeGreaterThanOrEqual(4.5)
    }
  })

  it('acik temada danger/warning soft zemin uzerindeki metin >= 4.5:1', () => {
    const kart = hexDizi(tokenHex(acikBlok, '--bg-card'))
    for (const [onSoft, soft] of [
      ['--danger-on-soft', '--danger-soft'],
      ['--warning-on-soft', '--warning-soft']
    ]) {
      const metin = hexDizi(tokenHex(acikBlok, onSoft))
      const zemin = karistir(tokenRgba(koyuBlok, soft), kart)
      expect(kontrast(metin, zemin), `${onSoft} / ${soft}`).toBeGreaterThanOrEqual(4.5)
    }
  })

  it('acik temada primary buton metni ve hover zemini >= 4.5:1', () => {
    const metin = hexDizi(tokenHex(acikBlok, '--accent-contrast'))
    const accent = hexDizi(tokenHex(acikBlok, '--accent'))
    const hover = hexDizi(tokenHex(acikBlok, '--accent-hover'))
    expect(kontrast(metin, accent), 'accent').toBeGreaterThanOrEqual(4.5)
    expect(kontrast(metin, hover), 'accent-hover').toBeGreaterThanOrEqual(4.5)
  })

  it('soft zeminli uyari/rozet metinleri on-soft tokenlarini kullanir', () => {
    const blok = (kaynak, secici) => {
      const i = kaynak.indexOf(secici)
      return i >= 0 ? kaynak.slice(i, kaynak.indexOf('}', i) + 1) : ''
    }
    expect(blok(kpiKart, '.kpi-kart--premium .kpi-trend--kotu')).toContain('--danger-on-soft')
    expect(blok(grafikler, '.grafik-mesaj--hata')).toContain('--danger-on-soft')
    expect(blok(grafikler, '.grafik-rozet--uyari')).toContain('--warning-on-soft')
    expect(blok(buyukGrafik, '.buyuk-grafik-son-etiket--risk')).toContain('--danger-on-soft')
    expect(blok(panelKart, '.panel-kart-hata')).toContain('--danger-on-soft')
    expect(blok(dashboard, '.kokpit-hata')).toContain('--danger-on-soft')
    expect(blok(ozellestirme, '.ozellestirme-uyari')).toContain('--warning-on-soft')
    expect(blok(hizli, '.hizli-islem-rozet')).toContain('--danger-on-soft')
    expect(blok(bekleyen, '.bekleyen-rozet')).toContain('--danger-on-soft')
  })

  it('hover metinleri accent yerine accent-text kullanir', () => {
    expect(akis).toMatch(/\.akis-tumu:hover[\s\S]*?color:\s*var\(--accent-text\)/)
    expect(bekleyen).toMatch(/\.bekleyen-tumu:hover[\s\S]*?color:\s*var\(--accent-text\)/)
    expect(ozellestirme).toMatch(/\.ozellestirme-buton:hover[\s\S]*?color:\s*var\(--accent-text\)/)
    expect(filtre).toMatch(/\.kokpit-menu-oge:hover[\s\S]*?color:\s*var\(--accent-text\)/)
    expect(dashboard).toMatch(/\.kokpit-takvim-baslik:hover[\s\S]*?color:\s*var\(--accent-text\)/)
  })
})

describe('Ana Sayfa iyilestirme — responsive ve dokunma hedefleri', () => {
  it('mobilde cift yatay dolgu kaldirildi', () => {
    expect(dashboard).not.toMatch(/padding:\s*var\(--space-3\)\s+var\(--space-5\)\s+var\(--space-8\)/)
  })

  it('kaba isaretcide 44px dokunma hedefleri tanimli', () => {
    const coarseBlok = (kaynak, secici) => {
      const i = kaynak.indexOf(secici)
      if (i < 0) return ''
      let derinlik = 0
      for (let j = kaynak.indexOf('{', i); j < kaynak.length; j += 1) {
        if (kaynak[j] === '{') derinlik += 1
        else if (kaynak[j] === '}') {
          derinlik -= 1
          if (derinlik === 0) return kaynak.slice(i, j + 1)
        }
      }
      return ''
    }
    expect(coarseBlok(filtre, '@media (pointer: coarse)')).toMatch(/\.kokpit-canli\s*\{[^}]*min-height:\s*44px/)
    expect(coarseBlok(filtre, '@media (pointer: coarse)')).toMatch(/\.kokpit-menu-oge\s*\{[^}]*min-height:\s*44px/)
    expect(coarseBlok(donut, '@media (pointer: coarse)')).toMatch(/\.donut-lejant-oge\s*\{[^}]*min-height:\s*44px/)
    expect(coarseBlok(akis, '@media (pointer: coarse)')).toMatch(/\.akis-tumu[\s\S]*?min-height:\s*44px/)
    expect(coarseBlok(bekleyen, '@media (pointer: coarse)')).toMatch(/\.bekleyen-tumu[\s\S]*?min-height:\s*44px/)
    expect(coarseBlok(bekleyen, '@media (pointer: coarse)')).toMatch(/\.bekleyen-alt[\s\S]*?min-height:\s*44px/)
    expect(coarseBlok(ozellestirme, '@media (pointer: coarse)')).toMatch(/\.ozellestirme-ok\s*\{[^}]*width:\s*44px/)
    expect(coarseBlok(ozellestirme, '@media (pointer: coarse)')).toMatch(/\.ozellestirme-kapat\s*\{[^}]*width:\s*44px/)
  })
})

describe('Ana Sayfa iyilestirme — CLS, yukleme ve sayac', () => {
  it('iskeletler gercek icerik yuksekligini rezerve eder', () => {
    for (const parca of ['durum', 'meta', 'band', 'link']) {
      expect(nakitSerit, `nakit-serit-iskelet--${parca}`).toContain(`nakit-serit-iskelet--${parca}`)
    }
    expect(finans).toContain('metrik-iskelet--buyuk')
    // İskelet ve yüklü KPI kartı aynı paylaşılan minimum yüksekliği kullanır;
    // yükleme durumunda da odaklı ızgara uygulanır (kolon genişliği oynamaz).
    expect(finans).toContain('--kpi-iskelet-yukseklik:')
    expect(finans).toMatch(/\.metrik-iskelet\s*\{[^}]*min-height:\s*var\(--kpi-iskelet-yukseklik\)/)
    expect(finans).toMatch(/v-if="yukleniyor && kpi\.length === 0"[\s\S]*?class="finans-ust finans-ust--odakli"/)
    expect(finans).toMatch(/@media \(min-width: 521px\)\s*\{[\s\S]*?:deep\(\.kpi-kart--premium\)\s*\{[^}]*min-height:\s*var\(--kpi-iskelet-yukseklik\)/)
    expect(akis).toContain('akis-filtre-iskelet')
    expect(kritikSerit).toMatch(/@media \(pointer: coarse\)\s*\{[\s\S]*?\.kritik-serit-iskelet\s*\{[^}]*height:\s*44px/)
  })

  it('onMounted gozlemcileri ilk await oncesinde kurar', () => {
    const bas = dashboard.slice(dashboard.indexOf('onMounted(async () => {'))
    const ilkAwait = bas.indexOf('await ')
    const govde = bas.slice(0, ilkAwait)
    expect(govde).toContain('grafikBolgeGozlemle()')
  })

  it('sayac ve nakit seridi yalnizca ilk degeri animasyonla yazar', () => {
    expect(kpiKart).toContain('sadeceIlkAnimasyon: true')
    expect(nakitSerit).toContain('sadeceIlkAnimasyon: true')
  })
})

describe('Ana Sayfa iyilestirme — hiyerarsi, ritim ve token temizligi', () => {
  it('ust seviye bolum boslugu token uzerinden gelir', () => {
    expect(dashboard).toContain('--dashboard-bosluk: var(--space-6);')
    expect(dashboard).not.toContain('--dashboard-bosluk: 16px;')
  })

  it('birincil CTA solid aksan, KPI vurgusu notr', () => {
    expect(hizli).toMatch(/\.hizli-islem--birincil\s*\{[^}]*background:\s*var\(--accent\)/)
    expect(hizli).toMatch(/\.hizli-islem--birincil:hover[\s\S]*?background:\s*var\(--accent-hover\)/)
    expect(finans).toMatch(/const metrikTonu = \(\) => 'notr'/)
  })

  it('nakit uyari CTA ikincil (outlined); tek solid aksan hizli islemlerde kalir', () => {
    const ctaBlok = nakitSerit.slice(nakitSerit.indexOf('.nakit-serit-tahsilat-cta {'))
    expect(ctaBlok).toMatch(/^\.nakit-serit-tahsilat-cta\s*\{[^}]*background:\s*var\(--bg-card\)/)
    expect(ctaBlok).toMatch(/^\.nakit-serit-tahsilat-cta\s*\{[^}]*color:\s*var\(--accent-text\)/)
    expect(hizli).toMatch(/\.hizli-islem--birincil\s*\{[^}]*background:\s*var\(--accent\)/)
  })

  it('kokpit bilesenlerinde ham font-size px veya ham px radius kalmadi', () => {
    const kokpitDir = join(SRC, 'components/dashboard/kokpit')
    const dosyalar = readdirSync(kokpitDir).filter((f) => f.endsWith('.vue')).map((f) => join(kokpitDir, f))
    dosyalar.push(join(SRC, 'views/Dashboard.vue'), join(SRC, 'components/KpiKart.vue'), join(SRC, 'components/PanelKart.vue'))
    const ihlaller = []
    for (const dosya of dosyalar) {
      const metin = readFileSync(dosya, 'utf8')
      const stilIndeksi = metin.indexOf('<style')
      if (stilIndeksi < 0) continue
      const stil = metin.slice(stilIndeksi)
      if (/font-size:\s*\d/.test(stil)) ihlaller.push(`${dosya}: font-size`)
      if (/border-radius:\s*\d+px/.test(stil)) ihlaller.push(`${dosya}: border-radius`)
    }
    expect(ihlaller).toEqual([])
  })

  it('akis ikon rengi ham hex tasimaz; tur bazli token eslemesi kullanir', () => {
    expect(akis).not.toMatch(/#[0-9a-fA-F]{3,8}\b/)
    expect(akis).toContain('TUR_TONU')
  })
})

describe('Ana Sayfa iyilestirme — etkilesim ve erisilebilirlik', () => {
  it('details menusu disari tiklama, Escape ve secimle kapanir', () => {
    expect(filtre).toContain("document.addEventListener('pointerdown', disariTiklandi)")
    expect(filtre).toContain("document.addEventListener('keydown', disariTuslandi)")
    expect(filtre).toContain('menuyeKapat()')
    expect(filtre).toContain('@keydown.esc.stop="menuyeKapat"')
  })

  it('canli dugmesi uc durumlu prop alir', () => {
    expect(filtre).toContain('bagli: { type: Boolean, default: true }')
    expect(filtre).toContain('kokpit-canli--bekliyor')
    expect(dashboard).toContain(':bagli="canliBagli"')
  })

  it('ozellestirme paneli focus trap ve odak iadesi icerir', () => {
    expect(ozellestirme).toContain('ODAK_SECICI')
    expect(ozellestirme).toContain('oncekiOdak.focus()')
    expect(ozellestirme).toContain('tabindex="-1"')
  })

  it('kritik oge ve akis rota cozumunu paylasir', () => {
    expect(dashboard).toContain('const rotaGit = (rota, ekQuery = null)')
    expect(dashboard).toMatch(/const akisSec = \(olay\) => \{\s*if \(rotaGit\(olay\?\.route\)\) return/)
    expect(dashboard).toMatch(/const kritikOgeSec = \(oge\) => \{\s*\/\/[^\n]*\n?\s*if \(rotaGit\(oge\?\.hedef\?\.route, oge\?\.hedef\?\.query\)\) return/)
  })

  it('nakit takvimi gun kutulari erisilebilir rol tasir', () => {
    expect(takvim).toMatch(/class="nakit-takvim-gun"[\s\S]*?role="img"[\s\S]*?:aria-label="gunBasligi\(gun\)"/)
  })

  it('olu fallback ve ozel gizli sinif kaldirildi', () => {
    expect(filtre).not.toContain('0 12px 32px')
    expect(filtre).not.toContain('.kokpit-gizli')
    expect(filtre).toContain('class="sr-only"')
  })
})

describe('Ana Sayfa — yeni grafikler sozlesmesi', () => {
  const kaynak = (dosya) => oku(...dosya.split('/'))
  const grafikler = kaynak('components/dashboard/kokpit/KokpitGrafikler.vue')
  const dashboardKaynak = kaynak('views/Dashboard.vue')
  const paraBirimiKaynak = kaynak('composables/useKokpitParaBirimi.js')

  it('Kokpit yeni grafik alanlarini para birimine cevirir; marj donusturulmez', () => {
    // Kokpit gövde dönüşümü useKokpitParaBirimi composable'ına taşındı; Dashboard onu kullanır.
    expect(dashboardKaynak).toContain("import { paraBirimineCevir } from '../composables/useKokpitParaBirimi.js'")
    expect(paraBirimiKaynak).toContain('veri.alacakVerecek =')
    expect(paraBirimiKaynak).toContain("oge.anahtar === 'marj'")
    // Grafik alanlarının dönüşümü Dashboard'daki gosterilenGrafikler computed'ında kalır.
    expect(dashboardKaynak).toContain('gunlukSatisTrendi: (Array.isArray(veri.gunlukSatisTrendi)')
    expect(dashboardKaynak).toMatch(/kategoriKarliligi:[\s\S]*?ciro: cevir\(kalem\.ciro\)[\s\S]*?maliyet: cevir\(kalem\.maliyet\)[\s\S]*?kar: cevir\(kalem\.kar\)/)
    expect(dashboardKaynak).toMatch(/odemeYontemiDagilimi:[\s\S]*?tutar: cevir\(kalem\.tutar\)/)
    const kategoriBlok = dashboardKaynak.match(/kategoriKarliligi:[\s\S]*?\)\)/)?.[0] || ''
    expect(kategoriBlok).not.toContain('marj: cevir')
    expect(dashboardKaynak).toContain(':kar-gorebilir="karGorebilir"')
  })

  it('uc yeni kart mevcut tasarim diliyle ve test kancalariyla eklenir', () => {
    for (const secici of [
      'data-test="grafik-trend-karti"',
      'data-test="gunluk-satis-trendi-grafik"',
      'data-test="grafik-trend-hata"',
      'data-test="grafik-trend-bos"',
      'data-test="grafik-kategori-karlilik-karti"',
      'data-test="kategori-karliligi-liste"',
      'data-test="kategori-karliligi-satir"',
      'data-test="grafik-kategori-karlilik-hata"',
      'data-test="grafik-kategori-karlilik-bos"',
      'data-test="grafik-odeme-karti"',
      'data-test="odeme-yontemi-donut"',
      'data-test="grafik-odeme-hata"',
      'data-test="grafik-odeme-bos"'
    ]) {
      expect(grafikler, secici).toContain(secici)
    }
    // Trend: BuyukGrafik line + mobilde seyrek etiket adimi.
    expect(grafikler).toMatch(/tip="line"[\s\S]*?:etiket-adimi="mobil \? 10 : 0"/)
    // Odeme donutu: DonutHalka para bicimi ve adet alt metni.
    expect(grafikler).toMatch(/data-test="odeme-yontemi-donut"/)
    expect(grafikler).toContain("altMetin: `${kalem.adet} ${t('dashboard.kokpitAdet')}`")
    // Kategori karliligi: negatif kar danger tonu.
    expect(grafikler).toContain("'karlilik-marj--negatif': kalem.kar < 0")
    expect(grafikler).toContain("'karlilik-dolgu--negatif'")
  })

  it('yeni grafik stilleri token-only, reduced-motion ve 44px dokunma hedefi uyumlu', () => {
    const stil = grafikler.slice(grafikler.indexOf('<style'))
    expect(stil).not.toMatch(/#[0-9a-fA-F]{3,8}\b/)
    expect(stil).not.toMatch(/rgba?\(/)
    expect(stil).toMatch(/@media \(prefers-reduced-motion: reduce\)[\s\S]*?\.karlilik-dolgu[\s\S]*?animation:\s*none/)
    expect(stil).toMatch(/@media \(pointer: coarse\)\s*\{[\s\S]*?\.karlilik-satir\s*\{[^}]*min-height:\s*44px/)
  })

  it('grafik bileseni tembel yuklenir; bolge gorunene kadar iskelet gosterilir', () => {
    // KokpitGrafikler statik import edilmez: Dashboard paketine girmez.
    expect(dashboardKaynak).not.toMatch(/^import KokpitGrafikler from/m)
    expect(dashboardKaynak).toContain(
      "const KokpitGrafikler = defineAsyncComponent(() => import('../components/dashboard/kokpit/KokpitGrafikler.vue'))"
    )
    // Bilesen yalniz bolge gorunur olunca mount edilir; oncesinde iskelet.
    expect(dashboardKaynak).toContain('v-if="grafikGorunur"')
    expect(dashboardKaynak).toContain('data-test="kokpit-grafikler-iskelet"')
    expect(dashboardKaynak).toMatch(/\.kokpit-grafik-iskelet-kart--4\s*\{\s*grid-column:\s*span 4;/)
    expect(dashboardKaynak).toMatch(/\.kokpit-grafik-iskelet-kart--8\s*\{\s*grid-column:\s*span 8;/)
    // Grafik istegi herhangi bir yoldan baslarsa bolge gorunur kabul edilir.
    const yukleBlok = dashboardKaynak.slice(
      dashboardKaynak.indexOf('const grafikleriYukle'),
      dashboardKaynak.indexOf('const ilkYukleme')
    )
    expect(yukleBlok).toContain('grafikGorunur.value = true')
    // Iskelet durumu ekran okuyucuya bildirilir, gorsel bloklar aria-hidden.
    expect(dashboardKaynak).toMatch(/kokpit-grafikler-iskelet[\s\S]*?role="status"[\s\S]*?aria-live="polite"/)
    expect(dashboardKaynak).toContain("t('dashboard.kokpitYukleniyor')")
  })

  it('grafik iskeleti token-only, reduced-motion uyumlu ve iskelet->grafik gecisi yumusak', () => {
    const stil = dashboardKaynak.slice(dashboardKaynak.indexOf('<style'))
    const iskeletStil = stil.slice(
      stil.indexOf('.kokpit-grafik-iskelet {'),
      stil.indexOf('@keyframes kokpit-iskelet-nabiz')
    )
    expect(iskeletStil).not.toMatch(/#[0-9a-fA-F]{3,8}\b/)
    expect(iskeletStil).not.toMatch(/rgba?\(/)
    expect(iskeletStil).toContain('var(--bg-muted)')
    expect(iskeletStil).toContain('var(--radius-panel)')
    expect(stil).toMatch(/\.kokpit-grafikler-bolge\s*>\s*\.kokpit-grafikler\s*\{[^}]*animation:\s*kokpit-giris/)
    expect(stil).toMatch(/@media \(prefers-reduced-motion: reduce\)\s*\{[\s\S]*?\.kokpit-grafik-iskelet-baslik[\s\S]*?animation:\s*none/)
  })

  it('grafik renk sozlugu tek kaynak: gelir/ciro accent, gider/maliyet danger, kar success, banka notr; gradyan yok', () => {
    const karMarj = oku('components/dashboard/kokpit/KarMarjBolumu.vue')
    const nakit = oku('components/dashboard/kokpit/NakitBolumu.vue')
    const yatay = oku('components/dashboard/kokpit/YatayBarGrafik.vue')
    // Duz renk: bar dolgularinda gradyan kullanilmaz.
    expect(grafikler).not.toContain('linear-gradient')
    expect(yatay).not.toContain('linear-gradient')
    // KokpitGrafikler: Kasa accent, Banka notr; gelir/gider serileri accent/danger.
    expect(grafikler).toContain("ton: 'notr'")
    expect(grafikler).toContain("renk: 'var(--accent)'")
    expect(grafikler).toContain("renk: 'var(--danger)'")
    // KarMarj: Ciro accent, Maliyet danger, Kar success (eski GRAFIK sabitleri kullanilmaz).
    expect(karMarj).toContain("renk: 'var(--accent)'")
    expect(karMarj).toContain("renk: 'var(--danger)'")
    expect(karMarj).toContain("renk: 'var(--success)'")
    expect(karMarj).not.toContain('GRAFIK.')
    // Nakit: giris accent, cikis danger; banka bar notr.
    expect(nakit).toContain("renk: 'var(--accent)'")
    expect(nakit).toContain("renk: 'var(--danger)'")
    expect(nakit).toMatch(/\.nakit-dagilim-banka\s*\{[^}]*background:\s*var\(--text-muted\)/)
  })
})
