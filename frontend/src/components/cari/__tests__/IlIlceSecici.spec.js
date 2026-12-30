import { describe, it, expect } from 'vitest'
import { mount } from '@vue/test-utils'
import IlIlceSecici from '../IlIlceSecici.vue'
import { IL_ADLARI, ilceListesi } from '../../../data/ilIlce.js'

const DropdownStub = {
  name: 'Dropdown',
  inheritAttrs: false,
  props: {
    modelValue: { type: [String, Number, Object], default: null },
    options: { type: Array, default: () => [] },
    placeholder: { type: String, default: '' },
    disabled: { type: Boolean, default: false },
    labelId: { type: String, default: '' },
    ariaLabelledby: { type: String, default: '' },
    filter: { type: Boolean, default: false },
    showClear: { type: Boolean, default: false }
  },
  emits: ['update:modelValue'],
  template: `
    <select
      :id="labelId"
      :disabled="disabled"
      :aria-labelledby="ariaLabelledby"
      :data-placeholder="placeholder"
      v-bind="$attrs"
      :value="modelValue || ''"
      @change="$emit('update:modelValue', $event.target.value)"
    >
      <option value="">{{ placeholder }}</option>
      <option
        v-for="o in options"
        :key="o"
        :value="o"
      >{{ o }}</option>
    </select>
  `
}

const kur = (props = {}) => mount(IlIlceSecici, {
  props: {
    il: '',
    ilce: '',
    ilEtiket: 'İl',
    ilceEtiket: 'İlçe',
    ilYerTutucu: 'İl seçiniz',
    ilceYerTutucu: 'İlçe seçiniz',
    ilceOnceIlMetni: 'Önce il seçiniz',
    ...props
  },
  global: { components: { Dropdown: DropdownStub } }
})

const seciciler = (wrapper) => wrapper.findAllComponents(DropdownStub)

describe('IlIlceSecici', () => {
  it('il secenekleri 81 ildir', () => {
    const w = kur()
    const il = seciciler(w)[0]
    expect(il.props('options')).toHaveLength(81)
    expect(il.props('options')).toContain('İstanbul')
    expect(il.props('options')).toEqual(IL_ADLARI)
  })

  it('il secilince ilce listesi dolar ve ilce aktiflesir', () => {
    const w = kur({ il: 'İstanbul' })
    const ilce = seciciler(w)[1]
    expect(ilce.props('options')).toEqual(ilceListesi('İstanbul'))
    expect(ilce.props('options')).toContain('Kadıköy')
    expect(ilce.props('disabled')).toBe(false)
    expect(ilce.props('placeholder')).toBe('İlçe seçiniz')
  })

  it('il yokken ilce devre disidir ve once il uyarisi gosterir', () => {
    const w = kur()
    const ilce = seciciler(w)[1]
    expect(ilce.props('disabled')).toBe(true)
    expect(ilce.props('options')).toEqual([])
    expect(ilce.props('placeholder')).toBe('Önce il seçiniz')
  })

  it('il degisince ilce temizlenir', async () => {
    const w = kur({ il: 'İstanbul', ilce: 'Kadıköy' })
    await seciciler(w)[0].find('select').setValue('Ankara')
    expect(w.emitted('update:il')).toEqual([['Ankara']])
    expect(w.emitted('update:ilce')).toEqual([['']])
  })

  it('il temizlenince ilce de temizlenir', async () => {
    const w = kur({ il: 'İstanbul', ilce: 'Kadıköy' })
    seciciler(w)[0].vm.$emit('update:modelValue', null)
    await w.vm.$nextTick()
    expect(w.emitted('update:il')).toEqual([['']])
    expect(w.emitted('update:ilce')).toEqual([['']])
  })

  it('ayni il yeniden secilince ilce temizlenmez', async () => {
    const w = kur({ il: 'İstanbul', ilce: 'Kadıköy' })
    seciciler(w)[0].vm.$emit('update:modelValue', 'İstanbul')
    await w.vm.$nextTick()
    expect(w.emitted('update:il')).toBeUndefined()
    expect(w.emitted('update:ilce')).toBeUndefined()
  })

  it('ilce secimi update:ilce yayar, temizleme bos string gonderir', async () => {
    const w = kur({ il: 'Ankara' })
    const ilce = seciciler(w)[1]
    await ilce.find('select').setValue('Çankaya')
    expect(w.emitted('update:ilce')).toEqual([['Çankaya']])
    ilce.vm.$emit('update:modelValue', null)
    await w.vm.$nextTick()
    expect(w.emitted('update:ilce')).toEqual([['Çankaya'], ['']])
  })

  it('listede olmayan eski il/ilce degeri seceneklere eklenir', () => {
    const w = kur({ il: 'Yurt Dışı', ilce: 'Berlin' })
    const [il, ilce] = seciciler(w)
    expect(il.props('options')).toHaveLength(82)
    expect(il.props('options')).toContain('Yurt Dışı')
    expect(ilce.props('options')).toEqual(['Berlin'])
  })

  it('il listede varken liste disi eski ilce korunur', () => {
    const w = kur({ il: 'İstanbul', ilce: 'Eski İlçe' })
    const ilce = seciciler(w)[1]
    expect(ilce.props('options')).toContain('Eski İlçe')
    expect(ilce.props('options')).toContain('Kadıköy')
    expect(ilce.props('options')).toHaveLength(ilceListesi('İstanbul').length + 1)
  })

  it('label for ile secici id`leri ve aria-labelledby baglidir', () => {
    const w = kur({ idPrefix: 'test' })
    const ilLabel = w.find('label[for="test-il"]')
    const ilceLabel = w.find('label[for="test-ilce"]')
    expect(ilLabel.exists()).toBe(true)
    expect(ilceLabel.exists()).toBe(true)
    expect(ilLabel.attributes('id')).toBe('test-il-etiket')
    expect(ilceLabel.attributes('id')).toBe('test-ilce-etiket')
    const [il, ilce] = seciciler(w)
    expect(il.props('labelId')).toBe('test-il')
    expect(il.props('ariaLabelledby')).toBe('test-il-etiket')
    expect(ilce.props('labelId')).toBe('test-ilce')
    expect(ilce.props('ariaLabelledby')).toBe('test-ilce-etiket')
    expect(w.find('#test-il').exists()).toBe(true)
    expect(w.find('#test-ilce').exists()).toBe(true)
  })

  it('disabled prop iki seciciyi de devre disi birakir', () => {
    const w = kur({ il: 'Ankara', disabled: true })
    const [il, ilce] = seciciler(w)
    expect(il.props('disabled')).toBe(true)
    expect(ilce.props('disabled')).toBe(true)
  })

  it('required yildizi ve data-test kancalari korunur', () => {
    const w = kur({
      required: true,
      ilDataTest: 'ym-il',
      ilceDataTest: 'ym-ilce'
    })
    expect(w.findAll('.required')).toHaveLength(2)
    expect(w.find('[data-test="ym-il"]').exists()).toBe(true)
    expect(w.find('[data-test="ym-ilce"]').exists()).toBe(true)
  })

  it('filtreleme ve temizleme iki secicide de aciktir', () => {
    const w = kur()
    for (const s of seciciler(w)) {
      expect(s.props('filter')).toBe(true)
      expect(s.props('showClear')).toBe(true)
    }
  })
})
