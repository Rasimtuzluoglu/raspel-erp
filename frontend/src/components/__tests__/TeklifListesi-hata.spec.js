import { describe, it, expect } from 'vitest'
import { mount } from '@vue/test-utils'
import i18n from '../../i18n.js'
import TeklifListesi from '../TeklifListesi.vue'

const stubs = {
  DataTable: { template: '<div class="p-datatable"><slot name="empty" /></div>' },
  Column: { template: '<div />' },
  Button: { props: ['label'], emits: ['click'], template: '<button type="button" @click="$emit(\'click\')">{{ label }}</button>' },
  InputText: true,
  IconField: { template: '<div><slot /></div>' },
  InputIcon: true,
  Tag: true
}

describe('TeklifListesi — hata ≠ boş liste', () => {
  it('hata propu verilince ListeDurumu ve Tekrar Dene gösterir, tablo yerine hata basar', async () => {
    const w = mount(TeklifListesi, {
      props: { teklifler: [], yukleniyor: false, hata: 'Sunucuya ulaşılamadı' },
      global: { plugins: [i18n], stubs }
    })
    const hataKarti = w.find('[data-test="teklif-liste-hata"]')
    expect(hataKarti.exists()).toBe(true)
    expect(hataKarti.text()).toContain('Sunucuya ulaşılamadı')
    expect(hataKarti.text()).toContain(i18n.global.t('common.tekrarDene'))
    expect(w.find('.p-datatable').exists()).toBe(false)

    const tekrarBtn = hataKarti.findAll('button').find((b) => b.text().includes(i18n.global.t('common.tekrarDene')))
    expect(tekrarBtn).toBeTruthy()
    await tekrarBtn.trigger('click')
    expect(w.emitted('tekrar-dene')).toHaveLength(1)
  })

  it('hata yokken tablo görünür ve hata karti yoktur', () => {
    const w = mount(TeklifListesi, {
      props: { teklifler: [], yukleniyor: false, hata: null },
      global: { plugins: [i18n], stubs }
    })
    expect(w.find('[data-test="teklif-liste-hata"]').exists()).toBe(false)
    expect(w.find('.p-datatable').exists()).toBe(true)
  })
})
