import { describe, it, expect, vi } from 'vitest'
import { readFileSync } from 'node:fs'
import { join } from 'node:path'
import { ref, computed, shallowRef, nextTick } from 'vue'

vi.mock('../../api/index.js', () => ({
  posKampanyaAPI: {
    hesapla: vi.fn(),
    yoneticiOnay: vi.fn(),
    ayarlarGet: vi.fn()
  },
  kasaAPI: { getAllKasalar: vi.fn() },
  bankaAPI: { getAll: vi.fn() },
  posAPI: { aktif: vi.fn() }
}))

import { posKampanyaAPI } from '../../api/index.js'
import { usePosKampanya } from '../../composables/usePosKampanya.js'
import { usePosOdeme } from '../../composables/usePosOdeme.js'

/**
 * HizliSatis — POS kampanya entegrasyonu (kaynak sozlesmesi).
 *
 * Davranissal kurallar `usePosKampanya`, `utils/posKampanya`, `usePosOdeme`,
 * `PosSepetPaneli`, `PosKampanyaBolumu` ve `PosYoneticiOnayDialog` testlerinde
 * sabitlenir. Bu dosya, `HizliSatis.vue` icindeki baglantilarin (onizleme
 * tazeleme, onay kapisi, fatura alanlari, cevrimdisi kuyruk engeli, token
 * temizligi) yerinde kaldigini kaynak duzeyinde dogrular.
 */

const KOK = join(process.cwd(), 'src')
const posKod = readFileSync(join(KOK, 'views/HizliSatis.vue'), 'utf8')
const kampanyaKod = readFileSync(join(KOK, 'composables/usePosKampanya.js'), 'utf8')
const onayDialogKod = readFileSync(join(KOK, 'components/PosYoneticiOnayDialog.vue'), 'utf8')
const odemeKod = readFileSync(join(KOK, 'composables/usePosOdeme.js'), 'utf8')
const satisPayloadKod = readFileSync(join(KOK, 'utils/satisPayload.js'), 'utf8')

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

const posScript = scriptKodu(posKod)
const posTemplate = yorumsuz(posKod.slice(0, posKod.indexOf('<script setup>')))
const tamamlaOnaysiz = blokBul(posScript, 'const satisiTamamlaOnaysiz =')
const odemeAcBlok = blokBul(posScript, 'const odemeAc =')
const satisBasariliBlok = blokBul(posScript, 'const satisBasarili =')
const sepetTemizleBlok = blokBul(posScript, 'const sepetiTemizle =')
const overlayBlok = blokBul(posScript, 'const overlayAcik = computed')
const engelBlok = blokBul(posScript, 'const satisOncesiKampanyaEngeli =')
const yoneticiOnayGonderBlok = posScript.slice(
  posScript.indexOf('const yoneticiOnayGonder ='),
  posScript.indexOf('const satisOncesiKampanyaEngeli =')
)

