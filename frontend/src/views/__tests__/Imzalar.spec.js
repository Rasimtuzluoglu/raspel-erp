import { describe, it, expect, vi, beforeEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import PrimeVue from 'primevue/config'
import i18n from '../../i18n.js'

const api = vi.hoisted(() => {
  const f = () => vi.fn()
  return {
    imzaAPI: {
      ozet: f(),
      zarflar: f(),
      zarf: f(),
      zarfOlustur: f(),
      zarfGuncelle: f(),
      zarfSil: f(),
      gonder: f(),
      iptal: f()
    },
    arsivAPI: {
      belgeler: f(),
      belge: f()
    }
  }
})
const toast = vi.hoisted(() => ({ basarili: vi.fn(), hata: vi.fn(), uyari: vi.fn(), bilgi: vi.fn() }))
const routeState = vi.hoisted(() => ({ query: {}, params: {} }))

vi.mock('../../api/index.js', () => api)
vi.mock('../../composables/useToastBildirim.js', () => ({ useToastBildirim: () => toast }))
vi.mock('vue-router', () => ({
  useRoute: () => routeState,
  useRouter: () => ({ push: vi.fn() })
}))

import Imzalar from '../Imzalar.vue'
import AppDatePicker from '../../components/form/AppDatePicker.vue'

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
  props: ['modelValue', 'options', 'optionLabel', 'optionValue', 'placeholder', 'disabled'],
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
  template: `<select :disabled="disabled" :value="modelValue == null ? '' : String(modelValue)" @change="sec">
    <option v-if="placeholder && modelValue == null" value="" disabled>{{ placeholder }}</option>
    <option v-for="(o, i) in (options || [])" :key="i" :value="String(o && typeof o === 'object' ? (o[optionValue] ?? o.value ?? o) : o)">{{ o[optionLabel] ?? o.label ?? o }}</option>
  </select>`
}
const TagStub = {
  props: ['value', 'severity'],
  template: '<span class="tag-stub">{{ value }}</span>'
}
const KpiKartStub = {
  props: ['baslik', 'deger'],
  template: '<div class="kpi-stub"><span>{{ baslik }}</span><strong>{{ deger }}</strong></div>'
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
  const wrapper = mount(Imzalar, {
    global: {
      plugins: [PrimeVue, i18n],
      stubs: {
        Button: ButtonStub,
        InputText: InputTextStub,
        Textarea: TextareaStub,
        Select: SelectStub,
        Tag: TagStub,
        KpiKart: KpiKartStub,
        EmptyState: EmptyStateStub,
        SkeletonLoader: true,
        AppDialog: DialogStub
      }
    }
  })
  await flushPromises()
  return wrapper
}

const OZET = { taslak: 2, gonderilen: 1, tamamlanan: 3, iptal: 1, reddedilen: 1, toplam: 8 }

const ZARF_TASLAK = {
  id: 10,
  baslik: 'Hizmet Sozlesmesi',
  aciklama: '2026 sozlesmesi',
  belgeId: 5,
  belgeAd: 'sozlesme.pdf',
  belgeArsivNo: 'ARS-5',
  durum: 'TASLAK',
  sonTarih: '2026-12-31T10:00:00',
  katilimciSayisi: 2,
  imzalananSayisi: 0,
  olusturanAd: 'Admin',
  olusturmaTarihi: '2026-12-01T09:00:00',
  tamamlanmaTarihi: null
}

const ZARF_GONDERILDI = {
  ...ZARF_TASLAK,
  id: 11,
  baslik: 'Gonderilen Zarf',
  durum: 'GONDERILDI',
  imzalananSayisi: 1
}

const DETAY = {
  zarf: { ...ZARF_GONDERILDI },
  belge: {
    id: 5,
    ad: 'sozlesme.pdf',
    arsivNo: 'ARS-5',
    mimeTipi: 'application/pdf',
    boyut: 2048,
    sha256: 'a'.repeat(64)
  },
  katilimcilar: [
    {
      id: 101,
      sira: 1,
      ad: 'Ali Veli',
      eposta: 'ali@ornek.com',
      telefon: '05551112233',
      rol: 'IMZALAYICI',
      durum: 'IMZALADI',
      gonderimTarihi: '2026-12-01T10:00:00',
      imzaZamani: '2026-12-01T11:00:00',
      imzaHash: 'b'.repeat(64),
      imzaLinki: null
    },
    {
      id: 102,
      sira: 2,
      ad: 'Ayse Yilmaz',
      eposta: 'ayse@ornek.com',
      telefon: null,
      rol: 'IMZALAYICI',
      durum: 'GONDERILDI',
      gonderimTarihi: '2026-12-01T11:00:00',
      imzaZamani: null,
      imzaHash: null,
      imzaLinki: '/imza/tok-abc'
    }
  ],
  olaylar: [
    {
      id: 1,
      tur: 'GONDERILDI',
      aciklama: 'Zarf gonderildi',
      katilimciAd: null,
      kullaniciAd: 'Admin',
      olusturmaTarihi: '2026-12-01T10:00:00'
    }
  ]
}

