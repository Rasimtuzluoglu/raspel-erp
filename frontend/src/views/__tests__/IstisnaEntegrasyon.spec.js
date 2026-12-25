import { describe, it, expect } from 'vitest'
import { readFileSync } from 'node:fs'
import { join } from 'node:path'

const SRC = join(process.cwd(), 'src')
const oku = (...yol) => readFileSync(join(SRC, ...yol), 'utf8')

describe('Siparis ve Satinalma form tarih alanlari', () => {
  it('Siparisler formu Hazirlanma Son Tarihi alanini ve payload alanini icerir', () => {
    const siparisler = oku('views', 'Siparisler.vue')
    expect(siparisler).toContain('hazirlanmaSonTarihi')
    expect(siparisler).toContain('siparis-hazirlanma-son-tarihi')
    expect(siparisler).toContain("t('siparisler.hazirlanmaSonTarihi')")
    expect(siparisler).toMatch(/DatePicker[\s\S]{0,260}v-model="form\.hazirlanmaSonTarihi"/)
    expect(siparisler).toMatch(
      /siparisAPI\.create\(\{[\s\S]{0,200}hazirlanmaSonTarihi:\s*form\.value\.hazirlanmaSonTarihi/
    )
    expect(siparisler).toContain('getLocalDateString(form.value.hazirlanmaSonTarihi)')
  })

  it('Satinalma formu Beklenen Teslim Tarihi alanini ve payload alanini icerir', () => {
    const satinalma = oku('views', 'Satinalma.vue')
    expect(satinalma).toContain('beklenenTeslimTarihi')
    expect(satinalma).toContain('satinalma-beklenen-teslim-tarihi')
    expect(satinalma).toContain("t('satinalma.beklenenTeslimTarihi')")
    expect(satinalma).toMatch(/DatePicker[\s\S]{0,260}v-model="siparisForm\.beklenenTeslimTarihi"/)
    expect(satinalma).toMatch(
      /satinalmaSiparisAPI\.create\(\{[\s\S]{0,260}beklenenTeslimTarihi:\s*siparisForm\.value\.beklenenTeslimTarihi/
    )
    expect(satinalma).toContain('getLocalDateString(siparisForm.value.beklenenTeslimTarihi)')
  })

  it('i18n anahtarlari tr/en kok ve paketlerde bulunur', () => {
    const tr = JSON.parse(oku('locales', 'tr.json'))
    const en = JSON.parse(oku('locales', 'en.json'))
    expect(tr.siparisler.hazirlanmaSonTarihi).toBe('Hazırlanma Son Tarihi')
    expect(en.siparisler.hazirlanmaSonTarihi).toBe('Preparation Due Date')
    expect(tr.satinalma.beklenenTeslimTarihi).toBe('Beklenen Teslim Tarihi')
    expect(en.satinalma.beklenenTeslimTarihi).toBe('Expected Delivery Date')
  })

  it('Anomaliler ekrani Istisna Merkezi baglantisini icerir', () => {
    const anomaliler = oku('views', 'Anomaliler.vue')
    expect(anomaliler).toContain('anomali-istisna-merkezi')
    expect(anomaliler).toContain("router.push('/istisnalar')")
    expect(anomaliler).toContain("t('anomaliler.istisnaMerkezi')")
    const anomalilerPaket = JSON.parse(oku('locales', 'tr', 'anomaliler.json'))
    expect(anomalilerPaket.anomaliler.istisnaMerkezi).toBeTruthy()
  })
})