describe('HizliSatis — kampanya motoru baglantisi', () => {
  it('usePosKampanya import edilir ve usePosOdeme onizleme uzerinden beslenir', () => {
    expect(posScript).toContain("import { usePosKampanya } from '../composables/usePosKampanya.js'")
    expect(posScript).toContain('const kampanyaOnizleme = computed(')
    expect(posScript).toContain('onizleme: kampanyaOnizleme')
    expect(posScript).toContain('kampanyaMotoru.value = usePosKampanya({')
    expect(posScript).toContain('ayarlariYukle')
  })

  it('kampanyaMotoru reaktif shallowRef olarak tutulur (gec baglanma computed cache sorunu)', () => {
    // Regex: duz `let` + gec atama, usePosOdeme icindeki onizleme computed'ini
    // sonsuza kadar null cache'liyordu (Genel Toplam preview'i yansitmiyordu).
    expect(posScript).toContain('const kampanyaMotoru = shallowRef(null)')
    expect(posScript).toContain('kampanyaMotoru.value?.odemeOnizlemesi?.value ?? null')
    expect(posScript).toContain('kampanyaMotoru.value = usePosKampanya({')
    expect(posScript).toContain('} = kampanyaMotoru.value')
    expect(posScript).not.toMatch(/\blet\s+kampanyaMotoru\b/)
    expect(posScript).not.toMatch(/\bkampanyaMotoru\s*=\s*usePosKampanya/)
    expect(posScript).not.toContain('kampanyaMotoru?.durdur')
    expect(posScript).toContain('kampanyaMotoru.value?.durdur?.()')
    expect(posScript).toMatch(/import \{[^}]*shallowRef[^}]*\} from 'vue'/)
  })

  it('acilista ayarlar yuklenir ve unmountta zamanlayicilar birakilir', () => {
    expect(posScript).toMatch(/onMounted\(async \(\) => \{[\s\S]*ayarlariYukle\(\)[\s\S]*\}\)/)
    expect(posScript).toContain('kampanyaMotoru.value?.durdur?.()')
  })

  it('sepet paneli kampanya girdi/sonuc baglarini tasir', () => {
    expect(posTemplate).toContain('v-model:kupon-kodu="kuponKodu"')
    expect(posTemplate).toContain('v-model:hediye-ceki-kodu="hediyeCekiKodu"')
    expect(posTemplate).toContain(':kampanyalar="kampanyalar"')
    expect(posTemplate).toContain(':kampanya-indirimi="kampanyaIndirimi"')
    expect(posTemplate).toContain(':hediye-ceki-tutari="hediyeCekiTutari"')
    expect(posTemplate).toContain(':kupon-sonuc="kuponSonuc"')
    expect(posTemplate).toContain(':hediye-ceki-sonuc="hediyeCekiSonuc"')
    expect(posTemplate).toContain(':onizleme-durumu="onizlemeDurumu"')
    expect(posTemplate).toContain('@kupon-uygula="kuponUygula"')
    expect(posTemplate).toContain('@hediye-ceki-uygula="hediyeCekiUygula"')
  })

  it('fis onizlemesine kampanya/hediye satirlari aktarilir', () => {
    expect(posTemplate).toContain(':kampanya-indirimi="fisOzeti.kampanyaIndirimi || 0"')
    expect(posTemplate).toContain(':hediye-ceki-tutari="fisOzeti.hediyeCekiTutari || 0"')
    expect(posScript).toMatch(/fisOzeti = computed\([\s\S]*kampanyaIndirimi: kampanyaIndirimi\.value/)
    expect(posScript).toMatch(/fisOzeti = computed\([\s\S]*hediyeCekiTutari: hediyeCekiTutari\.value/)
    expect(posScript).toContain('kampanyaIndirimi: ozet.kampanyaIndirimi')
    expect(posScript).toContain('hediyeCekiTutari: ozet.hediyeCekiTutari')
  })
})

describe('HizliSatis — odeme/tamamlama oncesi onay kapisi', () => {
  it('odemeAc onizlemeyi tazeler, engel varsa uyarir veya yonetici onayi ister', () => {
    expect(odemeAcBlok).toContain('await onizlemeTazele()')
    expect(odemeAcBlok).toContain('satisOncesiKampanyaEngeli()')
    expect(odemeAcBlok).toContain("yoneticiOnayAc('odeme')")
    expect(odemeAcBlok).toContain('odemeOverlayAcik.value = true')
    expect(odemeAcBlok.indexOf('await onizlemeTazele()')).toBeLessThan(
      odemeAcBlok.indexOf('odemeOverlayAcik.value = true')
    )
  })

  it('satisOncesiKampanyaEngeli kupon/hediye ve onay durumlarini kapsar', () => {
    expect(engelBlok).toContain('onizlemeGecerli.value')
    expect(engelBlok).toContain('yoneticiOnayiDurumu()')
    expect(engelBlok).toContain("tur: 'onay'")
    expect(engelBlok).toContain('hizliSatis.cevrimdisiKampanyaYok')
    expect(engelBlok).toContain('hizliSatis.onizlemeHatasi')
    expect(engelBlok).toContain('hizliSatis.yoneticiOnayCevrimdisi')
    expect(engelBlok).toContain('hizliSatis.cevrimdisiIndirimOnayEngel')
  })

  it('satisiTamamlaOnaysiz taze onizleme olmadan payload uretmez', () => {
    expect(tamamlaOnaysiz).toContain('await onizlemeTazele()')
    const tazeIdx = tamamlaOnaysiz.indexOf('await onizlemeTazele()')
    const engelIdx = tamamlaOnaysiz.indexOf('satisOncesiKampanyaEngeli()')
    const alanIdx = tamamlaOnaysiz.indexOf('faturaAlanlari()')
    const anahtarIdx = tamamlaOnaysiz.indexOf('const satisAnahtari = idempotencyAnahtari()')
    expect(tazeIdx).toBeGreaterThan(-1)
    expect(engelIdx).toBeGreaterThan(tazeIdx)
    expect(alanIdx).toBeGreaterThan(engelIdx)
    expect(anahtarIdx).toBeGreaterThan(alanIdx)
    expect(tamamlaOnaysiz).toContain("yoneticiOnayAc('tamamla')")
  })

  it('yonetici onay diyalogu template ve overlay/Esc durumlarina baglidir', () => {
    expect(posTemplate).toContain('<PosYoneticiOnayDialog')
    expect(posTemplate).toContain('v-model:visible="yoneticiOnayDialog"')
    expect(posTemplate).toContain('@onayla="yoneticiOnayGonder"')
    expect(overlayBlok).toContain('yoneticiOnayDialog.value')
    const iptalBlok = blokBul(posScript, 'useKisayollar({')
    expect(iptalBlok).toContain('yoneticiOnayDialog.value = false')
    expect(posScript).toContain("import PosYoneticiOnayDialog from '../components/PosYoneticiOnayDialog.vue'")
  })

  it('yonetici onayi basarili olunca bekleyen aksiyon devam eder; sifre saklanmaz', () => {
    expect(yoneticiOnayGonderBlok).toContain('onayTokenAl({ kullaniciAdi, sifre })')
    expect(yoneticiOnayGonderBlok).toContain("if (bekleyen === 'odeme') await odemeAc()")
    expect(yoneticiOnayGonderBlok).toContain("else if (bekleyen === 'tamamla') await satisiTamamlaOnaysiz()")
    expect(posScript).not.toMatch(/localStorage[^\n]*(sifre|token|onay)/i)
    expect(posScript).not.toMatch(/sessionStorage[^\n]*(sifre|token|onay)/i)
  })
})

