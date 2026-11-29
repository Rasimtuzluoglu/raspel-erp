import { describe, it, expect, vi, beforeEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import i18n from '../../i18n.js'
import { useAuthStore } from '../../stores/authStore.js'
import {
  gorunurFiltre,
  kismiSeciliMi,
  ozetHesapla,
  secimIdleri,
  snoozeAktifMi,
  tumuSeciliMi,
  vakaGrupla
} from '../../utils/anomaliGelenKutusu.js'

const apiMocks = vi.hoisted(() => ({
  tara: vi.fn(),
  durumGuncelle: vi.fn(),
  sorumlular: vi.fn(),
  ata: vi.fn(),
  topluAta: vi.fn(),
  topluDurum: vi.fn(),
  ertele: vi.fn(),
  topluErtele: vi.fn(),
  excel: vi.fn()
}))

vi.mock('vue-router', () => ({
  useRouter: () => ({ push: vi.fn() })
}))

vi.mock('../../api/index.js', () => ({
  anomaliAPI: {
    tara: apiMocks.tara,
    durumGuncelle: apiMocks.durumGuncelle,
    sorumlular: apiMocks.sorumlular,
    ata: apiMocks.ata,
    topluAta: apiMocks.topluAta,
    topluDurum: apiMocks.topluDurum,
    ertele: apiMocks.ertele,
    topluErtele: apiMocks.topluErtele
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
    AnomalieDetayCekmecesi: DetayStub,
    IpWhitelistDialog: true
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
    apiMocks.tara.mockResolvedValue({ data: anomaliler() })
    apiMocks.durumGuncelle.mockResolvedValue({})
    apiMocks.sorumlular.mockResolvedValue({
      data: [
        { id: 5, ad: 'Ayşe Yönetici', rol: 'ADMIN' },
        { id: 6, ad: 'Mehmet Muhasebe', rol: 'MUHASEBE' }
      ]
    })
    apiMocks.ata.mockResolvedValue({})
    apiMocks.topluAta.mockResolvedValue({})
    apiMocks.topluDurum.mockResolvedValue({})
    apiMocks.ertele.mockResolvedValue({})
    apiMocks.topluErtele.mockResolvedValue({})
  })

  it('API hatasında başarı "temiz" boş durumu göstermez', async () => {
    apiMocks.tara.mockRejectedValueOnce({ response: { status: 500 } })
    const wrapper = await kur()

    expect(wrapper.find('[data-test="anomali-hata"]').exists()).toBe(true)
    expect(wrapper.text()).toContain(t('anomaliler.hataBaslik'))
    expect(wrapper.find('[data-test="anomali-bos"]').exists()).toBe(false)
    expect(wrapper.text()).not.toContain('Harika')
  })

  it('403 durumunda yetki mesajı gösterir', async () => {
    apiMocks.tara.mockRejectedValueOnce({ response: { status: 403 } })
    const wrapper = await kur()

    expect(wrapper.find('[data-test="anomali-hata"]').exists()).toBe(true)
    expect(wrapper.text()).toContain(t('anomaliler.yetkiBaslik'))
    expect(wrapper.find('[data-test="anomali-bos"]').exists()).toBe(false)
  })

  it('özet sayaçları görünen kümeyle tutarlıdır', async () => {
    const wrapper = await kur()

    expect(wrapper.findAll('[data-test="anomali-satir"]')).toHaveLength(3)
    expect(wrapper.get('[data-test="anomali-cip-ACIK"] .anomali-ozet-deger').text()).toBe('2')
    expect(wrapper.get('[data-test="anomali-cip-YUKSEK"] .anomali-ozet-deger').text()).toBe('2')
    expect(wrapper.get('[data-test="anomali-cip-INCELENDI"] .anomali-ozet-deger').text()).toBe('1')
    expect(wrapper.get('[data-test="anomali-cip-YOK_SAYILDI"] .anomali-ozet-deger').text()).toBe('1')
  })

  it('gizlenen çipi yalnız yok sayılan kayıtları gösterir', async () => {
    const wrapper = await kur()

    await wrapper.get('[data-test="anomali-cip-YOK_SAYILDI"]').trigger('click')

    expect(wrapper.findAll('[data-test="anomali-satir"]')).toHaveLength(1)
    expect(wrapper.get('[data-test="anomali-satir"] [data-test="anomali-durum"]').text())
      .toBe(t('anomaliler.durumYokSayildi'))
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

    expect(apiMocks.topluErtele).toHaveBeenCalledWith(['a1', 'a2'], 7)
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

    expect(apiMocks.topluDurum).toHaveBeenCalledWith(['a1', 'a2'], 'INCELENDI', null)
    expect(apiMocks.tara).toHaveBeenCalledTimes(2)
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
    await wrapper.get('[data-test="anomali-ata-sec"]').setValue('5')
    await wrapper.get('[data-test="anomali-toplu-ata-onay"]').trigger('click')
    await flushPromises()

    expect(apiMocks.topluAta).toHaveBeenCalledWith(['a1', 'a2'], 5)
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
    const sorumlular = wrapper.findAll('[data-test="anomali-sorumlu"]')

    expect(sorumlular[0].text()).toContain('Ayşe Yönetici')
    expect(sorumlular[1].text()).toContain(t('anomaliler.atanmamis'))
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

  it('IP listesi yalnız admin için görünür', async () => {
    const wrapper = await kur()
    expect(wrapper.find('[data-test="anomali-ip-listesi"]').exists()).toBe(true)
  })
})
