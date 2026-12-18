import { describe, it, expect, beforeEach, vi } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import { h } from 'vue'

const { toastMock, confirmMock, authState } = vi.hoisted(() => ({
  toastMock: { basarili: vi.fn(), hata: vi.fn(), uyari: vi.fn() },
  confirmMock: { require: vi.fn() },
  authState: { kullanici: { role: 'ADMIN' } }
}))

vi.mock('../../api/index.js', () => ({
  posKampanyaAPI: {
    getAll: vi.fn(),
    create: vi.fn(),
    update: vi.fn(),
    delete: vi.fn(),
    ayarlarGet: vi.fn(),
    ayarlarUpdate: vi.fn(),
    hediyeCekleriGetAll: vi.fn(),
    hediyeCekiOlustur: vi.fn(),
    hediyeCekiGuncelle: vi.fn()
  },
  stokAPI: { getAll: vi.fn() }
}))

vi.mock('../../composables/useToastBildirim.js', () => ({
  useToastBildirim: () => toastMock
}))

vi.mock('primevue/useconfirm', () => ({
  useConfirm: () => confirmMock
}))

vi.mock('../../stores/authStore.js', () => ({
  useAuthStore: () => authState
}))

import { posKampanyaAPI, stokAPI } from '../../api/index.js'
import i18n from '../../i18n.js'
import PosKampanyalar from '../PosKampanyalar.vue'

// ---- PrimeVue / global bilesen stub'lari ----
const PageHeaderStub = {
  name: 'PageHeader',
  props: ['title', 'icon'],
  template: '<div class="ph"><span class="ph-title">{{ title }}</span><slot name="actions" /></div>'
}
const MessageStub = { name: 'Message', template: '<div class="msg"><slot /></div>' }
const AppSegmentStub = {
  name: 'AppSegment',
  props: ['modelValue', 'options'],
  emits: ['update:modelValue'],
  template:
    '<div class="seg"><button v-for="o in options" :key="o.value" type="button" class="seg-btn" :data-seg="o.value" @click="$emit(\'update:modelValue\', o.value)">{{ o.label }}</button></div>'
}
const ListeDurumuStub = {
  name: 'ListeDurumu',
  props: ['yukleniyor', 'hata', 'bos', 'yenidenDene'],
  template:
    '<div class="liste-durumu" :data-yukleniyor="String(yukleniyor)" :data-hata="hata || \'\'"></div>'
}
const EmptyStateStub = {
  name: 'EmptyState',
  props: ['message', 'actionLabel'],
  emits: ['action'],
  template: '<div class="empty"><span>{{ message }}</span></div>'
}
const TagStub = {
  name: 'Tag',
  props: ['value', 'severity'],
  template: '<span class="tag" :data-severity="severity">{{ value }}</span>'
}
const ButtonStub = {
  name: 'Button',
  props: ['label', 'icon', 'loading', 'disabled'],
  emits: ['click'],
  template:
    '<button type="button" :disabled="disabled || loading" @click="$emit(\'click\')">{{ label }}<slot /></button>'
}
const FormFieldStub = {
  name: 'FormField',
  props: ['label', 'error', 'hint', 'required'],
  template:
    '<div class="ff"><span class="ff-label">{{ label }}</span><slot :id="\'f-\' + label" :etiket-id="\'l-\' + label" :hatali="!!error" :hata-id="\'e-\' + label" :ipucu-id="\'i-\' + label" /><small v-if="error" class="ff-error">{{ error }}</small></div>'
}
const InputNumberStub = {
  name: 'InputNumber',
  props: ['modelValue', 'inputId', 'disabled'],
  emits: ['update:modelValue'],
  template:
    '<input class="num-input" :value="modelValue == null ? \'\' : modelValue" :disabled="disabled" @input="$emit(\'update:modelValue\', $event.target.value === \'\' ? null : Number($event.target.value))" />'
}
const ColumnStub = { name: 'Column', render: () => null }
const DataTableStub = {
  name: 'DataTable',
  props: { value: { type: Array, default: () => [] } },
  setup(props, { slots }) {
    return () => {
      const kolonlar = (slots.default?.() || []).filter(
        (v) => v && v.type && v.type.name === 'Column'
      )
      if (!props.value.length) {
        return h('div', { class: 'dt' }, [h('div', { class: 'dt-empty' }, slots.empty?.())])
      }
      return h(
        'div',
        { class: 'dt' },
        props.value.map((satir, i) =>
          h(
            'div',
            { class: 'dt-row', key: satir.id ?? i },
            kolonlar.map((kolon, j) => {
              const govde = kolon.children && kolon.children.body
              const icerik = govde
                ? govde({ data: satir })
                : String(satir[kolon.props?.field] ?? '')
              return h('div', { class: 'dt-cell', key: j }, icerik)
            })
          )
        )
      )
    }
  }
}
const KampanyaDialogStub = {
  name: 'PosKampanyaFormDialog',
  props: ['visible', 'kampanya', 'stoklar', 'kaydediliyor', 'hata'],
  emits: ['update:visible', 'kaydet'],
  template: '<div v-if="visible" class="kampanya-form-dialog"></div>'
}
const HediyeDialogStub = {
  name: 'PosHediyeCekiFormDialog',
  props: ['visible', 'hediyeCeki', 'kaydediliyor', 'hata'],
  emits: ['update:visible', 'kaydet'],
  template: '<div v-if="visible" class="hediye-form-dialog"></div>'
}

