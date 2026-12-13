import { describe, it, expect, vi, beforeEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import ToastService from 'primevue/toastservice'
import ConfirmationService from 'primevue/confirmationservice'
import i18n from '../../i18n.js'
import SiparisTakip from '../SiparisTakip.vue'

const apiMocks = vi.hoisted(() => ({
  zincir: vi.fn(),
  ozet: vi.fn(),
  soforler: vi.fn(),
  siparistenEmir: vi.fn()
}))

const routerMocks = vi.hoisted(() => ({ push: vi.fn() }))

vi.mock('vue-router', () => ({
  useRouter: () => ({ push: routerMocks.push })
}))

vi.mock('../../api/index.js', () => ({
  siparisTakipAPI: {
    zincir: apiMocks.zincir,
    ozet: apiMocks.ozet,
    soforler: apiMocks.soforler
  },
  uretimAPI: { siparistenEmir: apiMocks.siparistenEmir },
  excelAPI: { siparisTakip: vi.fn() }
}))

const satir = (ek = {}) => ({
  siparisId: 5,
  siparisNo: 'SIP-2026-000005',
  cariAd: 'Test Cari',
  siparisDurum: 'SIPARIS',
  uretimDurum: null,
  uretimSayisi: 0,
  sevkDurum: null,
  sevkSayisi: 0,
  teslimatDurum: null,
  teslimatSayisi: 0,
  teslimatGecikti: false,
  beklenenTeslimTarihi: null,
  driverAd: null,
  ...ek
})

const listeYaniti = (content = [satir()]) => ({
  data: { content, totalElements: content.length }
})

const bosOzet = {
  toplam: 1,
  bekleyen: 1,
  uretimde: 0,
  sevkte: 0,
  teslimEdildi: 0,
  geciken: 3,
  iptal: 0
}

const stubs = {
  PageHeader: { template: '<div class="ph"><slot name="actions" /></div>' },
  Button: {
    props: ['label', 'icon', 'loading'],
    emits: ['click'],
    template: '<button type="button" class="btn-stub" @click="$emit(\'click\')">{{ label }}</button>'
  },
  AppSegment: {
    props: ['modelValue', 'options', 'ariaEtiketi'],
    emits: ['update:modelValue', 'change'],
    template: `
      <div class="segment-stub" role="group" :aria-label="ariaEtiketi">
        <button
          v-for="o in options"
          :key="o.value"
          type="button"
          :data-deger="o.value"
          :aria-pressed="modelValue === o.value ? 'true' : 'false'"
          @click="$emit('update:modelValue', o.value)"
        >{{ o.label }}</button>
      </div>`
  },
  EmptyState: {
    props: ['message', 'subMessage', 'actionLabel'],
    emits: ['action'],
    template: `
      <div class="bos-stub">
        <p class="bos-mesaj">{{ message }}</p>
        <p class="bos-alt">{{ subMessage }}</p>
        <button
          v-if="actionLabel"
          type="button"
          class="bos-eylem"
          @click="$emit('action')"
        >{{ actionLabel }}</button>
      </div>`
  },
  SkeletonLoader: true,
  SiparisTakipDetayDrawer: true,
  IconField: { template: '<div><slot /></div>' },
  InputIcon: true,
  InputText: {
    props: ['modelValue'],
    emits: ['update:modelValue', 'input'],
    template: '<input class="arama-stub" :value="modelValue" @input="$emit(\'update:modelValue\', $event.target.value); $emit(\'input\')" />'
  },
  Dropdown: true,
  Paginator: true,
  Tag: true,
  Menu: true
}

describe('SiparisTakip.vue — sadeleştirilmiş takip ekranı', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    vi.clearAllMocks()
    apiMocks.zincir.mockResolvedValue(listeYaniti())
    apiMocks.ozet.mockResolvedValue({ data: bosOzet })
    apiMocks.soforler.mockResolvedValue({ data: [] })
  })

  const kur = () =>
    mount(SiparisTakip, {
      global: { stubs, plugins: [createPinia(), ToastService, ConfirmationService, i18n] }
    })

  it('aşama segmenti ilgili filtre parametresini gönderir', async () => {
    const wrapper = kur()
    await flushPromises()

    await wrapper.find('[data-deger="URETIM"]').trigger('click')
    await flushPromises()

    expect(apiMocks.zincir).toHaveBeenLastCalledWith({
      page: 0,
      size: 25,
      sort: 'tarih,desc',
      uretimde: true
    })
    expect(wrapper.find('[data-deger="URETIM"]').attributes('aria-pressed')).toBe('true')
  })

  it('Filtreler düğmesi paneli açar/kapatır ve aria-expanded doğru kalır', async () => {
    const wrapper = kur()
    await flushPromises()

    expect(wrapper.find('#takip-filtre-panel').exists()).toBe(false)
    expect(wrapper.find('[data-test="filtre-dugme"]').attributes('aria-expanded')).toBe('false')

    await wrapper.find('[data-test="filtre-dugme"]').trigger('click')
    expect(wrapper.find('#takip-filtre-panel').exists()).toBe(true)
    expect(wrapper.find('[data-test="filtre-dugme"]').attributes('aria-expanded')).toBe('true')

    await wrapper.find('[data-test="filtre-dugme"]').trigger('click')
    expect(wrapper.find('#takip-filtre-panel').exists()).toBe(false)
    expect(wrapper.find('[data-test="filtre-dugme"]').attributes('aria-expanded')).toBe('false')
  })

  it('kart, sıradaki adımı ve tek durum etiketini gösterir', async () => {
    const wrapper = kur()
    await flushPromises()

    expect(wrapper.find('[data-test="takip-kart"]').exists()).toBe(true)
    expect(wrapper.text()).toContain('Sıradaki adım: Üretim')
    // 4 adım tek tek Tag taşımaz; kartta tek durum etiketi (Tag) vardır.
    expect(wrapper.findAll('tag-stub').length).toBe(1)
  })

  it('filtreli boş sonuçta farklı mesaj ve Siparişlere git CTA gösterir', async () => {
    apiMocks.zincir.mockResolvedValue(listeYaniti([]))
    const wrapper = kur()
    await flushPromises()

    await wrapper.find('[data-test="stat-GECIKEN"]').trigger('click')
    await flushPromises()

    expect(wrapper.find('[data-test="takip-bos"]').exists()).toBe(true)
    expect(wrapper.find('.bos-mesaj').text()).toBe(
      i18n.global.t('siparisTakip.filtreBos')
    )
    const cta = wrapper.find('.bos-eylem')
    expect(cta.text()).toBe(i18n.global.t('siparisTakip.siparislerGit'))

    await cta.trigger('click')
    expect(routerMocks.push).toHaveBeenCalledWith({ name: 'Siparisler' })
  })

  it('aktif filtre çipi kaldırıldığında aşama sıfırlanır', async () => {
    const wrapper = kur()
    await flushPromises()

    await wrapper.find('[data-deger="GECIKEN"]').trigger('click')
    await flushPromises()

    const cip = wrapper.find('[data-test="aktif-filtre-asama"]')
    expect(cip.exists()).toBe(true)
    expect(cip.text()).toContain('Geciken')

    await cip.trigger('click')
    await flushPromises()

    expect(apiMocks.zincir).toHaveBeenLastCalledWith({
      page: 0,
      size: 25,
      sort: 'tarih,desc'
    })
    expect(wrapper.find('[data-deger="TUMU"]').attributes('aria-pressed')).toBe('true')
    expect(wrapper.find('[data-test="aktif-filtre-asama"]').exists()).toBe(false)
  })
})
