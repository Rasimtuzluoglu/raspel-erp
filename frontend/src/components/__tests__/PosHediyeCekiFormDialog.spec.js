import { describe, it, expect } from 'vitest'
import { mount } from '@vue/test-utils'
import PosHediyeCekiFormDialog from '../PosHediyeCekiFormDialog.vue'
import i18n from '../../i18n.js'

const DialogStub = {
  name: 'AppDialog',
  props: ['visible', 'header', 'modal', 'size', 'closable'],
  emits: ['update:visible'],
  template:
    '<div v-if="visible" class="dlg"><div class="hd">{{ header }}</div><slot /><div class="ftr"><slot name="footer" /></div></div>'
}
const FormFieldStub = {
  name: 'FormField',
  props: ['label', 'error', 'hint', 'required', 'group'],
  template:
    '<div class="ff"><span class="ff-label">{{ label }}</span><slot :id="\'f-\' + label" :etiket-id="\'l-\' + label" :hatali="!!error" :hata-id="\'e-\' + label" :ipucu-id="\'i-\' + label" /><small v-if="error" class="ff-error">{{ error }}</small></div>'
}
const InputTextStub = {
  name: 'InputText',
  props: ['modelValue', 'id'],
  emits: ['update:modelValue'],
  template:
    '<input class="itext" :id="id" :value="modelValue" @input="$emit(\'update:modelValue\', $event.target.value)" />'
}
const TextareaStub = {
  name: 'Textarea',
  props: ['modelValue', 'id'],
  emits: ['update:modelValue'],
  template:
    '<textarea class="itext" :id="id" :value="modelValue" @input="$emit(\'update:modelValue\', $event.target.value)" />'
}
const InputNumberStub = {
  name: 'InputNumber',
  props: ['modelValue', 'inputId'],
  emits: ['update:modelValue'],
  template:
    '<input class="num" :value="modelValue == null ? \'\' : modelValue" @input="$emit(\'update:modelValue\', $event.target.value === \'\' ? null : Number($event.target.value))" />'
}
const DatePickerStub = {
  name: 'DatePicker',
  props: ['modelValue', 'inputId'],
  emits: ['update:modelValue'],
  template:
    '<input class="datepicker" type="date" :value="modelValue instanceof Date ? modelValue.toISOString().slice(0, 10) : (modelValue || \'\')" @input="$emit(\'update:modelValue\', $event.target.value || null)" />'
}
const InputSwitchStub = {
  name: 'InputSwitch',
  props: ['modelValue'],
  emits: ['update:modelValue'],
  template:
    '<input class="switch" type="checkbox" :checked="!!modelValue" @change="$emit(\'update:modelValue\', $event.target.checked)" />'
}
const ButtonStub = {
  name: 'Button',
  props: ['label', 'icon', 'loading', 'disabled'],
  emits: ['click'],
  template:
    '<button type="button" :disabled="disabled || loading" @click="$emit(\'click\')">{{ label }}</button>'
}

const stubs = {
  AppDialog: DialogStub,
  FormField: FormFieldStub,
  InputText: InputTextStub,
  Textarea: TextareaStub,
  InputNumber: InputNumberStub,
  DatePicker: DatePickerStub,
  InputSwitch: InputSwitchStub,
  Button: ButtonStub
}

const kur = (props = {}) =>
  mount(PosHediyeCekiFormDialog, {
    props: { visible: true, hediyeCeki: null, kaydediliyor: false, hata: '', ...props },
    global: { plugins: [i18n], stubs }
  })

const alan = (w, etiket) => w.findAll('.ff').find((x) => x.find('.ff-label').text() === etiket)
const ffFind = (w, etiket, secici) => alan(w, etiket).find(secici)
const hataVar = (w, etiket) => alan(w, etiket).find('.ff-error').exists()
const kaydet = async (w) => w.find('[data-test="pos-hediye-ceki-kaydet"]').trigger('click')
const sonPayload = (w) => w.emitted('kaydet')?.at(-1)?.[0]