const stubs = {
  PageHeader: PageHeaderStub,
  Message: MessageStub,
  AppSegment: AppSegmentStub,
  ListeDurumu: ListeDurumuStub,
  EmptyState: EmptyStateStub,
  Tag: TagStub,
  Button: ButtonStub,
  FormField: FormFieldStub,
  InputNumber: InputNumberStub,
  Column: ColumnStub,
  DataTable: DataTableStub,
  PosKampanyaFormDialog: KampanyaDialogStub,
  PosHediyeCekiFormDialog: HediyeDialogStub
}

const ornekKampanya = (ek = {}) => ({
  id: 1,
  ad: '3 Al 2 Ode',
  aciklama: 'Kampanya aciklamasi',
  tur: 'AL_X_ODE_Y',
  kapsamTuru: 'TUM_SEPET',
  hedefDeger: null,
  hedefAd: null,
  deger: null,
  alAdet: 3,
  odeAdet: 2,
  minTutar: 100,
  minAdet: null,
  maksimumIndirim: 50,
  kuponKodu: 'UCAL2ODE',
  oncelik: 100,
  birlesebilir: false,
  gecerliBaslangic: '2026-12-01',
  gecerliBitis: '2026-12-31',
  aktif: true,
  ...ek
})

const ornekCek = (ek = {}) => ({
  id: 5,
  kod: 'CEK-123',
  tutar: 100,
  kalanTutar: 60,
  gecerliBaslangic: null,
  gecerliBitis: null,
  aktif: true,
  aciklama: 'Hediye',
  ...ek
})

const kur = () =>
  mount(PosKampanyalar, {
    global: { plugins: [i18n], stubs }
  })

beforeEach(() => {
  vi.clearAllMocks()
  authState.kullanici = { role: 'ADMIN' }
  posKampanyaAPI.getAll.mockResolvedValue({ data: [ornekKampanya()] })
  posKampanyaAPI.hediyeCekleriGetAll.mockResolvedValue({ data: [ornekCek()] })
  posKampanyaAPI.ayarlarGet.mockResolvedValue({
    data: { yoneticiOnayEsigiTutar: 100, yoneticiOnayEsigiYuzde: 20, iadeOnayEsigiTutar: 1000 }
  })
  posKampanyaAPI.create.mockResolvedValue({ data: ornekKampanya({ id: 2 }) })
  posKampanyaAPI.update.mockResolvedValue({ data: ornekKampanya() })
  posKampanyaAPI.delete.mockResolvedValue({})
  posKampanyaAPI.ayarlarUpdate.mockResolvedValue({
    data: { yoneticiOnayEsigiTutar: 250, yoneticiOnayEsigiYuzde: 15, iadeOnayEsigiTutar: 750 }
  })
  posKampanyaAPI.hediyeCekiOlustur.mockResolvedValue({ data: ornekCek({ id: 6 }) })
  posKampanyaAPI.hediyeCekiGuncelle.mockResolvedValue({ data: ornekCek() })
  stokAPI.getAll.mockResolvedValue({ data: { content: [{ id: 11, ad: 'Vida M8' }] } })
})

