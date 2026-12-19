import { describe, it, expect, vi, beforeEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import i18n from '../../i18n.js'

const ekstre = vi.hoisted(() => vi.fn())
vi.mock('../../api/index.js', () => ({
  sadakatAPI: { ekstre }
}))

import SadakatEkstreDialog from '../SadakatEkstreDialog.vue'

const AppDialogStub = {
  props: ['visible', 'header'],
  template: '<div v-if="visible" class="dialog"><h2>{{ header }}</h2><slot /></div>'
}
const ButtonStub = {
  props: ['label', 'disabled'],
  emits: ['click'],
  template: '<button :disabled="disabled" @click="$emit(\'click\')">{{ label }}</button>'
}

describe('SadakatEkstreDialog', () => {
  beforeEach(() => {
    ekstre.mockReset()
  })

  it('secili cari icin ekstreyi yukler ve hareketleri gosterir', async () => {
    ekstre.mockResolvedValue({
      data: {
        cariHesapId: 5, cariHesapAd: 'Ayşe Market', guncelPuan: 21,
        toplamKazanim: 25, toplamKullanim: 4, hareketSayisi: 1,
        hareketler: {
          content: [{
            id: 1, tur: 'KULLANIM', puan: -4, bakiyeSonrasi: 21,
            aciklama: 'Satış faturası puan kullanımı', olusturmaTarihi: '2026-12-19T10:00:00'
          }],
          totalPages: 1
        }
      }
    })
    const w = mount(SadakatEkstreDialog, {
      props: { visible: true, cariHesapId: 5, cariHesapAd: 'Ayşe Market' },
      global: { plugins: [i18n], stubs: { AppDialog: AppDialogStub, Button: ButtonStub } }
    })
    await flushPromises()

    expect(ekstre).toHaveBeenCalledWith(5, expect.objectContaining({ page: 0, size: 20 }))
    expect(w.text()).toContain('Sadakat Puan Ekstresi')
    expect(w.text()).toContain('Ayşe Market')
    expect(w.text()).toContain('21,00')
    expect(w.text()).toContain('Satış faturası puan kullanımı')
    expect(w.find('.sadakat-tablo tbody tr').exists()).toBe(true)
  })

  it('bos ekstrede bilgilendirme gosterir', async () => {
    ekstre.mockResolvedValue({
      data: {
        cariHesapId: 5, cariHesapAd: 'Ayşe Market', guncelPuan: 0,
        toplamKazanim: 0, toplamKullanim: 0, hareketSayisi: 0,
        hareketler: { content: [], totalPages: 0 }
      }
    })
    const w = mount(SadakatEkstreDialog, {
      props: { visible: true, cariHesapId: 5, cariHesapAd: 'Ayşe Market' },
      global: { plugins: [i18n], stubs: { AppDialog: AppDialogStub, Button: ButtonStub } }
    })
    await flushPromises()
    expect(w.text()).toContain('Henüz puan hareketi yok')
  })
})
