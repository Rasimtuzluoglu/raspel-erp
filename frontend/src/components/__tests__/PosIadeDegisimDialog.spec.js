import { describe, it, expect, vi, beforeEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import PosIadeDegisimDialog from '../PosIadeDegisimDialog.vue'
import i18n from '../../i18n.js'

vi.mock('../../api/index.js', () => ({
  iadeAPI: {
    create: vi.fn(),
    durumGuncelle: vi.fn()
  }
}))

import { iadeAPI } from '../../api/index.js'

const AppDialogStub = {
  name: 'AppDialog',
  props: ['visible', 'header'],
  emits: ['update:visible'],
  template: '<div class="dialog" v-if="visible"><slot /><slot name="footer" /></div>'
}
const DropdownStub = {
  name: 'Dropdown',
  props: ['modelValue', 'options'],
  emits: ['update:modelValue'],
  template: '<select :value="modelValue" @change="$emit(\'update:modelValue\', $event.target.value)"><option v-for="o in options" :key="o.value" :value="o.value">{{ o.label }}</option></select>'
}
const InputNumberStub = {
  name: 'InputNumber',
  props: ['modelValue'],
  emits: ['update:modelValue'],
  template: '<input class="inp-num" :value="modelValue" @input="$emit(\'update:modelValue\', Number($event.target.value))" />'
}
const InputTextStub = {
  name: 'InputText',
  props: ['modelValue'],
  emits: ['update:modelValue'],
  template: '<input class="inp-txt" :value="modelValue" @input="$emit(\'update:modelValue\', $event.target.value)" />'
}
const CheckboxStub = {
  name: 'Checkbox',
  props: ['modelValue'],
  emits: ['update:modelValue'],
  template: '<input type="checkbox" :checked="modelValue" @change="$emit(\'update:modelValue\', $event.target.checked)" />'
}
const ButtonStub = {
  name: 'Button',
  props: ['label', 'disabled'],
  emits: ['click'],
  template: '<button :disabled="disabled" @click="$emit(\'click\')">{{ label }}</button>'
}

const satis = {
  id: 10,
  faturaNumarasi: 'FTR-1',
  cariHesapAd: 'Ali Veli',
  cariHesapId: 3,
  genelToplam: 300,
  kalemler: [
    { id: 1, stokId: 5, stokAd: 'Kahve', aciklama: 'Kahve', adet: 2, birimFiyat: 100, kdvOrani: 20 },
    { id: 2, stokId: 6, stokAd: 'Çay', aciklama: 'Çay', adet: 1, birimFiyat: 100, kdvOrani: 20 }
  ]
}

const kur = (props = {}) =>
  mount(PosIadeDegisimDialog, {
    props: { visible: true, satis, ...props },
    global: {
      plugins: [i18n],
      stubs: {
        AppDialog: AppDialogStub,
        Dropdown: DropdownStub,
        InputNumber: InputNumberStub,
        InputText: InputTextStub,
        Checkbox: CheckboxStub,
        Button: ButtonStub
      }
    }
  })

beforeEach(() => {
  iadeAPI.create.mockReset()
  iadeAPI.durumGuncelle.mockReset()
})

describe('PosIadeDegisimDialog', () => {
  it('satis kalemlerini ve toplam tutari gosterir', () => {
    const w = kur()
    expect(w.findAll('[data-test="iade-kalem-satir"]')).toHaveLength(2)
    expect(w.find('[data-test="iade-toplam"]').text()).toContain('300')
  })

  it('iade olusturur ve tamamlandi olayini yayar', async () => {
    iadeAPI.create.mockResolvedValue({ data: { id: 77 } })
    iadeAPI.durumGuncelle.mockResolvedValue({ data: { id: 77, durum: 'TAMAMLANDI' } })
    const w = kur()
    await w.find('[data-test="iade-degisim-tamamla"]').trigger('click')
    await flushPromises()
    expect(iadeAPI.create).toHaveBeenCalledTimes(1)
    const payload = iadeAPI.create.mock.calls[0][0]
    expect(payload.faturaId).toBe(10)
    expect(payload.tur).toBe('SATIS')
    expect(payload.tutar).toBe(300)
    expect(payload.kalemler).toHaveLength(2)
    expect(iadeAPI.durumGuncelle).toHaveBeenCalledWith(77, 'TAMAMLANDI')
    const olay = w.emitted('tamamlandi')[0][0]
    expect(olay.tur).toBe('SATIS')
    expect(olay.tutar).toBe(300)
  })

  it('degisim modunda DEGISIM turu ile olusturur', async () => {
    iadeAPI.create.mockResolvedValue({ data: { id: 78 } })
    iadeAPI.durumGuncelle.mockResolvedValue({})
    const w = kur()
    await w.find('[data-test="iade-mod-degisim"]').trigger('click')
    await w.find('[data-test="iade-degisim-tamamla"]').trigger('click')
    await flushPromises()
    expect(iadeAPI.create.mock.calls[0][0].tur).toBe('DEGISIM')
    expect(w.emitted('tamamlandi')[0][0].tur).toBe('DEGISIM')
  })

  it('hata olursa hata olayini yayar', async () => {
    iadeAPI.create.mockRejectedValue({ response: { data: { message: 'Yetkisiz' } } })
    const w = kur()
    await w.find('[data-test="iade-degisim-tamamla"]').trigger('click')
    await flushPromises()
    expect(w.emitted('hata')[0]).toEqual(['Yetkisiz'])
    expect(w.find('[data-test="iade-hata"]').text()).toContain('Yetkisiz')
  })
})