describe('PosKampanyalar — yukleme ve sekmeler', () => {
  it('acilista kampanyalar, hediye cekleri, ayarlar ve stoklar yuklenir', async () => {
    const w = kur()
    await flushPromises()
    expect(posKampanyaAPI.getAll).toHaveBeenCalledTimes(1)
    expect(posKampanyaAPI.hediyeCekleriGetAll).toHaveBeenCalledTimes(1)
    expect(posKampanyaAPI.ayarlarGet).toHaveBeenCalledTimes(1)
    expect(stokAPI.getAll).toHaveBeenCalledWith({ size: 500 })
    expect(w.find('.ph-title').text()).toBe(i18n.global.t('posKampanyalar.title'))
    expect(w.findAll('.seg-btn')).toHaveLength(3)
  })

  it('ADMIN yeni kampanya ve satir aksiyonlarini gorur; USER gormez', async () => {
    const admin = kur()
    await flushPromises()
    expect(admin.find('[data-test="pos-yeni-kampanya"]').exists()).toBe(true)
    expect(admin.findAll('.islem-butonlari')).toHaveLength(1)

    authState.kullanici = { role: 'USER' }
    const kullanici = kur()
    await flushPromises()
    expect(kullanici.find('[data-test="pos-yeni-kampanya"]').exists()).toBe(false)
    expect(kullanici.findAll('.islem-butonlari')).toHaveLength(0)
  })

  it('yukleme hatasinda ListeDurumu hata alir ve toast gosterilir', async () => {
    posKampanyaAPI.getAll.mockRejectedValue({ response: { data: { message: 'boom' } } })
    const w = kur()
    await flushPromises()
    expect(w.find('.liste-durumu').attributes('data-hata')).toBe('boom')
    expect(toastMock.hata).toHaveBeenCalled()
  })

  it('bos listede EmptyState gosterilir', async () => {
    posKampanyaAPI.getAll.mockResolvedValue({ data: [] })
    const w = kur()
    await flushPromises()
    expect(w.find('.empty').text()).toBe(i18n.global.t('posKampanyalar.empty'))
  })
})

