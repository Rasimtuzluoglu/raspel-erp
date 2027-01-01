import { describe, it, expect, vi, beforeEach } from 'vitest'
import { readFileSync } from 'node:fs'
import { join } from 'node:path'
import { mount, flushPromises } from '@vue/test-utils'
import PrimeVue from 'primevue/config'
import TabView from 'primevue/tabview'
import TabPanel from 'primevue/tabpanel'
import i18n from '../../i18n.js'
import CariHesapFormDialog from '../cari/CariHesapFormDialog.vue'

const { ekle, guncelle } = vi.hoisted(() => ({
  ekle: vi.fn(),
  guncelle: vi.fn()
}))

vi.mock('../../stores/cariHesapStore.js', () => ({
  useCariHesapStore: () => ({
    cariHesaplar: [],
    addCariHesap: ekle,
    updateCariHesap: guncelle
  })
}))

vi.mock('../../stores/authStore.js', () => ({
  useAuthStore: () => ({ sirketId: 1 })
}))

vi.mock('../../composables/useToastBildirim.js', () => ({
  useToastBildirim: () => ({
    basarili: vi.fn(),
    hata: vi.fn(),
    uyari: vi.fn()
  })
}))

vi.mock('../../api/index.js', () => ({
  kullaniciAPI: { getAll: vi.fn().mockResolvedValue({ data: { content: [] } }) },
  uploadAPI: { foto: vi.fn() },
  cariHesapAPI: { getById: vi.fn() }
}))

const InputStub = {
  props: ['modelValue'],
  emits: ['update:modelValue'],
  template: '<input v-bind="$attrs" :value="modelValue" @input="$emit(\'update:modelValue\', $event.target.value)" />'
}

// PrimeVue InputNumber gercek DOM'da ic input'a `inputId` verir (label baglantisi
// icin); stub da ayni davranisi taklit eder.
const InputNumberStub = {
  props: ['modelValue', 'inputId'],
  emits: ['update:modelValue'],
  template: '<input :id="inputId" :value="modelValue" @input="$emit(\'update:modelValue\', $event.target.value)" />'
}

const SwitchStub = {
  props: ['modelValue', 'inputId'],
  emits: ['update:modelValue'],
  template: '<input type="checkbox" :id="inputId" :checked="modelValue" @change="$emit(\'update:modelValue\', $event.target.checked)" />'
}

// IlIlceSecici icindeki Dropdown dahil tum seciciler icin gercek secim
// davranisini taklit eden stub (options + v-model).
const DropdownStub = {
  name: 'Dropdown',
  inheritAttrs: false,
  props: {
    modelValue: { type: [String, Number, Object], default: null },
    options: { type: Array, default: () => [] },
    optionLabel: { type: String, default: 'label' },
    optionValue: { type: String, default: 'value' },
    placeholder: { type: String, default: '' },
    disabled: { type: Boolean, default: false },
    labelId: { type: String, default: '' },
    inputId: { type: String, default: '' },
    ariaLabelledby: { type: String, default: '' }
  },
  emits: ['update:modelValue'],
  computed: {
    etiketler() {
      return this.options.map((o) => (o && typeof o === 'object' ? o[this.optionLabel] : o))
    },
    degerler() {
      return this.options.map((o) => (o && typeof o === 'object' ? o[this.optionValue] : o))
    }
  },
  template: `<select
    :id="labelId || inputId || undefined"
    :disabled="disabled"
    :aria-labelledby="ariaLabelledby"
    v-bind="$attrs"
    :value="modelValue ?? ''"
    @change="$emit('update:modelValue', $event.target.value)"
  >
    <option value="">{{ placeholder }}</option>
    <option
      v-for="(etiket, i) in etiketler"
      :key="i"
      :value="degerler[i]"
    >{{ etiket }}</option>
  </select>`
}

