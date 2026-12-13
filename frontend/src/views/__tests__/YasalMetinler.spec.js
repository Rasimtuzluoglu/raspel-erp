import { describe, it, expect, vi } from 'vitest'
import { mount } from '@vue/test-utils'
import { nextTick } from 'vue'
import i18n from '../../i18n.js'
import YasalMetinler from '../YasalMetinler.vue'

vi.mock('vue-router', () => ({
  useRoute: () => ({ query: { sekme: 'gizlilik' } })
}))

const stubs = {
  PageHeader: { template: '<div class="ph"><slot name="actions" /><slot /></div>' },
  TabView: { template: '<div class="tv"><slot /></div>' },
  TabPanel: { template: '<div class="tp"><slot /></div>' },
  IconField: { template: '<div><slot /></div>' },
  InputIcon: true,
  InputText: true,
  Button: {
    name: 'Button',
    props: ['label'],
    emits: ['click'],
    template: '<button class="yazdir-btn" @click="$emit(\'click\')">{{ label }}</button>'
  }
}

describe('YasalMetinler.vue — birleşik yasal sayfa', () => {
  const kur = () => mount(YasalMetinler, { global: { stubs, plugins: [i18n] } })

  it('hem Kullanım Şartları hem Gizlilik Politikası içeriğini barındırır', () => {
    const wrapper = kur()
    expect(wrapper.find('.yasal-page').exists()).toBe(true)
    expect(wrapper.text()).toContain('Kullanım Şartları')
    expect(wrapper.text()).toContain('Gizlilik Politikası')
  })

  it('her bölümde 7 madde (toplam 14) render edilir', () => {
    const wrapper = kur()
    expect(wrapper.findAll('.madde-card').length).toBe(14)
  })

  it('?sekme=gizlilik iken aktif sekme gizlilik olur', () => {
    const wrapper = kur()
    expect(wrapper.vm.aktifSekme).toBe(1)
  })

  it('Yazdır butonu window.print() cagirir', async () => {
    const print = vi.fn()
    const yedek = window.print
    window.print = print
    try {
      const wrapper = kur()
      await wrapper.find('.yazdir-btn').trigger('click')
      expect(print).toHaveBeenCalledTimes(1)
    } finally {
      window.print = yedek
    }
  })

  it('yazdirma basligi sayfada var (kagitta kullanilir, ekranda gizli)', async () => {
    const wrapper = kur()
    // `aktifSekme` rota sorgusundan `onMounted` icinde yazilir; DOM bir tick
    // sonra guncellenir.
    await nextTick()
    const baslik = wrapper.find('.yazdirma-basligi')
    expect(baslik.exists()).toBe(true)
    // Aktif sekme gizlilik oldugu icin baslik gizlilik metnini tasir.
    expect(baslik.text()).toContain('Gizlilik Politikası')
  })
})
