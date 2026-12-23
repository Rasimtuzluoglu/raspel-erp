import { describe, it, expect, vi, beforeEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import ToastService from 'primevue/toastservice'
import i18n from '../../../i18n.js'

const mocks = vi.hoisted(() => ({
  push: vi.fn(),
  sohbetEkAPI: {
    ara: vi.fn(),
    dosyalar: vi.fn(),
    dosyaArsivle: vi.fn(),
    baglamOdasi: vi.fn(),
    baglantilar: vi.fn(),
    gorevTamamla: vi.fn()
  }
}))

vi.mock('../../../api/index.js', () => ({
  sohbetEkAPI: mocks.sohbetEkAPI,
  sohbetAPI: {},
  sohbetOdaAPI: {},
  apiClient: { get: vi.fn(), post: vi.fn() }
}))

vi.mock('vue-router', () => ({
  useRouter: () => ({ push: mocks.push }),
  useRoute: () => undefined
}))

import SohbetAramaPaneli from '../SohbetAramaPaneli.vue'
import SohbetDosyaMerkezi from '../SohbetDosyaMerkezi.vue'
import SohbetGorevDialog from '../SohbetGorevDialog.vue'
import SohbetHatirlaticiDialog from '../SohbetHatirlaticiDialog.vue'
import SohbetBaglamButonu from '../SohbetBaglamButonu.vue'
import SohbetBaglantilarDialog from '../SohbetBaglantilarDialog.vue'

const ButtonStub = {
  props: ['label', 'icon', 'disabled', 'loading'],
  template:
    '<button type="button" v-bind="$attrs" :disabled="disabled" @click="$emit(\'click\')"><slot />{{ label }}</button>'
}
const InputTextStub = {
  props: ['modelValue', 'disabled'],
  emits: ['update:modelValue', 'keyup'],
  template:
    '<input v-bind="$attrs" :value="modelValue" :disabled="disabled" @input="$emit(\'update:modelValue\', $event.target.value)" @keyup="$emit(\'keyup\', $event)" />'
}
const DialogStub = {
  props: ['visible'],
  template: '<div class="dialog-stub" v-if="visible !== false"><slot /><slot name="footer" /></div>'
}
const stubs = {
  AppDialog: DialogStub,
  Button: ButtonStub,
  InputText: InputTextStub,
  Dropdown: true,
  Textarea: true,
  EmptyState: {
    props: ['message'],
    template: '<div class="empty-state-stub">{{ message }}</div>'
  },
  Tag: {
    props: ['value'],
    template: '<span class="tag-stub">{{ value }}</span>'
  }
}

const kur = (bilesen, props = {}) =>
  mount(bilesen, {
    props,
    global: { stubs, plugins: [ToastService, i18n] }
  })

describe('SohbetAramaPaneli', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    mocks.sohbetEkAPI.ara.mockResolvedValue({
      data: [
        {
          id: 501,
          odaId: 5,
          odaAd: 'Satış Ekibi',
          kullaniciId: 2,
          kullaniciAd: 'Ali Veli',
          mesaj: 'Fatura hakkinda not',
          dosyaUrl: null,
          tur: 'METIN',
          icNot: true,
          olusturmaTarihi: '2026-12-23T10:00:00'
        }
      ]
    })
  })

  it('kanal kapsaminda arar, filtreleri gonderir ve sonuca tiklayinca secer', async () => {
    const w = kur(SohbetAramaPaneli, { visible: true, odaId: 5, kullanicilar: [{ id: 2, displayName: 'Ali Veli' }] })
    await flushPromises()
    const st = w.vm.$.setupState
    expect(st.filtre.kapsam).toBe('kanal')

    st.filtre.q = 'fatura'
    st.filtre.gonderenId = 2
    st.filtre.tur = 'METIN'
    st.filtre.icNot = 'ic'
    st.filtre.baslangic = '2026-12-01'
    st.filtre.bitis = '2026-12-31'
    await st.ara(false)
    await flushPromises()

    expect(mocks.sohbetEkAPI.ara).toHaveBeenCalledWith({
      q: 'fatura',
      limit: 30,
      odaId: 5,
      gonderenId: 2,
      baslangic: '2026-12-01',
      bitis: '2026-12-31',
      tur: 'METIN',
      icNot: true
    })
    const sonuc = w.find('.arama-sonuc')
    expect(sonuc.exists()).toBe(true)
    expect(sonuc.text()).toContain('Satış Ekibi')
    expect(sonuc.text()).toContain('Ali Veli')
    await sonuc.trigger('click')
    expect(w.emitted('sec')[0][0].id).toBe(501)
    expect(w.emitted('update:visible')[0]).toEqual([false])
  })

  it('genel kapsamda genelOnly gonderir; bos aramada uyari yayinlar', async () => {
    const w = kur(SohbetAramaPaneli, { visible: true, odaId: null, kullanicilar: [] })
    await flushPromises()
    const st = w.vm.$.setupState
    expect(st.filtre.kapsam).toBe('genel')

    st.filtre.q = '  '
    await st.ara(false)
    expect(mocks.sohbetEkAPI.ara).not.toHaveBeenCalled()
    expect(w.emitted('hata')[0][0]).toContain('Arama metni')

    st.filtre.q = 'rapor'
    st.filtre.kapsam = 'genel'
    await st.ara(false)
    expect(mocks.sohbetEkAPI.ara).toHaveBeenCalledWith({ q: 'rapor', limit: 30, genelOnly: true })
  })
})