describe('PosHediyeCekiFormDialog — olusturma', () => {
  it('kod opsiyoneldir; tutar 0 veya bos ise gonderilmez', async () => {
    const w = kur()
    expect(w.find('.hd').text()).toBe(i18n.global.t('posKampanyalar.yeniHediyeCeki'))
    await kaydet(w)
    expect(w.emitted('kaydet')).toBeFalsy()
    expect(hataVar(w, i18n.global.t('posKampanyalar.tutar'))).toBe(true)

    await ffFind(w, i18n.global.t('posKampanyalar.tutar'), '.num').setValue('0')
    await kaydet(w)
    expect(w.emitted('kaydet')).toBeFalsy()
  })

  it('gecerli tutar ile kod bosken kod null gider', async () => {
    const w = kur()
    await ffFind(w, i18n.global.t('posKampanyalar.tutar'), '.num').setValue('75.5')
    await kaydet(w)
    expect(sonPayload(w)).toEqual({
      kod: null,
      tutar: 75.5,
      gecerliBaslangic: null,
      gecerliBitis: null,
      aciklama: null,
      aktif: true
    })
  })

  it('kod buyuk harfe cevrilir, aciklama/tarihler ve aktif gonderilir', async () => {
    const w = kur()
    await ffFind(w, i18n.global.t('posKampanyalar.hediyeCekiKodu'), '.itext').setValue(' cek-abc ')
    await ffFind(w, i18n.global.t('posKampanyalar.tutar'), '.num').setValue('100')
    const tarihler = w.findAll('.datepicker')
    await tarihler[0].setValue('2026-12-01')
    await tarihler[1].setValue('2026-12-31')
    await ffFind(w, i18n.global.t('posKampanyalar.aciklama'), '.itext').setValue(' Kampanya hediyesi ')
    await w.find('.switch').setValue(false)
    await kaydet(w)
    expect(sonPayload(w)).toEqual({
      kod: 'CEK-ABC',
      tutar: 100,
      gecerliBaslangic: '2026-12-01',
      gecerliBitis: '2026-12-31',
      aciklama: 'Kampanya hediyesi',
      aktif: false
    })
  })

  it('tarih sirasi gecersizse engellenir', async () => {
    const w = kur()
    await ffFind(w, i18n.global.t('posKampanyalar.tutar'), '.num').setValue('50')
    const tarihler = w.findAll('.datepicker')
    await tarihler[0].setValue('2026-12-31')
    await tarihler[1].setValue('2026-12-01')
    await kaydet(w)
    expect(w.emitted('kaydet')).toBeFalsy()
    expect(hataVar(w, i18n.global.t('posKampanyalar.gecerliBaslangic'))).toBe(true)
  })

  it('kaydediliyor iken gonderilmez, hata props gosterilir', async () => {
    const w = kur({ kaydediliyor: true, hata: 'Bu kod zaten kullaniliyor' })
    await kaydet(w)
    expect(w.emitted('kaydet')).toBeFalsy()
    expect(w.find('.form-hata').text()).toContain('Bu kod zaten kullaniliyor')
  })
})

describe('PosHediyeCekiFormDialog — duzenleme', () => {
  const mevcut = {
    id: 5,
    kod: 'CEK-123',
    tutar: 100,
    kalanTutar: 60,
    gecerliBaslangic: '2026-12-01',
    gecerliBitis: '2026-12-31',
    aktif: true,
    aciklama: 'Eski aciklama'
  }

  it('tutar/kod alanlari gizlenir, bilgi olarak gosterilir; yalniz izinli alanlar gonderilir', async () => {
    const w = kur({ hediyeCeki: mevcut })
    expect(w.find('.hd').text()).toBe(i18n.global.t('posKampanyalar.hediyeCekiDuzenle'))
    // Kod ve tutar inputlari yok; yalniz aciklama textarea'si (.itext) kalir.
    expect(w.findAll('.itext')).toHaveLength(1)
    expect(w.findAll('.num')).toHaveLength(0)
    const bilgiler = w.findAll('.hediye-bilgi').map((x) => x.text())
    expect(bilgiler.join(' ')).toContain('CEK-123')
    expect(bilgiler.join(' ')).toContain('100,00')
    expect(bilgiler.join(' ')).toContain('60,00')

    await kaydet(w)
    expect(sonPayload(w)).toEqual({
      aktif: true,
      aciklama: 'Eski aciklama',
      gecerliBaslangic: '2026-12-01',
      gecerliBitis: '2026-12-31'
    })
    expect('tutar' in sonPayload(w)).toBe(false)
    expect('kod' in sonPayload(w)).toBe(false)
  })

  it('aciklama bosaltilinca bos string gonderilir (backend temizler); aktif degistirilebilir', async () => {
    const w = kur({ hediyeCeki: mevcut })
    await w.find('.itext').setValue('')
    await w.find('.switch').setValue(false)
    await kaydet(w)
    expect(sonPayload(w)).toMatchObject({ aktif: false, aciklama: '' })
  })
})
