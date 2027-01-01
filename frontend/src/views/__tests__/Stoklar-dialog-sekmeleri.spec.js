import { describe, it, expect, vi, beforeEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import ToastService from 'primevue/toastservice'
import ConfirmationService from 'primevue/confirmationservice'
import PrimeVue from 'primevue/config'
import TabView from 'primevue/tabview'
import TabPanel from 'primevue/tabpanel'
import i18n from '../../i18n.js'
import { stokAPI } from '../../api/index.js'
import Stoklar from '../Stoklar.vue'

/**
 * Stoklar — Urun formu 4 sekmeli dialog (Cari Hesap formuyla ayni desen).
 *
 * Kapsam: sekme yapisi ve etiketleri, alanlarin sekme dagilimi (tum id'ler
 * korunur), varsayilan sekme + erisilebilir roller, yeniden acilista ilk
 * sekmeye donme, dogrulama hatasinda ilgili sekmeye gecis, duzenleme modu ve
 * guncelleme payload'i.
 */

vi.mock('../../api/index.js', () => ({
  stokAPI: {
    filtreli: vi.fn().mockResolvedValue({ data: { content: [], totalElements: 0 } }),
    getAll: vi.fn().mockResolvedValue({ data: { content: [], totalElements: 0 } }),
    ozet: vi.fn().mockResolvedValue({ data: { toplamUrun: 0, kritikSayi: 0, toplamDeger: 0, kategoriSayisi: 0 } }),
    gruplamaDagilimi: vi.fn().mockResolvedValue({ data: { kategoriler: [], stokGruplari: [] } }),
    getHareketler: vi.fn().mockResolvedValue({ data: [] }),
    barkodOnerisi: vi.fn().mockResolvedValue({ data: { barkod: '8690000000017' } }),
    barkodUret: vi.fn().mockResolvedValue({ data: { uretildi: 0 } }),
    create: vi.fn().mockResolvedValue({ data: { id: 99 } }),
    update: vi.fn().mockResolvedValue({ data: { id: 7 } }),
    fiyatEkle: vi.fn().mockResolvedValue({ data: {} }),
    fiyatGuncelle: vi.fn().mockResolvedValue({ data: {} }),
    fiyatSil: vi.fn().mockResolvedValue({ data: {} }),
    barkodlar: vi.fn().mockResolvedValue({ data: [] }),
    varyantlar: vi.fn().mockResolvedValue({ data: [] })
  },
  cariHesapAPI: {
    filtreli: vi.fn().mockResolvedValue({ data: { content: [] } }),
    getAllCariHesaplar: vi.fn().mockResolvedValue({ data: [] })
  },
  depoAPI: {
    getAll: vi.fn().mockResolvedValue({ data: [] }),
    stokDagilimi: vi.fn().mockResolvedValue({ data: [] })
  },
  raporAPI: {
    stokDegerleme: vi.fn().mockResolvedValue({ data: null }),
    siparisOnerisi: vi.fn().mockResolvedValue({ data: [] })
  },
  excelAPI: { stoklar: vi.fn().mockResolvedValue({ data: new Blob() }) },
  uploadAPI: { foto: vi.fn() }
}))

// Form alanlari: gercek PrimeVue InputText/InputNumber yerine id + v-model
// tasiyan sade kontroller. `id`/`input-id` ve `aria-*` baglantilari korunur.
const InputStub = {
  inheritAttrs: false,
  props: ['modelValue', 'inputId'],
  emits: ['update:modelValue', 'input'],
  computed: {
    alanId() {
      return this.inputId || this.$attrs.id
    }
  },
  template: `<input
    v-bind="$attrs"
    :id="alanId"
    :value="modelValue ?? ''"
    @input="$emit('update:modelValue', $event.target.value); $emit('input', $event)"
  >`
}

const SelectStub = {
  inheritAttrs: false,
  props: {
    modelValue: { type: [String, Number, Object, null], default: null },
    options: { type: Array, default: () => [] },
    optionLabel: { type: String, default: 'label' },
    optionValue: { type: String, default: 'value' },
    inputId: { type: String, default: '' }
  },
  emits: ['update:modelValue'],
  computed: {
    secenekler() {
      return (this.options || []).map((o) => (o && typeof o === 'object'
        ? { label: o[this.optionLabel], value: this.optionValue ? o[this.optionValue] : o }
        : { label: o, value: o }))
    }
  },
  template: `<select
    :id="inputId"
    :value="modelValue ?? ''"
    @change="$emit('update:modelValue', $event.target.value)"
  >
    <option value="" />
    <option v-for="(o, i) in secenekler" :key="i" :value="o.value">{{ o.label }}</option>
  </select>`
}

const AutoCompleteStub = {
  inheritAttrs: false,
  props: ['modelValue', 'inputId'],
  emits: ['update:modelValue'],
  template: '<input :id="inputId" :value="modelValue ?? \'\'" @input="$emit(\'update:modelValue\', $event.target.value)">'
}

const ToggleSwitchStub = {
  inheritAttrs: false,
  props: ['modelValue', 'inputId'],
  emits: ['update:modelValue'],
  template: '<input type="checkbox" :id="inputId" :checked="!!modelValue" @change="$emit(\'update:modelValue\', $event.target.checked)">'
}

const stubs = {
  AppDataTable: { template: '<div><slot /><slot name="empty" /></div>' },
  PageHeader: { props: ['title'], template: '<header class="ph">{{ title }}<slot name="actions" /></header>' },
  KpiKart: { props: ['baslik', 'deger'], template: '<div class="kpi">{{ baslik }}|{{ deger }}</div>' },
  Menu: { template: '<div class="islem-menu" />' },
  IlkZiyaretIpuclari: true,
  ListeDurumu: true,
  EmptyState: true,
  Toolbar: { template: '<div><slot name="start" /><slot name="end" /></div>' },
  DataTable: { template: '<div><slot /></div>' },
  Column: true,
  Dialog: {
    props: ['visible', 'header'],
    template: '<div v-if="visible" class="p-dialog"><span class="p-dialog-title">{{ header }}</span><slot /><slot name="footer" /></div>'
  },
  AutoComplete: AutoCompleteStub,
  Select: SelectStub,
  Dropdown: SelectStub,
  InputText: InputStub,
  InputNumber: InputStub,
  Textarea: InputStub,
  ToggleSwitch: ToggleSwitchStub,
  IconField: { template: '<span><slot /></span>' },
  InputIcon: true,
  Button: {
    inheritAttrs: false,
    props: ['label'],
    emits: ['click'],
    template: '<button type="button" v-bind="$attrs" @click="$emit(\'click\')">{{ label }}<slot /></button>'
  },
  Message: true,
  Divider: true,
  Checkbox: true,
  Tag: true,
  StokKart: true,
  BarkodEtiketDialog: true,
  StokBarkodYonetimi: true,
  StokVaryantDialog: true,
  StokHareketDialog: true,
  StokTopluFiyatDialog: true,
  StokDetayDialog: true,
  StokRaporDialoglari: true
}

// Sekmeler gercek PrimeVue TabView/TabPanel ile render edilir: panel yapisi,
// erisilebilir sekme basliklari (role="tab", aria-selected) ve pasif panelin
// DOM'da kalmasi (v-show) ancak gercek bilesenle dogrulanabilir.
const kur = async () => {
  const wrapper = mount(Stoklar, {
    global: {
      plugins: [createPinia(), PrimeVue, ToastService, ConfirmationService, i18n],
      stubs,
      components: { TabView, TabPanel }
    }
  })
  await flushPromises()
  return wrapper
}

const formuAc = async (wrapper) => {
  wrapper.vm.openDialog()
  await flushPromises()
}

const sekmeler = (wrapper) => wrapper.findAll('.p-tabview-tab-header')
const paneller = (wrapper) => wrapper.findAll('.p-tabview-panels [role="tabpanel"]')

const buton = (wrapper, metin) => wrapper.findAll('button').find((b) => b.text() === metin)

const kaydetTikla = async (wrapper) => {
  const kaydet = buton(wrapper, i18n.global.t('common.save'))
  expect(kaydet).toBeTruthy()
  await kaydet.trigger('click')
  await flushPromises()
}

const TUM_ALANLAR = [
  '#stok-urun-adi', '#stok-birim', '#stok-stok-kodu', '#stok-barkod',
  '#stok-marka', '#stok-kategori', '#stok-grubu', '#stok-raf-no',
  '#stok-foto-input', '#stok-aciklama',
  '#stok-alis-fiyati', '#stok-satis-fiyati', '#stok-kdv-orani', '#stok-agirlik',
  '#stok-mevcut-miktar', '#stok-min-miktar', '#stok-maliyet-yontemi',
  '#stok-varsayilan-depo', '#stok-fiyat-ad-0', '#stok-fiyat-tutar-0',
  '#stok-tedarikci', '#stok-tedarikci-stok-kodu', '#stok-tedarikci-fiyati',
  '#stok-birim2', '#stok-cevrim-katsayisi',
  '#stok-plu-kodu', '#stok-terazi-tipi', '#stok-dekor-kodu', '#stok-izleme-tipi',
  '#stok-olcum-hassasiyeti', '#stok-bolunebilir'
]

describe('Stoklar — urun formu 4 sekmeli dialog', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    vi.clearAllMocks()
    stokAPI.filtreli.mockResolvedValue({ data: { content: [], totalElements: 0 } })
    stokAPI.ozet.mockResolvedValue({ data: { toplamUrun: 0, kritikSayi: 0, toplamDeger: 0, kategoriSayisi: 0 } })
    stokAPI.gruplamaDagilimi.mockResolvedValue({ data: { kategoriler: [], stokGruplari: [] } })
    stokAPI.create.mockResolvedValue({ data: { id: 99 } })
    stokAPI.update.mockResolvedValue({ data: { id: 7 } })
    stokAPI.barkodOnerisi.mockResolvedValue({ data: { barkod: '8690000000017' } })
  })

  it('form dort sekmeli duzen kullanir; basliklar ikonlu ve cevrilidir', async () => {
    const wrapper = await kur()
    await formuAc(wrapper)

    const basliklar = sekmeler(wrapper)
    expect(basliklar).toHaveLength(4)
    expect(basliklar[0].text()).toContain(i18n.global.t('stoklar.sekmeTemel'))
    expect(basliklar[1].text()).toContain(i18n.global.t('stoklar.sekmeFiyatStok'))
    expect(basliklar[2].text()).toContain(i18n.global.t('stoklar.sekmeTedarikci'))
    expect(basliklar[3].text()).toContain(i18n.global.t('stoklar.sekmeEk'))

    const ikonlar = wrapper
      .findAll('.p-tabview-tab-header .pi')
      .map((i) => i.classes().join(' '))
    for (const ikon of ['pi-id-card', 'pi-wallet', 'pi-truck', 'pi-sliders-h']) {
      expect(ikonlar.some((c) => c.includes(ikon)), ikon).toBe(true)
    }

    expect(paneller(wrapper)).toHaveLength(4)
    expect(wrapper.find('.p-tabview').classes()).toContain('form-sekmeler')
  })

  it('tum form alanlari korunur ve dogru sekmede yer alir', async () => {
    const wrapper = await kur()
    await formuAc(wrapper)

    for (const secici of TUM_ALANLAR) {
      expect(wrapper.find(secici).exists(), secici).toBe(true)
    }

    const p = paneller(wrapper)
    // 1. sekme — Temel Bilgiler
    for (const secici of ['#stok-urun-adi', '#stok-birim', '#stok-stok-kodu', '#stok-barkod', '#stok-marka', '#stok-kategori', '#stok-grubu', '#stok-raf-no', '#stok-foto-input', '#stok-aciklama']) {
      expect(p[0].find(secici).exists(), `Temel: ${secici}`).toBe(true)
    }
    // 2. sekme — Fiyat & Stok (+ coklu fiyat listeleri)
    for (const secici of ['#stok-alis-fiyati', '#stok-satis-fiyati', '#stok-kdv-orani', '#stok-agirlik', '#stok-mevcut-miktar', '#stok-min-miktar', '#stok-maliyet-yontemi', '#stok-varsayilan-depo', '#stok-fiyat-ad-0', '#stok-fiyat-tutar-0']) {
      expect(p[1].find(secici).exists(), `Fiyat & Stok: ${secici}`).toBe(true)
    }
    // 3. sekme — Tedarikci
    for (const secici of ['#stok-tedarikci', '#stok-tedarikci-stok-kodu', '#stok-tedarikci-fiyati', '#stok-birim2', '#stok-cevrim-katsayisi']) {
      expect(p[2].find(secici).exists(), `Tedarikci: ${secici}`).toBe(true)
    }
    // 4. sekme — Ek / Perakende
    for (const secici of ['#stok-plu-kodu', '#stok-terazi-tipi', '#stok-dekor-kodu', '#stok-izleme-tipi', '#stok-olcum-hassasiyeti', '#stok-bolunebilir']) {
      expect(p[3].find(secici).exists(), `Ek / Perakende: ${secici}`).toBe(true)
    }

    // Alanlar yalnizca kendi sekmesinde: PLU Ek'te, satis fiyati Fiyat & Stok'ta.
    expect(p[0].find('#stok-plu-kodu').exists()).toBe(false)
    expect(p[2].find('#stok-satis-fiyati').exists()).toBe(false)
    // Varyant alani yalnizca ust urun varsa gorunur.
    expect(wrapper.find('#stok-varyant-ozellikleri').exists()).toBe(false)
  })

  it('varsayilan sekme Temel Bilgiler; sekme basliklari erisilebilir (role=tab, aria-selected)', async () => {
    const wrapper = await kur()
    await formuAc(wrapper)

    expect(wrapper.vm.aktifSekme).toBe(0)
    const basliklar = sekmeler(wrapper)
    for (let i = 0; i < 4; i++) {
      expect(basliklar[i].attributes('role')).toBe('tab')
    }
    expect(basliklar[0].attributes('aria-selected')).toBe('true')
    expect(basliklar[1].attributes('aria-selected')).toBe('false')
    expect(basliklar[2].attributes('aria-selected')).toBe('false')
    expect(basliklar[3].attributes('aria-selected')).toBe('false')
    expect(wrapper.find('.p-tabview-tablist').attributes('role')).toBe('tablist')
    expect(wrapper.find('.p-tabview').attributes('role')).toBe('group')

    const p = paneller(wrapper)
    expect(p[0].isVisible()).toBe(true)
    expect(p[1].isVisible()).toBe(false)
    expect(p[2].isVisible()).toBe(false)
    expect(p[3].isVisible()).toBe(false)
  })

  it('form etiketleri ilgili alanlara baglidir (label for -> alan id)', async () => {
    const wrapper = await kur()
    await formuAc(wrapper)

    const etiketler = wrapper.findAll('.stok-form-dialog label[for]')
    expect(etiketler.length).toBeGreaterThanOrEqual(20)
    for (const etiket of etiketler) {
      const hedef = etiket.attributes('for')
      expect(wrapper.find(`#${hedef}`).exists(), `label for="${hedef}"`).toBe(true)
    }
  })

  it('yeniden acilista sekme ilk sekmeye doner', async () => {
    const wrapper = await kur()
    await formuAc(wrapper)

    await sekmeler(wrapper)[3].trigger('click')
    await flushPromises()
    expect(wrapper.vm.aktifSekme).toBe(3)

    const iptal = buton(wrapper, i18n.global.t('common.cancel'))
    expect(iptal).toBeTruthy()
    await iptal.trigger('click')
    await flushPromises()

    await formuAc(wrapper)
    expect(wrapper.vm.aktifSekme).toBe(0)
  })

  it('hata hangi sekmedeyse kaydet sonrasi o sekmeye gecilir ve hata ozeti gorunur kalir', async () => {
    const wrapper = await kur()
    await formuAc(wrapper)

    // 1) Ad hatasi (Temel Bilgiler): kullanici 4. sekmedeyken kaydetmeye calisir.
    await sekmeler(wrapper)[3].trigger('click')
    await flushPromises()
    expect(wrapper.vm.aktifSekme).toBe(3)

    await kaydetTikla(wrapper)
    expect(stokAPI.create).not.toHaveBeenCalled()
    expect(wrapper.find('.form-hata-ozet').exists()).toBe(true)
    expect(wrapper.find('.form-hata-ozet').attributes('role')).toBe('alert')
    expect(wrapper.vm.aktifSekme).toBe(0)
    expect(wrapper.find('#stok-urun-adi-hata').text()).toContain(i18n.global.t('stoklar.urunAdiGiriniz'))

    // 2) PLU hatasi (Ek / Perakende): ad gecerli, PLU gecersiz.
    await wrapper.find('#stok-urun-adi').setValue('Tartili Elma')
    await sekmeler(wrapper)[1].trigger('click')
    await flushPromises()
    await wrapper.find('#stok-plu-kodu').setValue('12a')
    await kaydetTikla(wrapper)
    expect(stokAPI.create).not.toHaveBeenCalled()
    expect(wrapper.vm.aktifSekme).toBe(3)
    expect(wrapper.find('#stok-plu-kodu-hata').text()).toContain(i18n.global.t('stoklar.pluGecersiz'))
    expect(wrapper.find('.form-hata-ozet').exists()).toBe(true)

    // 3) Terazi tipi secili ama PLU bos -> yine Ek / Perakende sekmesi.
    await wrapper.find('#stok-plu-kodu').setValue('')
    await wrapper.find('#stok-terazi-tipi').setValue('AGIRLIK')
    await sekmeler(wrapper)[2].trigger('click')
    await flushPromises()
    await kaydetTikla(wrapper)
    expect(stokAPI.create).not.toHaveBeenCalled()
    expect(wrapper.vm.aktifSekme).toBe(3)
    expect(wrapper.find('#stok-plu-kodu-hata').text()).toContain(i18n.global.t('stoklar.teraziPluZorunlu'))
  })

  it('alan -> sekme eslemesi dogrulama alanlarini kapsar', async () => {
    const wrapper = await kur()
    await formuAc(wrapper)

    expect(wrapper.vm.hataSekmesi({ ad: 'x' })).toBe(0)
    expect(wrapper.vm.hataSekmesi({ plu: 'x' })).toBe(3)
    // Bos metinler hata sayilmaz (formHatalar her zaman ayni iki anahtari tasir).
    expect(wrapper.vm.hataSekmesi({ ad: '', plu: '' })).toBeNull()
    expect(wrapper.vm.hataSekmesi({ bilinmeyen: 'x' })).toBeNull()
    expect(wrapper.vm.hataSekmesi({})).toBeNull()
  })

  it('duzenleme modunda veriler tum sekmelerde dolar ve guncelleme payloadi korunur', async () => {
    const wrapper = await kur()
    wrapper.vm.editStok({
      id: 7,
      ad: 'Kalem Seti',
      stokKodu: 'KS-01',
      barkod: '8690000000017',
      birim: 'Adet',
      marka: 'MarkaX',
      kategori: 'Kirtasiye',
      stokGrubu: 'Mamul',
      rafNo: 'A-12',
      fiyat: 10,
      satisFiyati: 15,
      kdvOrani: 20,
      agirlik: 0.5,
      miktar: 100,
      minMiktar: 5,
      tedarikciId: 3,
      tedarikciStokKodu: 'T-9',
      tedarikciFiyat: 8,
      maliyetYontemi: 'FIFO',
      varsayilanDepoId: 2,
      aciklama: 'Not',
      pluKodu: '12345',
      teraziTipi: 'AGIRLIK',
      dekorKodu: 'D-1',
      izlemeTipi: 'LOT',
      olcumHassasiyeti: 2,
      bolunebilir: true,
      ustStokId: 9,
      varyantOzellikleri: 'Beden=M',
      fiyatlar: [{ ad: 'Perakende', fiyat: 12 }]
    })
    await flushPromises()

    expect(wrapper.find('.p-dialog-title').text()).toContain(i18n.global.t('stoklar.urunDuzenle'))
    expect(wrapper.vm.aktifSekme).toBe(0)
    expect(wrapper.find('#stok-urun-adi').element.value).toBe('Kalem Seti')
    expect(wrapper.find('#stok-stok-kodu').element.value).toBe('KS-01')
    expect(wrapper.find('#stok-marka').element.value).toBe('MarkaX')
    expect(wrapper.find('#stok-kategori').element.value).toBe('Kirtasiye')
    expect(wrapper.find('#stok-raf-no').element.value).toBe('A-12')
    expect(wrapper.find('#stok-satis-fiyati').element.value).toBe('15')
    expect(wrapper.find('#stok-min-miktar').element.value).toBe('5')
    expect(wrapper.find('#stok-tedarikci-stok-kodu').element.value).toBe('T-9')
    expect(wrapper.find('#stok-birim2').element.value).toBe('')
    expect(wrapper.find('#stok-plu-kodu').element.value).toBe('12345')
    expect(wrapper.find('#stok-dekor-kodu').element.value).toBe('D-1')
    expect(wrapper.find('#stok-bolunebilir').element.checked).toBe(true)
    expect(wrapper.find('#stok-varyant-ozellikleri').element.value).toBe('Beden=M')

    // Duzenleme modunda kaydet butonu "Guncelle" etiketiyle gelir.
    const guncelle = buton(wrapper, i18n.global.t('stoklar.guncelle'))
    expect(guncelle).toBeTruthy()
    await guncelle.trigger('click')
    await flushPromises()
    expect(stokAPI.update).toHaveBeenCalledTimes(1)
    const [id, payload] = stokAPI.update.mock.calls[0]
    expect(id).toBe(7)
    expect(payload).toMatchObject({
      ad: 'Kalem Seti',
      pluKodu: '12345',
      teraziTipi: 'AGIRLIK',
      dekorKodu: 'D-1',
      izlemeTipi: 'LOT',
      olcumHassasiyeti: 2,
      bolunebilir: true,
      varyantOzellikleri: 'Beden=M'
    })
  })
})