const stubs = {
  Dialog: {
    props: ['visible', 'header'],
    template: '<div v-if="visible" class="p-dialog"><span class="p-dialog-title">{{ header }}</span><slot /><slot name="footer" /></div>'
  },
  InputText: InputStub,
  InputNumber: InputNumberStub,
  Textarea: InputStub,
  InputSwitch: SwitchStub,
  Button: {
    props: ['label'],
    emits: ['click'],
    template: '<button @click="$emit(\'click\')">{{ label }}</button>'
  }
}

// Sekmeler gercek PrimeVue TabView/TabPanel ile render edilir: panel yapisi,
// erisilebilir sekme basliklari (role="tab", aria-selected) ve pasif panelin
// DOM'da kalmasi (v-show) yalnizca gercek bilesenle dogrulanabilir.
const mountDialog = (props = {}) => mount(CariHesapFormDialog, {
  global: {
    plugins: [PrimeVue, i18n],
    stubs,
    components: { Dropdown: DropdownStub, TabView, TabPanel }
  },
  props: { visible: true, ...props }
})

const sekmeler = (wrapper) => wrapper.findAll('.p-tabview-tab-header')
const aktifSekmeIndeksi = (wrapper) => wrapper.vm.aktifSekme
const formKaynak = () => readFileSync(
  join(process.cwd(), 'src/components/cari/CariHesapFormDialog.vue'),
  'utf8'
)

