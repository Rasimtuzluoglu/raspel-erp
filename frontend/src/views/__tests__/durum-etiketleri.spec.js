import { describe, it, expect } from 'vitest'
import { readFileSync } from 'node:fs'
import { join } from 'node:path'
import i18n from '../../i18n.js'
import { durumLabel } from '../../utils/format.js'

const SRC = join(process.cwd(), 'src')
const oku = (...parca) => readFileSync(join(SRC, ...parca), 'utf8')

describe('Durum etiketleri yerelleştirmesi', () => {
  it('format.durumLabel yeni enum değerlerini tr/en çevirir', () => {
    i18n.global.locale.value = 'tr'
    expect(durumLabel('SIPARIS_VERILDI', i18n.global.t)).toBe('Sipariş Verildi')
    expect(durumLabel('TESLIM_ALINDI', i18n.global.t)).toBe('Teslim Alındı')
    expect(durumLabel('FATURA_KESILDI', i18n.global.t)).toBe('Fatura Kesildi')
    expect(durumLabel('REDDEDILDI', i18n.global.t)).toBe('Reddedildi')
    expect(durumLabel('TESLIM_EDILDI', i18n.global.t)).toBe('Teslim Edildi')
    expect(durumLabel('BEKLIYOR', i18n.global.t)).toBe('Bekliyor')
    expect(durumLabel('YUKSEK', i18n.global.t)).toBe('Yüksek')
    expect(durumLabel('RESMI', i18n.global.t)).toBe('Resmi')
    expect(durumLabel('BILINMEYEN', i18n.global.t)).toBe('BILINMEYEN')
    i18n.global.locale.value = 'en'
    expect(durumLabel('SIPARIS_VERILDI', i18n.global.t)).toBe('Order Placed')
    expect(durumLabel('TESLIM_ALINDI', i18n.global.t)).toBe('Received')
    expect(durumLabel('FATURA_KESILDI', i18n.global.t)).toBe('Invoiced')
    expect(durumLabel('REDDEDILDI', i18n.global.t)).toBe('Rejected')
    i18n.global.locale.value = 'tr'
  })

  it('listelenen ekranlar ham enum yerine durumLabel/yerel harita kullanır', () => {
    const satinalma = oku('views', 'Satinalma.vue')
    expect(satinalma.match(/:value="durumLabel\(data\.durum, t\)"/g)?.length).toBe(2)

    const siparisler = oku('views', 'Siparisler.vue')
    expect(siparisler).toContain(':value="durumLabel(data.durum, t)"')

    const projeler = oku('views', 'Projeler.vue')
    expect(projeler).toContain(':value="durumLabel(data.durum, t)"')
    expect(projeler).toContain(':value="durumLabel(g.durum, t)"')

    const muhasebe = oku('views', 'Muhasebe.vue')
    expect(muhasebe).toContain(':value="durumLabel(data.durum, t)"')
    expect(muhasebe).toContain(':value="durumLabel(fisDetay?.durum, t)"')

    const crmMerkezi = oku('views', 'CrmMerkezi.vue')
    expect(crmMerkezi).toContain(':value="durumLabel(data.durum, t)"')
    expect(crmMerkezi).toContain('etiketBul(aktiviteTurleri, data.tur)')
    expect(crmMerkezi).toContain('etiketBul(kampanyaTurleri, data.tur)')

    const depo = oku('components', 'depo', 'DepoTransferPaneli.vue')
    expect(depo).toContain(':value="durumLabel(data.durum, t)"')

    const sirketler = oku('views', 'Sirketler.vue')
    expect(sirketler).toContain(':value="durumLabel(data.tur, t)"')

    const crm = oku('views', 'Crm.vue')
    expect(crm).toContain(':value="durumLabel(data.seviye, t)"')
  })

  it('CRM fırsat aşama etiketleri doğru eşlenir (kaymış çeviriler düzeltildi)', () => {
    expect(i18n.global.t('crm.durumYeni')).toBe('Yeni')
    expect(i18n.global.t('crm.durumTemas')).toBe('Temas')
    expect(i18n.global.t('crm.durumTeklif')).toBe('Teklif')
    expect(i18n.global.t('crm.durumKazanildi')).toBe('Kazanıldı')
    expect(i18n.global.t('crm.durumKaybedildi')).toBe('Kaybedildi')
  })

  it('ham durum/severity etiketi kalan desen kalmadı', () => {
    for (const dosya of [
      ['views', 'Satinalma.vue'],
      ['views', 'Siparisler.vue'],
      ['views', 'Projeler.vue'],
      ['views', 'Muhasebe.vue'],
      ['views', 'CrmMerkezi.vue'],
      ['components', 'depo', 'DepoTransferPaneli.vue'],
      ['views', 'Sirketler.vue'],
      ['views', 'Crm.vue']
    ]) {
      const icerik = oku(...dosya)
      expect(icerik).not.toMatch(/:value="data\.durum"/)
      expect(icerik).not.toMatch(/:value="data\.seviye"/)
      expect(icerik).not.toMatch(/:value="data\.tur"/)
    }
  })
})