describe('HizliSatis — fatura payload alanlari', () => {
  it('kampanyaAlanlari payload icine yayilir; indirim manuel olarak kalir', () => {
    expect(tamamlaOnaysiz).toContain('const kampanyaAlanlari = faturaAlanlari()')
    expect(tamamlaOnaysiz).toContain('indirim: indirimTutari.value,')
    expect(tamamlaOnaysiz).toContain('...kampanyaAlanlari,')
    const indirimIdx = tamamlaOnaysiz.indexOf('indirim: indirimTutari.value')
    const yayilimIdx = tamamlaOnaysiz.indexOf('...kampanyaAlanlari')
    expect(yayilimIdx).toBeGreaterThan(indirimIdx)
  })

  it('satisPayloadUret kampanya alanlarini acik parametre olarak whitelist eder', () => {
    expect(satisPayloadKod).toContain('kampanyaUygula,')
    expect(satisPayloadKod).toContain('kuponKodu,')
    expect(satisPayloadKod).toContain('hediyeCekiKodu,')
    expect(satisPayloadKod).toContain('yoneticiOnayToken,')
    expect(satisPayloadKod).toContain('if (kampanyaUygula === true) payload.kampanyaUygula = true')
    expect(satisPayloadKod).toContain('if (kuponKodu) payload.kuponKodu = kuponKodu')
    expect(satisPayloadKod).toContain('if (hediyeCekiKodu) payload.hediyeCekiKodu = hediyeCekiKodu')
    expect(satisPayloadKod).toContain('if (yoneticiOnayToken) payload.yoneticiOnayToken = yoneticiOnayToken')
  })
})

