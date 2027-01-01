import { describe, it, expect, vi, beforeEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import i18n from '../../i18n.js'

const api = vi.hoisted(() => ({
  demirbasAPI: {
    getAll: vi.fn(),
    ozet: vi.fn(),
    getir: vi.fn(),
    plan: vi.fn(),
    olustur: vi.fn(),
    guncelle: vi.fn(),
    sil: vi.fn(),
    cikis: vi.fn(),
    donemIsle: vi.fn(),
    excel: vi.fn()
  }
}))
vi.mock('../../api/index.js', () => api)
const toast = vi.hoisted(() => ({ basarili: vi.fn(), hata: vi.fn(), uyari: vi.fn(), bilgi: vi.fn() }))
vi.mock('../../composables/useToastBildirim.js', () => ({ useToastBildirim: () => toast }))

import Demirbaslar from '../Demirbaslar.vue'
import AppDatePicker from '../../components/form/AppDatePicker.vue'

const stubs = {
  PageHeader: { props: ['title'], template: '<header><h1>{{ title }}</h1><slot name="actions" /></header>' },
  AppDialog: {
    props: ['visible', 'header'],
    template: '<div v-if="visible" class="dialog"><h2>{{ header }}</h2><slot /><slot name="footer" /></div>'
  },
  ListeDurumu: true,
  EmptyState: true,
  DataTable: { props: ['value'], template: '<div class="dt">{{ (value || []).length }} kayit<slot name="empty" /></div>' },
  Column: true,
  Dropdown: { props: ['modelValue'], template: '<select />' },
  InputText: { props: ['modelValue'], template: '<input />' },
  Tag: { props: ['value'], template: '<span class="tag">{{ value }}</span>' },
  Button: { props: ['label'], template: '<button>{{ label }}</button>' }
}

const ORNEK = {
  id: 1, demirbasKodu: 'DM-001', ad: 'CNC Tezgah', kategori: 'Makine',
  alisTarihi: '2026-01-10', maliyetBedeli: 120000, faydaliOmurYil: 5,
  amortismanYontemi: 'NORMAL', kistUygula: false, kalintiDeger: 0,
  birikmisAmortisman: 2000, netDefterDegeri: 118000, durum: 'AKTIF'
}

const OZET = {
  toplamVarlik: 1, aktifVarlik: 1, toplamMaliyet: 120000,
  birikmisAmortisman: 2000, netDefterDegeri: 118000, buYilAmortisman: 2000
}

describe('Demirbaslar', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    Object.values(api.demirbasAPI).forEach((f) => f.mockReset())
    api.demirbasAPI.getAll.mockResolvedValue({ data: { content: [ORNEK] } })
    api.demirbasAPI.ozet.mockResolvedValue({ data: OZET })
    api.demirbasAPI.getir.mockResolvedValue({ data: { ...ORNEK, amortismanlar: [{ id: 9, yil: 2026, ay: 1, tutar: 2000, birikmisAmortisman: 2000 }] } })
    api.demirbasAPI.plan.mockResolvedValue({ data: [{ yil: 2026, ay: 1, tutar: 2000, birikmisAmortisman: 2000, netDefterDegeri: 118000 }] })
    api.demirbasAPI.olustur.mockResolvedValue({ data: { ...ORNEK, id: 2 } })
    api.demirbasAPI.donemIsle.mockResolvedValue({ data: { yil: 2026, ay: 1, islenenAdet: 1, atlananAdet: 0, toplamTutar: 2000 } })
    api.demirbasAPI.cikis.mockResolvedValue({ data: { ...ORNEK, durum: 'SATILDI' } })
  })

  it('liste ve ozeti yukler', async () => {
    const w = mount(Demirbaslar, { global: { plugins: [i18n], stubs } })
    await flushPromises()
    expect(api.demirbasAPI.getAll).toHaveBeenCalled()
    expect(api.demirbasAPI.ozet).toHaveBeenCalled()
    expect(w.vm.liste).toHaveLength(1)
    expect(w.vm.ozet.toplamVarlik).toBe(1)
    expect(w.find('[data-test="dm-kpi-toplam"]').text()).toBe('1')
  })

  it('yeni demirbas formunu kaydeder', async () => {
    const w = mount(Demirbaslar, { global: { plugins: [i18n], stubs } })
    await flushPromises()
    w.vm.formAc()
    await flushPromises()
    await w.find('[data-test="dm-form-kod"]').setValue('DM-002')
    await w.find('[data-test="dm-form-ad"]').setValue('Kompresor')
    const alisTarihi = w.findAllComponents(AppDatePicker).find((c) => c.props('id') === 'dm-alis')
    expect(alisTarihi).toBeTruthy()
    alisTarihi.vm.$emit('update:modelValue', '2026-02-01')
    await w.vm.$nextTick()
    await w.find('[data-test="dm-form-maliyet"]').setValue('50000')
    await w.find('[data-test="dm-form-omur"]').setValue('5')
    await w.find('[data-test="dm-form-kaydet"]').trigger('click')
    await flushPromises()
    expect(api.demirbasAPI.olustur).toHaveBeenCalledWith(expect.objectContaining({
      demirbasKodu: 'DM-002',
      ad: 'Kompresor',
      alisTarihi: '2026-02-01',
      maliyetBedeli: 50000,
      faydaliOmurYil: 5
    }))
    expect(toast.basarili).toHaveBeenCalled()
    expect(api.demirbasAPI.getAll).toHaveBeenCalledTimes(2)
  })

  it('detay acilinca plan onizlemesini yukler', async () => {
    const w = mount(Demirbaslar, { global: { plugins: [i18n], stubs } })
    await flushPromises()
    await w.vm.detayAc(ORNEK)
    await flushPromises()
    expect(api.demirbasAPI.getir).toHaveBeenCalledWith(1)
    expect(api.demirbasAPI.plan).toHaveBeenCalledWith(1)
    expect(w.vm.plan).toHaveLength(1)
    expect(w.vm.detay.demirbasKodu).toBe('DM-001')
  })

  it('donem amortismani isler ve sonucu gosterir', async () => {
    const w = mount(Demirbaslar, { global: { plugins: [i18n], stubs } })
    await flushPromises()
    w.vm.donemAc()
    w.vm.donemForm.yil = 2026
    w.vm.donemForm.ay = 1
    await w.vm.donemIsle()
    await flushPromises()
    expect(api.demirbasAPI.donemIsle).toHaveBeenCalledWith(2026, 1)
    expect(w.vm.donemSonuc.islenenAdet).toBe(1)
    expect(w.find('[data-test="dm-donem-sonuc"]').exists()).toBe(true)
  })

  it('satis cikisini kaydeder', async () => {
    const w = mount(Demirbaslar, { global: { plugins: [i18n], stubs } })
    await flushPromises()
    w.vm.cikisAc(ORNEK)
    w.vm.cikisForm.bedel = 90000
    w.vm.cikisForm.iskarta = false
    await w.vm.cikisKaydet()
    await flushPromises()
    expect(api.demirbasAPI.cikis).toHaveBeenCalledWith(1, expect.objectContaining({
      iskarta: false,
      bedel: 90000
    }))
  })
})
