import { describe, it, expect, vi, beforeEach, afterEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import i18n from '../../i18n.js'
import { useAuthStore } from '../../stores/authStore.js'
import FisYazdirmaAyarlari from '../FisYazdirmaAyarlari.vue'

const { toastHata, getMock, saveMock } = vi.hoisted(() => ({
  toastHata: vi.fn(),
  getMock: vi.fn(),
  saveMock: vi.fn()
}))

vi.mock('../../composables/useToastBildirim.js', () => ({
  useToastBildirim: () => ({
    hata: toastHata,
    basarili: vi.fn(),
    uyari: vi.fn(),
    bilgi: vi.fn()
  })
}))

vi.mock('../../api/index.js', () => ({
  apiClient: { get: vi.fn(), post: vi.fn(), put: vi.fn() },
  kullaniciAPI: {},
  uploadAPI: {},
  aiConfigAPI: {},
  apiTokenAPI: {},
  sistemDurumAPI: {},
  sirketAPI: {
    getPosFisAyarlari: getMock,
    savePosFisAyarlari: saveMock
  }
}))

const stubs = {
  Card: { template: '<div class="kart"><slot name="title" /><slot name="content" /><slot name="footer" /></div>' },
  Button: {
    props: ['label', 'disabled', 'loading'],
    emits: ['click'],
    template: '<button type="button" :disabled="disabled" @click="$emit(\'click\')">{{ label }}</button>'
  },
  InputText: {
    props: ['modelValue', 'id'],
    emits: ['update:modelValue'],
    template: '<input :id="id" :value="modelValue" @input="$emit(\'update:modelValue\', $event.target.value)">'
  },
  AppSegment: true,
  SkeletonLoader: true
}

const kur = async (sirketId = 1) => {
  const pinia = createPinia()
  setActivePinia(pinia)
  const auth = useAuthStore()
  auth.sirketId = sirketId
  const wrapper = mount(FisYazdirmaAyarlari, {
    global: { stubs, plugins: [pinia, i18n] }
  })
  await flushPromises()
  return wrapper
}

describe('FisYazdirmaAyarlari', () => {
  beforeEach(() => {
    vi.useFakeTimers()
    toastHata.mockClear()
    getMock.mockReset()
    saveMock.mockReset()
    localStorage.clear()
  })

  afterEach(() => {
    vi.useRealTimers()
    vi.restoreAllMocks()
  })

  it('sunucu degerlerini yukler ve yukleme sirasinda otomatik kaydetmez', async () => {
    getMock.mockResolvedValue({
      data: {
        ayarlar: JSON.stringify({ fisAltNotu: 'Sunucu notu', fisFiyatli: false, fisGenislik: '58' })
      }
    })
    saveMock.mockResolvedValue({ data: {} })

    const wrapper = await kur()
    await wrapper.vm.$nextTick()

    expect(getMock).toHaveBeenCalledTimes(1)
    expect(wrapper.vm.fisAltNotu).toBe('Sunucu notu')
    expect(wrapper.vm.fisFiyatli).toBe(false)
    expect(wrapper.vm.fisGenislik).toBe('58')
    expect(wrapper.find('#fis-alt-notu').element.value).toBe('Sunucu notu')

    vi.advanceTimersByTime(1000)
    await flushPromises()
    expect(saveMock).not.toHaveBeenCalled()
  })

  it('kaydetme hatasini sessizce yutmaz; hata mesaji, toast ve Tekrar Dene sunar', async () => {
    getMock.mockResolvedValue({ data: { ayarlar: '' } })
    saveMock
      .mockRejectedValueOnce(new Error('sunucu hatasi'))
      .mockResolvedValueOnce({ data: {} })

    const wrapper = await kur()
    await wrapper.vm.$nextTick()

    wrapper.vm.fisAltNotu = 'Yeni fis notu'
    await wrapper.vm.$nextTick()
    vi.advanceTimersByTime(400)
    await flushPromises()
    await wrapper.vm.$nextTick()

    expect(saveMock).toHaveBeenCalledTimes(1)
    expect(toastHata).toHaveBeenCalledTimes(1)
    const hata = wrapper.find('[data-test="fis-kayit-hata"]')
    expect(hata.exists()).toBe(true)
    expect(hata.text()).toContain(i18n.global.t('common.retry'))

    await hata.find('button').trigger('click')
    await flushPromises()
    await wrapper.vm.$nextTick()

    expect(saveMock).toHaveBeenCalledTimes(2)
    expect(wrapper.find('[data-test="fis-kayit-hata"]').exists()).toBe(false)
    expect(wrapper.find('[data-test="fis-durum"]').text()).toContain(
      i18n.global.t('hesapAyarlari.fisOtomatikKaydedildi')
    )
  })

  it('yukleme hatasinda hata ve Tekrar Dene gosterir, yerel onbellekteki alanlari korur', async () => {
    getMock
      .mockRejectedValueOnce(new Error('yuklenemedi'))
      .mockResolvedValueOnce({ data: { ayarlar: '' } })

    const wrapper = await kur()
    await wrapper.vm.$nextTick()

    const hata = wrapper.find('[data-test="fis-yukleme-hata"]')
    expect(hata.exists()).toBe(true)
    expect(wrapper.find('#fis-alt-notu').exists()).toBe(true)

    await hata.find('button').trigger('click')
    await flushPromises()
    await wrapper.vm.$nextTick()
    expect(getMock).toHaveBeenCalledTimes(2)
    expect(wrapper.find('[data-test="fis-yukleme-hata"]').exists()).toBe(false)
  })
})