describe('Dijital Imzalar sayfasi', () => {
  beforeEach(() => {
    i18n.global.locale.value = 'tr'
    vi.clearAllMocks()
    routeState.query = {}
    api.imzaAPI.ozet.mockResolvedValue({ data: OZET })
    api.imzaAPI.zarflar.mockResolvedValue({
      data: { content: [ZARF_TASLAK, ZARF_GONDERILDI], totalElements: 2, totalPages: 1, number: 0, size: 20 }
    })
    api.imzaAPI.zarf.mockResolvedValue({ data: DETAY })
    api.imzaAPI.zarfOlustur.mockResolvedValue({ data: { zarf: { ...ZARF_TASLAK, id: 20 }, belge: DETAY.belge, katilimcilar: [], olaylar: [] } })
    api.imzaAPI.zarfGuncelle.mockResolvedValue({ data: { zarf: { ...ZARF_TASLAK }, katilimcilar: [], olaylar: [] } })
    api.imzaAPI.gonder.mockResolvedValue({ data: { zarf: { ...ZARF_TASLAK, durum: 'GONDERILDI' }, katilimcilar: [], olaylar: [] } })
    api.imzaAPI.iptal.mockResolvedValue({ data: { zarf: { ...ZARF_TASLAK, durum: 'IPTAL' }, katilimcilar: [], olaylar: [] } })
    api.imzaAPI.zarfSil.mockResolvedValue({ data: {} })
    api.arsivAPI.belgeler.mockResolvedValue({
      data: { content: [{ id: 5, dosyaAdi: 'sozlesme.pdf', arsivNo: 'ARS-5' }] }
    })
    api.arsivAPI.belge.mockResolvedValue({ data: { id: 5, dosyaAdi: 'sozlesme.pdf', arsivNo: 'ARS-5' } })
  })

  it('ozet KPI seridini ve zarf listesini yukler', async () => {
    const w = await kur()
    expect(api.imzaAPI.ozet).toHaveBeenCalled()
    expect(api.imzaAPI.zarflar).toHaveBeenCalledWith({ sayfa: 0, boyut: 20 })

    const kpi = w.get('[data-test="imza-kpi"]')
    expect(kpi.text()).toContain('Taslak')
    expect(kpi.text()).toContain('Gönderilen')
    expect(kpi.text()).toContain('Tamamlanan')
    expect(kpi.text()).toContain('İptal / Reddedilen')
    expect(kpi.text()).toContain('2')

    const satir = w.get('[data-test="imza-satir-10"]')
    expect(satir.text()).toContain('Hizmet Sozlesmesi')
    expect(satir.text()).toContain('sozlesme.pdf')
    expect(satir.text()).toContain('ARS-5')
    expect(satir.text()).toContain('0/2 imzaladı')
    expect(satir.text()).toContain('Taslak')
    expect(satir.text()).toContain('Admin')

    const gonderilen = w.get('[data-test="imza-satir-11"]')
    expect(gonderilen.text()).toContain('Gönderildi')
    expect(gonderilen.text()).toContain('1/2 imzaladı')
    w.unmount()
  })

  it('yeni zarf olusturur, dogrulama yapar ve katilimcilari sirayla gonderir', async () => {
    const w = await kur()
    await w.get('[data-test="imza-yeni"]').trigger('click')
    await flushPromises()
    expect(w.find('[data-test="zarf-form"]').exists()).toBe(true)
    expect(api.arsivAPI.belgeler).toHaveBeenCalledWith({ limit: 50 })

    // Bos form gonderilmez
    await w.get('[data-test="zarf-kaydet"]').trigger('click')
    await flushPromises()
    expect(api.imzaAPI.zarfOlustur).not.toHaveBeenCalled()
    expect(w.find('[data-test="zarf-baslik-hata"]').exists()).toBe(true)
    expect(w.find('[data-test="zarf-belge-hata"]').exists()).toBe(true)
    expect(w.find('[data-test="zarf-katilimci-hata"]').exists()).toBe(true)

    await w.get('[data-test="zarf-baslik"]').setValue('Hizmet Sozlesmesi')
    await w.get('[data-test="zarf-aciklama"]').setValue('2026 sozlesmesi')
    await w.get('[data-test="zarf-belge-sec"]').setValue('5')
    const sonTarih = w.findComponent(AppDatePicker)
    expect(sonTarih.props('mode')).toBe('datetime')
    sonTarih.vm.$emit('update:modelValue', '2099-01-01T10:00')
    await w.vm.$nextTick()
    await w.get('[data-test="zarf-katilimci-ad-0"]').setValue('Ali Veli')
    await w.get('[data-test="zarf-katilimci-eposta-0"]').setValue('ali@ornek.com')
    await w.get('[data-test="zarf-katilimci-telefon-0"]').setValue('0555 111 22 33')

    await w.get('[data-test="zarf-katilimci-ekle"]').trigger('click')
    await w.get('[data-test="zarf-katilimci-ad-1"]').setValue('Ayse Yilmaz')
    await w.get('[data-test="zarf-katilimci-eposta-1"]').setValue('ayse@ornek.com')
    // Ikinci katilimciyi yukari tasi: sirasi degisir
    await w.get('[data-test="zarf-katilimci-yukari-1"]').trigger('click')

    await w.get('[data-test="zarf-kaydet"]').trigger('click')
    await flushPromises()
    expect(api.imzaAPI.zarfOlustur).toHaveBeenCalledWith({
      baslik: 'Hizmet Sozlesmesi',
      aciklama: '2026 sozlesmesi',
      sonTarih: '2099-01-01T10:00:00',
      belgeId: 5,
      katilimcilar: [
        { ad: 'Ayse Yilmaz', eposta: 'ayse@ornek.com', telefon: null },
        { ad: 'Ali Veli', eposta: 'ali@ornek.com', telefon: '0555 111 22 33' }
      ]
    })
    expect(toast.basarili).toHaveBeenCalledWith('İmza zarfı oluşturuldu.')
    expect(api.imzaAPI.zarflar).toHaveBeenCalledTimes(2)
    w.unmount()
  })

  it('TASLAK zarfi onay dialogu ile gonderir', async () => {
    const w = await kur()
    await w.get('[data-test="imza-gonder-10"]').trigger('click')
    expect(w.find('[data-test="onay-dialog"]').exists()).toBe(true)
    expect(api.imzaAPI.gonder).not.toHaveBeenCalled()
    await w.get('[data-test="onay-onayla"]').trigger('click')
    await flushPromises()
    expect(api.imzaAPI.gonder).toHaveBeenCalledWith(10)
    expect(toast.basarili).toHaveBeenCalledWith('İmza zarfı gönderildi.')
    w.unmount()
  })

  it('detayi acar, katilimci hashini kisaltir ve imza linkini tam URL olarak kopyalar', async () => {
    const writeText = vi.spyOn(navigator.clipboard, 'writeText').mockResolvedValue(undefined)
    const w = await kur()
    await w.get('[data-test="imza-detay-11"]').trigger('click')
    await flushPromises()
    expect(api.imzaAPI.zarf).toHaveBeenCalledWith(11)

    const katilimcilar = w.get('[data-test="imza-katilimcilar"]')
    expect(katilimcilar.text()).toContain('Ali Veli')
    expect(katilimcilar.text()).toContain('Ayse Yilmaz')
    expect(katilimcilar.text()).toContain('İmzaladı')
    expect(katilimcilar.text()).toContain('Gönderildi')
    expect(katilimcilar.text()).toContain('bbbbbbbb...bbbbbbbb')
    expect(w.get('[data-test="imza-olaylar"]').text()).toContain('Zarf gonderildi')

    expect(w.find('[data-test="imza-link-kopyala-101"]').exists()).toBe(false)
    await w.get('[data-test="imza-link-kopyala-102"]').trigger('click')
    await flushPromises()
    expect(writeText).toHaveBeenCalledWith(`${window.location.origin}/imza/tok-abc`)
    expect(toast.basarili).toHaveBeenCalledWith('İmza linki kopyalandı')
    expect(w.vm.imzaLinkiTam('https://ornek.com/imza/x')).toBe('https://ornek.com/imza/x')
    w.unmount()
  })

  it('belgeId query ile gelindiginde belgeyi secili olarak yeni zarf dialogunu acar', async () => {
    routeState.query = { belgeId: '5' }
    const w = await kur()
    await flushPromises()
    expect(w.find('[data-test="zarf-form"]').exists()).toBe(true)
    expect(w.vm.zarfFormGorunur).toBe(true)
    expect(w.vm.zarfForm.belgeId).toBe(5)
    expect(w.vm.belgeSecenekleri).toContainEqual({ value: 5, label: 'sozlesme.pdf · ARS-5' })
    w.unmount()
  })
})