describe('HizliSatis — cevrimdisi kuyruk engeli', () => {
  it('ag hatasinda once cevrimdisiEngel kontrol edilir; engel yoksa kuyruga yazilir', () => {
    const agBlok = tamamlaOnaysiz.slice(tamamlaOnaysiz.indexOf('if (!e?.response) {'))
    const engelIdx = agBlok.indexOf('const kuyrukEngeli = cevrimdisiEngel()')
    const ekIdx = agBlok.indexOf('const kuyrukEngeliSon = cevrimdisiEkEngeli(kuyrukEngeli, puanKullanimi, veresiyeMi)')
    const ekleIdx = agBlok.indexOf('offlineKuyruk.ekle(satisVerisi, teslimatMetaUret(), satisAnahtari)')
    expect(engelIdx).toBeGreaterThan(-1)
    expect(ekIdx).toBeGreaterThan(engelIdx)
    expect(ekleIdx).toBeGreaterThan(ekIdx)
    expect(agBlok).toMatch(/if \(kuyrukEngeliSon\) \{\s*toastBildirim\.uyari\(t\(kuyrukEngeliSon\)\)\s*\} else \{/)
    // Engel durumunda kuyruk/sep temizligi/print yok (else icinde).
    const ifBlokSonu = agBlok.indexOf('} else {')
    expect(agBlok.slice(engelIdx, ifBlokSonu)).not.toContain('offlineKuyruk.ekle')
    expect(agBlok.slice(engelIdx, ifBlokSonu)).not.toContain('sepetiTemizle')
  })

  it('kredi limiti onayli tekrar denemede de ayni cevrimdisi engeli uygulanir', () => {
    expect(tamamlaOnaysiz).toContain('const kuyrukEngeli2 = cevrimdisiEngel()')
    expect(tamamlaOnaysiz).toContain('offlineKuyruk.ekle(krediVerisi, teslimatMetaUret(), krediOnayAnahtari)')
    const idx = tamamlaOnaysiz.indexOf('const kuyrukEngeli2 = cevrimdisiEngel()')
    const ekleIdx = tamamlaOnaysiz.indexOf('offlineKuyruk.ekle(krediVerisi')
    expect(idx).toBeGreaterThan(-1)
    expect(ekleIdx).toBeGreaterThan(idx)
  })

  it('onaysiz satis ve kuyruk yazimi token/sifre icermez', () => {
    const kuyrukCagrilari = [...posScript.matchAll(/offlineKuyruk\.ekle\(([^)]*)\)/g)].map((m) => m[0])
    expect(kuyrukCagrilari.length).toBeGreaterThanOrEqual(2)
    for (const cagri of kuyrukCagrilari) {
      expect(cagri).not.toMatch(/sifre|onayToken|yoneticiOnayToken/i)
    }
  })
})

describe('HizliSatis — basari sonrasi temizlik ve fis anlik goruntusu', () => {
  it('sepetiTemizle odeme ve kampanya durumunu birlikte sifirlar', () => {
    expect(sepetTemizleBlok).toContain('sepetiSifirla()')
    expect(sepetTemizleBlok).toContain('odemeSifirla()')
    expect(sepetTemizleBlok).toContain('kampanyaSifirla()')
    expect(sepetTemizleBlok.indexOf('odemeSifirla()')).toBeLessThan(
      sepetTemizleBlok.indexOf('kampanyaSifirla()')
    )
  })

  it('satisBasarili anlik fis ozetine kampanya/hediye alanlarini yazar', () => {
    const snapshotIdx = satisBasariliBlok.indexOf('sonFisOzet.value = {')
    const sonucIdx = satisBasariliBlok.indexOf('satisSonucunuKaydet(yanit,')
    expect(snapshotIdx).toBeGreaterThan(-1)
    const snapshot = satisBasariliBlok.slice(snapshotIdx, sonucIdx)
    expect(snapshot).toContain('kampanyaIndirimi: kampanyaIndirimi.value')
    expect(snapshot).toContain('hediyeCekiTutari: hediyeCekiTutari.value')
    expect(snapshot).toContain('hediyeCekiKodu: hediyeCekiKodu.value')
  })
})

describe('Kampanya motoru — gizli bilgi depolama yasagi', () => {
  it('usePosKampanya kalici depolama API kullanmaz', () => {
    const kod = yorumsuz(kampanyaKod)
    expect(kod).not.toMatch(/localStorage|sessionStorage|indexedDB/)
    expect(kod).not.toMatch(/console\.(log|warn|error|info)/)
  })

  it('PosYoneticiOnayDialog sifre/token saklamaz ve loglamaz', () => {
    const kod = yorumsuz(onayDialogKod)
    expect(kod).not.toMatch(/localStorage|sessionStorage|indexedDB/)
    expect(kod).not.toMatch(/console\.(log|warn|error|info)/)
    // Sifre emit sonrasi hemen temizlenir.
    expect(kod).toContain("sifre.value = ''")
  })

  it('usePosOdeme yeni parametreleri opsiyonel tutar (geriye uyumlu)', () => {
    expect(odemeKod).toContain('export function usePosOdeme({ t, toplam, tercihler = {}, onizleme = null })')
    expect(odemeKod).toContain('onizleme?.value || null')
  })
})

