import { describe, it, expect } from 'vitest'
import { readFileSync } from 'node:fs'
import { join } from 'node:path'

/**
 * Anomaliler — Faz 2C-1: sunucu taraflı filtre/özet/sayfalama, URL query ve
 * Excel parity.
 */

const SRC = join(process.cwd(), 'src')
const oku = (p) => readFileSync(join(SRC, p), 'utf8')
const view = oku('views/Anomaliler.vue')
const util = oku('utils/anomaliGelenKutusu.js')
const sistemApi = oku('api/modules/sistem.js')
const tr = JSON.parse(oku('locales/tr.json'))
const en = JSON.parse(oku('locales/en.json'))

describe('Anomaliler — Faz 2C-1', () => {
  it('sayfa ve özet API metotları tanımlıdır', () => {
    expect(sistemApi).toMatch(/sayfa\(params = \{\}\)/)
    expect(sistemApi).toContain("apiClient.get('/anomaliler/sayfa', { params })")
    expect(sistemApi).toMatch(/ozet\(\)/)
    expect(sistemApi).toContain("apiClient.get('/anomaliler/ozet')")
  })

  it('liste sunucu sayfasından, özet global yanıttan beslenir', () => {
    expect(view).toContain('anomaliAPI.sayfa(params)')
    expect(view).toContain('veri.content')
    expect(view).toContain('veri.totalElements')
    expect(view).toContain('veri.totalPages')
    expect(view).toContain('veri.ozet')
    expect(view).toContain('ozetVerisi')
    expect(view).not.toContain('gorunurFiltre(anomaliler.value')
    expect(view).not.toContain('ozetHesapla(anomaliler.value')
  })

  it('URL query filtreleri okunur ve router.replace ile yazılır', () => {
    expect(util).toContain('export function apiSayfaParametreleri')
    expect(util).toContain('export function urlFiltreParametreleri')
    expect(util).toContain('export function urlFiltreleriniOku')
    expect(view).toContain('urlFiltreleriniOku(route?.query || {})')
    expect(view).toContain('urlFiltreParametreleri({')
    expect(view).toContain('router.replace({ query })')
    expect(util).toContain("if (durum !== 'AKTIF') query.durum")
  })

  it('sayfalama kontrolleri ve data-test hedefleri vardır', () => {
    expect(view).toContain('data-test="anomali-sayfa-onceki"')
    expect(view).toContain('data-test="anomali-sayfa-sonraki"')
    expect(view).toContain('data-test="anomali-sayfa-bilgi"')
    expect(view).toContain('data-test="anomali-sayfa-boyut"')
    expect(view).toContain('sayfaDegistir')
    expect(view).toContain('toplamSayfa')
    expect(view).toContain('toplamKayit')
  })

  it('arama debounce edilir ve filtre değişiminde seçim temizlenir', () => {
    expect(view).toContain('setTimeout(filtreDegisti, 280)')
    expect(view).toContain('clearTimeout(aramaZamanlayici)')
    expect(view).toContain('secimiTemizle()')
    expect(view).toContain('aktifSayfa.value = 0')
  })

  it('toplu seçim yalnız mevcut sayfayı kapsar', () => {
    expect(view).toContain('for (const a of anomaliler.value)')
    expect(view).toContain("t('anomaliler.tumunuSecIpucu')")
    expect(tr.anomaliler.tumunuSec).not.toBe('Tümünü seç')
    expect(en.anomaliler.tumunuSec).not.toBe('Select all')
    expect(tr.anomaliler.buSayfa).toBeTruthy()
  })

  it('Excel aktif filtreleri ve sorumluyu gönderir', () => {
    expect(view).toContain('const excelParams = () =>')
    expect(view).toContain('delete params.page')
    expect(view).toContain('delete params.size')
    expect(util).toContain('params.sorumluId = -1')
  })

  it('vaka başlığı bu sayfadaki vaka ve kayıt sayısını gösterir', () => {
    expect(view).toContain("t('anomaliler.vakaSayisiSayfa'")
    expect(tr.anomaliler.vakaSayisiSayfa).toContain('Bu sayfada')
    expect(en.anomaliler.vakaSayisiSayfa).toContain('on this page')
  })
})