describe('PosKampanyalar — kampanya tablosu ve CRUD', () => {
  it('kampanya satiri ad, tur, deger, kapsam, kosullar, kupon ve durumu gosterir', async () => {
    const w = kur()
    await flushPromises()
    const satir = w.find('.dt-row')
    expect(satir.text()).toContain('3 Al 2 Ode')
    expect(satir.text()).toContain(i18n.global.t('posKampanyalar.turAlXOdeY'))
    expect(satir.text()).toContain(
      i18n.global.t('posKampanyalar.alXOdeY', { al: 3, ode: 2 })
    )
    expect(satir.text()).toContain(i18n.global.t('posKampanyalar.kapsamTumSepet'))
    expect(satir.text()).toContain('UCAL2ODE')
    expect(satir.text()).toContain(i18n.global.t('posKampanyalar.birlesmez'))
    expect(satir.text()).toContain(i18n.global.t('posKampanyalar.aktif'))
    expect(satir.findAll('.tag').length).toBeGreaterThanOrEqual(3)
  })

  it('yuzde/tutar kampanyalarinda deger ozeti dogru bicimlenir', async () => {
    posKampanyaAPI.getAll.mockResolvedValue({
      data: [
        ornekKampanya({ id: 1, ad: 'Yuzde', tur: 'YUZDE', deger: 10, alAdet: null, odeAdet: null }),
        ornekKampanya({ id: 2, ad: 'Tutar', tur: 'TUTAR', deger: 25.5, alAdet: null, odeAdet: null }),
        ornekKampanya({
          id: 3,
          ad: 'Urun',
          kapsamTuru: 'URUN',
          hedefDeger: '11',
          hedefAd: 'Vida M8',
          gecerliBaslangic: null,
          gecerliBitis: null
        })
      ]
    })
    const w = kur()
    await flushPromises()
    const satirlar = w.findAll('.dt-row').map((r) => r.text())
    expect(satirlar[0]).toContain('%10')
    expect(satirlar[1]).toContain('25,50')
    expect(satirlar[2]).toContain('Vida M8')
    expect(satirlar[2]).toContain(i18n.global.t('posKampanyalar.sinirsiz'))
  })

  it('yeni kampanya olusturma dialogdan gelen payload ile API cagirir ve listeyi tazeler', async () => {
    const w = kur()
    await flushPromises()
    await w.find('[data-test="pos-yeni-kampanya"]').trigger('click')
    const dialog = w.findComponent(KampanyaDialogStub)
    expect(dialog.props('visible')).toBe(true)
    const payload = {
      ad: 'Yeni',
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
      aktif: true,
      aciklama: null
    }
    dialog.vm.$emit('kaydet', payload)
    await flushPromises()
    expect(posKampanyaAPI.create).toHaveBeenCalledWith(payload)
    expect(posKampanyaAPI.getAll).toHaveBeenCalledTimes(2)
    expect(toastMock.basarili).toHaveBeenCalledWith(i18n.global.t('posKampanyalar.kaydedildi'))
  })

  it('duzenleme ve kaydetme hatasi dialogda gosterilir', async () => {
    posKampanyaAPI.getAll.mockResolvedValue({ data: [ornekKampanya()] })
    posKampanyaAPI.update.mockRejectedValue({ response: { data: { message: 'Kayit gecersiz' } } })
    const w = kur()
    await flushPromises()
    await w.find('.islem-butonlari button').trigger('click')
    const dialog = w.findComponent(KampanyaDialogStub)
    expect(dialog.props('kampanya').id).toBe(1)
    dialog.vm.$emit('kaydet', { ad: 'Guncel' })
    await flushPromises()
    expect(posKampanyaAPI.update).toHaveBeenCalledWith(1, { ad: 'Guncel' })
    expect(w.findComponent(KampanyaDialogStub).props('hata')).toBe('Kayit gecersiz')
    expect(toastMock.basarili).not.toHaveBeenCalled()
  })

  it('silme onayi sonrasi delete cagrilir ve basari bildirimi gosterilir', async () => {
    const w = kur()
    await flushPromises()
    const silBtn = w.findAll('.islem-butonlari button')[1]
    await silBtn.trigger('click')
    expect(confirmMock.require).toHaveBeenCalledTimes(1)
    const secenekler = confirmMock.require.mock.calls[0][0]
    expect(secenekler.acceptLabel).toBe(i18n.global.t('common.evetSil'))
    await secenekler.accept()
    await flushPromises()
    expect(posKampanyaAPI.delete).toHaveBeenCalledWith(1)
    expect(toastMock.basarili).toHaveBeenCalledWith(i18n.global.t('posKampanyalar.silindi'))
  })

  it('silme hatasinda toast hata gosterilir', async () => {
    posKampanyaAPI.delete.mockRejectedValue({ response: { data: { message: 'kullaniliyor' } } })
    const w = kur()
    await flushPromises()
    await w.findAll('.islem-butonlari button')[1].trigger('click')
    const secenekler = confirmMock.require.mock.calls[0][0]
    await secenekler.accept()
    await flushPromises()
    expect(toastMock.hata).toHaveBeenCalledWith('kullaniliyor')
  })
})

