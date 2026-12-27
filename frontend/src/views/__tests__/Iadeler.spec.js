import { describe, it, expect, beforeEach, vi } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import { h, ref } from 'vue'

const { toastMock, confirmMock, routerPush, printMock } = vi.hoisted(() => ({
  toastMock: { basarili: vi.fn(), hata: vi.fn(), uyari: vi.fn() },
  confirmMock: { require: vi.fn() },
  routerPush: vi.fn(),
  printMock: vi.fn(() => ({ focus: vi.fn(), print: vi.fn() }))
}))

vi.mock('../../api/index.js', () => ({
  iadeAPI: {
    getAll: vi.fn(),
    getById: vi.fn(),
    create: vi.fn(),
    update: vi.fn(),
    durumGuncelle: vi.fn(),
    delete: vi.fn()
  },
  stokAPI: { getAll: vi.fn() },
  cariHesapAPI: { getAll: vi.fn() },
  faturaAPI: { getAll: vi.fn(), getById: vi.fn() },
  kasaAPI: { getAll: vi.fn() },
  bankaAPI: { getAll: vi.fn() },
  posKampanyaAPI: { yoneticiOnay: vi.fn() }
}))

vi.mock('../../composables/useToastBildirim.js', () => ({
  useToastBildirim: () => toastMock
}))

vi.mock('primevue/usetoast', () => ({
  useToast: () => ({ add: vi.fn() })
}))

vi.mock('primevue/useconfirm', () => ({
  useConfirm: () => confirmMock
}))

vi.mock('vue-router', () => ({
  useRouter: () => ({ push: routerPush }),
  useRoute: () => ({ query: {} })
}))

vi.mock('../../composables/useMarka.js', async (importOriginal) => {
  const gercek = await importOriginal()
  return {
    ...gercek,
    useMarka: () => ({
      sirketLogosu: ref(''),
      markaAdi: ref('Raspel Ltd')
    })
  }
})

vi.mock('../../utils/fisYazdir.js', () => ({
  fisPenceresiAcVeYazdir: (...args) => printMock(...args)
}))

import { iadeAPI, stokAPI, cariHesapAPI, faturaAPI, kasaAPI, bankaAPI, posKampanyaAPI } from '../../api/index.js'
import i18n from '../../i18n.js'
import Iadeler from '../Iadeler.vue'