/**
 * HizliSatis'teki kurulum sirasinin birebir tekrari: `usePosOdeme` once
 * olusturulur (onizleme computed'ini setup sirasinda degerlendirir), kampanya
 * motoru ise SONRADAN shallowRef'e atanir. Onizleme geldiginde `genelToplam`
 * ve `indirimTutari` sunucu degerlerini izlemelidir.
 */
describe('usePosOdeme + usePosKampanya — gec baglanma reaktivitesi (regresyon)', () => {
  const hesap = (ek = {}) => ({
    araToplam: 100,
    kampanyaIndirimi: 24.76,
    manuelIndirim: 0,
    hediyeCekiTutari: 0,
    genelToplam: 75.24,
    kampanyalar: [{ id: 1, ad: 'Kampanya', tur: 'YUZDE', indirimTutari: 24.76 }],
    kupon: null,
    hediyeCeki: null,
    satirIndirimleri: [],
    yoneticiOnayiGerekli: false,
    yoneticiOnayEsigiTutar: 100,
    yoneticiOnayEsigiYuzde: 20,
    manuelIndirimOrani: 0,
    ...ek
  })

  const bekle = async (ms = 20) => {
    await nextTick()
    await new Promise((r) => setTimeout(r, ms))
    await nextTick()
  }

  const kurGecBaglama = () => {
    const sepet = ref([{ id: 1, miktar: 1, fiyat: 100, kdvOrani: 20 }])
    const toplam = computed(() => sepet.value.reduce((s, i) => s + i.miktar * i.fiyat, 0))
    const indirimTipi = ref('tutar')
    const indirimDegeri = ref(0)
    const kampanyaMotoru = shallowRef(null)
    const kampanyaOnizleme = computed(() => kampanyaMotoru.value?.odemeOnizlemesi?.value ?? null)
    const odeme = usePosOdeme({ t: (k) => k, toplam, onizleme: kampanyaOnizleme })
    return { sepet, toplam, indirimTipi, indirimDegeri, kampanyaMotoru, kampanyaOnizleme, odeme }
  }

  it('motor sonradan atansa da genelToplam ve kampanya indirimi onizlemeyi izler', async () => {
    posKampanyaAPI.hesapla.mockReset()
    posKampanyaAPI.hesapla.mockResolvedValue({ data: hesap() })
    const k = kurGecBaglama()

    // 1) Motor atanmadan once genelToplam degerlendirilir -> computed cache'lenir.
    expect(k.odeme.genelToplam.value).toBe(100)
    expect(k.kampanyaOnizleme.value).toBeNull()

    // 2) Motor sonradan (HizliSatis'teki gibi) shallowRef'e atanir.
    k.kampanyaMotoru.value = usePosKampanya({
      t: (c) => c,
      sepet: k.sepet,
      toplam: k.toplam,
      indirimTipi: k.indirimTipi,
      indirimDegeri: k.indirimDegeri,
      gecikmeMs: 0
    })
    await bekle()

    expect(k.kampanyaOnizleme.value).not.toBeNull()
    expect(k.odeme.indirimTutari.value).toBe(0)
    expect(k.odeme.genelToplam.value).toBe(75.24)
    // Satici/panel tarafindaki kampanya tutari da ayni onizlemeden gelir.
    expect(k.kampanyaMotoru.value.kampanyaIndirimi.value).toBe(24.76)
    k.kampanyaMotoru.value.durdur()
  })

  it('preview.manuelIndirim -> usePosOdeme.indirimTutari ve genelToplam', async () => {
    posKampanyaAPI.hesapla.mockReset()
    posKampanyaAPI.hesapla.mockResolvedValue({
      data: hesap({ manuelIndirim: 20, genelToplam: 55.24, manuelIndirimOrani: 20 })
    })
    const k = kurGecBaglama()
    expect(k.odeme.genelToplam.value).toBe(100)

    k.indirimDegeri.value = 20
    k.kampanyaMotoru.value = usePosKampanya({
      t: (c) => c,
      sepet: k.sepet,
      toplam: k.toplam,
      indirimTipi: k.indirimTipi,
      indirimDegeri: k.indirimDegeri,
      gecikmeMs: 0
    })
    await bekle()

    expect(k.odeme.indirimTutari.value).toBe(20)
    expect(k.odeme.genelToplam.value).toBe(55.24)
    k.kampanyaMotoru.value.durdur()
  })
})
