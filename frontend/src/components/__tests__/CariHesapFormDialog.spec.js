import { describe, it, expect, vi, beforeEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import i18n from '../../i18n.js'
import CariHesapFormDialog from '../cari/CariHesapFormDialog.vue'

const { ekle, guncelle } = vi.hoisted(() => ({
  ekle: vi.fn(),
  guncelle: vi.fn()
}))

vi.mock('../../stores/cariHesapStore.js', () => ({
  useCariHesapStore: () => ({
    cariHesaplar: [],
    addCariHesap: ekle,
    updateCariHesap: guncelle
  })
}))

vi.mock('../../stores/authStore.js', () => ({
  useAuthStore: () => ({ sirketId: 1 })
}))

vi.mock('../../composables/useToastBildirim.js', () => ({
  useToastBildirim: () => ({
    basarili: vi.fn(),
    hata: vi.fn(),
    uyari: vi.fn()
  })
}))

vi.mock('../../api/index.js', () => ({
  kullaniciAPI: { getAll: vi.fn().mockResolvedValue({ data: { content: [] } }) },
  uploadAPI: { foto: vi.fn() },
  cariHesapAPI: { getById: vi.fn() }
}))

const InputStub = {
  props: ['modelValue'],
  emits: ['update:modelValue'],
  template: '<input v-bind="$attrs" :value="modelValue" @input="$emit(\'update:modelValue\', $event.target.value)" />'
}

const SwitchStub = {
  props: ['modelValue', 'inputId'],
  emits: ['update:modelValue'],
  template: '<input type="checkbox" :id="inputId" :checked="modelValue" @change="$emit(\'update:modelValue\', $event.target.checked)" />'
}

// IlIlceSecici icindeki Dropdown dahil tum seciciler icin gercek secim
// davranisini taklit eden stub (options + v-model).
const DropdownStub = {
  name: 'Dropdown',
  inheritAttrs: false,
  props: {
    modelValue: { type: [String, Number, Object], default: null },
    options: { type: Array, default: () => [] },
    optionLabel: { type: String, default: 'label' },
    optionValue: { type: String, default: 'value' },
    placeholder: { type: String, default: '' },
    disabled: { type: Boolean, default: false },
    labelId: { type: String, default: '' },
    inputId: { type: String, default: '' },
    ariaLabelledby: { type: String, default: '' }
  },
  emits: ['update:modelValue'],
  computed: {
    etiketler() {
      return this.options.map((o) => (o && typeof o === 'object' ? o[this.optionLabel] : o))
    },
    degerler() {
      return this.options.map((o) => (o && typeof o === 'object' ? o[this.optionValue] : o))
    }
  },
  template: `<select
    :id="labelId || inputId || undefined"
    :disabled="disabled"
    :aria-labelledby="ariaLabelledby"
    v-bind="$attrs"
    :value="modelValue ?? ''"
    @change="$emit('update:modelValue', $event.target.value)"
  >
    <option value="">{{ placeholder }}</option>
    <option
      v-for="(etiket, i) in etiketler"
      :key="i"
      :value="degerler[i]"
    >{{ etiket }}</option>
  </select>`
}

const stubs = {
  Dialog: {
    props: ['visible', 'header'],
    template: '<div v-if="visible" class="p-dialog"><span class="p-dialog-title">{{ header }}</span><slot /><slot name="footer" /></div>'
  },
  InputText: InputStub,
  InputNumber: InputStub,
  Textarea: InputStub,
  InputSwitch: SwitchStub,
  Button: {
    props: ['label'],
    emits: ['click'],
    template: '<button @click="$emit(\'click\')">{{ label }}</button>'
  }
}

const mountDialog = (props = {}) => mount(CariHesapFormDialog, {
  global: {
    plugins: [i18n],
    stubs,
    components: { Dropdown: DropdownStub }
  },
  props: { visible: true, ...props }
})

describe('CariHesapFormDialog', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    ekle.mockResolvedValue({ data: { id: 99 } })
    guncelle.mockResolvedValue({ data: { id: 5 } })
  })

  it('yeni kayit modunda bos formu ve yeni basligi gosterir', async () => {
    const wrapper = mountDialog()
    await flushPromises()

    expect(wrapper.find('.dialog-form').exists()).toBe(true)
    expect(wrapper.find('.p-dialog-title').text()).toContain('Yeni Cari Hesap')
    expect(wrapper.find('#ad').element.value).toBe('')
  })

  it('cari turu bos birakilinca payloadda tur null gonderir', async () => {
    const wrapper = mountDialog()
    await flushPromises()

    await wrapper.find('#ad').setValue('Tur Secilmeyen Cari')
    await wrapper.vm.kaydet()
    await flushPromises()

    expect(ekle).toHaveBeenCalledTimes(1)
    expect(ekle.mock.calls[0][0].tur).toBeNull()
  })

  it('zorunlu ad bosken kaydetmez ve hata gosterir', async () => {
    const wrapper = mountDialog()
    await flushPromises()

    await wrapper.vm.kaydet()
    await flushPromises()

    expect(ekle).not.toHaveBeenCalled()
    expect(wrapper.find('.form-hata-ozet').exists()).toBe(true)
    expect(wrapper.find('#ad-hata').exists()).toBe(true)
  })

  it('yeni kaydi store uzerinden ekler ve kaydedildi yayar', async () => {
    const wrapper = mountDialog()
    await flushPromises()

    await wrapper.find('#ad').setValue('Yeni Cari')
    await wrapper.vm.kaydet()
    await flushPromises()

    expect(ekle).toHaveBeenCalledTimes(1)
    expect(ekle.mock.calls[0][0]).toMatchObject({ ad: 'Yeni Cari', paraBirimi: 'TRY' })
    expect(wrapper.emitted('kaydedildi')).toHaveLength(1)
    expect(wrapper.emitted('update:visible')[0]).toEqual([false])
  })

  it('yeni kayitta ticari kayit ve e-belge alanlarini varsayilanlarla gonderir', async () => {
    const wrapper = mountDialog()
    await flushPromises()

    await wrapper.find('#ad').setValue('Yeni Cari')
    await wrapper.vm.kaydet()
    await flushPromises()

    expect(ekle).toHaveBeenCalledTimes(1)
    expect(ekle.mock.calls[0][0]).toMatchObject({
      mersisNo: '',
      ticaretSicilNo: '',
      webSitesi: '',
      kepAdresi: '',
      eFaturaMukellefi: false,
      eArsivMukellefi: false
    })
  })

  it('duzenleme modunda mevcut veriyi doldurur ve gunceller', async () => {
    const wrapper = mountDialog({
      cariId: 5,
      baslangicVerisi: {
        id: 5,
        ad: 'Mevcut Cari',
        iban: 'TR330006100519786457841326',
        krediLimiti: 1000,
        aktif: true
      }
    })
    await flushPromises()

    expect(wrapper.find('.p-dialog-title').text()).toContain('Düzenle')
    expect(wrapper.find('#ad').element.value).toBe('Mevcut Cari')
    expect(wrapper.find('#iban').element.value).toBe('TR330006100519786457841326')

    await wrapper.vm.kaydet()
    await flushPromises()

    expect(guncelle).toHaveBeenCalledTimes(1)
    expect(guncelle.mock.calls[0][0]).toBe(5)
    expect(guncelle.mock.calls[0][1]).toMatchObject({ ad: 'Mevcut Cari' })
    expect(ekle).not.toHaveBeenCalled()
  })

  it('duzenleme modunda ticari kayit ve e-belge alanlarini doldurur ve gonderir', async () => {
    const wrapper = mountDialog({
      cariId: 7,
      baslangicVerisi: {
        id: 7,
        ad: 'Ticari Cari A.Ş.',
        mersisNo: '0123456789012345',
        ticaretSicilNo: 'IST-123456',
        webSitesi: 'https://ornek.com',
        kepAdresi: 'ticari@hs01.kep.tr',
        eFaturaMukellefi: true,
        eArsivMukellefi: false,
        aktif: true
      }
    })
    await flushPromises()

    expect(wrapper.find('#mersisNo').element.value).toBe('0123456789012345')
    expect(wrapper.find('#ticaretSicilNo').element.value).toBe('IST-123456')
    expect(wrapper.find('#webSitesi').element.value).toBe('https://ornek.com')
    expect(wrapper.find('#kepAdresi').element.value).toBe('ticari@hs01.kep.tr')
    expect(wrapper.find('#eFaturaMukellefi').element.checked).toBe(true)
    expect(wrapper.find('#eArsivMukellefi').element.checked).toBe(false)

    await wrapper.vm.kaydet()
    await flushPromises()

    expect(guncelle).toHaveBeenCalledTimes(1)
    expect(guncelle.mock.calls[0][1]).toMatchObject({
      mersisNo: '0123456789012345',
      ticaretSicilNo: 'IST-123456',
      webSitesi: 'https://ornek.com',
      kepAdresi: 'ticari@hs01.kep.tr',
      eFaturaMukellefi: true,
      eArsivMukellefi: false
    })
  })

  it('kopya verisini yeni kayit olarak kaydeder', async () => {
    const wrapper = mountDialog({
      baslangicVerisi: {
        ad: 'ABC (Kopya)',
        iban: '',
        vergiNumarasi: '',
        aktif: true
      }
    })
    await flushPromises()

    expect(wrapper.find('#ad').element.value).toBe('ABC (Kopya)')
    await wrapper.vm.kaydet()
    await flushPromises()

    expect(ekle).toHaveBeenCalledTimes(1)
    expect(ekle.mock.calls[0][0]).toMatchObject({ ad: 'ABC (Kopya)', iban: '', vergiNumarasi: '' })
    expect(guncelle).not.toHaveBeenCalled()
  })

  it('iptal butonu visible false yayar', async () => {
    const wrapper = mountDialog()
    await flushPromises()

    await wrapper.find('.dialog-footer button').trigger('click')

    expect(wrapper.emitted('update:visible')[0]).toEqual([false])
  })

  it('il secilince ilce listesi dolar ve il/ilce payload ile gonderilir', async () => {
    const wrapper = mountDialog()
    await flushPromises()

    await wrapper.find('#ad').setValue('Il Ilce Test Cari')
    await wrapper.find('#cari-il').setValue('İstanbul')
    await flushPromises()

    const ilceSecenekleri = wrapper.findAll('#cari-ilce option').map((o) => o.element.value)
    expect(ilceSecenekleri).toContain('Kadıköy')
    expect(ilceSecenekleri).not.toContain('Çankaya')

    await wrapper.find('#cari-ilce').setValue('Kadıköy')
    await wrapper.vm.kaydet()
    await flushPromises()

    expect(ekle).toHaveBeenCalledTimes(1)
    expect(ekle.mock.calls[0][0]).toMatchObject({ il: 'İstanbul', ilce: 'Kadıköy' })
  })

  it('il degisince ilce temizlenir, duzenlemede mevcut il/ilce dolu gelir', async () => {
    const wrapper = mountDialog({
      cariId: 9,
      baslangicVerisi: {
        id: 9,
        ad: 'Eski Il Cari',
        il: 'İstanbul',
        ilce: 'Kadıköy',
        aktif: true
      }
    })
    await flushPromises()

    expect(wrapper.find('#cari-il').element.value).toBe('İstanbul')
    expect(wrapper.find('#cari-ilce').element.value).toBe('Kadıköy')

    await wrapper.find('#cari-il').setValue('Ankara')
    await flushPromises()

    expect(wrapper.find('#cari-ilce').element.value).toBe('')
    const ilceSecenekleri = wrapper.findAll('#cari-ilce option').map((o) => o.element.value)
    expect(ilceSecenekleri).toContain('Çankaya')
    expect(ilceSecenekleri).not.toContain('Kadıköy')

    await wrapper.vm.kaydet()
    await flushPromises()

    expect(guncelle.mock.calls[0][1]).toMatchObject({ il: 'Ankara', ilce: '' })
  })

  it('cari turu ve para birimi etiketleri secicilere baglidir', async () => {
    const wrapper = mountDialog()
    await flushPromises()

    expect(wrapper.find('label[for="tur"]').exists()).toBe(true)
    expect(wrapper.find('#tur').exists()).toBe(true)
    expect(wrapper.find('#tur').attributes('aria-labelledby')).toBe('tur-etiket')
    expect(wrapper.find('label[for="paraBirimi"]').exists()).toBe(true)
    expect(wrapper.find('#paraBirimi').exists()).toBe(true)
  })

  it('adres bolumu IlIlceSecici kullanir ve bolum basliklari ikonludur', async () => {
    const wrapper = mountDialog()
    await flushPromises()

    expect(wrapper.find('#cari-il').exists()).toBe(true)
    expect(wrapper.find('#cari-ilce').exists()).toBe(true)
    expect(wrapper.find('#il').exists()).toBe(false)
    expect(wrapper.find('#ilce').exists()).toBe(false)

    const ikonlar = wrapper.findAll('.form-section-title .pi').map((i) => i.classes().join(' '))
    expect(ikonlar.some((c) => c.includes('pi-id-card'))).toBe(true)
    expect(ikonlar.some((c) => c.includes('pi-map-marker'))).toBe(true)
    expect(ikonlar.some((c) => c.includes('pi-user'))).toBe(true)
    expect(ikonlar.some((c) => c.includes('pi-wallet'))).toBe(true)
    expect(ikonlar.some((c) => c.includes('pi-list'))).toBe(true)
    expect(ikonlar.some((c) => c.includes('pi-briefcase'))).toBe(true)
  })
})