describe('CariHesapFormDialog', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    ekle.mockResolvedValue({ data: { id: 99 } })
    guncelle.mockResolvedValue({ data: { id: 5 } })
  })

  it('yeni kayit modunda bos formu ve yeni basligi gosterir', async () => {
    const wrapper = mountDialog()
    await flushPromises()

    expect(wrapper.find('.dialog-form').exists()).toBe(true)
    expect(wrapper.find('.p-dialog-title').text()).toContain('Yeni Cari Hesap')
    expect(wrapper.find('#ad').element.value).toBe('')
  })

  it('cari turu bos birakilinca payloadda tur null gonderir', async () => {
    const wrapper = mountDialog()
    await flushPromises()

    await wrapper.find('#ad').setValue('Tur Secilmeyen Cari')
    await wrapper.vm.kaydet()
    await flushPromises()

    expect(ekle).toHaveBeenCalledTimes(1)
    expect(ekle.mock.calls[0][0].tur).toBeNull()
  })

  it('zorunlu ad bosken kaydetmez ve hata gosterir', async () => {
    const wrapper = mountDialog()
    await flushPromises()

    await wrapper.vm.kaydet()
    await flushPromises()

    expect(ekle).not.toHaveBeenCalled()
    expect(wrapper.find('.form-hata-ozet').exists()).toBe(true)
    expect(wrapper.find('#ad-hata').exists()).toBe(true)
  })

  it('yeni kaydi store uzerinden ekler ve kaydedildi yayar', async () => {
    const wrapper = mountDialog()
    await flushPromises()

    await wrapper.find('#ad').setValue('Yeni Cari')
    await wrapper.vm.kaydet()
    await flushPromises()

    expect(ekle).toHaveBeenCalledTimes(1)
    expect(ekle.mock.calls[0][0]).toMatchObject({ ad: 'Yeni Cari', paraBirimi: 'TRY' })
    expect(wrapper.emitted('kaydedildi')).toHaveLength(1)
    expect(wrapper.emitted('update:visible')[0]).toEqual([false])
  })

  it('yeni kayitta ticari kayit ve e-belge alanlarini varsayilanlarla gonderir', async () => {
    const wrapper = mountDialog()
    await flushPromises()

    await wrapper.find('#ad').setValue('Yeni Cari')
    await wrapper.vm.kaydet()
    await flushPromises()

    expect(ekle).toHaveBeenCalledTimes(1)
    expect(ekle.mock.calls[0][0]).toMatchObject({
      mersisNo: '',
      ticaretSicilNo: '',
      webSitesi: '',
      kepAdresi: '',
      eFaturaMukellefi: false,
      eArsivMukellefi: false
    })
  })

  it('duzenleme modunda mevcut veriyi doldurur ve gunceller', async () => {
    const wrapper = mountDialog({
      cariId: 5,
      baslangicVerisi: {
        id: 5,
        ad: 'Mevcut Cari',
        iban: 'TR330006100519786457841326',
        krediLimiti: 1000,
        aktif: true
      }
    })
    await flushPromises()

    expect(wrapper.find('.p-dialog-title').text()).toContain('Düzenle')
    expect(wrapper.find('#ad').element.value).toBe('Mevcut Cari')
    expect(wrapper.find('#iban').element.value).toBe('TR330006100519786457841326')

    await wrapper.vm.kaydet()
    await flushPromises()

    expect(guncelle).toHaveBeenCalledTimes(1)
    expect(guncelle.mock.calls[0][0]).toBe(5)
    expect(guncelle.mock.calls[0][1]).toMatchObject({ ad: 'Mevcut Cari' })
    expect(ekle).not.toHaveBeenCalled()
  })

  it('duzenleme modunda ticari kayit ve e-belge alanlarini doldurur ve gonderir', async () => {
    const wrapper = mountDialog({
      cariId: 7,
      baslangicVerisi: {
        id: 7,
        ad: 'Ticari Cari A.Ş.',
        mersisNo: '0123456789012345',
        ticaretSicilNo: 'IST-123456',
        webSitesi: 'https://ornek.com',
        kepAdresi: 'ticari@hs01.kep.tr',
        eFaturaMukellefi: true,
        eArsivMukellefi: false,
        aktif: true
      }
    })
    await flushPromises()

    expect(wrapper.find('#mersisNo').element.value).toBe('0123456789012345')
    expect(wrapper.find('#ticaretSicilNo').element.value).toBe('IST-123456')
    expect(wrapper.find('#webSitesi').element.value).toBe('https://ornek.com')
    expect(wrapper.find('#kepAdresi').element.value).toBe('ticari@hs01.kep.tr')
    expect(wrapper.find('#eFaturaMukellefi').element.checked).toBe(true)
    expect(wrapper.find('#eArsivMukellefi').element.checked).toBe(false)

    await wrapper.vm.kaydet()
    await flushPromises()

    expect(guncelle).toHaveBeenCalledTimes(1)
    expect(guncelle.mock.calls[0][1]).toMatchObject({
      mersisNo: '0123456789012345',
      ticaretSicilNo: 'IST-123456',
      webSitesi: 'https://ornek.com',
      kepAdresi: 'ticari@hs01.kep.tr',
      eFaturaMukellefi: true,
      eArsivMukellefi: false
    })
  })

  it('kopya verisini yeni kayit olarak kaydeder', async () => {
    const wrapper = mountDialog({
      baslangicVerisi: {
        ad: 'ABC (Kopya)',
        iban: '',
        vergiNumarasi: '',
        aktif: true
      }
    })
    await flushPromises()

    expect(wrapper.find('#ad').element.value).toBe('ABC (Kopya)')
    await wrapper.vm.kaydet()
    await flushPromises()

    expect(ekle).toHaveBeenCalledTimes(1)
    expect(ekle.mock.calls[0][0]).toMatchObject({ ad: 'ABC (Kopya)', iban: '', vergiNumarasi: '' })
    expect(guncelle).not.toHaveBeenCalled()
  })

  it('iptal butonu visible false yayar', async () => {
    const wrapper = mountDialog()
    await flushPromises()

    await wrapper.find('.dialog-footer button').trigger('click')

    expect(wrapper.emitted('update:visible')[0]).toEqual([false])
  })

  it('il secilince ilce listesi dolar ve il/ilce payload ile gonderilir', async () => {
    const wrapper = mountDialog()
    await flushPromises()

    await wrapper.find('#ad').setValue('Il Ilce Test Cari')
    await wrapper.find('#cari-il').setValue('İstanbul')
    await flushPromises()

    const ilceSecenekleri = wrapper.findAll('#cari-ilce option').map((o) => o.element.value)
    expect(ilceSecenekleri).toContain('Kadıköy')
    expect(ilceSecenekleri).not.toContain('Çankaya')

    await wrapper.find('#cari-ilce').setValue('Kadıköy')
    await wrapper.vm.kaydet()
    await flushPromises()

    expect(ekle).toHaveBeenCalledTimes(1)
    expect(ekle.mock.calls[0][0]).toMatchObject({ il: 'İstanbul', ilce: 'Kadıköy' })
  })

  it('il degisince ilce temizlenir, duzenlemede mevcut il/ilce dolu gelir', async () => {
    const wrapper = mountDialog({
      cariId: 9,
      baslangicVerisi: {
        id: 9,
        ad: 'Eski Il Cari',
        il: 'İstanbul',
        ilce: 'Kadıköy',
        aktif: true
      }
    })
    await flushPromises()

    expect(wrapper.find('#cari-il').element.value).toBe('İstanbul')
    expect(wrapper.find('#cari-ilce').element.value).toBe('Kadıköy')

    await wrapper.find('#cari-il').setValue('Ankara')
    await flushPromises()

    expect(wrapper.find('#cari-ilce').element.value).toBe('')
    const ilceSecenekleri = wrapper.findAll('#cari-ilce option').map((o) => o.element.value)
    expect(ilceSecenekleri).toContain('Çankaya')
    expect(ilceSecenekleri).not.toContain('Kadıköy')

    await wrapper.vm.kaydet()
    await flushPromises()

    expect(guncelle.mock.calls[0][1]).toMatchObject({ il: 'Ankara', ilce: '' })
  })

  it('cari turu ve para birimi etiketleri secicilere baglidir', async () => {
    const wrapper = mountDialog()
    await flushPromises()

    expect(wrapper.find('label[for="tur"]').exists()).toBe(true)
    expect(wrapper.find('#tur').exists()).toBe(true)
    expect(wrapper.find('#tur').attributes('aria-labelledby')).toBe('tur-etiket')
    expect(wrapper.find('label[for="paraBirimi"]').exists()).toBe(true)
    expect(wrapper.find('#paraBirimi').exists()).toBe(true)
  })

  it('adres bolumu IlIlceSecici kullanir ve bolum/sekme basliklari ikonludur', async () => {
    const wrapper = mountDialog()
    await flushPromises()

    expect(wrapper.find('#cari-il').exists()).toBe(true)
    expect(wrapper.find('#cari-ilce').exists()).toBe(true)
    expect(wrapper.find('#il').exists()).toBe(false)
    expect(wrapper.find('#ilce').exists()).toBe(false)

    // Sekme basliklari: Temel (id-card), Adres & Finans (map-marker), Ticari & Ek (briefcase)
    const sekmeIkonlari = wrapper
      .findAll('.p-tabview-tab-header .pi')
      .map((i) => i.classes().join(' '))
    expect(sekmeIkonlari.some((c) => c.includes('pi-id-card'))).toBe(true)
    expect(sekmeIkonlari.some((c) => c.includes('pi-map-marker'))).toBe(true)
    expect(sekmeIkonlari.some((c) => c.includes('pi-briefcase'))).toBe(true)

    // Sekme ici bolum basliklari: user, wallet, briefcase, list
    const bolumIkonlari = wrapper
      .findAll('.form-section-title .pi, .form-alt-baslik .pi')
      .map((i) => i.classes().join(' '))
    expect(bolumIkonlari.some((c) => c.includes('pi-map-marker'))).toBe(true)
    expect(bolumIkonlari.some((c) => c.includes('pi-user'))).toBe(true)
    expect(bolumIkonlari.some((c) => c.includes('pi-wallet'))).toBe(true)
    expect(bolumIkonlari.some((c) => c.includes('pi-list'))).toBe(true)
    expect(bolumIkonlari.some((c) => c.includes('pi-briefcase'))).toBe(true)
  })

  it('form uc sekmeye ayrilir: etiketler cevrilir, alanlar dogru sekmede yer alir', async () => {
    const wrapper = mountDialog()
    await flushPromises()

    const basliklar = sekmeler(wrapper)
    expect(basliklar).toHaveLength(3)
    expect(basliklar[0].text()).toContain(i18n.global.t('cariHesaplar.sekmeTemel'))
    expect(basliklar[1].text()).toContain(i18n.global.t('cariHesaplar.sekmeAdresFinans'))
    expect(basliklar[2].text()).toContain(i18n.global.t('cariHesaplar.sekmeTicariEk'))

    // Uc panel DOM'da: pasif sekmelerin alanlari da erisilebilir (v-show).
    const paneller = wrapper.findAll('.p-tabview-panels [role="tabpanel"]')
    expect(paneller).toHaveLength(3)

    // 1. sekme — Temel Bilgiler
    for (const secici of ['#ad', '#tur', '#fotoInput', '#vergiNumarasi', '#vergiDairesi', '#telefon', '#email']) {
      expect(paneller[0].find(secici).exists(), secici).toBe(true)
    }
    // 2. sekme — Adres & Finans
    for (const secici of ['#cari-il', '#cari-ilce', '#adres', '#yetkiliKisi', '#yetkiliTelefon', '#krediLimiti', '#odemeVadesi', '#paraBirimi', '#iban']) {
      expect(paneller[1].find(secici).exists(), secici).toBe(true)
    }
    // 3. sekme — Ticari & Ek
    for (const secici of ['#mersisNo', '#ticaretSicilNo', '#webSitesi', '#kepAdresi', '#eFaturaMukellefi', '#eArsivMukellefi', '#temsilciId', '#etiketler', '#notlar']) {
      expect(paneller[2].find(secici).exists(), secici).toBe(true)
    }
    // Alanlar yalnizca kendi sekmesinde: IBAN Temel'de degil, ad Ticari & Ek'te degil.
    expect(paneller[0].find('#iban').exists()).toBe(false)
    expect(paneller[2].find('#ad').exists()).toBe(false)

    // Bolumler korunur (5 mantiksal bolum, 3 sekme altinda gruplanir).
    expect(wrapper.findAll('.dialog-form .form-section')).toHaveLength(5)
  })

  it('varsayilan sekme Temel Bilgiler; sekme basliklari erisilebilir (role=tab, aria-selected)', async () => {
    const wrapper = mountDialog()
    await flushPromises()

    expect(aktifSekmeIndeksi(wrapper)).toBe(0)
    const basliklar = sekmeler(wrapper)
    expect(basliklar[0].attributes('role')).toBe('tab')
    expect(basliklar[0].attributes('aria-selected')).toBe('true')
    expect(basliklar[1].attributes('aria-selected')).toBe('false')
    expect(basliklar[2].attributes('aria-selected')).toBe('false')
    // Sekme listesi role=tablist; PrimeVue kok kabina gecis (pt) ile verilir.
    expect(wrapper.find('.p-tabview-tablist').attributes('role')).toBe('tablist')
    expect(wrapper.find('.p-tabview').attributes('role')).toBe('group')
    // Pasif panel gizli, aktif panel gorunur.
    const paneller = wrapper.findAll('.p-tabview-panels [role="tabpanel"]')
    expect(paneller[0].isVisible()).toBe(true)
    expect(paneller[1].isVisible()).toBe(false)
    expect(paneller[2].isVisible()).toBe(false)
  })

  it('form etiketleri ilgili alanlara baglidir (label for -> alan id)', async () => {
    const wrapper = mountDialog()
    await flushPromises()

    const etiketler = wrapper.findAll('.dialog-form label[for]')
    expect(etiketler.length).toBeGreaterThanOrEqual(20)
    for (const etiket of etiketler) {
      const hedef = etiket.attributes('for')
      expect(wrapper.find(`#${hedef}`).exists(), `label for="${hedef}"`).toBe(true)
    }
  })

  it('yeniden acilista sekme ilk sekmeye doner', async () => {
    const wrapper = mountDialog()
    await flushPromises()

    await sekmeler(wrapper)[2].trigger('click')
    await flushPromises()
    expect(aktifSekmeIndeksi(wrapper)).toBe(2)

    await wrapper.setProps({ visible: false })
    await wrapper.setProps({ visible: true })
    await flushPromises()
    expect(aktifSekmeIndeksi(wrapper)).toBe(0)
  })

  it('hata hangi sekmedeyse kaydet sonrasi o sekmeye gecilir ve hata ozeti gorunur kalir', async () => {
    // 1) ad hatasi (Temel) — kullanici 3. sekmedeyken kaydetmeye calisir.
    const wrapper = mountDialog()
    await flushPromises()
    await sekmeler(wrapper)[2].trigger('click')
    await flushPromises()
    expect(aktifSekmeIndeksi(wrapper)).toBe(2)

    await wrapper.vm.kaydet()
    await flushPromises()
    expect(ekle).not.toHaveBeenCalled()
    expect(wrapper.find('.form-hata-ozet').exists()).toBe(true)
    expect(aktifSekmeIndeksi(wrapper)).toBe(0)
    expect(wrapper.find('#ad-hata').exists()).toBe(true)

    // 2) iban hatasi (Adres & Finans) — gecerli ad girilir, gecersiz IBAN kalir.
    await wrapper.find('#ad').setValue('IBAN Hatali Cari')
    await wrapper.find('#iban').setValue('TR123')
    await wrapper.vm.kaydet()
    await flushPromises()
    expect(aktifSekmeIndeksi(wrapper)).toBe(1)
    expect(wrapper.find('#iban-hata').exists()).toBe(true)
    expect(wrapper.find('.form-hata-ozet').exists()).toBe(true)

    // 3) vergi numarasi (sunucu hatasi) — Temel Bilgiler sekmesine doner.
    await wrapper.find('#iban').setValue('')
    guncelle.mockRejectedValueOnce({ response: { data: { message: 'Bu vergi numarası zaten kayıtlı.' } } })
    const duzenle = mountDialog({
      cariId: 5,
      baslangicVerisi: { id: 5, ad: 'Mevcut Cari', vergiNumarasi: '1234567890', aktif: true }
    })
    await flushPromises()
    await sekmeler(duzenle)[2].trigger('click')
    await flushPromises()
    await duzenle.vm.kaydet()
    await flushPromises()
    expect(aktifSekmeIndeksi(duzenle)).toBe(0)
    expect(duzenle.find('#vergiNumarasi-hata').exists()).toBe(true)
  })

  it('alan -> sekme eslemesi tum alanlari kapsar (ticari alan hatasi Ticari & Ek sekmesi)', async () => {
    const wrapper = mountDialog()
    await flushPromises()

    // Ticari & Ek alanlari 3. sekmeye (indeks 2) eslenir.
    expect(wrapper.vm.hataSekmesi({ notlar: 'x' })).toBe(2)
    expect(wrapper.vm.hataSekmesi({ mersisNo: 'x' })).toBe(2)
    expect(wrapper.vm.hataSekmesi({ webSitesi: 'x' })).toBe(2)
    expect(wrapper.vm.hataSekmesi({ kepAdresi: 'x' })).toBe(2)
    expect(wrapper.vm.hataSekmesi({ temsilciId: 'x' })).toBe(2)
    // Adres & Finans alanlari 2. sekmeye (indeks 1).
    expect(wrapper.vm.hataSekmesi({ iban: 'x' })).toBe(1)
    expect(wrapper.vm.hataSekmesi({ il: 'x' })).toBe(1)
    expect(wrapper.vm.hataSekmesi({ krediLimiti: 'x' })).toBe(1)
    // Temel alanlar 1. sekmeye (indeks 0); ilk hata alani onceliklidir.
    expect(wrapper.vm.hataSekmesi({ ad: 'x' })).toBe(0)
    expect(wrapper.vm.hataSekmesi({ email: 'x' })).toBe(0)
    expect(wrapper.vm.hataSekmesi({ ad: 'x', iban: 'y' })).toBe(0)
    expect(wrapper.vm.hataSekmesi({ iban: 'y', notlar: 'z' })).toBe(1)
    // Eslesmeyen alan mevcut sekmeyi degistirmez.
    expect(wrapper.vm.hataSekmesi({ bilinmeyen: 'x' })).toBeNull()
    expect(wrapper.vm.hataSekmesi({})).toBeNull()
  })

  it('duzenleme modunda Aktif anahtari Ek Bilgiler bolumunde yer alir', async () => {
    const wrapper = mountDialog({
      cariId: 5,
      baslangicVerisi: { id: 5, ad: 'Mevcut Cari', aktif: true }
    })
    await flushPromises()

    expect(wrapper.find('.form-section--ek #aktif').exists()).toBe(true)
    expect(wrapper.find('.form-group--switch #aktif').exists()).toBe(true)
  })

  it('sekmeler arasi yukseklik sabit: panel alani sabit yukseklikte ve kendi icinde kayar', async () => {
    const kaynak = formKaynak()
    // PrimeVue TabView panel kabi sabit yukseklik alir (icerik kisa olsa bile
    // alan buyumez/kuculmez) ve yalnizca aktif panel icerigi kayar.
    const panelKurali = kaynak.match(/\.form-sekmeler :deep\(\.p-tabview-panels\)\s*\{([^}]*)\}/)
    expect(panelKurali).toBeTruthy()
    expect(panelKurali[1]).toMatch(/height:\s*clamp\(/)
    expect(panelKurali[1]).toMatch(/overflow-y:\s*auto/)
    expect(panelKurali[1]).not.toMatch(/^\s*max-height:/m)
    // Mobilde daha kompakt sabit yukseklik.
    expect(kaynak).toMatch(
      /@media \(max-width: 700px\)\s*\{[\s\S]*?\.form-sekmeler :deep\(\.p-tabview-panels\)\s*\{[^}]*height:\s*clamp\(/
    )

    // TabView bileseni bu sinifi tasir; panel kabi DOM'da gercekten olusur.
    const wrapper = mountDialog()
    await flushPromises()
    expect(wrapper.find('.p-tabview').classes()).toContain('form-sekmeler')
    expect(wrapper.find('.p-tabview-panels').exists()).toBe(true)
  })

  it('masaustunde sekme ici iki kolon, dar ekranda tek kolon duzeni tanimlidir', () => {
    const kaynak = formKaynak()
    expect(kaynak).toMatch(
      /\.form-sekme-kolonlar\s*\{[^}]*grid-template-columns:\s*repeat\(2,\s*minmax\(0,\s*1fr\)\)/
    )
    expect(kaynak).toMatch(
      /@media \(max-width: 900px\)\s*\{[\s\S]*?\.form-sekme-kolonlar\s*\{[^}]*grid-template-columns:\s*minmax\(0, 1fr\)/
    )
    expect(kaynak).toMatch(
      /@media \(max-width: 600px\)\s*\{[\s\S]*?\.form-row\s*\{[^}]*grid-template-columns:\s*minmax\(0, 1fr\)/
    )
    // Eski tek-ekran grid alanlari kaldirildi: sekmeler yuksekligi artik grid'e bagli degil.
    expect(kaynak).not.toMatch(/grid-template-areas/)
  })
})
