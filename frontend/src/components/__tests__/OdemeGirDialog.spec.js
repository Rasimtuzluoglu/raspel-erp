import { describe, it, expect, vi, beforeEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import i18n from '../../i18n.js'
import OdemeGirDialog from '../cari/OdemeGirDialog.vue'
import { bankaAPI, faturaAPI, hareketAPI, kasaAPI } from '../../api/index.js'

vi.mock('../../api/index.js', () => ({
  hareketAPI: { create: vi.fn() },
  kasaAPI: { getAll: vi.fn() },
  bankaAPI: { getAll: vi.fn() },
  faturaAPI: { cariFaturalari: vi.fn() }
}))

vi.mock('../../composables/useToastBildirim.js', () => ({
  useToastBildirim: () => ({
    basarili: vi.fn(),
    hata: vi.fn(),
    uyari: vi.fn(),
    bilgi: vi.fn()
  })
}))

const AppDialogStub = {
  props: ['visible', 'header'],
  template: '<div v-if="visible" class="app-dialog"><slot /><slot name="footer" /></div>'
}

const ButtonStub = {
  props: ['label'],
  emits: ['click'],
  template: '<button type="button" @click="$emit(\'click\')">{{ label }}</button>'
}

// PrimeVue bilesenleri test ortaminda auto-import edilmez; native kontrollere
// indirgeyerek v-model -> payload zincirini gercekten test ederiz.
const SelectStub = {
  props: ['modelValue', 'options', 'optionLabel', 'optionValue'],
  emits: ['update:modelValue'],
  methods: {
    coz(deger) {
      if (deger === '' || deger == null) return null
      const sayi = Number(deger)
      return Number.isNaN(sayi) ? deger : sayi
    }
  },
  template: `
    <select :value="modelValue" @change="$emit('update:modelValue', coz($event.target.value))">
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

const stubs = {
  AppDialog: AppDialogStub,
  Select: SelectStub,
  InputNumber: InputNumberStub,
  Textarea: true,
  DatePicker: true,
  Message: { template: '<div class="test-message"><slot /></div>' },
  Button: ButtonStub
}

const cari = { id: 5, ad: 'Tedarikçi A', tur: 'Tedarikci', bakiye: -1000 }

const mountDialog = (cariVerisi = cari) =>
  mount(OdemeGirDialog, {
    global: { plugins: [i18n], stubs },
    props: { visible: false, cari: cariVerisi }
  })

const acVeHazirla = async (cariVerisi = cari) => {
  const wrapper = mountDialog(cariVerisi)
  await wrapper.setProps({ visible: true })
  await flushPromises()
  return wrapper
}

describe('OdemeGirDialog', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    vi.useRealTimers()
    kasaAPI.getAll.mockResolvedValue({
      data: [
        { id: 3, ad: 'Merkez Kasa' },
        { id: 4, ad: 'Şube Kasa' }
      ]
    })
    bankaAPI.getAll.mockResolvedValue({ data: [{ id: 7, ad: 'Ziraat TL' }] })
    faturaAPI.cariFaturalari.mockResolvedValue({
      data: {
        content: [
          { id: 11, faturaNumarasi: 'ALIS-1', tur: 'ALIS', durum: 'KESILDI', kalanTutar: 400 },
          { id: 12, faturaNumarasi: 'SATIS-1', tur: 'SATIS', durum: 'KESILDI', kalanTutar: 900 },
          { id: 13, faturaNumarasi: 'ALIS-2', tur: 'ALIS', durum: 'TASLAK', kalanTutar: 500 },
          { id: 14, faturaNumarasi: 'ALIS-3', tur: 'ALIS', durum: 'KESILDI', kalanTutar: 0 }
        ]
      }
    })
    hareketAPI.create.mockResolvedValue({ data: {} })
  })

  it('NAKIT odemede kasa ile ODEME hareketi olusturur', async () => {
    const wrapper = await acVeHazirla()

    await wrapper.find('[data-test="odeme-tutar"]').setValue('250')
    await wrapper.find('[data-test="odeme-kasa"]').setValue('3')
    await wrapper.find('[data-test="odeme-kaydet"]').trigger('click')
    await flushPromises()

    expect(hareketAPI.create).toHaveBeenCalledWith(
      expect.objectContaining({
        cariHesapId: 5,
        tur: 'ODEME',
        tutar: 250,
        odemeYontemi: 'NAKIT',
        kasaId: 3,
        bankaId: null,
        faturaId: null
      })
    )
    expect(wrapper.emitted('kaydedildi')).toHaveLength(1)
    expect(wrapper.emitted('update:visible')?.[0]).toEqual([false])
  })

  it('HAVALE odemede banka ile ODEME hareketi olusturur', async () => {
    const wrapper = await acVeHazirla()

    await wrapper.find('[data-test="odeme-yontem-HAVALE"]').trigger('click')
    await wrapper.find('[data-test="odeme-tutar"]').setValue('500')
    await wrapper.find('[data-test="odeme-banka"]').setValue('7')
    await wrapper.find('[data-test="odeme-kaydet"]').trigger('click')
    await flushPromises()

    expect(hareketAPI.create).toHaveBeenCalledWith(
      expect.objectContaining({
        cariHesapId: 5,
        tur: 'ODEME',
        tutar: 500,
        odemeYontemi: 'HAVALE',
        bankaId: 7,
        kasaId: null
      })
    )
  })

  it('yontem degisince diger hesap temizlenir (kasa ve banka birlikte gitmez)', async () => {
    const wrapper = await acVeHazirla()

    await wrapper.find('[data-test="odeme-kasa"]').setValue('3')
    await wrapper.find('[data-test="odeme-yontem-HAVALE"]').trigger('click')
    await wrapper.find('[data-test="odeme-banka"]').setValue('7')
    await wrapper.find('[data-test="odeme-tutar"]').setValue('100')
    await wrapper.find('[data-test="odeme-kaydet"]').trigger('click')
    await flushPromises()

    expect(hareketAPI.create).toHaveBeenCalledWith(
      expect.objectContaining({ kasaId: null, bankaId: 7 })
    )
  })

  it('dovizli kasa ve bankalari seceneklerden filtreler', async () => {
    kasaAPI.getAll.mockResolvedValue({
      data: [
        { id: 3, ad: 'Merkez Kasa', paraBirimi: 'TRY' },
        { id: 8, ad: 'Dolar Kasa', paraBirimi: 'USD' }
      ]
    })
    bankaAPI.getAll.mockResolvedValue({
      data: [
        { id: 7, ad: 'Ziraat TL' },
        { id: 9, ad: 'Euro Banka', paraBirimi: 'EUR' }
      ]
    })
    const wrapper = await acVeHazirla()

    const kasaOptionlari = [...wrapper.find('[data-test="odeme-kasa"]').element.options].map((o) => o.textContent)
    expect(kasaOptionlari).toContain('Merkez Kasa')
    expect(kasaOptionlari).not.toContain('Dolar Kasa')
    expect(wrapper.text()).toContain(i18n.global.t('odeme.sadeceTlHesap'))

    await wrapper.find('[data-test="odeme-yontem-HAVALE"]').trigger('click')
    const bankaOptionlari = [...wrapper.find('[data-test="odeme-banka"]').element.options].map((o) => o.textContent)
    expect(bankaOptionlari).toContain('Ziraat TL')
    expect(bankaOptionlari).not.toContain('Euro Banka')
  })

  it('tutar ve hesap eksikse kaydetmez, alan hatasi gosterir', async () => {
    const wrapper = await acVeHazirla()

    await wrapper.find('[data-test="odeme-kaydet"]').trigger('click')
    await flushPromises()

    expect(hareketAPI.create).not.toHaveBeenCalled()
    expect(wrapper.text()).toContain('Zorunlu alan')
    expect(wrapper.findAll('[role="alert"]').length).toBeGreaterThan(0)
  })

  it('pozitif bakiyede alacagi azaltir, negatif/sifirda borcu artirir metni gosterir', async () => {
    const alacakli = await acVeHazirla({ id: 6, ad: 'Musteri A', tur: 'Musteri', bakiye: 1000 })
    expect(alacakli.find('.etki-bandi').text()).toContain(i18n.global.t('odeme.etkiAzalir'))

    const borclu = await acVeHazirla()
    expect(borclu.find('.etki-bandi').text()).toContain(i18n.global.t('odeme.etkiBorcArtar'))

    const sifir = await acVeHazirla({ id: 7, ad: 'Sifir Cari', tur: 'Musteri', bakiye: 0 })
    expect(sifir.find('.etki-bandi').text()).toContain(i18n.global.t('odeme.etkiBorcArtar'))
  })

  it('onizlemede sonuc bakiye yonune gore durum etiketi ve isaretli tutar gosterir', async () => {
    const alacakli = await acVeHazirla({ id: 6, ad: 'Musteri A', tur: 'Musteri', bakiye: 1000 })
    await alacakli.find('[data-test="odeme-tutar"]').setValue('250')
    const odenecek = alacakli.find('[data-test="etki-durum"]')
    expect(odenecek.exists()).toBe(true)
    expect(odenecek.text()).toBe(i18n.global.t('cariHesaplar.bizBorcluyuz'))
    expect(odenecek.classes()).toContain('etki-durum--pozitif')
    expect(alacakli.find('.etki-bakiye').text()).toContain('+1.000,00 ₺')
    expect(alacakli.find('.etki-bakiye').text()).toContain('+750,00 ₺')

    const borclu = await acVeHazirla()
    await borclu.find('[data-test="odeme-tutar"]').setValue('250')
    const tahsil = borclu.find('[data-test="etki-durum"]')
    expect(tahsil.exists()).toBe(true)
    expect(tahsil.text()).toBe(i18n.global.t('cariHesaplar.bizeBorclu'))
    expect(tahsil.classes()).toContain('etki-durum--negatif')
    expect(borclu.find('.etki-bakiye').text()).toContain('-1.000,00 ₺')
    expect(borclu.find('.etki-bakiye').text()).toContain('-1.250,00 ₺')

    const sifir = await acVeHazirla({ id: 7, ad: 'Sifir Cari', tur: 'Musteri', bakiye: 0 })
    await sifir.find('[data-test="odeme-tutar"]').setValue('100')
    const sifirSonuc = sifir.find('[data-test="etki-durum"]')
    expect(sifirSonuc.exists()).toBe(true)
    expect(sifirSonuc.text()).toBe(i18n.global.t('cariHesaplar.bizeBorclu'))
    expect(sifirSonuc.classes()).toContain('etki-durum--negatif')

    // Tam kapanis: sonraki bakiye 0 -> notr etiket.
    const kapanan = await acVeHazirla({ id: 8, ad: 'Kapanan Cari', tur: 'Musteri', bakiye: 1000 })
    await kapanan.find('[data-test="odeme-tutar"]').setValue('1000')
    const notrSonuc = kapanan.find('[data-test="etki-durum"]')
    expect(notrSonuc.exists()).toBe(true)
    expect(notrSonuc.text()).toBe(i18n.global.t('cariHesaplar.bakiyeNotr'))
    expect(notrSonuc.classes()).toContain('etki-durum--notr')
    expect(kapanan.find('.etki-bakiye').text()).toContain('0,00 ₺')
  })

  it('acik ALIS faturasini secerek faturaya baglar', async () => {
    const wrapper = await acVeHazirla()

    // Yalnizca ALIS + KESILDI + kalanTutar>0 faturalar secenek olur.
    const faturaSelect = wrapper.find('[data-test="odeme-fatura"]')
    const secenekMetinleri = [...faturaSelect.element.options].map((o) => o.textContent)
    expect(secenekMetinleri.some((m) => m.includes('ALIS-1'))).toBe(true)
    expect(secenekMetinleri.some((m) => m.includes('SATIS-1'))).toBe(false)
    expect(secenekMetinleri.some((m) => m.includes('ALIS-2'))).toBe(false)
    expect(secenekMetinleri.some((m) => m.includes('ALIS-3'))).toBe(false)

    await wrapper.find('[data-test="odeme-tutar"]').setValue('400')
    await wrapper.find('[data-test="odeme-kasa"]').setValue('4')
    await faturaSelect.setValue('11')
    await wrapper.find('[data-test="odeme-kaydet"]').trigger('click')
    await flushPromises()

    expect(hareketAPI.create).toHaveBeenCalledWith(
      expect.objectContaining({ faturaId: 11, kasaId: 4 })
    )
  })
})
