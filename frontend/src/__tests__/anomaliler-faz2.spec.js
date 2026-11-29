import { describe, it, expect } from 'vitest'
import { readFileSync } from 'node:fs'
import { join } from 'node:path'

/**
 * Anomaliler — Faz 2: filtre çubuğu, hata/boş durumları ve Excel.
 */

const SRC = join(process.cwd(), 'src')
const oku = (p) => readFileSync(join(SRC, p), 'utf8')
const view = oku('views/Anomaliler.vue')
const util = oku('utils/anomaliGelenKutusu.js')
const dosyaApi = oku('api/modules/dosya.js')

describe('Anomaliler — Faz 2', () => {
  it('durum, seviye, tür, sorumlu ve arama filtreleri vardır', () => {
    expect(view).toContain('filtreDurum')
    expect(view).toContain('filtreSeviye')
    expect(view).toContain('filtreTur')
    expect(view).toContain('filtreSorumlu')
    expect(view).toContain('filtreQ')
    expect(view).toContain('data-test="anomali-arama"')
    expect(view).toContain('data-test="anomali-filtre-durum"')
    expect(view).toContain('data-test="anomali-filtre-seviye"')
    expect(view).toContain('data-test="anomali-filtre-tur"')
    expect(view).toContain('data-test="anomali-filtre-sorumlu"')
    expect(util).toContain("durum === 'ACIK'")
    expect(util).toContain("durum === 'INCELENDI'")
    expect(util).toContain("durum === 'YOK_SAYILDI'")
    expect(util).toContain("sorumlu === 'ATANMAMIS'")
    expect(util).toContain("durum === 'ERTELENEN'")
    expect(view).toContain('data-test="anomali-ertele-dialog"')
    expect(view).toContain('data-test="anomali-toplu-ertele"')
    expect(view).toContain('data-test="anomali-ertelemeyi-kaldir"')
  })

  it('hata paneli rol=alert ve tekrar dene içerir; başarı boşuna düşmez', () => {
    expect(view).toContain('data-test="anomali-hata"')
    expect(view).toContain('v-if="ilkHata"')
    expect(view).toContain('const ilkHata = computed')
    expect(view).toMatch(/role="alert"/)
    expect(view).toContain("t('common.tekrarDene')")
    expect(view).toMatch(/v-else-if="anomaliler\.length === 0"/)
    expect(view).toContain('data-test="anomali-bos"')
  })

  it('403 için ayrı yetki mesajı vardır', () => {
    expect(view).toContain("hataTipi.value = err?.response?.status === 403 ? 'yetki' : 'genel'")
    expect(view).toContain("t('anomaliler.yetkiBaslik')")
    expect(view).toContain("t('anomaliler.yetkiAciklama')")
  })

  it('yüklenirken iskelet satırlar gösterilir', () => {
    expect(view).toContain('data-test="anomali-yukleniyor"')
    expect(view).toContain('<SkeletonLoader')
    expect(view).toMatch(/v-if="yukleniyor && anomaliler\.length === 0"/)
  })

  it('seçim ve toplu aksiyon çubuğu vardır', () => {
    expect(view).toContain('data-test="anomali-sec"')
    expect(view).toContain('data-test="anomali-tumunu-sec"')
    expect(view).toContain('data-test="anomali-toplu-bar"')
    expect(view).toContain('data-test="anomali-toplu-incelendi"')
    expect(view).toContain('data-test="anomali-toplu-yoksay"')
    expect(view).toContain('data-test="anomali-toplu-ata"')
    expect(view).toContain('data-test="anomali-toplu-geri-al"')
    expect(view).toContain('aria-live="polite"')
    expect(view).toContain('role="region"')
    expect(util).toContain('export function secimIdleri')
    expect(util).toContain('export function tumuSeciliMi')
    expect(util).toContain('export function kismiSeciliMi')
  })

  it('vaka görünümü segmenti ve vaka satırları vardır', () => {
    expect(view).toContain('data-test="anomali-gorunum-tekil"')
    expect(view).toContain('data-test="anomali-gorunum-vaka"')
    expect(view).toContain('data-test="anomali-vaka-satir"')
    expect(view).toContain('data-test="anomali-vaka-uyeler"')
    expect(view).toContain('vakaAc')
    expect(util).toContain('export function snoozeAktifMi')
    expect(util).toContain('export function vakaGrupla')
  })

  it('Excel export aktif filtreleri API parametrelerine çevirir', () => {
    expect(dosyaApi).toContain('/exports/anomaliler')
    expect(view).toContain('excelAPI.anomaliler(excelParams())')
    expect(view).toContain('const excelParams = () =>')
    expect(view).toContain('apiSayfaParametreleri({')
    expect(view).toContain('delete params.page')
    expect(view).toContain('delete params.size')
    expect(util).toContain('params.seviye')
    expect(util).toContain('params.tur')
    expect(util).toContain('params.q')
    expect(util).toContain('params.sorumluId')
  })
})