describe('SohbetDosyaMerkezi', () => {
  const dosya = {
    id: 7,
    sirketId: 1,
    odaId: 5,
    mesajId: 101,
    yukleyenKullaniciId: 2,
    yukleyenKullaniciAd: 'Ali Veli',
    dosyaAdi: 'rapor.pdf',
    dosyaUrl: '/api/uploads/sohbet/rapor.pdf',
    mimeTipi: 'application/pdf',
    boyut: 2048,
    tur: 'PDF',
    sesSuresiMs: null,
    arsivli: false,
    arsivleyenKullaniciId: null,
    arsivTarihi: null,
    olusturmaTarihi: '2026-12-23T10:00:00'
  }

  beforeEach(() => {
    vi.clearAllMocks()
    mocks.sohbetEkAPI.dosyalar.mockResolvedValue({ data: [{ ...dosya }] })
    mocks.sohbetEkAPI.dosyaArsivle.mockImplementation((id, arsivli) =>
      Promise.resolve({ data: { ...dosya, arsivli } })
    )
  })

  it('dosyalari listeler, filtre gonderir ve arsiv durumunu gunceller', async () => {
    const w = kur(SohbetDosyaMerkezi, {
      visible: true,
      odalar: [{ id: 5, ad: 'Satış Ekibi' }]
    })
    await flushPromises()
    expect(mocks.sohbetEkAPI.dosyalar).toHaveBeenCalledWith(
      expect.objectContaining({ limit: 40, arsivli: false })
    )
    const kart = w.find('.dosya-kart')
    expect(kart.exists()).toBe(true)
    expect(kart.text()).toContain('rapor.pdf')
    expect(kart.text()).toContain('2.0 KB')
    expect(kart.text()).toContain('Ali Veli')
    expect(kart.text()).toContain('Satış Ekibi')
    expect(kart.find('.dosya-ac').attributes('href')).toBe('/api/uploads/sohbet/rapor.pdf')

    await kart.find('.dosya-arsiv-btn').trigger('click')
    await flushPromises()
    expect(mocks.sohbetEkAPI.dosyaArsivle).toHaveBeenCalledWith(7, true)
    expect(w.find('.dosya-kart').classes()).toContain('dosya-kart--arsiv')
    expect(w.find('.dosya-kart').text()).toContain('Arşivden çıkar')

    const st = w.vm.$.setupState
    st.filtre.q = 'rapor'
    st.filtre.tur = 'SESLI'
    st.filtre.arsiv = 'arsiv'
    st.filtre.kapsam = 'oda'
    st.filtre.odaId = 5
    await st.ara(false)
    expect(mocks.sohbetEkAPI.dosyalar).toHaveBeenLastCalledWith({
      limit: 40,
      q: 'rapor',
      tur: 'SESLI',
      arsivli: true,
      odaId: 5
    })
  })
})