const PageHeaderStub = {
  name: 'PageHeader',
  props: ['title'],
  template: '<div class="ph"><span class="ph-title">{{ title }}</span><slot name="actions" /></div>'
}
const ButtonStub = {
  name: 'Button',
  props: ['label', 'icon', 'loading', 'severity', 'text'],
  emits: ['click'],
  template: '<button type="button" @click="$emit(\'click\')"><slot />{{ label }}</button>'
}
const TagStub = {
  name: 'Tag',
  props: ['value', 'severity'],
  template: '<span class="tag" :data-severity="severity">{{ value }}</span>'
}
const ColumnStub = { name: 'Column', render: () => null }
const AppDataTableStub = {
  name: 'AppDataTable',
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
              const icerik = govde ? govde({ data: satir }) : String(satir[kolon.props?.field] ?? '')
              return h('div', { class: 'dt-cell', key: j }, icerik)
            })
          )
        )
      )
    }
  }
}
const AppDialogStub = {
  name: 'AppDialog',
  props: ['visible', 'header', 'modal', 'size'],
  emits: ['update:visible'],
  template:
    '<div v-if="visible" class="dlg"><div class="dlg-header">{{ header }}</div><slot /><div class="dlg-footer"><slot name="footer" /></div></div>'
}
const DropdownStub = {
  name: 'Dropdown',
  props: ['modelValue', 'options', 'optionLabel', 'optionValue', 'placeholder'],
  emits: ['update:modelValue', 'change'],
  template:
    '<select class="dropdown" :value="modelValue" @change="$emit(\'update:modelValue\', $event.target.value); $emit(\'change\', $event)"><option v-for="o in options" :key="String(o[optionValue] ?? o)" :value="o[optionValue] ?? o">{{ o[optionLabel] ?? o }}</option></select>'
}
const TextareaStub = {
  name: 'Textarea',
  props: ['modelValue'],
  emits: ['update:modelValue'],
  template: '<textarea class="textarea" :value="modelValue" @input="$emit(\'update:modelValue\', $event.target.value)" />'
}
const InputTextStub = {
  name: 'InputText',
  props: ['modelValue'],
  emits: ['update:modelValue'],
  template: '<input class="inputtext" :value="modelValue" @input="$emit(\'update:modelValue\', $event.target.value)" />'
}
const InputNumberStub = {
  name: 'InputNumber',
  props: ['modelValue'],
  emits: ['update:modelValue'],
  template: '<input class="num-input" :value="modelValue" @input="$emit(\'update:modelValue\', Number($event.target.value))" />'
}
const DatePickerStub = { name: 'DatePicker', props: ['modelValue'], template: '<div class="datepicker" />' }
const AppSegmentStub = {
  name: 'AppSegment',
  props: ['modelValue', 'options'],
  emits: ['update:modelValue'],
  template:
    '<div class="seg"><button v-for="o in options" :key="o.value" type="button" class="seg-btn" @click="$emit(\'update:modelValue\', o.value)">{{ o.label }}</button></div>'
}
const EmptyStateStub = { name: 'EmptyState', props: ['message'], template: '<div class="empty">{{ message }}</div>' }
const PosIadeFisiDialogStub = {
  name: 'PosIadeFisiDialog',
  props: ['visible', 'iade', 'nedenEtiketi', 'sirketAdi'],
  emits: ['update:visible', 'yazdir'],
  template:
    '<div v-if="visible" class="fis-dialog-stub"><span class="fis-dialog-no">{{ iade && iade.iadeFisNo }}</span><button type="button" class="fis-yazdir" @click="$emit(\'yazdir\')">yazdir</button></div>'
}
const PosYoneticiOnayDialogStub = {
  name: 'PosYoneticiOnayDialog',
  props: ['visible', 'yukleniyor', 'hata', 'baslik', 'aciklama', 'bilgiMetni'],
  emits: ['update:visible', 'onayla'],
  template:
    '<div v-if="visible" class="onay-dialog-stub"><span class="onay-bilgi">{{ bilgiMetni }}</span><button type="button" class="onay-emit" @click="$emit(\'onayla\', { kullaniciAdi: \'mudur\', sifre: \'gizli\' })">onay</button></div>'
}

const stubs = {
  PageHeader: PageHeaderStub,
  Button: ButtonStub,
  Tag: TagStub,
  Column: ColumnStub,
  AppDataTable: AppDataTableStub,
  AppDialog: AppDialogStub,
  Dropdown: DropdownStub,
  Textarea: TextareaStub,
  InputText: InputTextStub,
  InputNumber: InputNumberStub,
  DatePicker: DatePickerStub,
  AppSegment: AppSegmentStub,
  EmptyState: EmptyStateStub,
  PosIadeFisiDialog: PosIadeFisiDialogStub,
  PosYoneticiOnayDialog: PosYoneticiOnayDialogStub
}

const ornekIade = (ek = {}) => ({
  id: 1,
  iadeFisNo: 'IAD-000001',
  tarih: '2026-12-18',
  cariHesapAd: 'ABC Ltd',
  cariHesapId: 5,
  tur: 'SATIS',
  tutar: 250,
  durum: 'TASLAK',
  nedenKodu: 'KUSURLU_URUN',
  nedenAciklama: '',
  aciklama: 'Test',
  yoneticiOnayGerekli: false,
  kalemler: [
    { id: 1, stokId: 10, miktar: 2, birimFiyat: 100, kdvOrani: 20, stokDurumu: 'SATILABILIR' },
    { id: 2, stokId: 11, miktar: 1, birimFiyat: 50, kdvOrani: 20, stokDurumu: 'HASARLI', hasarAciklama: 'Kırık' }
  ],
  ...ek
})

