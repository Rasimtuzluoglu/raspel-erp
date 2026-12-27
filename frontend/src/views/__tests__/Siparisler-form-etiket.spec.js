import { describe, it, expect, vi, beforeEach, afterEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import { nextTick } from 'vue'
import i18n from '../../i18n.js'

vi.mock('../../api/index.js', () => ({
  siparisAPI: {
    getAll: vi.fn(() => Promise.resolve({ data: [] })),
    create: vi.fn(() => Promise.resolve({ data: {} })),
    update: vi.fn(),
    delete: vi.fn(),
    durumGuncelle: vi.fn(),
    soforAta: vi.fn(),
    isEmriOlustur: vi.fn()
  },
  cariHesapAPI: { getAll: vi.fn(() => Promise.resolve({ data: { content: [] } })) },
  personelAPI: { getAll: vi.fn(() => Promise.resolve({ data: { content: [] } })) },
  teslimatAPI: { suruculer: vi.fn(() => Promise.resolve({ data: [] })) },
  uretimAPI: { siparistenEmir: vi.fn() },
  pdfAPI: { siparis: vi.fn() },
  sohbetEkAPI: { baglamOdasi: vi.fn() }
}))

vi.mock('../../composables/useToastBildirim.js', () => ({
  useToastBildirim: () => ({ basarili: vi.fn(), hata: vi.fn(), uyari: vi.fn() })
}))

vi.mock('primevue/useconfirm', () => ({
  useConfirm: () => ({ require: vi.fn() })
}))

vi.mock('vue-router', () => ({
  useRoute: () => ({ query: {} }),
  useRouter: () => ({ push: vi.fn() })
}))

const InputTextStub = {
  inheritAttrs: false,
  props: ['modelValue'],
  emits: ['update:modelValue'],
  template: '<input class="itext" v-bind="$attrs" :value="modelValue" @input="$emit(\'update:modelValue\', $event.target.value)">'
}
const TextareaStub = {
  inheritAttrs: false,
  props: ['modelValue'],
  emits: ['update:modelValue'],
  template: '<textarea class="ta" v-bind="$attrs" :value="modelValue" @input="$emit(\'update:modelValue\', $event.target.value)" />'
}
const DatePickerStub = {
  inheritAttrs: false,
  props: ['modelValue', 'inputId'],
  template: '<input class="dp" :id="inputId" type="text">'
}
const DropdownStub = {
  inheritAttrs: false,
  props: ['modelValue', 'inputId', 'options', 'optionLabel', 'optionValue'],
  template: '<select class="dd" :id="inputId"><option v-for="(o, i) in options || []" :key="i">{{ o[optionLabel] ?? o }}</option></select>'
}
const ButtonStub = {
  props: ['label', 'icon', 'loading'],
  emits: ['click'],
  template: '<button type="button" @click="$emit(\'click\')">{{ label }}<slot /></button>'
}
const AppDialogStub = {
  props: ['visible', 'header'],
  emits: ['update:visible'],
  template: '<div v-if="visible" class="dlg"><slot /><slot name="footer" /></div>'
}
const stubs = {
  AppDialog: AppDialogStub,
  InputText: InputTextStub,
  Textarea: TextareaStub,
  DatePicker: DatePickerStub,
  Dropdown: DropdownStub,
  Button: ButtonStub,
  AppDataTable: { props: ['value'], template: '<div class="tbl"><slot /><slot name="empty" /></div>' },
  Column: { template: '<div />' },
  EmptyState: true,
  ListeDurumu: true,
  SkeletonLoader: true,
  IkincilListeHatasi: true,
  SatirEylemleri: true,
  Tag: true
}

describe('Siparisler — form etiketleri erişilebilirlik davranışı', () => {
  let wrapper

  beforeEach(async () => {
    const Siparisler = (await import('../Siparisler.vue')).default
    wrapper = mount(Siparisler, {
      attachTo: document.body,
      global: { plugins: [i18n], stubs }
    })
    await flushPromises()
    const yeni = wrapper.findAll('button').find((b) => b.text().includes(i18n.global.t('siparisler.newTeklif')))
    await yeni.trigger('click')
    await nextTick()
  })

  afterEach(() => {
    wrapper?.unmount()
    wrapper = undefined
  })

  it('label, InputText alanına for/id ile bağlanır (tıklanınca odak hedefi doğru kontrol)', async () => {
    const label = wrapper.find('label[for="siparis-teklif-no"]')
    const input = wrapper.find('#siparis-teklif-no')
    expect(label.exists()).toBe(true)
    expect(input.exists()).toBe(true)
    expect(input.element.tagName).toBe('INPUT')
    expect(label.element.htmlFor).toBe(input.element.id)
    // jsdom label tıklamasında odak taşımadığı için bağlantının hedefi doğrulanır.
    expect(label.element.control).toBe(input.element)
    label.element.control.focus()
    await nextTick()
    expect(document.activeElement).toBe(input.element)
  })

  it('DatePicker, Dropdown ve Textarea etiketleri doğru kontrole bağlanır', async () => {
    for (const [forId, tag] of [
      ['siparis-tarih', 'INPUT'],
      ['siparis-musteri', 'SELECT'],
      ['siparis-aciklama', 'TEXTAREA']
    ]) {
      const label = wrapper.find(`label[for="${forId}"]`)
      const kontrol = wrapper.find(`#${forId}`)
      expect(label.exists(), forId).toBe(true)
      expect(kontrol.exists(), forId).toBe(true)
      expect(kontrol.element.tagName, forId).toBe(tag)
      expect(label.element.htmlFor, forId).toBe(kontrol.element.id)
      expect(label.element.control, forId).toBe(kontrol.element)
      label.element.control.focus()
      await nextTick()
      expect(document.activeElement, forId).toBe(kontrol.element)
    }
  })
})