describe('PosKampanyalar — hediye cekleri sekmesi', () => {
  it('hediye cekleri kullanilan ve kalan tutarlari gosterir, duzenleme dialogunu acar', async () => {
    const w = kur()
    await flushPromises()
    await w.find('[data-seg="hediyeCekleri"]').trigger('click')
    const satir = w.find('.dt-row')
    expect(satir.text()).toContain('CEK-123')
    expect(satir.text()).toContain('100,00')
    expect(satir.text()).toContain('40,00')
    expect(satir.text()).toContain('60,00')
    expect(w.find('[data-test="pos-yeni-hediye-ceki"]').exists()).toBe(true)

    await satir.find('.islem-butonlari button').trigger('click')
    const dialog = w.findComponent(HediyeDialogStub)
    expect(dialog.props('visible')).toBe(true)
    expect(dialog.props('hediyeCeki').id).toBe(5)
  })

  it('hediye ceki olusturma ve guncelleme API cagrilari', async () => {
    const w = kur()
    await flushPromises()
    await w.find('[data-seg="hediyeCekleri"]').trigger('click')
    await w.find('[data-test="pos-yeni-hediye-ceki"]').trigger('click')
    const dialog = w.findComponent(HediyeDialogStub)
    dialog.vm.$emit('kaydet', { kod: 'YENI', tutar: 50, aktif: true })
    await flushPromises()
    expect(posKampanyaAPI.hediyeCekiOlustur).toHaveBeenCalledWith({
      kod: 'YENI',
      tutar: 50,
      aktif: true
    })
    expect(toastMock.basarili).toHaveBeenCalledWith(i18n.global.t('posKampanyalar.olusturuldu'))

    await w.find('.islem-butonlari button').trigger('click')
    const duzenle = w.findComponent(HediyeDialogStub)
    duzenle.vm.$emit('kaydet', { aktif: false, aciklama: 'x', gecerliBaslangic: null, gecerliBitis: null })
    await flushPromises()
    expect(posKampanyaAPI.hediyeCekiGuncelle).toHaveBeenCalledWith(5, {
      aktif: false,
      aciklama: 'x',
      gecerliBaslangic: null,
      gecerliBitis: null
    })
    expect(toastMock.basarili).toHaveBeenCalledWith(i18n.global.t('posKampanyalar.guncellendi'))
  })
})

describe('PosKampanyalar — ayarlar sekmesi', () => {
  it('ayarlar yuklenir ve kaydedilince PUT cagrilir', async () => {
    const w = kur()
    await flushPromises()
    await w.find('[data-seg="ayarlar"]').trigger('click')
    const girdiler = w.findAll('.num-input')
    expect(girdiler).toHaveLength(3)
    expect(girdiler[0].element.value).toBe('100')
    expect(girdiler[1].element.value).toBe('20')
    expect(girdiler[2].element.value).toBe('1000')

    await girdiler[0].setValue('250')
    await girdiler[1].setValue('15')
    await girdiler[2].setValue('750')
    await w.find('[data-test="pos-ayarlar-kaydet"]').trigger('click')
    await flushPromises()
    expect(posKampanyaAPI.ayarlarUpdate).toHaveBeenCalledWith({
      yoneticiOnayEsigiTutar: 250,
      yoneticiOnayEsigiYuzde: 15,
      iadeOnayEsigiTutar: 750
    })
    expect(toastMock.basarili).toHaveBeenCalledWith(
      i18n.global.t('posKampanyalar.ayarlarKaydedildi')
    )
  })

  it('gecersiz yuzde (100 ustu) API cagrilmadan form hatasi gosterir', async () => {
    const w = kur()
    await flushPromises()
    await w.find('[data-seg="ayarlar"]').trigger('click')
    const girdiler = w.findAll('.num-input')
    await girdiler[1].setValue('150')
    await w.find('[data-test="pos-ayarlar-kaydet"]').trigger('click')
    await flushPromises()
    expect(posKampanyaAPI.ayarlarUpdate).not.toHaveBeenCalled()
    expect(w.find('.ff-error').text()).toBe(i18n.global.t('posKampanyalar.dogrulamaEsikYuzde'))
  })

  it('ayarlar yuklenemezse hata gosterilir', async () => {
    posKampanyaAPI.ayarlarGet.mockRejectedValue({ response: { data: { message: 'ayar yok' } } })
    const w = kur()
    await flushPromises()
    await w.find('[data-seg="ayarlar"]').trigger('click')
    expect(w.find('.form-hata').exists()).toBe(true)
    expect(w.find('.form-hata').text()).toContain('ayar yok')
  })
})
