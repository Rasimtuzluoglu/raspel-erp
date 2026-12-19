import { describe, it, expect, vi, beforeEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import i18n from '../../i18n.js'

const api = vi.hoisted(() => ({
  oneriler: vi.fn(),
  taslakOlustur: vi.fn()
}))
vi.mock('../../api/index.js', () => ({ tedarikSiparisOneriAPI: api }))
const toast = vi.hoisted(() => ({ basarili: vi.fn(), hata: vi.fn(), uyari: vi.fn() }))
vi.mock('../../composables/useToastBildirim.js', () => ({ useToastBildirim: () => toast }))

import TedarikSiparisOneriPaneli from '../TedarikSiparisOneriPaneli.vue'

const stubs = {
  InputNumber: { props: ['modelValue'], template: '<input />' },
  Button: { props: ['label', 'disabled'], emits: ['click'], template: '<button :disabled="disabled" @click="$emit(\'click\')">{{ label }}</button>' }
}

const GRUPLAR = [
  {
    tedarikciId: 10, tedarikciAd: 'ABC Tedarik', tedarikciAtanmamis: false, urunSayisi: 1, tahminiTutar: 350,
    kalemler: [{ stokId: 1, stokKodu: 'A1', ad: 'Un', birim: 'Adet', mevcut: 5, minMiktar: 3, gunlukTuketim: 2, acikSiparis: 2, oneriMiktar: 35, birimMaliyet: 10, tahminiTutar: 350 }]
  },
  {
    tedarikciId: null, tedarikciAd: null, tedarikciAtanmamis: true, urunSayisi: 1, tahminiTutar: 30,
    kalemler: [{ stokId: 2, stokKodu: 'A2', ad: 'Tuz', birim: 'Adet', mevcut: 1, minMiktar: 2, gunlukTuketim: 0, acikSiparis: 0, oneriMiktar: 3, birimMaliyet: 10, tahminiTutar: 30 }]
  }
]

describe('TedarikSiparisOneriPaneli', () => {
  beforeEach(() => {
    api.oneriler.mockReset()
    api.taslakOlustur.mockReset()
    toast.basarili.mockReset()
    toast.hata.mockReset()
    api.oneriler.mockResolvedValue({
      data: { gunSayisi: 30, tedarikSuresiGun: 7, guvenlikGun: 14, toplamTahminiTutar: 380, gruplar: GRUPLAR }
    })
  })

  it('tedarikci gruplarini ve onerileri gosterir', async () => {
    const w = mount(TedarikSiparisOneriPaneli, { global: { plugins: [i18n], stubs } })
    await flushPromises()
    expect(api.oneriler).toHaveBeenCalledWith({ gun: 30, tedarikSuresiGun: 7, guvenlikGun: 14 })
    expect(w.text()).toContain('ABC Tedarik')
    expect(w.text()).toContain('Un')
    expect(w.text()).toContain('380,00 ₺')
    expect(w.findAll('.to-grup')).toHaveLength(2)
    const atanmamis = w.findAll('.to-grup')[1]
    expect(atanmamis.text()).toContain(i18n.global.t('tedarikOneri.tedarikciAtanmamis'))
    expect(atanmamis.find('button').attributes('disabled')).toBeDefined()
  })

  it('secili kalemlerle taslak siparis olusturur', async () => {
    api.taslakOlustur.mockResolvedValue({ data: { siparisNo: 'SAS-1-2026-000010' } })
    const w = mount(TedarikSiparisOneriPaneli, { global: { plugins: [i18n], stubs } })
    await flushPromises()
    await w.vm.taslakOlustur(GRUPLAR[0])
    await flushPromises()

    expect(api.taslakOlustur).toHaveBeenCalledWith(expect.objectContaining({
      tedarikciId: 10,
      kalemler: [expect.objectContaining({ stokId: 1, miktar: 35, birimFiyat: 10 })]
    }))
    expect(toast.basarili).toHaveBeenCalledWith(expect.stringContaining('SAS-1-2026-000010'))
  })
})
