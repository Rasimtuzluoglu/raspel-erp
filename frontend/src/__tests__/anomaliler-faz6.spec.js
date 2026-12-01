import { describe, it, expect } from 'vitest'
import { readFileSync } from 'node:fs'
import { join } from 'node:path'

/**
 * Anomaliler — Faz 2C-2A: tenant bazlı yüksek tutar eşiği + dry-run.
 */

const SRC = join(process.cwd(), 'src')
const oku = (p) => readFileSync(join(SRC, p), 'utf8')
const view = oku('views/Anomaliler.vue')
const dialog = oku('components/anomali/AnomalieKuralAyarlariDialog.vue')
const sistemApi = oku('api/modules/sistem.js')
const tr = JSON.parse(oku('locales/tr.json'))
const en = JSON.parse(oku('locales/en.json'))

describe('Anomaliler — Faz 2C-2A', () => {
  it('kural ayarı API metotları doğru uç noktaları kullanır', () => {
    expect(sistemApi).toMatch(/kuralAyarlari\(\)/)
    expect(sistemApi).toContain("apiClient.get('/anomaliler/kural-ayarlari')")
    expect(sistemApi).toMatch(/kuralAyarlariKaydet\(yuksekTutarEsik\)/)
    expect(sistemApi).toContain("apiClient.put('/anomaliler/kural-ayarlari', { yuksekTutarEsik })")
    expect(sistemApi).toMatch(/kuralAyarlariDryRun\(yuksekTutarEsik\)/)
    expect(sistemApi).toContain("apiClient.post('/anomaliler/kural-ayarlari/dry-run', { yuksekTutarEsik })")
  })

  it('kural ayarları butonu yalnız admin üst aksiyonlarında ve dialog bağlı', () => {
    expect(view).toContain('data-test="anomali-kural-ayarlari"')
    expect(view).toContain('v-if="isAdmin"')
    expect(view).toContain('AnomalieKuralAyarlariDialog')
    expect(view).toContain('kuralDialogAcik')
    expect(view).toContain('@kaydedildi="kuralAyarlariKaydedildi"')
    expect(view).toContain('verileriYenile()')
  })

  it('dialog mevcut/varsayılan eşiği, input ve aksiyonları içerir', () => {
    expect(dialog).toContain('data-test="anomali-kural-dialog"')
    expect(dialog).toContain('data-test="anomali-kural-mevcut"')
    expect(dialog).toContain('data-test="anomali-kural-varsayilan"')
    expect(dialog).toContain('data-test="anomali-esik-input"')
    expect(dialog).toContain('data-test="anomali-kural-onizle"')
    expect(dialog).toContain('data-test="anomali-kural-kaydet"')
    expect(dialog).toContain('data-test="anomali-kural-ornek"')
    expect(dialog).toContain('formatPara')
    expect(dialog).toContain('anomaliAPI.kuralAyarlariDryRun')
    expect(dialog).toContain('anomaliAPI.kuralAyarlariKaydet')
  })

  it('validasyon ve erişilebilirlik hedefleri vardır', () => {
    expect(dialog).toContain('kuralEsikGecersiz')
    expect(dialog).toContain(':disabled="!gecerliEsik')
    expect(dialog).toContain('aria-describedby')
    expect(dialog).toContain('role="alert"')
    expect(dialog).toContain('aria-live="polite"')
    expect(dialog).toContain('--kural-dokunma: calc(44px')
    expect(dialog).toContain('min-height: var(--kural-dokunma)')
    expect(dialog).toContain('autocomplete="off"')
  })

  it('yeni i18n anahtarları tr/en için tamdır', () => {
    const anahtarlar = [
      'kuralAyarlari', 'kuralBaslik', 'kuralAciklama', 'kuralMevcutEsik',
      'kuralVarsayilanEsik', 'kuralEsik', 'kuralEsikIpucu', 'kuralEsikGecersiz',
      'kuralOnizle', 'kuralKaydet', 'kuralOnizlemeBaslik', 'kuralOnizlemeSonuc',
      'kuralOnizlemeBos', 'kuralOnizlemeHata', 'kuralYuklenemedi',
      'kuralKaydedildi', 'kuralKaydetHata', 'kuralOrnekKayit', 'kuralOrnekTutar'
    ]
    for (const anahtar of anahtarlar) {
      expect(tr.anomaliler[anahtar]).toBeTruthy()
      expect(en.anomaliler[anahtar]).toBeTruthy()
    }
  })
})
