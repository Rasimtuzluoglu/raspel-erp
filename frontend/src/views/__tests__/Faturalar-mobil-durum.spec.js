import { describe, it, expect, vi, beforeEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import ToastService from 'primevue/toastservice'
import ConfirmationService from 'primevue/confirmationservice'
import i18n from '../../i18n.js'
import Faturalar from '../Faturalar.vue'

const { routerPush, faturaGetAll } = vi.hoisted(() => ({
  routerPush: vi.fn(),
  faturaGetAll: vi.fn()
}))

vi.mock('vue-router', () => ({
  useRouter: () => ({ push: routerPush, replace: vi.fn() }),
  useRoute: () => ({ query: {} })
}))

vi.mock('../../composables/useKisayollar.js', () => ({
  useKisayollar: vi.fn()
}))

vi.mock('../../api/index.js', () => ({
  faturaAPI: {
    getAll: faturaGetAll,
    ozet: vi.fn().mockResolvedValue({ data: {} }),
    delete: vi.fn(),
    updateDurum: vi.fn(),
    yazdirmaKaydet: vi.fn(),
    gonderEmail: vi.fn()
  },
  pdfAPI: {
    fatura: vi.fn(),
    faturaGorsel: vi.fn(),
    faturaOnizleme: vi.fn()
  },
  excelAPI: { faturalar: vi.fn() }
}))

const stubs = {
  KpiKart: true,
  IconField: { template: '<span><slot /></span>' },
  InputIcon: true,
  InputText: true,
  Dropdown: true,
  AppCip: true,
  Popover: { template: '<div><slot /></div>' },
  ToggleSwitch: true,
  TabloAyarlari: true,
  IlkZiyaretIpuclari: true,
  TarihHizliSecim: true,
  Message: true,
  SkeletonLoader: true,
  Tag: true,
  SatirEylemleri: true,
  EmptyState: true,
  FaturaTasarimModal: true,
  FaturaGecmisDialog: true,
  SoforAtaDialog: true,
  AppDataTable: { template: '<div class="stub-tablo"><slot name="empty" /></div>' },
  Column: true,
  Button: {
    props: ['label'],
    emits: ['click'],
    template: '<button type="button" @click="$emit(\'click\')">{{ label }}</button>'
  }
}

const kur = async () => {
  const wrapper = mount(Faturalar, {
    global: {
      plugins: [createPinia(), ToastService, ConfirmationService, i18n],
      stubs,
      directives: { permission: () => {} }
    }
  })
  await flushPromises()
  await wrapper.vm.$nextTick()
  return wrapper
}

describe('Faturalar — mobil bos/hata durumu', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    i18n.global.locale.value = 'tr'
    vi.clearAllMocks()
  })

  it('kayit yokken mobil listede aciklayici bos durum ve yeni fatura CTA gosterir', async () => {
    faturaGetAll.mockResolvedValue({ data: { content: [], totalElements: 0 } })
    const wrapper = await kur()

    const durum = wrapper.find('[data-test="fatura-mobil-durum"]')
    expect(durum.exists()).toBe(true)
    expect(durum.text()).toContain(i18n.global.t('faturalar.empty'))
    expect(durum.text()).toContain(i18n.global.t('faturalar.emptyAction'))

    const buton = durum.find('button')
    await buton.trigger('click')
    expect(routerPush).toHaveBeenCalledWith({ name: 'FaturaYeni' })
    wrapper.unmount()
  })

  it('yukleme hatasinda mobil listede hata ve tekrar dene gosterir', async () => {
    faturaGetAll.mockRejectedValueOnce(new Error('sunucu hatasi'))
    const wrapper = await kur()

    const durum = wrapper.find('[data-test="fatura-mobil-durum"]')
    expect(durum.exists()).toBe(true)
    expect(durum.text()).toContain(i18n.global.t('common.yuklenemedi'))
    expect(durum.text()).toContain(i18n.global.t('common.tekrarDene'))

    faturaGetAll.mockResolvedValue({ data: { content: [], totalElements: 0 } })
    await durum.find('button').trigger('click')
    await flushPromises()
    expect(faturaGetAll).toHaveBeenCalledTimes(2)
    expect(wrapper.find('[data-test="fatura-mobil-durum"]').text()).toContain(
      i18n.global.t('faturalar.empty')
    )
    wrapper.unmount()
  })
})
