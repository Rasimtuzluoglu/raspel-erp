import { describe, it, expect, vi, beforeEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import i18n from '../../i18n.js'

const api = vi.hoisted(() => ({
  subeTransferAPI: {
    listele: vi.fn(),
    transit: vi.fn(),
    detay: vi.fn(),
    sevkEt: vi.fn(),
    kabulEt: vi.fn(),
    olustur: vi.fn(),
    onayla: vi.fn(),
    reddet: vi.fn(),
    iptal: vi.fn()
  },
  depoAPI: { getAll: vi.fn(), getStoklar: vi.fn() }
}))
vi.mock('../../api/index.js', () => api)
const toast = vi.hoisted(() => ({ basarili: vi.fn(), hata: vi.fn(), uyari: vi.fn() }))
vi.mock('../../composables/useToastBildirim.js', () => ({ useToastBildirim: () => toast }))

import SubeTransferleri from '../SubeTransferleri.vue'

const stubs = {
  PageHeader: { props: ['title'], template: '<header><h1>{{ title }}</h1><slot name="actions" /></header>' },
  AppDialog: { props: ['visible', 'header'], template: '<div v-if="visible" class="dialog"><h2>{{ header }}</h2><slot /><slot name="footer" /></div>' },
  ListeDurumu: true,
  EmptyState: true,
  DataTable: { template: '<div class="dt"><slot name="empty" /></div>' },
  Column: true,
  Dropdown: { props: ['modelValue'], template: '<select />' },
  InputText: { props: ['modelValue'], template: '<input />' },
  InputNumber: { props: ['modelValue'], template: '<input />' },
  Tag: true,
  Button: { props: ['label', 'disabled'], template: '<button :disabled="disabled">{{ label }}</button>' }
}

const DETAY = {
  id: 1, transferNo: 'TRF-1-2026-000001', durum: 'ONAYLANDI',
  kaynakSubeAd: 'Merkez', hedefSubeAd: 'Depo', kaynakDepoAd: 'Ana Depo', hedefDepoAd: 'Sube Depo',
  kalemler: [{
    id: 11, stokId: 55, stokKodu: 'U1', barkod: '8690001', stokAd: 'Un', birim: 'Adet',
    istenenMiktar: 5, sevkMiktar: 0, teslimMiktar: 0, fireMiktar: 0, kalanSevk: 5, transitMiktar: 0
  }]
}

describe('SubeTransferleri', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    Object.values(api.subeTransferAPI).forEach((f) => f.mockReset())
    api.depoAPI.getAll.mockReset()
    api.depoAPI.getStoklar.mockReset()
    api.subeTransferAPI.listele.mockResolvedValue({ data: [{ id: 1, transferNo: 'TRF-1-2026-000001', durum: 'ONAYLANDI', kalemler: [] }] })
    api.subeTransferAPI.transit.mockResolvedValue({ data: [{ transferId: 1, transitMiktar: 5 }] })
    api.depoAPI.getAll.mockResolvedValue({ data: [] })
    api.subeTransferAPI.detay.mockResolvedValue({ data: DETAY })
    api.subeTransferAPI.sevkEt.mockResolvedValue({
      data: { ...DETAY, durum: 'SEVK_EDILDI', kalemler: [{ ...DETAY.kalemler[0], sevkMiktar: 5, kalanSevk: 0, transitMiktar: 5 }] }
    })
    api.subeTransferAPI.kabulEt.mockResolvedValue({ data: { ...DETAY, durum: 'TESLIM_ALINDI' } })
  })

  it('transfer ve transit listelerini yukler', async () => {
    const w = mount(SubeTransferleri, { global: { plugins: [i18n], stubs } })
    await flushPromises()
    expect(api.subeTransferAPI.listele).toHaveBeenCalled()
    expect(api.subeTransferAPI.transit).toHaveBeenCalled()
    expect(w.text()).toContain('1')
    expect(w.vm.yukle).toBeTypeOf('function')
  })

  it('detay acilinca sevk ve kabul akisini cagirir', async () => {
    const w = mount(SubeTransferleri, { global: { plugins: [i18n], stubs } })
    await flushPromises()
    await w.vm.detayAc(1)
    await flushPromises()
    expect(api.subeTransferAPI.detay).toHaveBeenCalledWith(1)

    await w.vm.sevkEt()
    await flushPromises()
    expect(api.subeTransferAPI.sevkEt).toHaveBeenCalledWith(1, expect.objectContaining({
      kalemler: expect.arrayContaining([expect.objectContaining({ id: 11, sevkMiktar: 5 })])
    }))

    await w.vm.kabulEt()
    await flushPromises()
    expect(api.subeTransferAPI.kabulEt).toHaveBeenCalledWith(1, expect.objectContaining({
      kalemler: expect.arrayContaining([expect.objectContaining({ id: 11, teslimMiktar: 5 })])
    }))
  })
})
