import { describe, it, expect, vi, beforeEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import i18n from '../../../i18n.js'

const api = vi.hoisted(() => ({
  bankaMutabakatAPI: { isle: vi.fn() },
  cariHesapAPI: { getAll: vi.fn() },
  faturaAPI: { getAll: vi.fn() },
  bankaAPI: { getAll: vi.fn() },
  kasaAPI: { getAll: vi.fn() }
}))

const toast = vi.hoisted(() => ({
  basarili: vi.fn(),
  hata: vi.fn(),
  uyari: vi.fn(),
  bilgi: vi.fn()
}))

vi.mock('../../../api/index.js', () => api)
vi.mock('../../../composables/useToastBildirim.js', () => ({
  useToastBildirim: () => toast
}))

const AppDialogStub = {
  props: ['visible', 'header'],
  template: '<div v-if="visible" class="app-dialog"><slot /><slot name="footer" /></div>'
}

const ButtonStub = {
  props: ['label', 'disabled', 'loading'],
  emits: ['click'],
  template: '<button type="button" :disabled="disabled" @click="$emit(\'click\')">{{ label }}<slot /></button>'
}

const SelectStub = {
  props: ['modelValue', 'options', 'optionLabel', 'optionValue'],
  emits: ['update:modelValue', 'change'],
  methods: {
    coz(deger) {
      if (deger === '' || deger == null) return null
      const sayi = Number(deger)
      return Number.isNaN(sayi) ? deger : sayi
    },
    sec(olay) {
      const deger = this.coz(olay.target.value)
      this.$emit('update:modelValue', deger)
      this.$emit('change', { value: deger })
    }
  },
  template: `
    <select :value="modelValue" @change="sec">
      <option value="" />
      <option v-for="o in (options || [])" :key="o[optionValue]" :value="o[optionValue]">{{ o[optionLabel] }}</option>
    </select>`
}

const InputNumberStub = {
  props: ['modelValue'],
  emits: ['update:modelValue'],
  template:
    '<input type="number" :value="modelValue" @input="$emit(\'update:modelValue\', $event.target.value === \'\' ? null : Number($event.target.value))" />'
}

const TextareaStub = {
  props: ['modelValue'],
  emits: ['update:modelValue'],
  template: '<textarea :value="modelValue" @input="$emit(\'update:modelValue\', $event.target.value)" />'
}

const stubs = {
  AppDialog: AppDialogStub,
  Select: SelectStub,
  InputNumber: InputNumberStub,
  Textarea: TextareaStub,
  Message: { template: '<div class="test-message"><slot /></div>' },
  Button: ButtonStub
}

const banka = { id: 1, ad: 'Merkez Banka' }
const girisHareketi = { id: 10, tarih: '2026-01-15', aciklama: 'Havale girişi', borc: 0, alacak: 1500 }
const cikisHareketi = { id: 11, tarih: '2026-01-16', aciklama: 'Banka masrafı', borc: 500, alacak: 0 }

const mountDialog = () =>
  import('../BankaHareketiIslemDialog.vue').then((mod) =>
    mount(mod.default, {
      props: { visible: false, banka, hareket: girisHareketi },
      global: { plugins: [i18n], stubs }
    })
  )

const acVeYukle = async (hareket = girisHareketi) => {
  const wrapper = await mountDialog()
  await wrapper.setProps({ hareket, visible: true })
  await flushPromises()
  return wrapper
}

beforeEach(() => {
  vi.clearAllMocks()
  api.cariHesapAPI.getAll.mockResolvedValue({
    data: { content: [{ id: 5, ad: 'Müşteri A', bakiye: -400 }] }
  })
  api.faturaAPI.getAll.mockResolvedValue({
    data: {
      content: [
        { id: 21, faturaNumarasi: 'SAT-1', tur: 'SATIS', durum: 'KESILDI', odemeDurumu: 'BEKLIYOR', kalanTutar: 1500, cariHesapId: 5 },
        { id: 22, faturaNumarasi: 'SAT-2', tur: 'SATIS', durum: 'KESILDI', odemeDurumu: 'ODENDI', kalanTutar: 900, cariHesapId: 5 },
        { id: 23, faturaNumarasi: 'SAT-3', tur: 'SATIS', durum: 'KESILDI', odemeDurumu: 'BEKLIYOR', kalanTutar: 0, cariHesapId: 5 },
        { id: 24, faturaNumarasi: 'ALIS-1', tur: 'ALIS', durum: 'KESILDI', odemeDurumu: 'BEKLIYOR', kalanTutar: 500, cariHesapId: 5 },
        { id: 25, faturaNumarasi: 'SAT-4', tur: 'SATIS', durum: 'KESILDI', odemeDurumu: 'BEKLIYOR', kalanTutar: 500, cariHesapId: 6 }
      ]
    }
  })
  api.bankaAPI.getAll.mockResolvedValue({
    data: {
      content: [
        { id: 1, ad: 'Merkez Banka', bakiye: 1000 },
        { id: 2, ad: 'Şube Banka', bakiye: 200 }
      ]
    }
  })
  api.kasaAPI.getAll.mockResolvedValue({
    data: { content: [{ id: 9, ad: 'Merkez Kasa', bakiye: 5000 }] }
  })
  api.bankaMutabakatAPI.isle.mockResolvedValue({ data: { id: 10 } })
})

describe('BankaHareketiIslemDialog', () => {
  it('giriş satırında cari tahsilatı, banka geliri ve virman seçenekleri sunar', async () => {
    const wrapper = await acVeYukle(girisHareketi)
    expect(wrapper.find('[data-test="islem-tur-CARI_TAHSILAT"]').exists()).toBe(true)
    expect(wrapper.find('[data-test="islem-tur-BANKA_GELIRI"]').exists()).toBe(true)
    expect(wrapper.find('[data-test="islem-tur-VIRMAN"]').exists()).toBe(true)
    expect(wrapper.find('[data-test="islem-tur-CARI_ODEME"]').exists()).toBe(false)
    expect(wrapper.find('[data-test="islem-tur-MASRAF"]').exists()).toBe(false)
  })

  it('çıkış satırında cari ödemesi, masraf ve virman seçenekleri sunar', async () => {
    const wrapper = await acVeYukle(cikisHareketi)
    expect(wrapper.find('[data-test="islem-tur-CARI_ODEME"]').exists()).toBe(true)
    expect(wrapper.find('[data-test="islem-tur-MASRAF"]').exists()).toBe(true)
    expect(wrapper.find('[data-test="islem-tur-VIRMAN"]').exists()).toBe(true)
    expect(wrapper.find('[data-test="islem-tur-CARI_TAHSILAT"]').exists()).toBe(false)
    expect(wrapper.find('[data-test="islem-tur-BANKA_GELIRI"]').exists()).toBe(false)
  })

  it('CARI_TAHSILAT: cari + uygun satış faturası seçilince doğru payload gönderir', async () => {
    const wrapper = await acVeYukle(girisHareketi)
    expect(wrapper.find('[data-test="islem-ozet"]').text()).toContain('Havale girişi')

    await wrapper.find('[data-test="islem-cari"]').setValue('5')
    await flushPromises()

    const faturaSecenekleri = wrapper
      .find('[data-test="islem-fatura"]')
      .findAll('option')
      .map((o) => o.text())
    expect(faturaSecenekleri).toContain('Fatura bağlama (avans)')
    expect(faturaSecenekleri.some((t) => t.includes('SAT-1'))).toBe(true)
    expect(faturaSecenekleri.some((t) => t.includes('SAT-2'))).toBe(false)
    expect(faturaSecenekleri.some((t) => t.includes('SAT-3'))).toBe(false)
    expect(faturaSecenekleri.some((t) => t.includes('ALIS-1'))).toBe(false)
    expect(faturaSecenekleri.some((t) => t.includes('SAT-4'))).toBe(false)

    await wrapper.find('[data-test="islem-fatura"]').setValue('21')
    await wrapper.find('[data-test="islem-aciklama"]').setValue(' Ocak tahsilatı ')
    await wrapper.find('[data-test="islem-kaydet"]').trigger('click')
    await flushPromises()

    expect(api.bankaMutabakatAPI.isle).toHaveBeenCalledWith(1, 10, {
      islemTipi: 'CARI_TAHSILAT',
      cariId: 5,
      faturaId: 21,
      aciklama: 'Ocak tahsilatı'
    })
    expect(wrapper.emitted('isledi')).toBeTruthy()
    expect(wrapper.emitted('update:visible')?.at(-1)).toEqual([false])
    expect(toast.basarili).toHaveBeenCalled()
  })

  it('CARI_ODEME: fatura bağlanmazsa avans olarak (faturaId olmadan) gönderir', async () => {
    api.faturaAPI.getAll.mockResolvedValue({
      data: {
        content: [
          { id: 31, faturaNumarasi: 'ALIS-7', tur: 'ALIS', durum: 'KESILDI', odemeDurumu: 'BEKLIYOR', kalanTutar: 400, cariHesapId: 5 }
        ]
      }
    })
    const wrapper = await acVeYukle(cikisHareketi)
    await wrapper.find('[data-test="islem-cari"]').setValue('5')
    await flushPromises()

    const secenekler = wrapper.find('[data-test="islem-fatura"]').findAll('option').map((o) => o.text())
    expect(secenekler.some((t) => t.includes('ALIS-7'))).toBe(true)

    await wrapper.find('[data-test="islem-kaydet"]').trigger('click')
    await flushPromises()

    expect(api.bankaMutabakatAPI.isle).toHaveBeenCalledWith(1, 11, {
      islemTipi: 'CARI_ODEME',
      cariId: 5
    })
  })

  it('cari seçilmeden gönderilemez ve erişilebilir hata gösterir', async () => {
    const wrapper = await acVeYukle(girisHareketi)
    await wrapper.find('[data-test="islem-kaydet"]').trigger('click')
    await flushPromises()
    expect(api.bankaMutabakatAPI.isle).not.toHaveBeenCalled()
    expect(wrapper.find('.form-error').text()).toBe(i18n.global.t('bankaMutabakat.cariZorunlu'))
    expect(wrapper.find('.form-error').attributes('role')).toBe('alert')
  })

  it('MASRAF: varsayılan kategori ve KDV oranıyla payload oluşturur', async () => {
    const wrapper = await acVeYukle(cikisHareketi)
    await wrapper.find('[data-test="islem-tur-MASRAF"]').trigger('click')
    await flushPromises()
    expect(wrapper.find('[data-test="islem-kategori"]').element.value).toBe('BANKA_UCRETI')
    expect(wrapper.find('[data-test="islem-kdv"]').element.value).toBe('0')

    await wrapper.find('[data-test="islem-kategori"]').setValue('DIGER')
    await wrapper.find('[data-test="islem-kdv"]').setValue('20')
    await wrapper.find('[data-test="islem-aciklama"]').setValue('Hesap işletim ücreti')
    await wrapper.find('[data-test="islem-kaydet"]').trigger('click')
    await flushPromises()

    expect(api.bankaMutabakatAPI.isle).toHaveBeenCalledWith(1, 11, {
      islemTipi: 'MASRAF',
      kategori: 'DIGER',
      kdvOrani: 20,
      aciklama: 'Hesap işletim ücreti'
    })
  })

  it('BANKA_GELIRI: açıklamayı satır açıklamasıyla ön doldurur', async () => {
    const hareket = { id: 12, tarih: '2026-01-17', aciklama: 'Faiz geliri', borc: 0, alacak: 75 }
    const wrapper = await acVeYukle(hareket)
    await wrapper.find('[data-test="islem-tur-BANKA_GELIRI"]').trigger('click')
    await flushPromises()
    expect(wrapper.find('[data-test="islem-aciklama"]').element.value).toBe('Faiz geliri')

    await wrapper.find('[data-test="islem-kaydet"]').trigger('click')
    await flushPromises()
    expect(api.bankaMutabakatAPI.isle).toHaveBeenCalledWith(1, 12, {
      islemTipi: 'BANKA_GELIRI',
      aciklama: 'Faiz geliri'
    })
  })

  it('VIRMAN: hedef banka listesinden mevcut banka hariç tutulur, yetersiz bakiyede submit engellenir', async () => {
    const wrapper = await acVeYukle(girisHareketi)
    await wrapper.find('[data-test="islem-tur-VIRMAN"]').trigger('click')
    await flushPromises()

    const bankaSecenekleri = wrapper.find('[data-test="islem-hedef"]').findAll('option').map((o) => o.text())
    expect(bankaSecenekleri.some((t) => t.includes('Şube Banka'))).toBe(true)
    expect(bankaSecenekleri.some((t) => t.includes('Merkez Banka'))).toBe(false)

    await wrapper.find('[data-test="islem-hedef"]').setValue('2')
    await flushPromises()
    // Giriş satırında hedef hesap öder: 200 < 1500 -> yetersiz bakiye.
    expect(wrapper.find('[data-test="islem-yetersiz-bakiye"]').exists()).toBe(true)
    expect(wrapper.find('[data-test="islem-kaydet"]').attributes('disabled')).toBeDefined()
    await wrapper.find('[data-test="islem-kaydet"]').trigger('click')
    await flushPromises()
    expect(api.bankaMutabakatAPI.isle).not.toHaveBeenCalled()

    // Kasa hedefine geçince bakiye yeterli olur ve gönderim yapılır.
    await wrapper.find('[data-test="islem-hedef-tur"]').setValue('KASA')
    await flushPromises()
    await wrapper.find('[data-test="islem-hedef"]').setValue('9')
    await flushPromises()
    expect(wrapper.find('[data-test="islem-yetersiz-bakiye"]').exists()).toBe(false)
    await wrapper.find('[data-test="islem-kaydet"]').trigger('click')
    await flushPromises()

    expect(api.bankaMutabakatAPI.isle).toHaveBeenCalledWith(1, 10, {
      islemTipi: 'VIRMAN',
      hedefTur: 'KASA',
      hedefId: 9
    })
  })

  it('backend hatasını inline ve toast ile gösterir, isledi emit etmez', async () => {
    api.bankaMutabakatAPI.isle.mockRejectedValue({ response: { data: { message: 'Yetersiz bakiye' } } })
    const wrapper = await acVeYukle(girisHareketi)
    await wrapper.find('[data-test="islem-cari"]').setValue('5')
    await flushPromises()
    await wrapper.find('[data-test="islem-kaydet"]').trigger('click')
    await flushPromises()

    expect(wrapper.find('[data-test="islem-hata"]').text()).toBe('Yetersiz bakiye')
    expect(toast.hata).toHaveBeenCalledWith('Yetersiz bakiye')
    expect(wrapper.emitted('isledi')).toBeFalsy()
  })

  it('çift tıklamada tek istek gönderir', async () => {
    api.bankaMutabakatAPI.isle.mockImplementation(() => new Promise(() => {}))
    const wrapper = await acVeYukle(girisHareketi)
    await wrapper.find('[data-test="islem-cari"]').setValue('5')
    await flushPromises()
    const btn = wrapper.find('[data-test="islem-kaydet"]')
    await btn.trigger('click')
    await btn.trigger('click')
    await flushPromises()
    expect(api.bankaMutabakatAPI.isle).toHaveBeenCalledTimes(1)
  })
})
