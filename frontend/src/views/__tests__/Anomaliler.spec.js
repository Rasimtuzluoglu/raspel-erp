import { describe, it, expect, vi, beforeEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import i18n from '../../i18n.js'
import { useAuthStore } from '../../stores/authStore.js'
import AppSelect from '../../components/form/AppSelect.vue'
import {
  apiSayfaParametreleri,
  gorunurFiltre,
  kismiSeciliMi,
  ozetHesapla,
  secimIdleri,
  snoozeAktifMi,
  tumuSeciliMi,
  urlFiltreParametreleri,
  urlFiltreleriniOku,
  vakaGrupla
} from '../../utils/anomaliGelenKutusu.js'

const apiMocks = vi.hoisted(() => ({
  sayfa: vi.fn(),
  ozet: vi.fn(),
  durumGuncelle: vi.fn(),
  sorumlular: vi.fn(),
  ata: vi.fn(),
  topluAta: vi.fn(),
  topluDurum: vi.fn(),
  ertele: vi.fn(),
  topluErtele: vi.fn(),
  kuralAyarlari: vi.fn(),
  kuralAyarlariKaydet: vi.fn(),
  kuralAyarlariDryRun: vi.fn(),
  vaka: vi.fn(),
  excel: vi.fn()
}))

const routerMocks = vi.hoisted(() => ({
  push: vi.fn(),
  replace: vi.fn(() => Promise.resolve()),
  query: {}
}))

vi.mock('vue-router', () => ({
  useRouter: () => ({ push: routerMocks.push, replace: routerMocks.replace }),
  useRoute: () => ({ query: routerMocks.query })
}))

vi.mock('../../api/index.js', () => ({
  anomaliAPI: {
    sayfa: apiMocks.sayfa,
    ozet: apiMocks.ozet,
    durumGuncelle: apiMocks.durumGuncelle,
    sorumlular: apiMocks.sorumlular,
    ata: apiMocks.ata,
    topluAta: apiMocks.topluAta,
    topluDurum: apiMocks.topluDurum,
    ertele: apiMocks.ertele,
    topluErtele: apiMocks.topluErtele,
    kuralAyarlari: apiMocks.kuralAyarlari,
    kuralAyarlariKaydet: apiMocks.kuralAyarlariKaydet,
    kuralAyarlariDryRun: apiMocks.kuralAyarlariDryRun,
    vaka: apiMocks.vaka
  },
  excelAPI: {
    anomaliler: apiMocks.excel
  }
}))

vi.mock('../../composables/useToastBildirim.js', () => ({
  useToastBildirim: () => ({
    basarili: vi.fn(),
    hata: vi.fn(),
    uyari: vi.fn()
  })
}))

const t = (anahtar, parametreler) => i18n.global.t(anahtar, parametreler)

const anomaliler = () => [
  {
    id: 'a1',
    baslik: 'Mükerrer fatura şüphesi',
    aciklama: 'Aynı gün iki fatura',
    oneri: 'Faturaları karşılaştırın',
    seviye: 'YUKSEK',
    tur: 'MUKERRER_FATURA',
    durum: null,
    sorumluId: 5,
    sorumluAd: 'Ayşe Yönetici',
    cariId: 1,
    cariAd: 'Acme Ltd.',
    tutar: 100,
    ilgiliKayitNo: 'FTR-1',
    tespitTarihi: '2026-11-28T10:00:00'
  },
  {
    id: 'a2',
    baslik: 'Yüksek tutarlı işlem',
    aciklama: 'Eşik üstü fatura',
    oneri: 'Ödeme durumunu kontrol edin',
    seviye: 'ORTA',
    tur: 'YUKSEK_TUTAR',
    durum: null,
    sorumluId: null,
    sorumluAd: null,
    cariId: 1,
    cariAd: 'Acme Ltd.',
    tutar: 200,
    ilgiliKayitNo: 'FTR-2',
    tespitTarihi: '2026-11-28T10:00:00'
  },
  {
    id: 'a3',
    baslik: 'Mükerrer ödeme şüphesi',
    aciklama: 'Aynı faturaya iki tahsilat',
    oneri: 'Hareketleri karşılaştırın',
    seviye: 'YUKSEK',
    tur: 'MUKERRER_ODEME',
    durum: 'INCELENDI',
    durumSebebi: 'İncelendi',
    sorumluId: 5,
    sorumluAd: 'Ayşe Yönetici',
    cariId: 2,
    cariAd: 'Beta Market',
    tutar: 120000,
    ilgiliKayitNo: 'FTR-3',
    tespitTarihi: '2026-11-28T10:00:00'
  },
  {
    id: 'a5',
    baslik: 'Ertelenen bulgu',
    aciklama: 'Daha sonra bakılacak',
    oneri: 'Erteleme süresini bekleyin',
    seviye: 'ORTA',
    tur: 'YUKSEK_TUTAR',
    durum: null,
    sorumluId: null,
    sorumluAd: null,
    snoozeUntil: '2099-01-01T00:00:00',
    cariId: 3,
    cariAd: 'Gamma Ltd.',
    tutar: 50,
    ilgiliKayitNo: 'FTR-5',
    tespitTarihi: '2026-11-28T10:00:00'
  },
  {
    id: 'a4',
    baslik: 'Gizlenen izleme sinyali',
    aciklama: 'Düşük öncelikli',
    oneri: 'İzleyin',
    seviye: 'DUSUK',
    tur: 'YUKSEK_TUTAR',
    durum: 'YOK_SAYILDI',
    durumSebebi: 'Mükerrer değil',
    sorumluId: null,
    sorumluAd: null,
    cariId: 2,
    cariAd: 'Beta Market',
    tutar: 600,
    ilgiliKayitNo: 'FTR-4',
    tespitTarihi: '2026-11-28T10:00:00'
  }
]

const seviyeSira = { YUKSEK: 0, ORTA: 1, DUSUK: 2 }

const sunucuDurum = (a, simdi = Date.now()) => {
  if (snoozeAktifMi(a, simdi)) return 'ERTELENDI'
  return a?.durum || 'ACIK'
}

const sunucuFiltrele = (liste, params = {}) => {
  const durum = params.durum || 'AKTIF'
  const seviyeler = params.seviye ? String(params.seviye).split(',') : []
  const q = params.q ? String(params.q).toLocaleLowerCase('tr-TR') : ''
  const sorumluId = params.sorumluId == null || params.sorumluId === ''
    ? null
    : Number(params.sorumluId)

  return liste
    .filter((a) => {
      const d = sunucuDurum(a)
      if (durum === 'AKTIF') {
        if (d !== 'ACIK' && d !== 'INCELENDI') return false
      } else if (durum !== 'TUMU' && d !== durum) return false
      if (seviyeler.length && !seviyeler.includes(a.seviye)) return false
      if (params.tur && params.tur !== 'TUMU' && a.tur !== params.tur) return false
      if (sorumluId === -1 && a.sorumluId != null) return false
      if (sorumluId !== null && sorumluId !== -1
        && String(a.sorumluId ?? '') !== String(sorumluId)) return false
      if (q) {
        const havuz = [a.baslik, a.aciklama, a.oneri, a.ilgiliKayitNo, a.cariAd]
          .map((x) => (x == null ? '' : String(x)))
          .join(' ')
          .toLocaleLowerCase('tr-TR')
        if (!havuz.includes(q)) return false
      }
      return true
    })
    .sort((a, b) => {
      const fark = (seviyeSira[a.seviye] ?? 3) - (seviyeSira[b.seviye] ?? 3)
      if (fark !== 0) return fark
      return String(b.tespitTarihi || '').localeCompare(String(a.tespitTarihi || ''))
    })
}

const sunucuOzet = (liste) => ({
  toplam: liste.length,
  acik: liste.filter((a) => sunucuDurum(a) === 'ACIK').length,
  yuksek: liste.filter((a) => a.seviye === 'YUKSEK'
    && !['YOK_SAYILDI', 'ERTELENDI'].includes(sunucuDurum(a))).length,
  incelendi: liste.filter((a) => sunucuDurum(a) === 'INCELENDI').length,
  gizlenen: liste.filter((a) => sunucuDurum(a) === 'YOK_SAYILDI').length,
  ertelenen: liste.filter((a) => sunucuDurum(a) === 'ERTELENDI').length,
  atanmamis: liste.filter((a) => a.sorumluId == null
    && !['YOK_SAYILDI', 'ERTELENDI'].includes(sunucuDurum(a))).length
})

const sayfaYaniti = (liste, params = {}) => {
  const page = Math.max(0, Number(params.page) || 0)
  const size = Math.max(1, Math.min(Number(params.size) || 20, 100))
  const filtreli = sunucuFiltrele(liste, params)
  const bas = Math.min(page * size, filtreli.length)
  return {
    content: filtreli.slice(bas, bas + size),
    totalElements: filtreli.length,
    page,
    size,
    totalPages: Math.ceil(filtreli.length / size),
    ozet: sunucuOzet(liste)
  }
}

let sunucuListe = anomaliler()

const kayitBul = (id) => sunucuListe.find((a) => a.id === id)

const ButtonStub = {
  props: ['label', 'disabled', 'loading'],
  emits: ['click'],
  template: '<button type="button" :disabled="disabled || loading" @click="$emit(\'click\')">{{ label }}<slot /></button>'
}

const EmptyStateStub = {
  props: ['message', 'subMessage', 'actionLabel'],
  emits: ['action'],
  template: '<div class="empty-state-stub"><p>{{ message }}</p><p v-if="subMessage">{{ subMessage }}</p><button v-if="actionLabel" type="button" @click="$emit(\'action\')">{{ actionLabel }}</button></div>'
}

const DropdownStub = {
  props: ['modelValue', 'options', 'optionLabel', 'optionValue'],
  emits: ['update:modelValue'],
  template: '<select :value="modelValue" @change="$emit(\'update:modelValue\', $event.target.value)"><option v-for="o in options" :key="o[optionValue]" :value="o[optionValue]">{{ o[optionLabel] }}</option></select>'
}

const CheckboxStub = {
  props: ['modelValue', 'binary'],
  emits: ['update:modelValue'],
  template: '<input type="checkbox" :checked="modelValue" @change="$emit(\'update:modelValue\', $event.target.checked)">'
}

const InputTextStub = {
  props: ['modelValue'],
  emits: ['update:modelValue'],
  template: '<input :value="modelValue" @input="$emit(\'update:modelValue\', $event.target.value)">'
}

const TextareaStub = {
  props: ['modelValue'],
  emits: ['update:modelValue'],
  template: '<textarea :value="modelValue" @input="$emit(\'update:modelValue\', $event.target.value)"></textarea>'
}

const SlotStub = { template: '<div><slot /></div>' }

const DetayStub = {
  props: ['visible', 'anomalie', 'islemde', 'sorumlular', 'atamaIslemde'],
  emits: ['update:visible', 'kaynak-git', 'incelendi', 'yoksay', 'geri-al', 'sorumlu-sec', 'ertele'],
  template: `<div v-if="visible" data-test="detay-stub">
    <span>{{ anomalie && anomalie.baslik }}</span>
    <select data-test="detay-sorumlu-sec" :value="anomalie && anomalie.sorumluId != null ? anomalie.sorumluId : ''" @change="$emit('sorumlu-sec', { anomalie, sorumluId: $event.target.value ? Number($event.target.value) : null })">
      <option value="">atanmamis</option>
      <option v-for="s in sorumlular" :key="s.id" :value="s.id">{{ s.ad }}</option>
    </select>
    <button type="button" data-test="detay-incelendi" @click="$emit('incelendi', anomalie)">incelendi</button>
    <button type="button" data-test="detay-yoksay" @click="$emit('yoksay', anomalie)">yoksay</button>
    <button type="button" data-test="detay-geri-al" @click="$emit('geri-al', anomalie)">geri al</button>
    <button type="button" data-test="detay-ertele" @click="$emit('ertele', anomalie)">ertele</button>
  </div>`
}

const DialogStub = {
  props: ['visible'],
  emits: ['update:visible'],
  template: '<div v-if="visible"><slot /><slot name="footer" /></div>'
}

const globalAyarlar = {
  plugins: [i18n],
  stubs: {
    Button: ButtonStub,
    EmptyState: EmptyStateStub,
    SkeletonLoader: true,
    Dropdown: DropdownStub,
    Checkbox: CheckboxStub,
    InputText: InputTextStub,
    Textarea: TextareaStub,
    IconField: SlotStub,
    InputIcon: true,
    Dialog: DialogStub,
    AppDialog: DialogStub,
    AnomalieDetayCekmecesi: DetayStub
  }
}

const kur = async () => {
  const Anomaliler = (await import('../Anomaliler.vue')).default
  const wrapper = mount(Anomaliler, { global: globalAyarlar })
  await flushPromises()
  return wrapper
}

describe('Anomaliler gelen kutusu', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    useAuthStore().kullanici = { role: 'ADMIN' }
    vi.clearAllMocks()
    sunucuListe = anomaliler()
    routerMocks.query = {}

    apiMocks.sayfa.mockImplementation((params) => Promise.resolve({
      data: sayfaYaniti(sunucuListe, params)
    }))
    apiMocks.ozet.mockImplementation(() => Promise.resolve({ data: sunucuOzet(sunucuListe) }))
    apiMocks.vaka.mockResolvedValue({ data: null })
    apiMocks.sorumlular.mockResolvedValue({
      data: [
        { id: 5, ad: 'Ayşe Yönetici', rol: 'ADMIN' },
        { id: 6, ad: 'Mehmet Muhasebe', rol: 'MUHASEBE' }
      ]
    })
    apiMocks.durumGuncelle.mockImplementation((id, durum, sebep) => {
      const kayit = kayitBul(id)
      if (kayit) {
        kayit.durum = durum === 'ACIK' ? null : durum
        kayit.durumSebebi = durum === 'ACIK' ? null : (sebep || null)
      }
      return Promise.resolve({})
    })
    apiMocks.ata.mockImplementation((id, sorumluId) => {
      const kayit = kayitBul(id)
      if (kayit) {
        const sorumlu = sorumluId == null
          ? null
          : (id === 5 ? { id: 5, ad: 'Ayşe Yönetici' } : { id: 6, ad: 'Mehmet Muhasebe' })
        kayit.sorumluId = sorumluId ?? null
        kayit.sorumluAd = sorumlu?.ad || null
      }
      return Promise.resolve({})
    })
    apiMocks.topluDurum.mockImplementation((idler, durum, sebep) => {
      for (const id of idler) {
        const kayit = kayitBul(id)
        if (kayit) {
          kayit.durum = durum === 'ACIK' ? null : durum
          kayit.durumSebebi = durum === 'ACIK' ? null : (sebep || null)
        }
      }
      return Promise.resolve({})
    })
    apiMocks.topluAta.mockImplementation((idler, sorumluId) => {
      for (const id of idler) {
        const kayit = kayitBul(id)
        if (kayit) {
          kayit.sorumluId = sorumluId ?? null
          kayit.sorumluAd = sorumluId == null ? null : 'Ayşe Yönetici'
        }
      }
      return Promise.resolve({})
    })
    apiMocks.ertele.mockImplementation((id, gun) => {
      const kayit = kayitBul(id)
      if (kayit) {
        kayit.snoozeUntil = gun > 0
          ? new Date(Date.now() + gun * 86400000).toISOString()
          : null
      }
      return Promise.resolve({})
    })
    apiMocks.topluErtele.mockImplementation((idler, gun) => {
      for (const id of idler) {
        const kayit = kayitBul(id)
        if (kayit) {
          kayit.snoozeUntil = gun > 0
            ? new Date(Date.now() + gun * 86400000).toISOString()
            : null
        }
      }
      return Promise.resolve({})
    })
  })

  it('API hatasında başarı "temiz" boş durumu göstermez', async () => {
    apiMocks.sayfa.mockRejectedValueOnce({ response: { status: 500 } })
    const wrapper = await kur()

    expect(wrapper.find('[data-test="anomali-hata"]').exists()).toBe(true)
    expect(wrapper.text()).toContain(t('anomaliler.hataBaslik'))
    expect(wrapper.find('[data-test="anomali-bos"]').exists()).toBe(false)
    expect(wrapper.text()).not.toContain('Harika')
  })

  it('403 durumunda yetki mesajı gösterir', async () => {
    apiMocks.sayfa.mockRejectedValueOnce({ response: { status: 403 } })
    const wrapper = await kur()

    expect(wrapper.find('[data-test="anomali-hata"]').exists()).toBe(true)
    expect(wrapper.text()).toContain(t('anomaliler.yetkiBaslik'))
    expect(wrapper.find('[data-test="anomali-bos"]').exists()).toBe(false)
  })

  it('özet sayaçları global veriden gelir ve listeden bağımsızdır', async () => {
    const wrapper = await kur()

    expect(wrapper.findAll('[data-test="anomali-satir"]')).toHaveLength(3)
    expect(wrapper.get('[data-test="anomali-cip-ACIK"] .anomali-ozet-deger').text()).toBe('2')
    expect(wrapper.get('[data-test="anomali-cip-YUKSEK"] .anomali-ozet-deger').text()).toBe('2')
    expect(wrapper.get('[data-test="anomali-cip-INCELENDI"] .anomali-ozet-deger').text()).toBe('1')
    expect(wrapper.get('[data-test="anomali-cip-YOK_SAYILDI"] .anomali-ozet-deger').text()).toBe('1')
    expect(wrapper.get('[data-test="anomali-cip-ERTELENEN"] .anomali-ozet-deger').text()).toBe('1')
  })

  it('gizlenen çipi yalnız yok sayılan kayıtları gösterir', async () => {
    const wrapper = await kur()

    await wrapper.get('[data-test="anomali-cip-YOK_SAYILDI"]').trigger('click')
    await flushPromises()

    expect(wrapper.findAll('[data-test="anomali-satir"]')).toHaveLength(1)
    expect(wrapper.get('[data-test="anomali-satir"] [data-test="anomali-durum"]').text())
      .toBe(t('anomaliler.durumYokSayildi'))
    // Özet global kalır; liste toplamı totalElements'ten gelir.
    expect(wrapper.get('[data-test="anomali-cip-ACIK"] .anomali-ozet-deger').text()).toBe('2')
    expect(wrapper.get('[data-test="anomali-cip-ERTELENEN"] .anomali-ozet-deger').text()).toBe('1')
    expect(wrapper.get('.anomali-liste-meta').text()).toContain(t('anomaliler.kayitSayisi', { n: 1 }))
    expect(wrapper.get('[data-test="anomali-sayfa-bilgi"]').text())
      .toContain(t('anomaliler.sayfaBilgi', { sayfa: 1, toplam: 1, kayit: 1 }))
  })

  it('satır tıklanınca detay çekmecesini açar', async () => {
    const wrapper = await kur()

    await wrapper.get('[data-test="anomali-satir"]').trigger('click')

    expect(wrapper.find('[data-test="detay-stub"]').exists()).toBe(true)
    expect(wrapper.get('[data-test="detay-stub"]').text()).toContain('Mükerrer fatura şüphesi')
  })

  it('incelendi aksiyonu PUT çağrısı yapar ve durumu günceller', async () => {
    const wrapper = await kur()
    await wrapper.get('[data-test="anomali-satir"]').trigger('click')

    await wrapper.get('[data-test="detay-incelendi"]').trigger('click')
    await flushPromises()

    expect(apiMocks.durumGuncelle).toHaveBeenCalledWith('a1', 'INCELENDI', null)
    expect(wrapper.get('[data-test="anomali-satir"] [data-test="anomali-durum"]').text())
      .toBe(t('anomaliler.durumIncelendi'))
  })

  it('yok say sebep zorunludur ve sebeple PUT çağrısı yapar', async () => {
    const wrapper = await kur()
    await wrapper.get('[data-test="anomali-satir"]').trigger('click')
    await wrapper.get('[data-test="detay-yoksay"]').trigger('click')

    const onay = wrapper.get('[data-test="anomali-sebep-onay"]')
    expect(onay.attributes('disabled')).toBeDefined()

    await wrapper.get('[data-test="anomali-sebep"]').setValue('Farklı siparişlere ait')
    await onay.trigger('click')
    await flushPromises()

    expect(apiMocks.durumGuncelle).toHaveBeenCalledWith('a1', 'YOK_SAYILDI', 'Farklı siparişlere ait')
  })

  it('filtre yardımcıları seviye/tür/arama ve gizleme ile tutarlıdır', () => {
    const liste = anomaliler()
    const gorunen = gorunurFiltre(liste, { durum: 'TUMU' })
    const ozet = ozetHesapla(liste, { gizlenenleriGoster: false })

    expect(gorunen.map((a) => a.id)).toEqual(['a1', 'a2', 'a3'])
    expect(ozet).toEqual({ acik: 2, yuksek: 2, incelendi: 1, gizlenen: 1, ertelenen: 1 })
    expect(gorunurFiltre(liste, { durum: 'YOK_SAYILDI' }).map((a) => a.id)).toEqual(['a4'])
    expect(gorunurFiltre(liste, { q: 'FTR-2' }).map((a) => a.id)).toEqual(['a2'])
  })

  it('ertelenen kayıt varsayılan listede gizlenir, Ertelenen filtresinde görünür', async () => {
    const wrapper = await kur()

    expect(wrapper.findAll('[data-test="anomali-satir"]')).toHaveLength(3)
    expect(wrapper.get('[data-test="anomali-cip-ERTELENEN"] .anomali-ozet-deger').text()).toBe('1')

    await wrapper.get('[data-test="anomali-cip-ERTELENEN"]').trigger('click')
    await flushPromises()

    expect(wrapper.findAll('[data-test="anomali-satir"]')).toHaveLength(1)
    expect(wrapper.find('[data-test="anomali-ertelendi-rozet"]').exists()).toBe(true)
  })

  it('tekil ertele API çağrısını doğru günle yapar', async () => {
    const wrapper = await kur()
    await wrapper.get('[data-test="anomali-satir"]').trigger('click')
    await wrapper.get('[data-test="detay-ertele"]').trigger('click')
    await wrapper.get('[data-test="anomali-ertele-3"]').trigger('click')
    await flushPromises()

    expect(apiMocks.ertele).toHaveBeenCalledWith('a1', 3)
  })

  it('toplu ertele seçili kayıtları doğru günle gönderir', async () => {
    const wrapper = await kur()
    const kutular = wrapper.findAll('[data-test="anomali-sec"]')
    await kutular[0].setValue(true)
    await kutular[1].setValue(true)

    await wrapper.get('[data-test="anomali-toplu-ertele"]').trigger('click')
    await wrapper.get('[data-test="anomali-ertele-7"]').trigger('click')
    await flushPromises()

    expect(apiMocks.topluErtele).toHaveBeenCalledWith(['a1', 'a3'], 7)
  })

  it('vaka görünümü üyeleri açar ve üye detayına gider', async () => {
    const wrapper = await kur()

    await wrapper.get('[data-test="anomali-gorunum-vaka"]').trigger('click')

    expect(wrapper.find('[data-test="anomali-toplu-bar"]').exists()).toBe(false)
    expect(wrapper.findAll('[data-test="anomali-vaka-satir"]').length).toBeGreaterThan(0)

    const vaka = wrapper.findAll('[data-test="anomali-vaka-satir"]')[0]
    await vaka.trigger('click')
    expect(wrapper.find('[data-test="anomali-vaka-uyeler"]').exists()).toBe(true)

    await wrapper.get('[data-test="anomali-vaka-uye"]').trigger('click')
    expect(wrapper.find('[data-test="detay-stub"]').exists()).toBe(true)
  })

  it('vaka açılınca sayfa dışı üyeleri tam uçtan tamamlar', async () => {
    const wrapper = await kur()
    await wrapper.get('[data-test="anomali-gorunum-vaka"]').trigger('click')

    const grup = vakaGrupla(gorunurFiltre(sunucuListe, { durum: 'AKTIF' }))[0]
    const sayfaDisi = { ...grup.uyeler[0], id: 'sayfa-disi', baslik: 'Sayfa dışı kayıt' }
    apiMocks.vaka.mockResolvedValue({
      data: {
        tur: grup.tur,
        cariId: grup.cariId,
        adet: grup.adet + 1,
        uyeler: [...grup.uyeler, sayfaDisi]
      }
    })

    const vaka = wrapper.findAll('[data-test="anomali-vaka-satir"]')[0]
    await vaka.trigger('click')
    await flushPromises()

    expect(apiMocks.vaka).toHaveBeenCalledWith(grup.tur, grup.cariId)
    expect(wrapper.find('[data-test="anomali-vaka-tam-bilgi"]').exists()).toBe(true)
    expect(wrapper.findAll('[data-test="anomali-vaka-uye"]').length).toBe(grup.adet + 1)
    expect(wrapper.text()).toContain('Sayfa dışı kayıt')
  })

  it('snooze aktifliği ve vaka gruplama saf yardımcıları doğru çalışır', () => {
    const simdi = Date.parse('2026-11-29T12:00:00')
    expect(snoozeAktifMi({ snoozeUntil: '2026-11-30T12:00:00' }, simdi)).toBe(true)
    expect(snoozeAktifMi({ snoozeUntil: '2026-11-28T12:00:00' }, simdi)).toBe(false)
    expect(snoozeAktifMi({ snoozeUntil: null }, simdi)).toBe(false)

    const ertelenen = {
      id: 's1',
      tur: 'MUKERRER_FATURA',
      cariId: 1,
      tutar: 50,
      seviye: 'ORTA',
      durum: null,
      snoozeUntil: '2099-01-01T00:00:00'
    }
    expect(gorunurFiltre([ertelenen], { simdi })).toHaveLength(0)
    expect(gorunurFiltre([ertelenen], { durum: 'ERTELENEN', simdi })).toHaveLength(1)
    expect(vakaGrupla([ertelenen], simdi)[0].durumOzeti.ertelenen).toBe(1)

    const liste = [
      { id: 'g1', tur: 'MUKERRER_FATURA', cariId: 1, cariAd: 'Acme', tutar: 100, seviye: 'ORTA', durum: null, sorumluId: 5, sorumluAd: 'Ayşe' },
      { id: 'g2', tur: 'MUKERRER_FATURA', cariId: 1, cariAd: 'Acme', tutar: 200, seviye: 'YUKSEK', durum: 'INCELENDI', sorumluId: 6, sorumluAd: 'Mehmet' },
      { id: 'g3', tur: 'MUKERRER_FATURA', cariId: 2, cariAd: 'Beta', tutar: 300, seviye: 'DUSUK', durum: null },
      { id: 'g4', tur: 'MUKERRER_FATURA', cariId: null, tutar: null, seviye: 'ORTA', durum: null },
      { id: 'g5', tur: 'MUKERRER_FATURA', cariId: null, tutar: null, seviye: 'ORTA', durum: null }
    ]
    const gruplar = vakaGrupla(liste, simdi)

    expect(gruplar).toHaveLength(3)
    expect(gruplar[0].uyeler.map((u) => u.id)).toEqual(['g1', 'g2'])
    expect(gruplar[0].adet).toBe(2)
    expect(gruplar[0].toplamTutar).toBe(300)
    expect(gruplar[0].tutarVar).toBe(true)
    expect(gruplar[0].enYuksekSeviye).toBe('YUKSEK')
    expect(gruplar[0].durumOzeti).toMatchObject({ acik: 1, incelendi: 1 })
    expect(gruplar[0].sorumlular).toHaveLength(2)
    expect(gruplar[1].uyeler.map((u) => u.id)).toEqual(['g3'])
    expect(gruplar[2].uyeler.map((u) => u.id)).toEqual(['g4', 'g5'])
    expect(gruplar[2].tutarVar).toBe(false)
  })

  it('satır seçimi toplu İncelendi çağrısını doğru gövdeyle yapar', async () => {
    const wrapper = await kur()
    const kutular = wrapper.findAll('[data-test="anomali-sec"]')

    await kutular[0].setValue(true)
    await kutular[1].setValue(true)

    expect(wrapper.get('[data-test="anomali-toplu-bar"]').text())
      .toContain(t('anomaliler.seciliSayisi', { n: 2 }))

    await wrapper.get('[data-test="anomali-toplu-incelendi"]').trigger('click')
    await flushPromises()

    expect(apiMocks.topluDurum).toHaveBeenCalledWith(['a1', 'a3'], 'INCELENDI', null)
    expect(apiMocks.sayfa).toHaveBeenCalledTimes(2)
    expect(wrapper.find('[data-test="anomali-toplu-bar"]').exists()).toBe(false)
  })

  it('toplu yok say sebep zorunludur ve sebeple gönderilir', async () => {
    const wrapper = await kur()
    await wrapper.findAll('[data-test="anomali-sec"]')[0].setValue(true)
    await wrapper.get('[data-test="anomali-toplu-yoksay"]').trigger('click')

    const onay = wrapper.get('[data-test="anomali-sebep-onay"]')
    expect(onay.attributes('disabled')).toBeDefined()

    await wrapper.get('[data-test="anomali-sebep"]').setValue('Toplu inceleme sonucu')
    await onay.trigger('click')
    await flushPromises()

    expect(apiMocks.topluDurum).toHaveBeenCalledWith(
      ['a1'],
      'YOK_SAYILDI',
      'Toplu inceleme sonucu'
    )
  })

  it('toplu ata seçilen kullanıcıyı gönderir', async () => {
    const wrapper = await kur()
    const kutular = wrapper.findAll('[data-test="anomali-sec"]')
    await kutular[0].setValue(true)
    await kutular[1].setValue(true)

    await wrapper.get('[data-test="anomali-toplu-ata"]').trigger('click')
    const ataSec = wrapper
      .findAllComponents(AppSelect)
      .find((c) => c.element.getAttribute('data-test') === 'anomali-ata-sec')
    ataSec.vm.$emit('change', '5')
    await wrapper.vm.$nextTick()
    await wrapper.get('[data-test="anomali-toplu-ata-onay"]').trigger('click')
    await flushPromises()

    expect(apiMocks.topluAta).toHaveBeenCalledWith(['a1', 'a3'], 5)
  })

  it('çekmeceden tekil sorumlu ataması yapar ve satırı günceller', async () => {
    const wrapper = await kur()
    await wrapper.get('[data-test="anomali-satir"]').trigger('click')

    await wrapper.get('[data-test="detay-sorumlu-sec"]').setValue('6')
    await flushPromises()

    expect(apiMocks.ata).toHaveBeenCalledWith('a1', 6)
    expect(wrapper.get('[data-test="anomali-sorumlu"]').text()).toContain('Mehmet Muhasebe')
  })

  it('sorumlu kolonu atanmamış ve atanmış kullanıcıyı gösterir', async () => {
    const wrapper = await kur()
    const metinler = wrapper.findAll('[data-test="anomali-sorumlu"]').map((el) => el.text())

    expect(metinler.some((metin) => metin.includes('Ayşe Yönetici'))).toBe(true)
    expect(metinler.some((metin) => metin.includes(t('anomaliler.atanmamis')))).toBe(true)
  })

  it('sorumlu filtresi ve seçim yardımcıları tutarlıdır', () => {
    const liste = anomaliler()
    const gorunen = gorunurFiltre(liste, { durum: 'TUMU' })

    expect(gorunurFiltre(liste, {
      sorumlu: 'ATANMAMIS',
      gizlenenleriGoster: true
    }).map((a) => a.id)).toEqual(['a2', 'a4'])
    expect(gorunurFiltre(liste, { sorumlu: 5 }).map((a) => a.id)).toEqual(['a1', 'a3'])
    expect(secimIdleri(new Set(['a1', 'a3', 'yok']), liste)).toEqual(['a1', 'a3'])
    expect(tumuSeciliMi(new Set(['a1', 'a2', 'a3']), gorunen)).toBe(true)
    expect(kismiSeciliMi(new Set(['a1']), gorunen)).toBe(true)
  })

  it('sayfa parametreleri ve URL query yardımcıları tutarlıdır', () => {
    expect(apiSayfaParametreleri()).toEqual({ durum: 'AKTIF', page: 0, size: 20 })
    expect(apiSayfaParametreleri({
      durum: 'ERTELENEN',
      seviye: 'YUKSEK',
      tur: 'MUKERRER_FATURA',
      q: ' FTR ',
      sorumlu: 'ATANMAMIS',
      page: 2,
      size: 50
    })).toEqual({
      durum: 'ERTELENDI',
      seviye: 'YUKSEK',
      tur: 'MUKERRER_FATURA',
      q: 'FTR',
      sorumluId: -1,
      page: 2,
      size: 50
    })
    expect(apiSayfaParametreleri({ sorumlu: 5, size: 500 }).size).toBe(100)
    expect(apiSayfaParametreleri({ sorumlu: 5 }).sorumluId).toBe(5)

    expect(urlFiltreParametreleri()).toEqual({})
    expect(urlFiltreParametreleri({
      durum: 'ACIK',
      seviye: 'ORTA',
      q: 'x',
      sorumlu: 5,
      sayfa: 2
    })).toEqual({ durum: 'ACIK', seviye: 'ORTA', q: 'x', sorumlu: '5', sayfa: '2' })

    expect(urlFiltreleriniOku({
      durum: 'ERTELENDI',
      seviye: 'yuksek',
      sorumlu: '-1',
      sayfa: '3'
    })).toEqual({
      durum: 'ERTELENEN',
      seviye: 'YUKSEK',
      tur: 'TUMU',
      q: '',
      sorumlu: 'ATANMAMIS',
      sayfa: 3,
      size: 20
    })
    expect(urlFiltreleriniOku({ durum: 'BOZUK', seviye: 'X', sayfa: '-2' })).toEqual({
      durum: 'AKTIF',
      seviye: 'TUMU',
      tur: 'TUMU',
      q: '',
      sorumlu: 'TUMU',
      sayfa: 0,
      size: 20
    })
  })

  it('filtreler /sayfa parametrelerine eşlenir ve seçim temizlenir', async () => {
    const wrapper = await kur()
    const sonParametre = () => apiMocks.sayfa.mock.calls[apiMocks.sayfa.mock.calls.length - 1][0]

    await wrapper.get('[data-test="anomali-cip-YOK_SAYILDI"]').trigger('click')
    await flushPromises()
    expect(sonParametre()).toMatchObject({ durum: 'YOK_SAYILDI', page: 0, size: 20 })
    expect(routerMocks.replace).toHaveBeenLastCalledWith({ query: { durum: 'YOK_SAYILDI' } })

    await wrapper.get('[data-test="anomali-filtre-seviye"]').setValue('YUKSEK')
    await flushPromises()
    expect(sonParametre()).toMatchObject({ durum: 'YOK_SAYILDI', seviye: 'YUKSEK', page: 0 })

    await wrapper.get('[data-test="anomali-filtre-sorumlu"]').setValue('ATANMAMIS')
    await flushPromises()
    expect(sonParametre()).toMatchObject({ sorumluId: -1 })
  })

  it('sayfalama /sayfa page parametresini ve URL sayfa query’sini günceller', async () => {
    sunucuListe = Array.from({ length: 45 }, (_, i) => ({
      id: `p${i + 1}`,
      baslik: `Bulgu ${i + 1}`,
      aciklama: '',
      oneri: '',
      seviye: i % 2 === 0 ? 'YUKSEK' : 'ORTA',
      tur: 'MUKERRER_FATURA',
      durum: null,
      durumSebebi: null,
      sorumluId: null,
      sorumluAd: null,
      cariId: null,
      cariAd: null,
      tutar: i,
      ilgiliKayitNo: `FTR-${i + 1}`,
      tespitTarihi: '2026-11-28T10:00:00'
    }))
    const wrapper = await kur()
    const sonParametre = () => apiMocks.sayfa.mock.calls[apiMocks.sayfa.mock.calls.length - 1][0]

    expect(wrapper.findAll('[data-test="anomali-satir"]')).toHaveLength(20)
    expect(wrapper.get('[data-test="anomali-sayfa-bilgi"]').text())
      .toContain(t('anomaliler.sayfaBilgi', { sayfa: 1, toplam: 3, kayit: 45 }))

    await wrapper.get('[data-test="anomali-sayfa-sonraki"]').trigger('click')
    await flushPromises()
    expect(sonParametre()).toMatchObject({ page: 1, size: 20 })
    expect(routerMocks.replace).toHaveBeenLastCalledWith({ query: { sayfa: '1' } })
    expect(wrapper.findAll('[data-test="anomali-satir"]')).toHaveLength(20)
    expect(wrapper.get('[data-test="anomali-sayfa-bilgi"]').text())
      .toContain(t('anomaliler.sayfaBilgi', { sayfa: 2, toplam: 3, kayit: 45 }))

    await wrapper.get('[data-test="anomali-sayfa-onceki"]').trigger('click')
    await flushPromises()
    expect(sonParametre()).toMatchObject({ page: 0, size: 20 })
    expect(routerMocks.replace).toHaveBeenLastCalledWith({ query: {} })
  })

  it('URL query’sindeki filtreler açılışta okunur', async () => {
    routerMocks.query = {
      durum: 'ERTELENDI',
      seviye: 'ORTA',
      tur: 'YUKSEK_TUTAR',
      q: 'ertelenen',
      sorumlu: '-1',
      sayfa: '0'
    }
    const wrapper = await kur()

    expect(apiMocks.sayfa).toHaveBeenCalledWith({
      durum: 'ERTELENDI',
      seviye: 'ORTA',
      tur: 'YUKSEK_TUTAR',
      q: 'ertelenen',
      sorumluId: -1,
      page: 0,
      size: 20
    })
    expect(wrapper.findAll('[data-test="anomali-satir"]')).toHaveLength(1)
    expect(wrapper.find('[data-test="anomali-ertelendi-rozet"]').exists()).toBe(true)
    expect(wrapper.get('[data-test="anomali-filtre-durum"]').element.value).toBe('ERTELENEN')
  })

  it('kural ayarları butonu yalnız admin için görünür', async () => {
    const admin = await kur()
    expect(admin.find('[data-test="anomali-kural-ayarlari"]').exists()).toBe(true)

    useAuthStore().kullanici = { role: 'MUHASEBE' }
    const muhasebe = await kur()
    expect(muhasebe.find('[data-test="anomali-kural-ayarlari"]').exists()).toBe(false)
  })

  it('IP listesi Anomaliler sayfasında yok, kural ayarları yalnız admin için görünür', async () => {
    const wrapper = await kur()
    expect(wrapper.find('[data-test="anomali-kural-ayarlari"]').exists()).toBe(true)
    expect(wrapper.find('[data-test="anomali-ip-listesi"]').exists()).toBe(false)

    useAuthStore().kullanici = { role: 'MUHASEBE' }
    await flushPromises()
    expect(wrapper.find('[data-test="anomali-kural-ayarlari"]').exists()).toBe(false)
  })
})
