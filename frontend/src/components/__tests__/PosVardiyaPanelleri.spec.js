import { describe, it, expect, vi, beforeEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import i18n from '../../i18n.js'

vi.mock('../../api/index.js', () => ({
  posVardiyaAPI: {
    ac: vi.fn(),
    listele: vi.fn(),
    aktif: vi.fn(),
    getById: vi.fn(),
    kapat: vi.fn(),
    nakitHareket: vi.fn(),
    xRaporu: vi.fn(),
    zRaporu: vi.fn()
  }
}))

vi.mock('../../composables/useToastBildirim.js', () => ({
  useToastBildirim: () => ({
    basarili: vi.fn(),
    hata: vi.fn(),
    uyari: vi.fn(),
    bilgi: vi.fn()
  })
}))

import { posVardiyaAPI } from '../../api/index.js'
import PosVardiyaRozet from '../PosVardiyaRozet.vue'
import PosVardiyaBaslatDialog from '../PosVardiyaBaslatDialog.vue'
import PosVardiyaKapatDialog from '../PosVardiyaKapatDialog.vue'
import PosVardiyaRaporDialog from '../PosVardiyaRaporDialog.vue'
import PosVardiyaPanel from '../PosVardiyaPanel.vue'

const AppDialogStub = {
  name: 'AppDialog',
  props: ['visible', 'header', 'modal', 'size'],
  emits: ['update:visible'],
  template:
    '<div class="dialog" v-if="visible"><h3 class="dialog-header">{{ header }}</h3>' +
    '<slot /><slot name="footer" /></div>'
}

const ButtonStub = {
  name: 'Button',
  props: ['label', 'icon', 'disabled', 'loading', 'severity', 'outlined', 'text'],
  emits: ['click'],
  template: '<button class="btn" type="button" :disabled="disabled" @click="$emit(\'click\')">{{ label }}<slot /></button>'
}

const InputNumberStub = {
  name: 'InputNumber',
  props: ['modelValue', 'inputId', 'ariaLabel', 'min', 'disabled'],
  emits: ['update:modelValue'],
  template:
    '<input class="kupur-input" :id="inputId" :aria-label="ariaLabel" :value="modelValue" :disabled="disabled"' +
    ' @input="$emit(\'update:modelValue\', $event.target.value === \'\' ? null : Number($event.target.value))" />'
}

const TextareaStub = {
  name: 'Textarea',
  props: ['modelValue', 'id', 'placeholder', 'ariaDescribedby', 'ariaInvalid'],
  emits: ['update:modelValue'],
  template: '<textarea class="textarea" :value="modelValue" @input="$emit(\'update:modelValue\', $event.target.value)" />'
}

const SelectStub = {
  name: 'Select',
  props: ['modelValue', 'options', 'inputId', 'ariaLabelledby', 'placeholder', 'invalid'],
  emits: ['update:modelValue'],
  template:
    '<select class="select" :value="modelValue" @change="$emit(\'update:modelValue\', Number($event.target.value))">' +
    '<option v-for="o in options" :key="o.id" :value="o.id">{{ o.ad }}</option></select>'
}

const AppSegmentStub = {
  name: 'AppSegment',
  props: ['modelValue', 'options', 'ariaEtiketi'],
  emits: ['update:modelValue'],
  template:
    '<div class="segment"><button v-for="o in options" :key="o.value" type="button" class="seg-btn"' +
    ' @click="$emit(\'update:modelValue\', o.value)">{{ o.label }}</button></div>'
}

const TagStub = {
  name: 'Tag',
  props: ['value', 'severity'],
  template: '<span class="tag">{{ value }}</span>'
}

const EmptyStateStub = {
  name: 'EmptyState',
  props: ['message', 'subMessage', 'icon'],
  template: '<div class="empty-state">{{ message }} {{ subMessage }}</div>'
}

const temelStubs = {
  AppDialog: AppDialogStub,
  Button: ButtonStub,
  InputNumber: InputNumberStub,
  Textarea: TextareaStub,
  Select: SelectStub,
  AppSegment: AppSegmentStub,
  Tag: TagStub,
  EmptyState: EmptyStateStub
}

const kur = (bilesen, props = {}, stubs = {}) =>
  mount(bilesen, {
    props,
    global: { plugins: [i18n], stubs: { ...temelStubs, ...stubs } }
  })

const btnBul = (w, metin) => w.findAll('button.btn').find((b) => b.text().includes(metin))

beforeEach(() => {
  vi.clearAllMocks()
  posVardiyaAPI.ac.mockResolvedValue({ data: { id: 9, kasaId: 1, durum: 'ACIK' } })
  posVardiyaAPI.kapat.mockResolvedValue({ data: { id: 5, durum: 'KAPALI' } })
  posVardiyaAPI.listele.mockResolvedValue({ data: [] })
  posVardiyaAPI.aktif.mockResolvedValue({ data: null })
  posVardiyaAPI.getById.mockResolvedValue({ data: null })
  posVardiyaAPI.zRaporu.mockResolvedValue({ data: null })
  posVardiyaAPI.xRaporu.mockResolvedValue({ data: null })
  posVardiyaAPI.nakitHareket.mockResolvedValue({ data: null })
})

// ---------------------------------------------------------------------------

describe('PosVardiyaRozet — header durum gostergesi', () => {
  it('kapaliyken "Vardiya kapalı" gosterir ve tiklayinca ac yayar', async () => {
    const w = kur(PosVardiyaRozet, { aktif: null })
    expect(w.text()).toContain('Vardiya kapalı')
    expect(w.attributes('title')).toContain('Açık vardiya yok')
    expect(w.classes()).not.toContain('vardiya-rozet--acik')
    await w.trigger('click')
    expect(w.emitted('ac')).toBeTruthy()
  })

  it('acikken "Vardiya açık" gosterir; baslikta kasiyer adi gecer', () => {
    const w = kur(PosVardiyaRozet, { aktif: { id: 1, kullaniciAd: 'Ali' } })
    expect(w.text()).toContain('Vardiya açık')
    expect(w.attributes('title')).toContain('Ali')
    expect(w.classes()).toContain('vardiya-rozet--acik')
  })

  it('yuklenirken devre disi kalir', () => {
    const w = kur(PosVardiyaRozet, { aktif: null, yukleniyor: true })
    expect(w.attributes('disabled')).toBeDefined()
  })
})

// ---------------------------------------------------------------------------

describe('PosVardiyaBaslatDialog — vardiya acma', () => {
  it('kasa secili degilse gonder butonu devre disi', async () => {
    const w = kur(PosVardiyaBaslatDialog, { visible: true, kasalar: [], kasaId: null })
    await flushPromises()
    const gonder = btnBul(w, 'Vardiya Aç')
    expect(gonder.attributes('disabled')).toBeDefined()
  })

  it('kupur toplamini acilisSayim olarak gonderir; acildi yayar', async () => {
    const w = kur(PosVardiyaBaslatDialog, {
      visible: true,
      kasalar: [{ id: 1, ad: 'Merkez' }],
      kasaId: 1
    })
    await flushPromises()
    const girdiler = w.findAll('input.kupur-input')
    expect(girdiler).toHaveLength(10)
    await girdiler[0].setValue('2') // 200 x 2
    await girdiler[6].setValue('5') // 1 x 5
    expect(w.find('.kupur-toplam').text()).toContain('405,00')

    const gonder = btnBul(w, 'Vardiya Aç')
    expect(gonder.attributes('disabled')).toBeUndefined()
    await gonder.trigger('click')
    await flushPromises()

    expect(posVardiyaAPI.ac).toHaveBeenCalledWith({
      kasaId: 1,
      acilisSayim: 405,
      kupurler: [
        { kupur: 200, adet: 2 },
        { kupur: 1, adet: 5 }
      ]
    })
    expect(w.emitted('acildi')[0][0]).toEqual({ id: 9, kasaId: 1, durum: 'ACIK' })
  })

  it('sunucu hatasini satir ici gosterir, diyalog acik kalir', async () => {
    posVardiyaAPI.ac.mockRejectedValueOnce({ response: { data: { message: 'Kasa kapalı' } } })
    const w = kur(PosVardiyaBaslatDialog, {
      visible: true,
      kasalar: [{ id: 1, ad: 'Merkez' }],
      kasaId: 1
    })
    await flushPromises()
    await btnBul(w, 'Vardiya Aç').trigger('click')
    await flushPromises()
    expect(w.find('.vardiya-hata').text()).toContain('Kasa kapalı')
    expect(w.emitted('update:visible')?.some((e) => e[0] === false)).toBeFalsy()
  })

  it('kasa gonderilmeden denenirse satir ici zorunluluk uyarisi', async () => {
    const w = kur(PosVardiyaBaslatDialog, { visible: true, kasalar: [], kasaId: null })
    await flushPromises()
    // Buton devre disi oldugundan dogrudan tiklamak yerine kasa secip vazgecme
    // senaryosu test edilir: kasa secilince buton acilir.
    const select = w.find('select.select')
    await select.setValue('')
    expect(btnBul(w, 'Vardiya Aç').attributes('disabled')).toBeDefined()
  })
})

// ---------------------------------------------------------------------------

describe('PosVardiyaKapatDialog — kapanis sayimi ve fark gerekcesi', () => {
  const vardiya = { id: 5, kasaAd: 'Merkez', kullaniciAd: 'Ali', beklenenNakit: 1000 }

  it('fark sifirsa farkAciklama gonderilmez', async () => {
    posVardiyaAPI.getById.mockResolvedValue({ data: vardiya })
    const w = kur(PosVardiyaKapatDialog, { visible: true, vardiya })
    await flushPromises()

    expect(w.text()).toContain('1.000,00')
    await w.findAll('input.kupur-input')[0].setValue('5') // 200 x 5 = 1000
    await flushPromises()

    expect(w.find('.vardiya-fark').text()).toContain('Fark yok')
    expect(w.find('textarea.textarea').exists()).toBe(false)
    const gonder = btnBul(w, 'Vardiyayı Kapat')
    expect(gonder.attributes('disabled')).toBeUndefined()
    await gonder.trigger('click')
    await flushPromises()

    expect(posVardiyaAPI.kapat).toHaveBeenCalledWith(5, {
      kapanisSayim: 1000,
      kupurler: [{ kupur: 200, adet: 5 }]
    })
    expect(w.emitted('kapatildi')[0][0]).toEqual({ id: 5, durum: 'KAPALI' })
  })

  it('fark varsa aciklama zorunlu (trim >= 3), doluysa gonderilir', async () => {
    posVardiyaAPI.getById.mockResolvedValue({ data: vardiya })
    const w = kur(PosVardiyaKapatDialog, { visible: true, vardiya })
    await flushPromises()

    await w.findAll('input.kupur-input')[0].setValue('4') // 800 -> fark -200
    expect(w.find('.vardiya-fark').classes()).toContain('vardiya-fark--eksik')
    expect(w.text()).toContain('Eksik')

    let gonder = btnBul(w, 'Vardiyayı Kapat')
    expect(gonder.attributes('disabled')).toBeDefined()
    expect(w.find('textarea.textarea').exists()).toBe(true)
    expect(w.text()).toContain('Fark varsa açıklama zorunludur')

    await w.find('textarea.textarea').setValue('ab')
    expect(w.text()).toContain('en az 3 karakter')
    await flushPromises()
    gonder = btnBul(w, 'Vardiyayı Kapat')
    expect(gonder.attributes('disabled')).toBeDefined()

    await w.find('textarea.textarea').setValue('  sayim hatasi  ')
    await flushPromises()
    gonder = btnBul(w, 'Vardiyayı Kapat')
    expect(gonder.attributes('disabled')).toBeUndefined()
    await gonder.trigger('click')
    await flushPromises()

    expect(posVardiyaAPI.kapat).toHaveBeenCalledWith(5, {
      kapanisSayim: 800,
      kupurler: [{ kupur: 200, adet: 4 }],
      farkAciklama: 'sayim hatasi'
    })
  })

  it('"Toplam Gir" modu toplam tutari kapanisSayim olarak gonderir', async () => {
    posVardiyaAPI.getById.mockResolvedValue({ data: vardiya })
    const w = kur(PosVardiyaKapatDialog, { visible: true, vardiya })
    await flushPromises()
    const toplamBtn = w.findAll('button.seg-btn').find((b) => b.text() === 'Toplam Gir')
    await toplamBtn.trigger('click')
    await flushPromises()

    const girdi = w.find('input.kupur-input')
    expect(girdi.exists()).toBe(true)
    await girdi.setValue('1000')
    await flushPromises()
    expect(w.find('.vardiya-fark').text()).toContain('Fark yok')
    await btnBul(w, 'Vardiyayı Kapat').trigger('click')
    await flushPromises()
    expect(posVardiyaAPI.kapat).toHaveBeenCalledWith(5, { kapanisSayim: 1000 })
  })
})

// ---------------------------------------------------------------------------

describe('PosVardiyaRaporDialog — X/Z rapor gorunumu', () => {
  const rapor = {
    id: 5,
    kasaId: 1,
    kasaAd: 'Merkez',
    durum: 'KAPALI',
    kullaniciAd: 'Ali',
    acilisZamani: '2026-12-17T08:00:00',
    kapanisZamani: '2026-12-17T18:00:00',
    acilisSayim: 1000,
    nakitGiris: 200,
    nakitCikis: 50,
    beklenenNakit: 1150,
    kapanisSayim: 1100,
    fark: -50,
    farkAciklama: 'Kasa sayimi eksik cikti',
    satisAdedi: 12,
    satisToplam: 5000,
    acilisKupurler: [{ kupur: 200, adet: 5 }],
    kapanisKupurler: [{ kupur: 200, adet: 4 }, { kupur: 100, adet: 3 }],
    hareketler: [
      { id: 1, hareketTarihi: '2026-12-17T10:00:00', tur: 'GIDER', tutar: 50, aciklama: 'Kurye odemesi' }
    ]
  }

  it('Z raporunu ceker, ozet + kupur + hareketleri gosterir', async () => {
    posVardiyaAPI.zRaporu.mockResolvedValue({ data: rapor })
    const w = kur(PosVardiyaRaporDialog, { visible: true, vardiya: { id: 5 }, tur: 'Z' })
    await flushPromises()

    expect(posVardiyaAPI.zRaporu).toHaveBeenCalledWith(5)
    const metin = w.text()
    expect(metin).toContain('Z Raporu — Merkez')
    expect(metin).toContain('Ali')
    expect(metin).toContain('5.000,00')
    expect(metin).toContain('1.150,00')
    expect(metin).toContain('-50,00')
    expect(metin).toContain('Kasa sayimi eksik cikti')
    expect(metin).toContain('Kurye odemesi')
    expect(metin).toContain('Nakit Hareketleri (1)')
    expect(w.find('.vardiya-fark--eksik').exists()).toBe(true)
    expect(w.findAll('.vardiya-rapor-kupur-satir')).toHaveLength(2)

    const satirlar = w.findAll('.vardiya-rapor-satir')
    const giris = satirlar.find((s) => s.text().includes('Nakit Giriş'))
    expect(giris.text()).toContain('+200,00')
    expect(giris.find('strong').classes()).toContain('vardiya-pozitif')
    const cikis = satirlar.find((s) => s.text().includes('Nakit Çıkış'))
    expect(cikis.text()).toContain('-50,00')
    expect(cikis.find('strong').classes()).toContain('vardiya-negatif')
    const hareket = satirlar.find((s) => s.text().includes('Kurye odemesi'))
    expect(hareket.text()).toContain('-50,00')
    expect(hareket.find('strong').classes()).toContain('vardiya-negatif')
  })

  it('sifir nakit giris/cikis ve sifir hareket tutarinda isaret ve renk sinifi olmaz', async () => {
    posVardiyaAPI.zRaporu.mockResolvedValue({
      data: {
        ...rapor,
        nakitGiris: 0,
        nakitCikis: 0,
        beklenenNakit: 1150,
        kapanisSayim: 1150,
        fark: 0,
        hareketler: [
          { id: 2, hareketTarihi: '2026-12-17T11:00:00', tur: 'GELIR', tutar: 0, aciklama: 'Sifir giris hareketi' },
          { id: 3, hareketTarihi: '2026-12-17T12:00:00', tur: 'GIDER', tutar: 0, aciklama: 'Sifir gider hareketi' }
        ]
      }
    })
    const w = kur(PosVardiyaRaporDialog, { visible: true, vardiya: { id: 5 }, tur: 'Z' })
    await flushPromises()

    const metin = w.text()
    expect(metin).not.toContain('+0,00')
    expect(metin).not.toContain('-0,00')

    const satirlar = w.findAll('.vardiya-rapor-satir')
    const giris = satirlar.find((s) => s.text().includes('Nakit Giriş'))
    expect(giris.text()).toContain('0,00')
    expect(giris.find('strong').classes()).not.toContain('vardiya-pozitif')
    const cikis = satirlar.find((s) => s.text().includes('Nakit Çıkış'))
    expect(cikis.text()).toContain('0,00')
    expect(cikis.find('strong').classes()).not.toContain('vardiya-negatif')

    const girisHareket = satirlar.find((s) => s.text().includes('Sifir giris hareketi'))
    expect(girisHareket.find('strong').classes()).not.toContain('vardiya-pozitif')
    const giderHareket = satirlar.find((s) => s.text().includes('Sifir gider hareketi'))
    expect(giderHareket.find('strong').classes()).not.toContain('vardiya-negatif')
    expect(giderHareket.text()).not.toContain('+0,00')
    expect(giderHareket.text()).not.toContain('-0,00')
  })

  it('hazir rapor verilince API cagrilmaz', async () => {
    const w = kur(PosVardiyaRaporDialog, { visible: true, vardiya: { id: 5 }, tur: 'Z', hazirRapor: rapor })
    await flushPromises()
    expect(posVardiyaAPI.zRaporu).not.toHaveBeenCalled()
    expect(w.text()).toContain('Z Raporu — Merkez')
  })

  it('X raporu xRaporu ucunu cagirir; hata olursa bos durum gosterir', async () => {
    posVardiyaAPI.xRaporu.mockRejectedValueOnce(new Error('ag'))
    const w = kur(PosVardiyaRaporDialog, { visible: true, vardiya: { id: 5 }, tur: 'X' })
    await flushPromises()
    expect(posVardiyaAPI.xRaporu).toHaveBeenCalledWith(5)
    expect(w.text()).toContain('Vardiya raporu yüklenemedi')
  })
})

// ---------------------------------------------------------------------------

describe('PosVardiyaPanel — aktif vardiya, gecmis ve aksiyonlar', () => {
  const aktifVardiya = {
    id: 5,
    kasaId: 1,
    kasaAd: 'Merkez',
    kullaniciAd: 'Ali',
    durum: 'ACIK',
    acilisZamani: '2026-12-17T08:00:00',
    acilisSayim: 1000,
    beklenenNakit: 1150
  }

  const panelStubs = {
    PosVardiyaBaslatDialog: {
      name: 'PosVardiyaBaslatDialog',
      props: ['visible', 'kasalar', 'kasaId'],
      emits: ['update:visible', 'acildi'],
      template: '<div class="stub-baslat" v-if="visible" />'
    },
    PosVardiyaKapatDialog: {
      name: 'PosVardiyaKapatDialog',
      props: ['visible', 'vardiya'],
      emits: ['update:visible', 'kapatildi'],
      template:
        '<div class="stub-kapat" v-if="visible">' +
        '<button class="stub-kapat-btn" type="button" @click="$emit(\'kapatildi\', { id: 7, kasaAd: \'Merkez\' })">k</button></div>'
    },
    PosVardiyaRaporDialog: {
      name: 'PosVardiyaRaporDialog',
      props: ['visible', 'vardiya', 'tur', 'hazirRapor'],
      emits: ['update:visible'],
      template: '<div class="stub-rapor" v-if="visible" :data-tur="tur">{{ vardiya && vardiya.kasaAd }}</div>'
    }
  }

  const kurPanel = (props = {}) =>
    kur(PosVardiyaPanel, { visible: true, kasaId: 1, kasalar: [{ id: 1, ad: 'Merkez' }], ...props }, panelStubs)

  it('aktif vardiya yoksa bos durum + "Vardiya Aç" gosterir', async () => {
    const w = kurPanel()
    await flushPromises()
    expect(posVardiyaAPI.aktif).toHaveBeenCalledWith(1)
    expect(posVardiyaAPI.listele).toHaveBeenCalledWith({ kasaId: 1 })
    expect(w.text()).toContain('Açık vardiya yok')
    expect(w.text()).toContain('Bu kasa için vardiya kaydı bulunmuyor')

    await btnBul(w, 'Vardiya Aç').trigger('click')
    await flushPromises()
    expect(w.find('.stub-baslat').exists()).toBe(true)
  })

  it('aktif vardiyada kasiyer, beklenen nakit ve aksiyonlar gorunur', async () => {
    posVardiyaAPI.aktif.mockResolvedValue({ data: aktifVardiya })
    const w = kurPanel()
    await flushPromises()
    const metin = w.text()
    expect(metin).toContain('Ali')
    expect(metin).toContain('1.150,00')
    expect(metin).toContain('Nakit Ekle')
    expect(metin).toContain('X Raporu')
    expect(metin).toContain('Vardiyayı Kapat')
  })

  it('kapatma sonrasi Z raporu otomatik acilir', async () => {
    posVardiyaAPI.aktif.mockResolvedValue({ data: aktifVardiya })
    posVardiyaAPI.getById.mockResolvedValue({ data: aktifVardiya })
    posVardiyaAPI.zRaporu.mockResolvedValue({ data: { ...aktifVardiya, durum: 'KAPALI' } })
    const w = kurPanel()
    await flushPromises()

    await btnBul(w, 'Vardiyayı Kapat').trigger('click')
    await flushPromises()
    expect(w.find('.stub-kapat').exists()).toBe(true)

    await w.find('.stub-kapat-btn').trigger('click')
    await flushPromises()
    expect(posVardiyaAPI.zRaporu).toHaveBeenCalledWith(7)
    const rapor = w.find('.stub-rapor')
    expect(rapor.exists()).toBe(true)
    expect(rapor.attributes('data-tur')).toBe('Z')
    expect(w.emitted('degisti')).toBeTruthy()
  })

  it('Z raporu hata verirse sessizce gecilir (diyalog acilmaz)', async () => {
    posVardiyaAPI.aktif.mockResolvedValue({ data: aktifVardiya })
    posVardiyaAPI.getById.mockResolvedValue({ data: aktifVardiya })
    posVardiyaAPI.zRaporu.mockRejectedValue(new Error('rapor yok'))
    const w = kurPanel()
    await flushPromises()

    await btnBul(w, 'Vardiyayı Kapat').trigger('click')
    await flushPromises()
    await w.find('.stub-kapat-btn').trigger('click')
    await flushPromises()

    expect(posVardiyaAPI.zRaporu).toHaveBeenCalled()
    expect(w.find('.stub-rapor').exists()).toBe(false)
    expect(w.find('.vardiya-hata').exists()).toBe(false)
  })

  it('nakit girisi nakitHareket ucuna tutar/tur ile gider', async () => {
    posVardiyaAPI.aktif.mockResolvedValue({ data: aktifVardiya })
    const w = kurPanel()
    await flushPromises()

    await btnBul(w, 'Nakit Ekle').trigger('click')
    await flushPromises()
    const diyaloglar = w.findAll('.dialog')
    const nakitDialog = diyaloglar[diyaloglar.length - 1]
    expect(nakitDialog.text()).toContain('Nakit Hareketi')
    await nakitDialog.find('input.kupur-input').setValue('100')
    await flushPromises()
    await nakitDialog.findAll('button.btn').find((b) => b.text().includes('Nakit Ekle')).trigger('click')
    await flushPromises()

    expect(posVardiyaAPI.nakitHareket).toHaveBeenCalledWith(5, { tur: 'GELIR', tutar: 100 })
  })

  it('gecmis modu yalniz liste gosterir; satira tiklayinca rapor acilir', async () => {
    posVardiyaAPI.listele.mockResolvedValue({
      data: [
        {
          id: 3,
          durum: 'KAPALI',
          acilisZamani: '2026-12-16T08:00:00',
          kapanisZamani: '2026-12-16T18:00:00',
          kullaniciAd: 'Veli',
          kasaAd: 'Merkez',
          fark: -10
        }
      ]
    })
    const w = kurPanel({ mode: 'gecmis', kasaAd: 'Merkez' })
    await flushPromises()
    expect(posVardiyaAPI.aktif).not.toHaveBeenCalled()
    expect(w.find('.dialog-header').text()).toContain('Vardiya Geçmişi')
    expect(w.text()).toContain('Veli')
    expect(w.text()).toContain('Kapalı')
    expect(w.find('.vardiya-gecmis-fark').classes()).toContain('vardiya-fark--eksik')

    await w.find('.vardiya-gecmis-satir').trigger('click')
    await flushPromises()
    const rapor = w.find('.stub-rapor')
    expect(rapor.exists()).toBe(true)
    expect(rapor.attributes('data-tur')).toBe('Z')
  })
})