const kur = () => mount(Iadeler, { global: { plugins: [i18n], stubs } })

beforeEach(() => {
  vi.clearAllMocks()
  printMock.mockReturnValue({ focus: vi.fn(), print: vi.fn() })
  confirmMock.require.mockImplementation((opts) => {
    if (opts?.accept) opts.accept()
  })
  iadeAPI.getAll.mockResolvedValue({ data: [ornekIade()] })
  iadeAPI.getById.mockResolvedValue({ data: { ...ornekIade(), kalemler: ornekIade().kalemler } })
  iadeAPI.create.mockResolvedValue({ data: ornekIade({ id: 2 }) })
  iadeAPI.update.mockResolvedValue({ data: ornekIade() })
  iadeAPI.durumGuncelle.mockResolvedValue({ data: ornekIade({ durum: 'TAMAMLANDI' }) })
  iadeAPI.delete.mockResolvedValue({})
  stokAPI.getAll.mockResolvedValue({ data: { content: [{ id: 10, ad: 'Vida M8' }] } })
  cariHesapAPI.getAll.mockResolvedValue({ data: { content: [{ id: 5, ad: 'ABC Ltd' }] } })
  faturaAPI.getAll.mockResolvedValue({ data: { content: [] } })
  faturaAPI.getById.mockResolvedValue({ data: {} })
  kasaAPI.getAll.mockResolvedValue({ data: [] })
  bankaAPI.getAll.mockResolvedValue({ data: [] })
  posKampanyaAPI.yoneticiOnay.mockResolvedValue({ data: { onayToken: 'tok-123' } })
})

describe('Iadeler — liste', () => {
  it('iade fis no, neden etiketi ve stok durumu ozeti gosterilir', async () => {
    const w = kur()
    await flushPromises()
    const metin = w.find('.dt').text()
    expect(metin).toContain('IAD-000001')
    expect(metin).toContain(i18n.global.t('iadeler.nedenKusurluUrun'))
    expect(metin).toContain(i18n.global.t('iadeler.stokDurumuOzetSatilabilirHasarli', { s: 1, h: 1 }))
  })

  it('iadeFisNo olmayan eski kayitta tire gosterilir', async () => {
    iadeAPI.getAll.mockResolvedValue({ data: [ornekIade({ iadeFisNo: null })] })
    const w = kur()
    await flushPromises()
    expect(w.find('.dt').text()).toContain('—')
  })

  it('liste yuklenemezse bos durum yerine hata + Tekrar Dene gosterir ve tekrar dener', async () => {
    iadeAPI.getAll.mockRejectedValueOnce({ response: { data: { message: 'Sunucu hatasi' } } })
    const w = kur()
    await flushPromises()
    const hataKarti = w.find('[data-test="iadeler-hata"]')
    expect(hataKarti.exists()).toBe(true)
    expect(hataKarti.text()).toContain('Sunucu hatasi')
    expect(w.find('.empty').exists()).toBe(false)
    expect(w.find('.dt').exists()).toBe(false)

    iadeAPI.getAll.mockResolvedValue({ data: [ornekIade()] })
    const tekrarBtn = hataKarti.findAll('button').find((b) => b.text().includes(i18n.global.t('common.tekrarDene')))
    expect(tekrarBtn).toBeTruthy()
    await tekrarBtn.trigger('click')
    await flushPromises()
    expect(w.find('[data-test="iadeler-hata"]').exists()).toBe(false)
    expect(w.find('.dt').text()).toContain('IAD-000001')
  })

  it('fis butonu detay ceker, onizleme diyalogunu acar ve yazdir html uretir', async () => {
    const w = kur()
    await flushPromises()
    await w.find('[data-test="iade-fis-ac"]').trigger('click')
    await flushPromises()
    expect(iadeAPI.getById).toHaveBeenCalledWith(1)
    expect(w.find('.fis-dialog-stub').exists()).toBe(true)
    expect(w.find('.fis-dialog-no').text()).toBe('IAD-000001')
    await w.find('.fis-yazdir').trigger('click')
    expect(printMock).toHaveBeenCalledTimes(1)
    const html = printMock.mock.calls[0][0]
    expect(html).toContain('IAD-000001')
    expect(html).toContain('ABC Ltd')
  })
})

