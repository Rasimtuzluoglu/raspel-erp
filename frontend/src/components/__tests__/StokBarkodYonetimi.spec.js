import { describe, it, expect, vi, beforeEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import { createPinia } from 'pinia'
import i18n from '../../i18n.js'
import { stokAPI } from '../../api/index.js'

vi.mock('../../api/index.js', () => ({
  stokAPI: {
    barkodlar: vi.fn(),
    barkodEkle: vi.fn(),
    barkodSil: vi.fn()
  }
}))

const bildir = { basarili: vi.fn(), hata: vi.fn(), uyari: vi.fn() }
vi.mock('../../composables/useToastBildirim.js', () => ({
  useToastBildirim: () => bildir
}))

const stubs = {
  AppDialog: {
    props: ['visible'],
    template: '<div class="dialog"><slot /><slot name="header" /><slot name="footer" /></div>'
  },
  Button: {
    props: ['label', 'icon', 'loading', 'disabled'],
    emits: ['click'],
    template: '<button class="btn" :disabled="disabled" @click="$emit(\'click\')">{{ label }}</button>'
  },
  InputText: {
    props: ['modelValue', 'disabled'],
    emits: ['update:modelValue', 'input'],
    template: '<input :value="modelValue" :disabled="disabled" @input="$emit(\'update:modelValue\', $event.target.value)" />'
  },
  Select: {
    props: ['modelValue', 'options', 'optionLabel', 'optionValue', 'disabled'],
    emits: ['update:modelValue'],
    template: '<div class="select-stub" />'
  }
}

const kur = async (stok = { id: 5, ad: 'Çay', barkod: '8690001' }) => {
  const StokBarkodYonetimi = (await import('../StokBarkodYonetimi.vue')).default
  const wrapper = mount(StokBarkodYonetimi, {
    props: { visible: true, stok },
    global: { stubs, plugins: [createPinia(), i18n] }
  })
  await flushPromises()
  return wrapper
}

describe('StokBarkodYonetimi.vue', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    stokAPI.barkodlar.mockResolvedValue({
      data: [
        { id: 11, barkod: '8690002', tip: 'TEDARIKCI', aciklama: 'Koli' },
        { id: 12, barkod: '8690003', tip: 'PERAKENDE', aciklama: null }
      ]
    })
    stokAPI.barkodEkle.mockResolvedValue({ data: { id: 13, barkod: '8690009', tip: 'PERAKENDE' } })
    stokAPI.barkodSil.mockResolvedValue({ data: null })
  })

  it('açılınca ek barkodları yükler ve listeler', async () => {
    const wrapper = await kur()
    expect(stokAPI.barkodlar).toHaveBeenCalledWith(5)
    const satirlar = wrapper.findAll('.barkod-satir')
    expect(satirlar).toHaveLength(2)
    expect(wrapper.text()).toContain('8690002')
    expect(wrapper.text()).toContain('8690003')
    expect(wrapper.text()).toContain('Koli')
  })

  it('ek barkod ekler, listeyi günceller ve degisti yayar', async () => {
    const wrapper = await kur()
    await wrapper.find('#ek-barkod-input').setValue(' 8690009 ')
    await wrapper.find('#ek-barkod-aciklama').setValue('Raf B')
    await wrapper.find('form').trigger('submit')
    await flushPromises()

    expect(stokAPI.barkodEkle).toHaveBeenCalledWith(5, {
      barkod: '8690009',
      tip: 'PERAKENDE',
      aciklama: 'Raf B'
    })
    expect(wrapper.findAll('.barkod-satir')).toHaveLength(3)
    expect(wrapper.emitted('degisti')).toBeTruthy()
    expect(bildir.basarili).toHaveBeenCalled()
    expect(wrapper.find('#ek-barkod-input').element.value).toBe('')
  })

  it('boş barkod gönderilmez ve hata metni gösterilir', async () => {
    const wrapper = await kur()
    await wrapper.find('form').trigger('submit')
    await flushPromises()
    expect(stokAPI.barkodEkle).not.toHaveBeenCalled()
    expect(wrapper.find('[role="alert"]').exists()).toBe(true)
  })

  it('sunucu hatasında ekleme hatası kullanıcıya gösterilir', async () => {
    stokAPI.barkodEkle.mockRejectedValue({ response: { data: { message: 'Barkod zaten kayıtlı' } } })
    const wrapper = await kur()
    await wrapper.find('#ek-barkod-input').setValue('8690002')
    await wrapper.find('form').trigger('submit')
    await flushPromises()
    expect(wrapper.text()).toContain('Barkod zaten kayıtlı')
    expect(wrapper.emitted('degisti')).toBeFalsy()
  })

  it('silme iki adımlı onay ister ve ardından siler', async () => {
    const wrapper = await kur()
    await wrapper.find('.barkod-sil-btn').trigger('click')
    expect(stokAPI.barkodSil).not.toHaveBeenCalled()
    const onay = wrapper.findAll('button').find((b) => b.text() === i18n.global.t('common.delete'))
    expect(onay).toBeTruthy()
    await onay.trigger('click')
    await flushPromises()
    expect(stokAPI.barkodSil).toHaveBeenCalledWith(11)
    expect(wrapper.findAll('.barkod-satir')).toHaveLength(1)
    expect(wrapper.emitted('degisti')).toBeTruthy()
  })

  it('yükleme hatasında bilgi verir, ekleme formu çalışmaya devam eder', async () => {
    stokAPI.barkodlar.mockRejectedValue(new Error('ağ'))
    const wrapper = await kur()
    expect(wrapper.find('[role="alert"]').text()).toContain(i18n.global.t('stoklar.ekBarkodlarYuklenemedi'))
    expect(wrapper.find('form').exists()).toBe(true)
  })
})
