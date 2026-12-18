import { describe, it, expect, vi, beforeEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import { createPinia } from 'pinia'
import i18n from '../../i18n.js'
import { stokAPI } from '../../api/index.js'

vi.mock('../../api/index.js', () => ({
  stokAPI: {
    varyantlar: vi.fn(),
    varyantEkle: vi.fn()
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
    emits: ['update:modelValue'],
    template: '<input :value="modelValue" :disabled="disabled" @input="$emit(\'update:modelValue\', $event.target.value)" />'
  },
  InputNumber: {
    name: 'InputNumber',
    props: ['modelValue', 'inputId', 'disabled'],
    emits: ['update:modelValue'],
    template: '<input type="number" :value="modelValue" :disabled="disabled" />'
  }
}

const kur = async (stok = { id: 7, ad: 'Tişört', stokKodu: 'TSH-1' }) => {
  const StokVaryantDialog = (await import('../StokVaryantDialog.vue')).default
  const wrapper = mount(StokVaryantDialog, {
    props: { visible: true, stok },
    global: { stubs, plugins: [createPinia(), i18n] }
  })
  await flushPromises()
  return wrapper
}

describe('StokVaryantDialog.vue', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    stokAPI.varyantlar.mockResolvedValue({
      data: [
        {
          id: 21,
          ad: 'Tişört - Beden=M',
          varyantOzellikleri: 'Beden=M',
          stokKodu: 'TSH-1-V1',
          barkod: '8690011',
          satisFiyati: 150,
          miktar: 4,
          birim: 'Adet'
        }
      ]
    })
    stokAPI.varyantEkle.mockResolvedValue({
      data: [
        {
          id: 22,
          ad: 'Tişört - Renk=Kırmızı',
          varyantOzellikleri: 'Renk=Kırmızı',
          stokKodu: 'TSH-1-V2',
          barkod: '8690012',
          satisFiyati: 160,
          miktar: 2,
          birim: 'Adet'
        }
      ]
    })
  })

  it('açılınca varyantları yükler ve listeler', async () => {
    const wrapper = await kur()
    expect(stokAPI.varyantlar).toHaveBeenCalledWith(7)
    const kartlar = wrapper.findAll('.varyant-kart')
    expect(kartlar).toHaveLength(1)
    expect(kartlar[0].text()).toContain('Beden=M')
    expect(kartlar[0].text()).toContain('TSH-1-V1')
  })

  it('özellik girilmeden kaydetmez ve hata gösterir', async () => {
    const wrapper = await kur()
    const kaydet = wrapper.findAll('button').find((b) => b.text() === i18n.global.t('stoklar.varyantEkle'))
    await kaydet.trigger('click')
    await flushPromises()
    expect(stokAPI.varyantEkle).not.toHaveBeenCalled()
    expect(wrapper.find('[role="alert"]').text()).toContain(i18n.global.t('stoklar.varyantOzellikZorunlu'))
  })

  it('varyant oluşturur, payload doğru ve liste güncellenir', async () => {
    const wrapper = await kur()
    const ozellik = wrapper.find('.varyant-ozellik-alani input')
    await ozellik.setValue(' Renk=Kırmızı ')
    const girdiler = wrapper.findAll('.varyant-form-izgara input')
    await girdiler[0].setValue('TSH-1-V2')
    await girdiler[1].setValue('8690012')
    const sayisal = wrapper.findAllComponents({ name: 'InputNumber' })
    await sayisal[0].vm.$emit('update:modelValue', 160)
    await sayisal[1].vm.$emit('update:modelValue', 2)
    await flushPromises()

    const kaydet = wrapper.findAll('button').find((b) => b.text() === i18n.global.t('stoklar.varyantEkle'))
    await kaydet.trigger('click')
    await flushPromises()

    expect(stokAPI.varyantEkle).toHaveBeenCalledWith(7, [
      {
        varyantOzellikleri: 'Renk=Kırmızı',
        stokKodu: 'TSH-1-V2',
        barkod: '8690012',
        fiyat: 160,
        satisFiyati: 160,
        miktar: 2
      }
    ])
    expect(wrapper.findAll('.varyant-kart')).toHaveLength(2)
    expect(wrapper.emitted('degisti')).toBeTruthy()
    expect(bildir.basarili).toHaveBeenCalled()
  })

  it('satır ekle/çıkar çalışır ve düzenle varyantı üst view\'a yayar', async () => {
    const wrapper = await kur()
    const satirEkle = wrapper.findAll('button').find((b) => b.text() === i18n.global.t('stoklar.varyantSatiriEkle'))
    await satirEkle.trigger('click')
    expect(wrapper.findAll('.varyant-form-satir')).toHaveLength(2)
    await wrapper.find('.varyant-satir-sil').trigger('click')
    expect(wrapper.findAll('.varyant-form-satir')).toHaveLength(1)

    const duzenle = wrapper.find('.varyant-duzenle-btn')
    await duzenle.trigger('click')
    const yayilan = wrapper.emitted('duzenle')
    expect(yayilan).toBeTruthy()
    expect(yayilan[0][0]).toMatchObject({ id: 21, varyantOzellikleri: 'Beden=M' })
    expect(wrapper.emitted('update:visible')?.at(-1)).toEqual([false])
  })

  it('yükleme hatasında bilgi verir', async () => {
    stokAPI.varyantlar.mockRejectedValue(new Error('ağ'))
    const wrapper = await kur()
    expect(wrapper.find('[role="alert"]').text()).toContain(i18n.global.t('stoklar.varyantlarYuklenemedi'))
  })
})
