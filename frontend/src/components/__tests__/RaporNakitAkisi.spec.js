import { describe, it, expect, vi, beforeEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import ToastService from 'primevue/toastservice'
import i18n from '../../i18n.js'

const api = vi.hoisted(() => ({
  nakitAkisiProjeksiyonu: vi.fn(),
  nakitAkisiSenaryosu: vi.fn()
}))
vi.mock('../../api/index.js', () => ({ raporAPI: api }))

import RaporNakitAkisi from '../RaporNakitAkisi.vue'

const stubs = {
  Dropdown: { props: ['modelValue'], template: '<select />' },
  Button: { props: ['label'], template: '<button>{{ label }}</button>' },
  DataTable: { template: '<div class="dt"><slot /></div>' },
  Column: true,
  InputNumber: { props: ['modelValue', 'inputId'], template: '<input :id="inputId" />' },
  Message: { props: ['severity'], template: '<div class="msg"><slot /></div>' },
  EmptyState: true
}

describe('RaporNakitAkisi', () => {
  beforeEach(() => {
    api.nakitAkisiProjeksiyonu.mockReset()
    api.nakitAkisiSenaryosu.mockReset()
    api.nakitAkisiProjeksiyonu.mockResolvedValue({
      data: {
        baslangicBakiyesi: 1000, toplamBeklenenGiris: 500, toplamBeklenenCikis: 400,
        tahminiBitisBakiyesi: 1100, projeksiyonGunu: 30, gunlukAkis: []
      }
    })
  })

  it('projeksiyonu yukler ve senaryo hesaplayip AI yorumunu gosterir', async () => {
    api.nakitAkisiSenaryosu.mockResolvedValue({
      data: {
        bazBitisBakiyesi: 1100, senaryoBitisBakiyesi: 910, netEtki: -190,
        senaryoNegatifGunSayisi: 2,
        uyarilar: ['Senaryoda 2 günde nakit bakiyesi negatif.'],
        aiYorum: 'Tahsilat vadesi kısaltılmalı.', yorumKaynagi: 'KURAL',
        maliyetUyarisi: 'Aylık bütçe doldu.'
      }
    })
    const w = mount(RaporNakitAkisi, {
      global: { plugins: [i18n, ToastService], stubs }
    })
    await flushPromises()
    expect(api.nakitAkisiProjeksiyonu).toHaveBeenCalledWith(30)

    w.vm.senaryo.satisDegisimYuzde = -10
    w.vm.senaryo.tahsilatVadesiGun = 5
    await w.vm.senaryoHesapla()
    await flushPromises()

    expect(api.nakitAkisiSenaryosu).toHaveBeenCalledWith(expect.objectContaining({
      gunSayisi: 30, satisDegisimYuzde: -10, tahsilatVadesiGun: 5, aiYorum: true
    }))
    expect(w.text()).toContain('Tahsilat vadesi kısaltılmalı.')
    expect(w.text()).toContain('Senaryoda 2 günde nakit bakiyesi negatif.')
    expect(w.text()).toContain('Aylık bütçe doldu.')
  })

  it('senaryo hatasinda hata mesaji gosterir', async () => {
    api.nakitAkisiSenaryosu.mockRejectedValue({ response: { data: { message: 'Butce hatasi' } } })
    const w = mount(RaporNakitAkisi, {
      global: { plugins: [i18n, ToastService], stubs }
    })
    await flushPromises()
    await w.vm.senaryoHesapla()
    await flushPromises()
    expect(w.text()).toContain('Butce hatasi')
  })
})
