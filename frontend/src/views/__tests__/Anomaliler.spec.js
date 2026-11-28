import { describe, it, expect, vi, beforeEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import i18n from '../../i18n.js'
import { useAuthStore } from '../../stores/authStore.js'
import {
  gorunurFiltre,
  ozetHesapla
} from '../../utils/anomaliGelenKutusu.js'

const apiMocks = vi.hoisted(() => ({
  tara: vi.fn(),
  durumGuncelle: vi.fn(),
  excel: vi.fn()
}))

vi.mock('vue-router', () => ({
  useRouter: () => ({ push: vi.fn() })
}))

vi.mock('../../api/index.js', () => ({
  anomaliAPI: {
    tara: apiMocks.tara,
    durumGuncelle: apiMocks.durumGuncelle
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
    ilgiliKayitNo: 'FTR-3',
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
  props: ['visible', 'anomalie', 'islemde'],
  emits: ['update:visible', 'kaynak-git', 'incelendi', 'yoksay', 'geri-al'],
  template: `<div v-if="visible" data-test="detay-stub">
    <span>{{ anomalie && anomalie.baslik }}</span>
    <button type="button" data-test="detay-incelendi" @click="$emit('incelendi', anomalie)">incelendi</button>
    <button type="button" data-test="detay-yoksay" @click="$emit('yoksay', anomalie)">yoksay</button>
    <button type="button" data-test="detay-geri-al" @click="$emit('geri-al', anomalie)">geri al</button>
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
    expect(ozet).toEqual({ acik: 2, yuksek: 2, incelendi: 1, gizlenen: 1 })
    expect(gorunurFiltre(liste, { durum: 'YOK_SAYILDI' }).map((a) => a.id)).toEqual(['a4'])
    expect(gorunurFiltre(liste, { q: 'FTR-2' }).map((a) => a.id)).toEqual(['a2'])
  })

  it('IP listesi yalnız admin için görünür', async () => {
    const wrapper = await kur()
    expect(wrapper.find('[data-test="anomali-ip-listesi"]').exists()).toBe(true)
  })
})
