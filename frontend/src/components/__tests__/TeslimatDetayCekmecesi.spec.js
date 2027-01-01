import { describe, it, expect } from 'vitest'
import { mount } from '@vue/test-utils'
import i18n from '../../i18n.js'
import TeslimatDetayCekmecesi from '../teslimat/TeslimatDetayCekmecesi.vue'
import AppSelect from '../form/AppSelect.vue'

const t = (anahtar) => i18n.global.t(anahtar)

const DrawerStub = {
  props: ['visible'],
  template: '<div v-if="visible" data-test="drawer"><slot name="header" /><slot /><slot name="footer" /></div>'
}
const TagStub = {
  props: ['value'],
  template: '<span class="tag">{{ value }}</span>'
}

const teslimat = (ek = {}) => ({
  id: 11,
  faturaId: 99,
  faturaNumarasi: 'FTR-2026-000099',
  musteriAdi: 'Acme Ltd.',
  musteriTelefon: '05001112233',
  teslimatAdresi: 'Test Mah. 1. Sok No:5',
  beklenenTeslimTarihi: '2026-11-28',
  driverId: 101,
  driverAd: 'Ali Şoför',
  durum: 'BEKLEMEDE',
  gecikti: false,
  siparisId: 7,
  notlar: 'Kapıcıya bırakılacak',
  ...ek
})

const gecmis = [
  { id: 1, teslimatId: 11, oncekiDurum: 'BEKLEMEDE', yeniDurum: 'YOLDA', olusturmaTarihi: '2026-11-28T09:00:00' }
]

const kur = (props = {}) => mount(TeslimatDetayCekmecesi, {
  global: {
    plugins: [i18n],
    stubs: { Drawer: DrawerStub, Tag: TagStub }
  },
  props: {
    visible: true,
    teslimat: teslimat(),
    gecmis,
    gecmisYukleniyor: false,
    ...props
  }
})

describe('TeslimatDetayCekmecesi', () => {
  it('musteri, fatura, sofor ve adresi gosterir', () => {
    const wrapper = kur()
    const metin = wrapper.text()

    expect(wrapper.find('[data-test="teslimat-detay"]').exists()).toBe(true)
    expect(metin).toContain('Acme Ltd.')
    expect(metin).toContain('FTR-2026-000099')
    expect(metin).toContain('Ali Şoför')
    expect(metin).toContain('Test Mah. 1. Sok No:5')
  })

  it('harita, telefon ve whatsapp baglantilarini uretir', () => {
    const wrapper = kur()

    expect(wrapper.get('[data-test="teslimat-board-harita"]').attributes('href'))
      .toContain('google.com/maps/search')
    expect(wrapper.get('[data-test="teslimat-board-telefon"]').attributes('href')).toBe('tel:05001112233')
    expect(wrapper.get('[data-test="teslimat-board-whatsapp"]').attributes('href'))
      .toContain('wa.me/905001112233')
  })

  it('durum gecmisini zaman cizelgesi olarak gosterir', () => {
    const wrapper = kur()

    expect(wrapper.find('[data-test="teslimat-gecmis"]').exists()).toBe(true)
    expect(wrapper.get('[data-test="teslimat-gecmis"]').text()).toContain('Yolda')
  })

  it('gecmis bosken bilgi metni gosterir', () => {
    const wrapper = kur({ gecmis: [] })

    expect(wrapper.get('[data-test="teslimat-gecmis-bos"]').text()).toBe(t('teslimatlar.gecmisYok'))
  })

  it('bekleyen teslimatta yolda/imzala/iptal/foto aksiyonlari vardir', async () => {
    const wrapper = kur()

    expect(wrapper.find('[data-test="teslimat-yolda"]').exists()).toBe(true)
    expect(wrapper.find('[data-test="teslimat-imzala"]').exists()).toBe(true)
    expect(wrapper.find('[data-test="teslimat-iptal"]').exists()).toBe(true)
    expect(wrapper.find('[data-test="teslimat-foto"]').exists()).toBe(true)

    await wrapper.get('[data-test="teslimat-yolda"]').trigger('click')
    await wrapper.get('[data-test="teslimat-imzala"]').trigger('click')
    await wrapper.get('[data-test="teslimat-iptal"]').trigger('click')
    await wrapper.get('[data-test="teslimat-foto"]').trigger('click')

    expect(wrapper.emitted('yolda')).toHaveLength(1)
    expect(wrapper.emitted('imzala')).toHaveLength(1)
    expect(wrapper.emitted('iptal')).toHaveLength(1)
    expect(wrapper.emitted('foto')).toHaveLength(1)
  })

  it('teslim edilen teslimatta kanit, fis ve paylas gosterir', async () => {
    const wrapper = kur({
      teslimat: teslimat({
        durum: 'TESLIM_EDILDI',
        teslimImzaUrl: '/api/uploads/imza.png',
        teslimatFoto: '/api/uploads/foto.jpg',
        teslimAlanAd: 'Müşteri A',
        teslimKonum: '41.0, 29.0'
      })
    })
    const metin = wrapper.text()

    expect(metin).toContain(t('teslimatlar.boardKanit'))
    expect(metin).toContain('Müşteri A')
    expect(wrapper.find('img[src="/api/uploads/imza.png"]').exists()).toBe(true)
    expect(wrapper.find('img[src="/api/uploads/foto.jpg"]').exists()).toBe(true)
    expect(wrapper.find('[data-test="teslimat-yolda"]').exists()).toBe(false)
    expect(wrapper.find('[data-test="teslimat-imzala"]').exists()).toBe(false)

    await wrapper.get('[data-test="teslimat-fis"]').trigger('click')
    await wrapper.get('[data-test="teslimat-paylas"]').trigger('click')

    expect(wrapper.emitted('fis')).toHaveLength(1)
    expect(wrapper.emitted('paylas')).toHaveLength(1)
  })

  it('durum secimi degistiginde durum-sec yayar', async () => {
    const wrapper = kur()

    const secim = wrapper.findComponent(AppSelect)
    expect(secim.props('modelValue')).toBe('BEKLEMEDE')
    secim.vm.$emit('change', 'YOLDA')
    await wrapper.vm.$nextTick()

    expect(wrapper.emitted('durum-sec')[0]).toEqual(['YOLDA'])
  })

  it('kapatma istegi update:visible olarak yayilir', async () => {
    const wrapper = kur()

    wrapper.findComponent(DrawerStub).vm.$emit('update:visible', false)

    expect(wrapper.emitted('update:visible')[0]).toEqual([false])
  })
})