describe('Iadeler — form', () => {
  const formAc = async (w) => {
    const yeni = w.findAll('button').find((b) => b.text().includes(i18n.global.t('iadeler.yeniIade')))
    await yeni.trigger('click')
  }

  it('DIGER nedeni aciklama zorunlu kilar; doldurunca kaydeder', async () => {
    const w = kur()
    await flushPromises()
    await formAc(w)
    const neden = w.findAllComponents(DropdownStub).find((c) => c.attributes('data-test') === 'iade-neden')
    neden.vm.$emit('update:modelValue', 'DIGER')
    await flushPromises()
    expect(w.find('[data-test="iade-neden-aciklama"]').exists()).toBe(true)

    const kaydet = w.findAll('button').find((b) => b.text().includes(i18n.global.t('common.save')))
    await kaydet.trigger('click')
    await flushPromises()
    expect(iadeAPI.create).not.toHaveBeenCalled()
    expect(w.find('.alan-hata-metin').exists()).toBe(true)

    await w.find('[data-test="iade-neden-aciklama"]').setValue('Müşteri vazgeçti')
    await kaydet.trigger('click')
    await flushPromises()
    expect(iadeAPI.create).toHaveBeenCalledTimes(1)
    const payload = iadeAPI.create.mock.calls[0][0]
    expect(payload.nedenKodu).toBe('DIGER')
    expect(payload.nedenAciklama).toBe('Müşteri vazgeçti')
  })

  it('HASARLI kalem hasar aciklamasi olmadan kaydedilmez; doldurunca kalem alanlari gonderilir', async () => {
    const w = kur()
    await flushPromises()
    await formAc(w)
    const neden = w.findAllComponents(DropdownStub).find((c) => c.attributes('data-test') === 'iade-neden')
    neden.vm.$emit('update:modelValue', 'YANLIS_URUN')

    const ekle = w.findAll('button').find((b) => b.text().includes(i18n.global.t('iadeler.kalemEkle')))
    await ekle.trigger('click')
    await flushPromises()
    const segment = w.findComponent(AppSegmentStub)
    segment.vm.$emit('update:modelValue', 'HASARLI')
    await flushPromises()
    expect(w.find('[data-test="iade-hasar-aciklama-0"]').exists()).toBe(true)

    const kaydet = w.findAll('button').find((b) => b.text().includes(i18n.global.t('common.save')))
    await kaydet.trigger('click')
    await flushPromises()
    expect(iadeAPI.create).not.toHaveBeenCalled()

    await w.find('[data-test="iade-hasar-aciklama-0"]').setValue('Diş açılmış')
    await kaydet.trigger('click')
    await flushPromises()
    expect(iadeAPI.create).toHaveBeenCalledTimes(1)
    const kalem = iadeAPI.create.mock.calls[0][0].kalemler[0]
    expect(kalem.stokDurumu).toBe('HASARLI')
    expect(kalem.hasarAciklama).toBe('Diş açılmış')
  })

  it('SATILABILIR kalemde hasarAciklama null gonderilir', async () => {
    const w = kur()
    await flushPromises()
    await formAc(w)
    const neden = w.findAllComponents(DropdownStub).find((c) => c.attributes('data-test') === 'iade-neden')
    neden.vm.$emit('update:modelValue', 'DEGISIM')
    const ekle = w.findAll('button').find((b) => b.text().includes(i18n.global.t('iadeler.kalemEkle')))
    await ekle.trigger('click')
    await flushPromises()
    const kaydet = w.findAll('button').find((b) => b.text().includes(i18n.global.t('common.save')))
    await kaydet.trigger('click')
    await flushPromises()
    expect(iadeAPI.create).toHaveBeenCalledTimes(1)
    expect(iadeAPI.create.mock.calls[0][0].kalemler[0].stokDurumu).toBe('SATILABILIR')
    expect(iadeAPI.create.mock.calls[0][0].kalemler[0].hasarAciklama).toBeNull()
  })
})

