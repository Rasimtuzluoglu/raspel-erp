import { describe, it, expect } from 'vitest'
import { mount } from '@vue/test-utils'
import PosKupurSayimGrid from '../PosKupurSayimGrid.vue'
import i18n from '../../i18n.js'
import { bosKupurModeli } from '../../utils/posKupur.js'

const InputNumberStub = {
  name: 'InputNumber',
  props: ['modelValue', 'inputId', 'ariaLabel', 'min', 'disabled'],
  emits: ['update:modelValue'],
  template:
    '<input class="kupur-input" :id="inputId" :aria-label="ariaLabel" :value="modelValue" :disabled="disabled"' +
    ' @input="$emit(\'update:modelValue\', $event.target.value === \'\' ? null : Number($event.target.value))" />'
}

const kur = (props = {}) =>
  mount(PosKupurSayimGrid, {
    props: { etiket: 'Kupur Sayimi', ...props },
    global: { plugins: [i18n], stubs: { InputNumber: InputNumberStub } }
  })

describe('PosKupurSayimGrid — kupur sayim izgarasi', () => {
  it('10 kupur satiri ve toplami render eder', () => {
    const w = kur({ modelValue: bosKupurModeli() })
    expect(w.findAll('.kupur-satir')).toHaveLength(10)
    expect(w.findAll('label.kupur-etiket')).toHaveLength(10)
    expect(w.text()).toContain('200')
    expect(w.text()).toContain('0,10')
    expect(w.text()).toContain('0,25')
    expect(w.find('.kupur-toplam').text()).toContain('0,00')
  })

  it('baslik ve toplam canli bolgesi erisilebilir', () => {
    const w = kur({ modelValue: bosKupurModeli() })
    const grup = w.find('.kupur-grid')
    expect(grup.attributes('role')).toBe('group')
    expect(grup.find('span.sr-only').text()).toBe('Kupur Sayimi')
    expect(w.find('.kupur-toplam').attributes('aria-live')).toBe('polite')
    const input = w.findAll('input.kupur-input')[0]
    expect(input.attributes('aria-label')).toContain('200')
    expect(input.attributes('id')).toBe(w.findAll('label.kupur-etiket')[0].attributes('for'))
  })

  it('adet degisince model ve toplam yayilir; diger kalemler korunur', async () => {
    const model = bosKupurModeli().map((s) => ({
      ...s,
      adet: s.kupur === 100 ? 2 : s.kupur === 1 ? 5 : 0
    }))
    const w = kur({ modelValue: model })
    expect(w.find('.kupur-toplam').text()).toContain('205,00')

    const girdiler = w.findAll('input.kupur-input')
    // KUPURLER sirasi: 0:200, 1:100, 2:50, 3:20, ...
    await girdiler[3].setValue('3')

    const modelOlayi = w.emitted('update:modelValue')
    expect(modelOlayi).toBeTruthy()
    const yeniModel = modelOlayi[modelOlayi.length - 1][0]
    expect(yeniModel.find((s) => s.kupur === 20).adet).toBe(3)
    expect(yeniModel.find((s) => s.kupur === 100).adet).toBe(2)
    expect(yeniModel.find((s) => s.kupur === 1).adet).toBe(5)

    const toplamOlayi = w.emitted('update:toplam')
    expect(toplamOlayi[toplamOlayi.length - 1][0]).toBe(265)
  })

  it('bos/negatif giris 0 adede duser', async () => {
    const w = kur({ modelValue: bosKupurModeli() })
    await w.findAll('input.kupur-input')[0].setValue('')
    const model = w.emitted('update:modelValue').at(-1)[0]
    expect(model.every((s) => s.adet === 0)).toBe(true)
  })

  it('disabled iken tum girdiler kapalidir', () => {
    const w = kur({ modelValue: bosKupurModeli(), disabled: true })
    expect(w.findAll('input.kupur-input').every((i) => i.attributes('disabled') !== undefined)).toBe(true)
  })
})
