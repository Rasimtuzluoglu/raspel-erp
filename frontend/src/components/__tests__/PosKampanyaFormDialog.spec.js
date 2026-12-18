import { describe, it, expect } from 'vitest'
import { mount } from '@vue/test-utils'
import PosKampanyaFormDialog from '../PosKampanyaFormDialog.vue'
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
  props: ['modelValue', 'id', 'type'],
  emits: ['update:modelValue', 'blur'],
  template:
    '<input class="itext" :id="id" :value="modelValue" @input="$emit(\'update:modelValue\', $event.target.value)" @blur="$emit(\'blur\')" />'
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
const DropdownStub = {
  name: 'Dropdown',
  props: ['modelValue', 'options', 'optionLabel', 'optionValue', 'id'],
  emits: ['update:modelValue'],
  computed: {
    secenekler() {
      return this.options || []
    }
  },
  template:
    '<select class="dropdown" :value="modelValue" @change="$emit(\'update:modelValue\', $event.target.value)"><option value="">--</option><option v-for="o in secenekler" :key="String(o[optionValue])" :value="o[optionValue]">{{ o[optionLabel] }}</option></select>'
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
  Dropdown: DropdownStub,
  DatePicker: DatePickerStub,
  InputSwitch: InputSwitchStub,
  Button: ButtonStub
}

const stoklar = [
  { id: 11, ad: 'Vida M8' },
  { id: 12, ad: 'Somun M8' }
]

const kur = (props = {}) =>
  mount(PosKampanyaFormDialog, {
    props: { visible: true, kampanya: null, stoklar, kaydediliyor: false, hata: '', ...props },
    global: { plugins: [i18n], stubs }
  })

const alan = (w, etiket) => {
  const ff = w.findAll('.ff').find((x) => x.find('.ff-label').text() === etiket)
  if (!ff) throw new Error(`alan bulunamadi: ${etiket}`)
  return ff
}
const ffFind = (w, etiket, secici) => alan(w, etiket).find(secici)
const hataVar = (w, etiket) => alan(w, etiket).find('.ff-error').exists()
const kaydet = async (w) => {
  await w.find('[data-test="pos-kampanya-kaydet"]').trigger('click')
}
const sonPayload = (w) => w.emitted('kaydet')?.at(-1)?.[0]

