import { describe, it, expect } from 'vitest'
import { mount } from '@vue/test-utils'
import OdemeTenderListesi from '../OdemeTenderListesi.vue'
import i18n from '../../i18n.js'

const DropdownStub = {
  name: 'Dropdown',
  props: ['modelValue', 'options'],
  emits: ['update:modelValue'],
  template: '<select class="dropdown" :value="modelValue" @change="$emit(\'update:modelValue\', $event.target.value)"><option v-for="o in options || []" :key="o.id ?? o.value" :value="o.id ?? o.value">{{ o.ad ?? o.label }}</option></select>'
}
const InputNumberStub = {
  name: 'InputNumber',
  props: ['modelValue'],
  emits: ['update:modelValue'],
  template: '<input class="input-number" :value="modelValue" @input="$emit(\'update:modelValue\', Number($event.target.value))" />'
}

const kur = (props = {}) =>
  mount(OdemeTenderListesi, {
    props: {
      tenderler: [
        { id: 'a', odemeYontemi: 'NAKIT', tutar: 100, kasaId: null, bankaId: null, posTerminaliId: null }
      ],
      hedefToplam: 250,
      kalan: 150,
      fazla: 0,
      musteriVar: true,
      kasalar: [{ id: 1, ad: 'Merkez' }],
      bankalar: [{ id: 2, ad: 'Ziraat' }],
      posTerminalleri: [{ id: 3, ad: 'POS 1' }],
      ...props
    },
    global: {
      plugins: [i18n],
      stubs: { Dropdown: DropdownStub, InputNumber: InputNumberStub }
    }
  })

describe('OdemeTenderListesi', () => {
  it('tender satirlarini ve kalan tutari gosterir', () => {
    const w = kur()
    expect(w.findAll('[data-test="tender-satir"]')).toHaveLength(1)
    expect(w.find('[data-test="tender-kalan"]').text()).toContain('150')
  })

  it('odeme ekle ve kilan aktar olaylarini yayar', async () => {
    const w = kur()
    await w.find('[data-test="tender-ekle"]').trigger('click')
    await w.find('[data-test="tender-kalan-aktar"]').trigger('click')
    expect(w.emitted('ekle')).toHaveLength(1)
    expect(w.emitted('kalan-aktar')[0]).toEqual(['a'])
  })

  it('sil olayini satir id ile yayar', async () => {
    const w = kur()
    await w.find('[data-test="tender-sil"]').trigger('click')
    expect(w.emitted('sil')[0]).toEqual(['a'])
  })

  it('tutar degisimi guncelle olayini yayar', async () => {
    const w = kur()
    await w.find('[data-test="tender-tutar"]').setValue('50')
    expect(w.emitted('guncelle')[0]).toEqual(['a', { tutar: 50 }])
  })

  it('musteri yoksa VERESIYE yontemi seceneklerde yer almaz', () => {
    const w = kur({ musteriVar: false })
    const secenekler = w.findAll('.tender-yontem option').map((o) => o.element.value)
    expect(secenekler).not.toContain('VERESIYE')
  })

  it('fazla tutar uyarisi gosterilir', () => {
    const w = kur({ fazla: 25, kalan: 0 })
    expect(w.find('[data-test="tender-fazla"]').text()).toContain('25')
  })
})
