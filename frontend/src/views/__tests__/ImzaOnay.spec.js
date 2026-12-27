import { describe, it, expect, vi, beforeEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import PrimeVue from 'primevue/config'
import i18n from '../../i18n.js'

const api = vi.hoisted(() => ({
  imzaAPI: {
    publicZarf: vi.fn(),
    publicBelge: vi.fn(),
    publicImzala: vi.fn(),
    publicReddet: vi.fn()
  }
}))
const routeState = vi.hoisted(() => ({ params: { token: 'tok123' }, query: {} }))

vi.mock('../../api/index.js', () => api)
vi.mock('vue-router', () => ({
  useRoute: () => routeState,
  useRouter: () => ({ push: vi.fn() })
}))

import ImzaOnay from '../ImzaOnay.vue'

const ButtonStub = {
  props: ['label', 'disabled', 'loading'],
  emits: ['click'],
  template: '<button type="button" :disabled="disabled || loading" @click="$emit(\'click\', $event)">{{ label }}<slot /></button>'
}
const TextareaStub = {
  props: ['modelValue'],
  emits: ['update:modelValue'],
  template: '<textarea :value="modelValue" @input="$emit(\'update:modelValue\', $event.target.value)"></textarea>'
}
const TagStub = {
  props: ['value', 'severity'],
  template: '<span class="tag-stub">{{ value }}</span>'
}

const VERI = {
  zarf: {
    baslik: 'Hizmet Sozlesmesi',
    aciklama: 'Okuyup imzalayin',
    durum: 'GONDERILDI',
    sonTarih: '2026-12-31T10:00:00'
  },
  belge: { ad: 'sozlesme.pdf', mimeTipi: 'application/pdf', boyut: 2048, arsivNo: 'ARS-5' },
  katilimci: {
    ad: 'Ali Veli',
    eposta: 'ali@ornek.com',
    sira: 1,
    durum: 'GONDERILDI',
    imzaZamani: null,
    imzaHash: null
  },
  imzalanabilir: true,
  durumMesaji: null
}

const IMZALA_SONUC = {
  ...VERI,
  katilimci: {
    ...VERI.katilimci,
    durum: 'IMZALADI',
    imzaZamani: '2026-12-28T12:00:00',
    imzaHash: 'c'.repeat(64)
  },
  imzalanabilir: false,
  tamamlandi: true
}

const fakeCtx = {
  beginPath: vi.fn(),
  moveTo: vi.fn(),
  lineTo: vi.fn(),
  stroke: vi.fn(),
  clearRect: vi.fn(),
  scale: vi.fn()
}

const kur = async () => {
  const wrapper = mount(ImzaOnay, {
    global: {
      plugins: [PrimeVue, i18n],
      stubs: {
        Button: ButtonStub,
        Textarea: TextareaStub,
        Tag: TagStub
      }
    }
  })
  await flushPromises()
  return wrapper
}

describe('ImzaOnay (public imza sayfasi)', () => {
  beforeEach(() => {
    i18n.global.locale.value = 'tr'
    vi.restoreAllMocks()
    vi.clearAllMocks()
    routeState.params = { token: 'tok123' }
    vi.spyOn(HTMLCanvasElement.prototype, 'getContext').mockReturnValue(fakeCtx)
    vi.spyOn(HTMLCanvasElement.prototype, 'toDataURL').mockReturnValue('data:image/png;base64,IMZA')
    vi.spyOn(URL, 'createObjectURL').mockReturnValue('blob:belge')
    vi.spyOn(URL, 'revokeObjectURL').mockImplementation(() => {})

    api.imzaAPI.publicZarf.mockResolvedValue({ data: VERI })
    api.imzaAPI.publicBelge.mockResolvedValue({
      data: new Blob(['pdf'], { type: 'application/pdf' })
    })
    api.imzaAPI.publicImzala.mockResolvedValue({ data: IMZALA_SONUC })
    api.imzaAPI.publicReddet.mockResolvedValue({
      data: {
        ...VERI,
        zarf: { ...VERI.zarf, durum: 'REDDEDILDI' },
        katilimci: { ...VERI.katilimci, durum: 'REDDETTI' },
        imzalanabilir: false,
        durumMesaji: 'Belge reddedildi',
        reddedildi: true
      }
    })
  })

  it('zarf, belge ve katilimci bilgisini gosterir; belgeyi blob olarak onizler', async () => {
    const w = await kur()
    expect(api.imzaAPI.publicZarf).toHaveBeenCalledWith('tok123')
    expect(w.find('[data-test="imza-onay-sayfa"]').text()).toContain('Hizmet Sozlesmesi')
    expect(w.get('[data-test="imza-katilimci"]').text()).toContain('Ali Veli')
    expect(w.get('[data-test="imza-katilimci"]').text()).toContain('ali@ornek.com')
    expect(w.get('[data-test="imza-belge"]').text()).toContain('sozlesme.pdf')
    expect(w.get('[data-test="imza-belge"]').text()).toContain('ARS-5')
    expect(w.find('[data-test="imza-form"]').exists()).toBe(true)

    await w.get('[data-test="imza-belge-goruntule"]').trigger('click')
    await flushPromises()
    expect(api.imzaAPI.publicBelge).toHaveBeenCalledWith('tok123')
    expect(w.find('iframe.io-cerceve').attributes('src')).toBe('blob:belge')
    expect(w.get('[data-test="imza-belge-indir"]').attributes('href')).toBe('blob:belge')
    w.unmount()
  })

  it('bos imza ve KVKK onayi olmadan gonderilmez; cizilince imzalar ve basari ekrani gosterir', async () => {
    const w = await kur()
    await w.get('[data-test="imza-form"]').trigger('submit')
    await flushPromises()
    expect(api.imzaAPI.publicImzala).not.toHaveBeenCalled()
    expect(w.get('[data-test="imza-hata"]').text()).toContain('imzanızı çizin')

    const tuval = w.get('[data-test="imza-tuval"]')
    await tuval.trigger('pointerdown', { clientX: 10, clientY: 10, pointerId: 1 })
    await tuval.trigger('pointermove', { clientX: 40, clientY: 30, pointerId: 1 })
    await tuval.trigger('pointerup', { clientX: 40, clientY: 30, pointerId: 1 })
    expect(w.vm.imzaVar).toBe(true)
    expect(fakeCtx.stroke).toHaveBeenCalled()

    await w.get('[data-test="imza-form"]').trigger('submit')
    await flushPromises()
    expect(api.imzaAPI.publicImzala).not.toHaveBeenCalled()
    expect(w.find('[data-test="imza-kvkk-hata"]').exists()).toBe(true)

    await w.get('[data-test="imza-kvkk"]').setValue(true)
    await w.get('[data-test="imza-form"]').trigger('submit')
    await flushPromises()
    expect(api.imzaAPI.publicImzala).toHaveBeenCalledWith('tok123', {
      imzaGorseli: 'data:image/png;base64,IMZA',
      kvkkOnay: true
    })
    const basarili = w.get('[data-test="imza-basarili"]')
    expect(basarili.text()).toContain('Belge imzalandı')
    expect(basarili.text()).toContain('cccccccc...cccccccc')
    expect(w.find('[data-test="imza-tamamlandi"]').exists()).toBe(true)
    expect(w.find('[data-test="imza-form"]').exists()).toBe(false)
    w.unmount()
  })

  it('temizle imzayi sifirlar ve reddetme neden zorunlu ister', async () => {
    const w = await kur()
    const tuval = w.get('[data-test="imza-tuval"]')
    await tuval.trigger('pointerdown', { clientX: 5, clientY: 5, pointerId: 1 })
    await tuval.trigger('pointermove', { clientX: 25, clientY: 15, pointerId: 1 })
    await tuval.trigger('pointerup', { clientX: 25, clientY: 15, pointerId: 1 })
    expect(w.vm.imzaVar).toBe(true)
    await w.get('[data-test="imza-temizle"]').trigger('click')
    expect(w.vm.imzaVar).toBe(false)
    expect(fakeCtx.clearRect).toHaveBeenCalled()

    await w.get('[data-test="imza-reddet-ac"]').trigger('click')
    expect(w.find('[data-test="imza-red-form"]').exists()).toBe(true)
    await w.get('[data-test="imza-reddet-onayla"]').trigger('click')
    await flushPromises()
    expect(api.imzaAPI.publicReddet).not.toHaveBeenCalled()
    expect(w.find('[data-test="imza-red-hata"]').exists()).toBe(true)

    await w.get('[data-test="imza-red-neden"]').setValue('Belge eksik')
    await w.get('[data-test="imza-reddet-onayla"]').trigger('click')
    await flushPromises()
    expect(api.imzaAPI.publicReddet).toHaveBeenCalledWith('tok123', 'Belge eksik')
    expect(w.find('[data-test="imza-reddedildi"]').exists()).toBe(true)
    w.unmount()
  })

  it('imzalanabilir false ise durum mesajini gosterir ve formu gizler', async () => {
    api.imzaAPI.publicZarf.mockResolvedValueOnce({
      data: {
        ...VERI,
        katilimci: { ...VERI.katilimci, durum: 'IMZALADI', imzaZamani: '2026-12-20T10:00:00' },
        imzalanabilir: false,
        durumMesaji: 'Bu belgeyi zaten imzaladiniz.'
      }
    })
    const w = await kur()
    expect(w.get('[data-test="imza-durum-mesaji"]').text()).toContain('Bu belgeyi zaten imzaladiniz.')
    expect(w.find('[data-test="imza-form"]').exists()).toBe(false)
    w.unmount()
  })

  it('gecersiz token icin hata ekrani gosterir', async () => {
    api.imzaAPI.publicZarf.mockRejectedValueOnce({ response: { status: 404, data: {} } })
    const w = await kur()
    expect(w.find('[data-test="imza-gecersiz"]').exists()).toBe(true)
    expect(w.text()).toContain('İmza bağlantısı geçersiz veya süresi dolmuş')
    expect(w.find('[data-test="imza-form"]').exists()).toBe(false)
    w.unmount()
  })

  it('token yoksa istek atmadan gecersiz ekrani gosterir', async () => {
    routeState.params = { token: '' }
    const w = await kur()
    expect(api.imzaAPI.publicZarf).not.toHaveBeenCalled()
    expect(w.find('[data-test="imza-gecersiz"]').exists()).toBe(true)
    w.unmount()
  })
})