describe('Sohbet gorev/hatirlatici dialoglari', () => {
  beforeEach(() => vi.clearAllMocks())

  it('gorev dialogu mesajdan on doldurur ve kaydet olayini yayinlar', async () => {
    const mesaj = { id: 101, mesaj: 'Teklifi takip etmemiz gerekiyor' }
    const w = kur(SohbetGorevDialog, {
      visible: true,
      mesaj,
      kullanicilar: [{ id: 2, displayName: 'Ali Veli' }],
      kullaniciId: 1
    })
    const st = w.vm.$.setupState
    expect(st.form.baslik).toContain('Teklifi takip')
    expect(w.text()).toContain('Teklifi takip etmemiz gerekiyor')

    st.form.aciklama = 'Musteriyi ara'
    st.form.bitisTarihi = '2026-12-30'
    st.form.oncelik = 'YUKSEK'
    st.form.kullaniciId = 2
    await w.find('button[type="button"]').trigger('click')
    // ilk buton iptal olabilir; kaydet'i dogrudan cagir
    st.kaydet()
    const kaydet = w.emitted('kaydet')
    expect(kaydet).toBeTruthy()
    expect(kaydet[0][0]).toEqual({
      baslik: 'Teklifi takip etmemiz gerekiyor',
      aciklama: 'Musteriyi ara',
      bitisTarihi: '2026-12-30',
      oncelik: 'YUKSEK',
      kullaniciId: 2
    })
  })

  it('hatirlatici dialogu tarih ve saati birlestirir', async () => {
    const w = kur(SohbetHatirlaticiDialog, {
      visible: true,
      mesaj: { id: 101, mesaj: 'Geri ara' },
      kullaniciId: 1
    })
    const st = w.vm.$.setupState
    st.form.baslik = 'Geri ara'
    st.form.tarih = '2026-12-30'
    st.form.saat = '14:30'
    st.kaydet()
    expect(w.emitted('kaydet')[0][0]).toEqual({
      baslik: 'Geri ara',
      tarih: '2026-12-30',
      saat: '14:30',
      hatirlatmaZamani: '2026-12-30T14:30:00',
      kullaniciId: 1
    })
  })
})

describe('SohbetBaglantilarDialog', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    mocks.sohbetEkAPI.baglantilar.mockResolvedValue({
      data: {
        gorevler: [
          {
            gorevId: 55,
            mesajId: 101,
            baslik: 'Teklifi takip et',
            durum: 'BEKLIYOR',
            atananKullaniciId: 2,
            atananKullaniciAd: 'Ali Veli',
            bitisTarihi: '2026-12-30',
            oncelik: 'YUKSEK'
          },
          {
            gorevId: 56,
            mesajId: 102,
            baslik: 'Baskasinin gorevi',
            durum: 'BEKLIYOR',
            atananKullaniciId: 9,
            atananKullaniciAd: 'Veli',
            bitisTarihi: null,
            oncelik: 'DUSUK'
          }
        ],
        hatirlaticilar: [
          {
            hatirlaticiId: 66,
            mesajId: 101,
            baslik: 'Geri ara',
            hatirlatmaZamani: '2026-12-30T14:30:00',
            bildirildi: false
          }
        ]
      }
    })
    mocks.sohbetEkAPI.gorevTamamla.mockResolvedValue({
      data: { gorevId: 55, durum: 'TAMAMLANDI' }
    })
  })

  it('gorevleri yukler, atanan kisi icin tamamla gosterir ve durumu gunceller', async () => {
    const w = kur(SohbetBaglantilarDialog, { visible: true, odaId: 5, kullaniciId: 2 })
    await flushPromises()
    expect(mocks.sohbetEkAPI.baglantilar).toHaveBeenCalledWith(5)
    expect(w.text()).toContain('Teklifi takip et')
    expect(w.text()).toContain('Geri ara')
    const tamamlaBtns = w.findAll('button').filter((b) => b.text().includes('Tamamla'))
    expect(tamamlaBtns.length).toBe(1)

    await tamamlaBtns[0].trigger('click')
    await flushPromises()
    expect(mocks.sohbetEkAPI.gorevTamamla).toHaveBeenCalledWith(55)
    expect(w.text()).toContain('Tamamlandı')
    expect(w.emitted('gorev-guncellendi')[0][0]).toMatchObject({ gorevId: 55, durum: 'TAMAMLANDI' })
  })
})

describe('SohbetBaglamButonu', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    mocks.sohbetEkAPI.baglamOdasi.mockResolvedValue({ data: { id: 77 } })
  })

  it('baglam odasini olusturup sohbet rotasina query ile gider', async () => {
    const w = kur(SohbetBaglamButonu, { tur: 'FATURA', kayitId: 12 })
    const btn = w.find('[data-test="sohbet-ac"]')
    expect(btn.exists()).toBe(true)
    expect(btn.attributes('aria-label')).toBeTruthy()
    await btn.trigger('click')
    await flushPromises()
    expect(mocks.sohbetEkAPI.baglamOdasi).toHaveBeenCalledWith('FATURA', 12)
    expect(mocks.push).toHaveBeenCalledWith({ path: '/sohbet', query: { oda: 77 } })
  })
})
