import { describe, it, expect } from 'vitest'
import { readFileSync } from 'node:fs'
import { join } from 'node:path'

/**
 * Anomaliler — Faz 3: detay çekmecesi, durum aksiyonları ve IP kararı.
 */

const SRC = join(process.cwd(), 'src')
const oku = (p) => readFileSync(join(SRC, p), 'utf8')
const view = oku('views/Anomaliler.vue')
const cekmece = oku('components/anomali/AnomalieDetayCekmecesi.vue')
const ipDialog = oku('components/anomali/IpWhitelistDialog.vue')
const sistemApi = oku('api/modules/sistem.js')

describe('Anomaliler — Faz 3', () => {
  it('detay çekmecesi kaynak, sebep ve aksiyonları gösterir', () => {
    expect(view).toContain('AnomalieDetayCekmecesi')
    expect(cekmece).toContain('<Drawer')
    expect(cekmece).toContain('data-test="anomali-detay"')
    expect(cekmece).toContain('data-test="anomali-kaynak"')
    expect(cekmece).toContain('data-test="anomali-kaynak-yok"')
    expect(cekmece).toContain('data-test="anomali-incelendi"')
    expect(cekmece).toContain('data-test="anomali-yoksay"')
    expect(cekmece).toContain('data-test="anomali-geri-al"')
    expect(cekmece).toContain('durumSebebi')
  })

  it('yok say için sebep dialogu zorunludur', () => {
    expect(view).toContain('yokSayDialogAcik')
    expect(view).toContain('data-test="anomali-sebep"')
    expect(view).toContain('data-test="anomali-sebep-onay"')
    expect(view).toContain(':disabled="!yokSaySebep.trim()"')
    expect(view).toContain("t('anomaliler.sebepZorunlu')")
  })

  it('durum güncelleme API imzası sebebi taşır', () => {
    expect(sistemApi).toMatch(/durumGuncelle\(anahtar, durum, sebep = null\)/)
    expect(sistemApi).toContain('{ durum, sebep }')
    expect(view).toContain('anomaliAPI.durumGuncelle(item.id, durum, sebep)')
  })

  it('sorumlu API’leri ve çekmece seçimi vardır', () => {
    expect(sistemApi).toMatch(/sorumlular\(\)\s*\{[\s\S]*?\/anomaliler\/sorumlular/)
    expect(sistemApi).toMatch(/ata\(anahtar, sorumluId\)/)
    expect(sistemApi).toMatch(/topluAta\(anahtarlar, sorumluId\)/)
    expect(sistemApi).toMatch(/topluDurum\(anahtarlar, durum, sebep = null\)/)
    expect(view).toContain('sorumlulariYukle')
    expect(view).toContain('data-test="anomali-filtre-sorumlu"')
    expect(view).toContain('data-test="anomali-sorumlu"')
    expect(cekmece).toContain('data-test="anomali-sorumlu-sec"')
    expect(cekmece).toContain("emit('sorumlu-sec'")
  })

  it('ertele API’leri, çekmece aksiyonu ve toplu ertele vardır', () => {
    expect(sistemApi).toMatch(/ertele\(anahtar, gun\)/)
    expect(sistemApi).toMatch(/topluErtele\(anahtarlar, gun\)/)
    expect(view).toContain('data-test="anomali-ertele-dialog"')
    expect(view).toContain('anomali-ertele-${gun}')
    expect(view).toContain('data-test="anomali-ertelemeyi-kaldir"')
    expect(view).toContain('data-test="anomali-toplu-ertele"')
    expect(cekmece).toContain('data-test="anomali-ertele"')
    expect(cekmece).toContain("emit('ertele'")
    expect(cekmece).toContain('snoozeUntil')
  })

  it('kaynağa gitme fatura numarasıyla yapılır', () => {
    expect(view).toContain('const kaynakGit = (item)')
    expect(view).toContain("query: { no: item.ilgiliKayitNo }")
  })

  it('IP listesi ana sekmelerden çıkarılıp küçük admin bağlantısına taşındı', () => {
    expect(view).not.toContain('<TabView')
    expect(view).not.toContain('ipPolitika')
    expect(view).toContain('IpWhitelistDialog')
    expect(view).toContain('v-if="isAdmin"')
    expect(view).toContain('data-test="anomali-ip-listesi"')
    expect(ipDialog).toContain('anomaliAPI.getIpWhitelist()')
    expect(ipDialog).toContain('anomaliAPI.addIpWhitelist(payload)')
    expect(ipDialog).toContain('anomaliAPI.deleteIpWhitelist(kayit.id)')
    expect(ipDialog).not.toContain('giriş denemeleri')
  })
})