describe('PosKampanyaFormDialog — yeni kampanya', () => {
  it('varsayilanlar: YUZDE / TUM_SEPET; gecerli yuzde kampanyasi gonderir', async () => {
    const w = kur()
    await ffFind(w, i18n.global.t('posKampanyalar.kampanyaAdi'), '.itext').setValue('  Hafta Sonu  ')
    await ffFind(w, i18n.global.t('posKampanyalar.yuzdeDegeri'), '.num').setValue('10')
    await kaydet(w)
    expect(w.emitted('kaydet')).toHaveLength(1)
    const p = sonPayload(w)
    expect(p).toEqual({
      ad: 'Hafta Sonu',
      aciklama: null,
      tur: 'YUZDE',
      kapsamTuru: 'TUM_SEPET',
      hedefDeger: null,
      deger: 10,
      alAdet: null,
      odeAdet: null,
      minTutar: null,
      minAdet: null,
      maksimumIndirim: null,
      kuponKodu: null,
      oncelik: 100,
      birlesebilir: true,
      gecerliBaslangic: null,
      gecerliBitis: null,
      aktif: true
    })
    expect('hedefAd' in p).toBe(false)
  })

  it('ad bosken veya yuzde 100 ustuyken gonderilmez ve hata gosterilir', async () => {
    const w = kur()
    await ffFind(w, i18n.global.t('posKampanyalar.yuzdeDegeri'), '.num').setValue('120')
    await kaydet(w)
    expect(w.emitted('kaydet')).toBeFalsy()
    expect(hataVar(w, i18n.global.t('posKampanyalar.kampanyaAdi'))).toBe(true)
    expect(hataVar(w, i18n.global.t('posKampanyalar.yuzdeDegeri'))).toBe(true)
  })

  it('TUTAR turunde tutar alani gorunur, pozitif tutar gonderilir', async () => {
    const w = kur()
    await ffFind(w, i18n.global.t('posKampanyalar.kampanyaAdi'), '.itext').setValue('Sabit')
    await ffFind(w, i18n.global.t('posKampanyalar.tur'), '.dropdown').setValue('TUTAR')
    expect(
      w.findAll('.ff').some((x) => x.find('.ff-label').text() === i18n.global.t('posKampanyalar.tutarDegeri'))
    ).toBe(true)
    await ffFind(w, i18n.global.t('posKampanyalar.tutarDegeri'), '.num').setValue('0')
    await kaydet(w)
    expect(w.emitted('kaydet')).toBeFalsy()
    await ffFind(w, i18n.global.t('posKampanyalar.tutarDegeri'), '.num').setValue('25.5')
    await kaydet(w)
    expect(sonPayload(w).deger).toBe(25.5)
    expect(sonPayload(w).tur).toBe('TUTAR')
  })

  it('AL_X_ODE_Y: al/ode alanlari gorunur; gecersiz (ode >= al) engellenir', async () => {
    const w = kur()
    await ffFind(w, i18n.global.t('posKampanyalar.kampanyaAdi'), '.itext').setValue('3 al 2 ode')
    await ffFind(w, i18n.global.t('posKampanyalar.tur'), '.dropdown').setValue('AL_X_ODE_Y')
    const alEtiket = i18n.global.t('posKampanyalar.alAdet')
    const odeEtiket = i18n.global.t('posKampanyalar.odeAdet')
    await ffFind(w, odeEtiket, '.num').setValue('3')
    await kaydet(w)
    expect(w.emitted('kaydet')).toBeFalsy()
    expect(hataVar(w, alEtiket)).toBe(true)
    await ffFind(w, alEtiket, '.num').setValue('3')
    await ffFind(w, odeEtiket, '.num').setValue('2')
    await kaydet(w)
    const p = sonPayload(w)
    expect(p.tur).toBe('AL_X_ODE_Y')
    expect(p.alAdet).toBe(3)
    expect(p.odeAdet).toBe(2)
    expect(p.deger).toBeNull()
  })

  it('URUN kapsaminda hedef urun zorunlu, secilince stok id metin olarak gider', async () => {
    const w = kur()
    await ffFind(w, i18n.global.t('posKampanyalar.kampanyaAdi'), '.itext').setValue('Urun kampanyasi')
    await ffFind(w, i18n.global.t('posKampanyalar.yuzdeDegeri'), '.num').setValue('5')
    await ffFind(w, i18n.global.t('posKampanyalar.kapsam'), '.dropdown').setValue('URUN')
    await kaydet(w)
    expect(w.emitted('kaydet')).toBeFalsy()
    expect(hataVar(w, i18n.global.t('posKampanyalar.hedef'))).toBe(true)
    await ffFind(w, i18n.global.t('posKampanyalar.hedef'), '.dropdown').setValue('11')
    await kaydet(w)
    expect(sonPayload(w).hedefDeger).toBe('11')
    expect(sonPayload(w).kapsamTuru).toBe('URUN')
  })

  it('KATEGORI kapsaminda hedef metin alani gorunur ve gonderilir', async () => {
    const w = kur()
    await ffFind(w, i18n.global.t('posKampanyalar.kampanyaAdi'), '.itext').setValue('Kategori')
    await ffFind(w, i18n.global.t('posKampanyalar.yuzdeDegeri'), '.num').setValue('5')
    await ffFind(w, i18n.global.t('posKampanyalar.kapsam'), '.dropdown').setValue('KATEGORI')
    await ffFind(w, i18n.global.t('posKampanyalar.hedefKategori'), '.itext').setValue('  Icecek ')
    await kaydet(w)
    expect(sonPayload(w).hedefDeger).toBe('Icecek')
  })

  it('kupon kodu buyuk harfe cevrilir; gecersiz karakter reddedilir', async () => {
    const w = kur()
    await ffFind(w, i18n.global.t('posKampanyalar.kampanyaAdi'), '.itext').setValue('Kupon')
    await ffFind(w, i18n.global.t('posKampanyalar.yuzdeDegeri'), '.num').setValue('5')
    const kupon = ffFind(w, i18n.global.t('posKampanyalar.kuponKodu'), '.itext')
    await kupon.setValue('kod 1!')
    await kaydet(w)
    expect(w.emitted('kaydet')).toBeFalsy()
    expect(hataVar(w, i18n.global.t('posKampanyalar.kuponKodu'))).toBe(true)
    await kupon.setValue('kod_1')
    await kupon.trigger('blur')
    await kaydet(w)
    expect(sonPayload(w).kuponKodu).toBe('KOD_1')
  })

  it('tarih sirasi gecersizse engellenir; gecerli tarihler yyyy-MM-dd gider', async () => {
    const w = kur()
    await ffFind(w, i18n.global.t('posKampanyalar.kampanyaAdi'), '.itext').setValue('Tarihli')
    await ffFind(w, i18n.global.t('posKampanyalar.yuzdeDegeri'), '.num').setValue('5')
    const tarihler = w.findAll('.datepicker')
    await tarihler[0].setValue('2026-12-31')
    await tarihler[1].setValue('2026-12-01')
    await kaydet(w)
    expect(w.emitted('kaydet')).toBeFalsy()
    expect(hataVar(w, i18n.global.t('posKampanyalar.gecerliBaslangic'))).toBe(true)
    await tarihler[1].setValue('2027-01-31')
    await kaydet(w)
    expect(sonPayload(w).gecerliBaslangic).toBe('2026-12-31')
    expect(sonPayload(w).gecerliBitis).toBe('2027-01-31')
  })

  it('birlesebilir / aktif anahtarlari ve aciklama gonderilir', async () => {
    const w = kur()
    await ffFind(w, i18n.global.t('posKampanyalar.kampanyaAdi'), '.itext').setValue('Bayrak')
    await ffFind(w, i18n.global.t('posKampanyalar.yuzdeDegeri'), '.num').setValue('5')
    const anahtarlar = w.findAll('.switch')
    await anahtarlar[0].setValue(false)
    await anahtarlar[1].setValue(false)
    await ffFind(w, i18n.global.t('posKampanyalar.aciklama'), '.itext').setValue('Not')
    await kaydet(w)
    expect(sonPayload(w)).toMatchObject({
      birlesebilir: false,
      aktif: false,
      aciklama: 'Not'
    })
  })

  it('kaydediliyor iken ikinci kez gonderilmez', async () => {
    const w = kur({ kaydediliyor: true })
    await kaydet(w)
    expect(w.emitted('kaydet')).toBeFalsy()
  })
})