describe('Iadeler — yonetici onayi', () => {
  it('yoneticiOnayGerekli true ise confirm yerine onay diyalogu acilir; token govdeye gider', async () => {
    iadeAPI.getAll.mockResolvedValue({
      data: [ornekIade({ yoneticiOnayGerekli: true, tutar: 1500 })]
    })
    const w = kur()
    await flushPromises()
    const tamamla = w.findAll('button').find((b) => b.attributes('aria-label') === i18n.global.t('iadeler.tamamla'))
    await tamamla.trigger('click')
    await flushPromises()
    expect(confirmMock.require).not.toHaveBeenCalled()
    expect(w.find('.onay-dialog-stub').exists()).toBe(true)
    expect(w.find('.onay-bilgi').text()).toContain('1.500,00')
    expect(iadeAPI.durumGuncelle).not.toHaveBeenCalled()

    posKampanyaAPI.yoneticiOnay.mockResolvedValue({ data: { onayToken: 'tok-abc' } })
    await w.find('.onay-emit').trigger('click')
    await flushPromises()
    expect(posKampanyaAPI.yoneticiOnay).toHaveBeenCalledWith({ kullaniciAdi: 'mudur', sifre: 'gizli' })
    expect(iadeAPI.durumGuncelle).toHaveBeenCalledWith(1, 'TAMAMLANDI', 'tok-abc')
    // Token kalici depoya yazilmaz / kayit nesnesine islenmez
    expect(JSON.stringify(localStorage)).not.toContain('tok-abc')
  })

  it('onay iptal edilirse tamamlama cagrilmaz', async () => {
    iadeAPI.getAll.mockResolvedValue({
      data: [ornekIade({ yoneticiOnayGerekli: true, tutar: 1500 })]
    })
    const w = kur()
    await flushPromises()
    const tamamla = w.findAll('button').find((b) => b.attributes('aria-label') === i18n.global.t('iadeler.tamamla'))
    await tamamla.trigger('click')
    await flushPromises()
    const dialog = w.findComponent(PosYoneticiOnayDialogStub)
    dialog.vm.$emit('update:visible', false)
    await flushPromises()
    expect(iadeAPI.durumGuncelle).not.toHaveBeenCalled()
  })

  it('onay hatasi diyalogda gosterilir ve tamamlama yapilmaz', async () => {
    iadeAPI.getAll.mockResolvedValue({
      data: [ornekIade({ yoneticiOnayGerekli: true, tutar: 1500 })]
    })
    const w = kur()
    await flushPromises()
    const tamamla = w.findAll('button').find((b) => b.attributes('aria-label') === i18n.global.t('iadeler.tamamla'))
    await tamamla.trigger('click')
    await flushPromises()
    posKampanyaAPI.yoneticiOnay.mockRejectedValue({ response: { status: 401 } })
    await w.find('.onay-emit').trigger('click')
    await flushPromises()
    expect(iadeAPI.durumGuncelle).not.toHaveBeenCalled()
    const dialog = w.findComponent(PosYoneticiOnayDialogStub)
    expect(dialog.props('hata')).toBe(i18n.global.t('iadeler.yoneticiOnayHatali'))
  })

  it('yoneticiOnayGerekli false ise mevcut confirm akisi kullanilir', async () => {
    const w = kur()
    await flushPromises()
    const tamamla = w.findAll('button').find((b) => b.attributes('aria-label') === i18n.global.t('iadeler.tamamla'))
    await tamamla.trigger('click')
    await flushPromises()
    expect(confirmMock.require).toHaveBeenCalled()
    expect(iadeAPI.durumGuncelle).toHaveBeenCalled()
    const cagri = iadeAPI.durumGuncelle.mock.calls[0]
    expect(cagri[0]).toBe(1)
    expect(cagri[1]).toBe('TAMAMLANDI')
    expect(cagri[2] == null).toBe(true)
  })
})
