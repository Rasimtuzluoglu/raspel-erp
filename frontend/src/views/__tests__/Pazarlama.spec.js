import { describe, it, expect, vi, beforeEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import PrimeVue from 'primevue/config'
import i18n from '../../i18n.js'
import { useAuthStore } from '../../stores/authStore.js'

const api = vi.hoisted(() => {
  const f = () => vi.fn()
  return {
    pazarlamaAPI: {
      sablonlar: f(),
      sablonOlustur: f(),
      sablonGuncelle: f(),
      sablonSil: f(),
      segmentler: f(),
      segmentOlustur: f(),
      segmentGuncelle: f(),
      segmentSil: f(),
      segmentAlicilar: f(),
      izinler: f(),
      izinGuncelle: f(),
      kampanyalar: f(),
      kampanya: f(),
      kampanyaOlustur: f(),
      kampanyaGuncelle: f(),
      kampanyaSil: f(),
      kampanyaIptal: f(),
      kampanyaGonder: f(),
      otomasyonlar: f(),
      otomasyonOlustur: f(),
      otomasyonGuncelle: f(),
      otomasyonSil: f(),
      otomasyonCalistir: f(),
      otomasyonGecmis: f()
    }
  }
})
const toast = vi.hoisted(() => ({ basarili: vi.fn(), hata: vi.fn(), uyari: vi.fn(), bilgi: vi.fn() }))

vi.mock('../../api/index.js', () => api)
vi.mock('../../composables/useToastBildirim.js', () => ({ useToastBildirim: () => toast }))

import Pazarlama from '../Pazarlama.vue'

const ButtonStub = {
  props: ['label', 'disabled', 'loading'],
  emits: ['click'],
  template: '<button type="button" :disabled="disabled || loading" @click="$emit(\'click\', $event)">{{ label }}<slot /></button>'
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
const SelectStub = {
  props: ['modelValue', 'options', 'optionLabel', 'optionValue', 'placeholder'],
  emits: ['update:modelValue', 'change'],
  methods: {
    sec(e) {
      const opsiyonlar = this.options || []
      const degerOf = (o) => (o && typeof o === 'object' ? o[this.optionValue] ?? o.value ?? o : o)
      const secili = opsiyonlar.find((o) => String(degerOf(o)) === e.target.value)
      const deger = secili === undefined ? e.target.value : degerOf(secili)
      this.$emit('update:modelValue', deger)
      this.$emit('change', deger)
    }
  },
  template: `<select :value="modelValue == null ? '' : String(modelValue)" @change="sec">
    <option v-if="placeholder && modelValue == null" value="" disabled>{{ placeholder }}</option>
    <option v-for="(o, i) in (options || [])" :key="i" :value="String(o && typeof o === 'object' ? (o[optionValue] ?? o.value ?? o) : o)">{{ o[optionLabel] ?? o.label ?? o }}</option>
  </select>`
}
const InputNumberStub = {
  props: ['modelValue'],
  emits: ['update:modelValue'],
  template: '<input type="number" :value="modelValue" @input="$emit(\'update:modelValue\', $event.target.value === \'\' ? null : Number($event.target.value))">'
}
const CheckboxStub = {
  props: ['modelValue'],
  emits: ['update:modelValue'],
  template: '<input type="checkbox" :checked="modelValue === true" @change="$emit(\'update:modelValue\', $event.target.checked)">'
}
const DatePickerStub = {
  props: ['modelValue'],
  emits: ['update:modelValue'],
  template: '<input type="datetime-local">'
}
const TagStub = {
  props: ['value', 'severity'],
  template: '<span class="tag-stub">{{ value }}</span>'
}
const EmptyStateStub = {
  props: ['message', 'subMessage'],
  template: '<div class="empty-stub">{{ message }} {{ subMessage }}</div>'
}
const DialogStub = {
  props: ['visible', 'header'],
  emits: ['update:visible'],
  template: '<div v-if="visible" class="dialog-stub"><slot /><slot name="footer" /></div>'
}

const kur = async () => {
  const pinia = createPinia()
  setActivePinia(pinia)
  const auth = useAuthStore()
  auth.kullanici = { id: 1, role: 'ADMIN' }
  const wrapper = mount(Pazarlama, {
    global: {
      plugins: [pinia, PrimeVue, i18n],
      stubs: {
        Button: ButtonStub,
        InputText: InputTextStub,
        Textarea: TextareaStub,
        Select: SelectStub,
        InputNumber: InputNumberStub,
        Checkbox: CheckboxStub,
        DatePicker: DatePickerStub,
        Tag: TagStub,
        EmptyState: EmptyStateStub,
        SkeletonLoader: true,
        AppDialog: DialogStub,
        Dialog: DialogStub
      }
    }
  })
  await flushPromises()
  return wrapper
}

const KAMPANYA = {
  id: 1,
  ad: 'Kis Kampanyasi',
  tur: 'EPOSTA',
  sablonId: 1,
  sablonAd: 'Kis Sablonu',
  segmentId: 2,
  segmentAd: 'Aktif Cariler',
  konu: 'Kis firsatlari',
  icerik: 'Merhaba',
  planlananTarih: null,
  durum: 'TASLAK',
  toplamAlici: 10,
  gonderilen: 0,
  hataSayisi: 0,
  hataMesaji: null,
  olusturmaTarihi: '2026-12-01T09:00:00',
  guncellemeTarihi: '2026-12-01T09:00:00'
}
const SABLON = {
  id: 1,
  ad: 'Kis Sablonu',
  tur: 'EPOSTA',
  konu: 'Kis firsatlari',
  icerik: 'Merhaba',
  aktif: true,
  guncellemeTarihi: '2026-12-01T09:00:00'
}
const SEGMENT = {
  id: 2,
  ad: 'Aktif Cariler',
  aciklama: 'Son 90 gun aktif',
  minBakiye: 100,
  maxBakiye: null,
  il: 'Istanbul',
  etiket: null,
  epostaAlici: 3,
  smsAlici: 2
}
const OTOMASYON = {
  id: 3,
  ad: 'Hos geldin',
  aktif: true,
  tetikleyici: 'YENI_CARI',
  kanal: 'EPOSTA',
  sablonId: 1,
  sablonAd: 'Kis Sablonu',
  gecikmeSaat: 24,
  calismaSayisi: 5,
  sonCalisma: '2026-12-01T10:00:00'
}
const IZIN = {
  cariId: 5,
  ad: 'Ayse Yilmaz',
  email: 'ayse@ornek.com',
  telefon: '05551112233',
  onay: false,
  iysOnayi: false,
  aboneliktenCikti: false,
  guncellemeTarihi: '2026-12-01T09:00:00'
}

describe('Pazarlama sayfasi', () => {
  beforeEach(() => {
    i18n.global.locale.value = 'tr'
    vi.clearAllMocks()
    api.pazarlamaAPI.kampanyalar.mockResolvedValue({
      data: { content: [KAMPANYA], totalElements: 1, totalPages: 1, number: 0, size: 20 }
    })
    api.pazarlamaAPI.sablonlar.mockResolvedValue({ data: [SABLON] })
    api.pazarlamaAPI.segmentler.mockResolvedValue({ data: [SEGMENT] })
    api.pazarlamaAPI.kampanya.mockResolvedValue({
      data: {
        kampanya: KAMPANYA,
        alicilar: [
          {
            id: 1,
            ad: 'Ayse Yilmaz',
            eposta: 'ayse@ornek.com',
            telefon: null,
            durum: 'GONDERILDI',
            hataMesaji: null,
            gonderimTarihi: '2026-12-01T10:00:00',
            acilmaTarihi: null,
            tiklamaTarihi: null
          }
        ]
      }
    })
    api.pazarlamaAPI.kampanyaOlustur.mockResolvedValue({ data: { ...KAMPANYA, id: 2 } })
    api.pazarlamaAPI.izinler.mockResolvedValue({
      data: { content: [IZIN], totalElements: 1, totalPages: 1, number: 0, size: 20 }
    })
    api.pazarlamaAPI.izinGuncelle.mockResolvedValue({
      data: { cariId: 5, onay: true, iysOnayi: false, aboneliktenCikti: false }
    })
    api.pazarlamaAPI.otomasyonlar.mockResolvedValue({ data: [OTOMASYON] })
    api.pazarlamaAPI.otomasyonCalistir.mockResolvedValue({
      data: { tetiklendi: 2, gonderildi: 2, atlandi: 0, hata: 0, mesaj: '2 abone bilgilendirildi' }
    })
  })

  it('kampanyalari, sablonlari ve segmentleri yukler', async () => {
    const w = await kur()
    expect(api.pazarlamaAPI.kampanyalar).toHaveBeenCalledWith({ sayfa: 0, boyut: 20 })
    expect(api.pazarlamaAPI.sablonlar).toHaveBeenCalled()
    expect(api.pazarlamaAPI.segmentler).toHaveBeenCalled()

    const liste = w.get('[data-test="kampanya-listesi"]')
    expect(liste.text()).toContain('Kis Kampanyasi')
    expect(liste.text()).toContain('Aktif Cariler')
    expect(liste.text()).toContain('Taslak')
    expect(liste.text()).toContain('0 / 10')
    w.unmount()
  })

  it('yeni kampanya olusturur, sablonu uygular ve degisken ekler', async () => {
    const w = await kur()
    await w.get('[data-test="kampanya-yeni"]').trigger('click')
    await flushPromises()
    expect(w.find('[data-test="kampanya-form"]').exists()).toBe(true)

    await w.get('[data-test="kampanya-kaydet"]').trigger('click')
    await flushPromises()
    expect(api.pazarlamaAPI.kampanyaOlustur).not.toHaveBeenCalled()

    await w.get('[data-test="kampanya-ad"]').setValue('Yeni Kampanya')
    await w.get('[data-test="kampanya-segment"]').setValue('2')
    await w.get('[data-test="kampanya-sablon"]').setValue('1')
    await flushPromises()
    expect(w.get('[data-test="kampanya-konu"]').element.value).toBe('Kis firsatlari')
    expect(w.get('[data-test="kampanya-icerik"]').element.value).toBe('Merhaba')

    await w.get('[data-test="kampanya-icerik"]').setValue('Merhaba dunya')
    await w.get('[data-test="kampanya-degisken-ad"]').trigger('click')
    expect(w.get('[data-test="kampanya-icerik"]').element.value).toContain('{{ad}}')

    await w.get('[data-test="kampanya-kaydet"]').trigger('click')
    await flushPromises()
    const govde = api.pazarlamaAPI.kampanyaOlustur.mock.calls[0][0]
    expect(govde).toMatchObject({
      ad: 'Yeni Kampanya',
      tur: 'EPOSTA',
      sablonId: 1,
      segmentId: 2,
      konu: 'Kis firsatlari',
      planlananTarih: null
    })
    expect(govde.icerik).toContain('Merhaba dunya')
    expect(govde.icerik).toContain('{{ad}}')
    expect(toast.basarili).toHaveBeenCalledWith('Kampanya oluşturuldu.')
    w.unmount()
  })

  it('saglayici yoksa gonderim hatasini kullaniciya gosterir', async () => {
    api.pazarlamaAPI.kampanyaGonder.mockResolvedValue({
      data: { ...KAMPANYA, durum: 'HATA', hataMesaji: 'E-posta sağlayıcısı yapılandırılmadı' }
    })
    const w = await kur()
    await w.get('[data-test="kampanya-gonder-1"]').trigger('click')
    await flushPromises()
    expect(w.find('[data-test="onay-dialog"]').exists()).toBe(true)
    await w.get('[data-test="onay-onayla"]').trigger('click')
    await flushPromises()

    expect(api.pazarlamaAPI.kampanyaGonder).toHaveBeenCalledWith(1)
    const kutu = w.find('[data-test="kampanya-hata-kutu"]')
    expect(kutu.exists()).toBe(true)
    expect(kutu.text()).toContain('E-posta sağlayıcısı yapılandırılmadı')
    expect(toast.hata).toHaveBeenCalledWith('E-posta sağlayıcısı yapılandırılmadı')
    w.unmount()
  })

  it('izin sekmesinde onay degisikligini satir bazinda kaydeder', async () => {
    const w = await kur()
    await w.get('[data-test="pazarlama-tab-izinler"]').trigger('click')
    await flushPromises()
    expect(api.pazarlamaAPI.izinler).toHaveBeenCalledWith({ sayfa: 0, boyut: 20 })
    expect(w.find('[data-test="izin-liste"]').text()).toContain('Ayse Yilmaz')
    expect(w.get('[data-test="izin-kaydet-5"]').attributes('disabled')).toBeDefined()

    await w.get('[data-test="izin-onay-5"]').setValue(true)
    await flushPromises()
    expect(w.get('[data-test="izin-kaydet-5"]').attributes('disabled')).toBeUndefined()
    await w.get('[data-test="izin-kaydet-5"]').trigger('click')
    await flushPromises()
    expect(api.pazarlamaAPI.izinGuncelle).toHaveBeenCalledWith(5, { onay: true, iysOnayi: false })
    expect(toast.basarili).toHaveBeenCalledWith('İzin bilgisi kaydedildi.')
    w.unmount()
  })

  it('otomasyonu calistirir ve sonucu toast ile gosterir', async () => {
    const w = await kur()
    await w.get('[data-test="pazarlama-tab-otomasyonlar"]').trigger('click')
    await flushPromises()
    expect(api.pazarlamaAPI.otomasyonlar).toHaveBeenCalled()
    expect(w.find('[data-test="otomasyon-listesi"]').text()).toContain('Hos geldin')

    await w.get('[data-test="otomasyon-calistir-3"]').trigger('click')
    await flushPromises()
    expect(api.pazarlamaAPI.otomasyonCalistir).toHaveBeenCalledWith(3)
    expect(toast.basarili).toHaveBeenCalledWith(
      expect.stringContaining('Tetiklenen: 2')
    )
    expect(toast.basarili).toHaveBeenCalledWith(
      expect.stringContaining('2 abone bilgilendirildi')
    )
    w.unmount()
  })
})