describe('PosKampanyaFormDialog — duzenleme', () => {
  const mevcut = {
    id: 7,
    ad: 'Mevcut Kampanya',
    aciklama: 'Aciklama',
    tur: 'TUTAR',
    kapsamTuru: 'URUN',
    hedefDeger: '12',
    hedefAd: 'Somun M8',
    deger: 15,
    alAdet: null,
    odeAdet: null,
    minTutar: 100,
    minAdet: 2,
    maksimumIndirim: 50,
    kuponKodu: 'KUPON1',
    oncelik: 200,
    birlesebilir: false,
    gecerliBaslangic: '2026-12-01',
    gecerliBitis: '2026-12-31',
    aktif: true
  }

  it('mevcut degerlerle doldurulur ve guncelleme payloadi uretilir', async () => {
    const w = kur({ kampanya: mevcut })
    expect(w.find('.hd').text()).toBe(i18n.global.t('posKampanyalar.duzenle'))
    const ad = ffFind(w, i18n.global.t('posKampanyalar.kampanyaAdi'), '.itext')
    expect(ad.element.value).toBe('Mevcut Kampanya')
    const hedef = ffFind(w, i18n.global.t('posKampanyalar.hedef'), '.dropdown')
    expect(String(hedef.element.value)).toBe('12')

    await kaydet(w)
    const p = sonPayload(w)
    expect(p.ad).toBe('Mevcut Kampanya')
    expect(p.kapsamTuru).toBe('URUN')
    expect(p.hedefDeger).toBe('12')
    expect(p.deger).toBe(15)
    expect(p.kuponKodu).toBe('KUPON1')
    expect(p.oncelik).toBe(200)
    expect(p.birlesebilir).toBe(false)
    expect(p.gecerliBaslangic).toBe('2026-12-01')
    expect(p.gecerliBitis).toBe('2026-12-31')
  })

  it('sunucu hatasi props ile gosterilir', () => {
    const w = kur({ kampanya: mevcut, hata: 'Bu kupon kodu zaten kullaniliyor' })
    expect(w.find('.form-hata').text()).toContain('Bu kupon kodu zaten kullaniliyor')
  })
})
