import { describe, it, expect, vi, beforeEach, afterEach } from 'vitest'
import { readFileSync } from 'node:fs'
import { join } from 'node:path'
import { mount, flushPromises } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import ToastService from 'primevue/toastservice'
import ConfirmationService from 'primevue/confirmationservice'
import i18n from '../../i18n.js'
import { useAuthStore } from '../../stores/authStore.js'

const mocks = vi.hoisted(() => {
  const fn = () => vi.fn()
  return {
    sohbetAPI: {
      sonMesajlar: fn(),
      okunmamis: fn(),
      okunduGenel: fn(),
      gonder: fn(),
      mesajSil: fn(),
      aiSorgu: fn(),
      aiOcr: fn(),
      aiDashboardOzet: fn(),
      dosya: fn()
    },
    sohbetOdaAPI: {
      odalar: fn(),
      olustur: fn(),
      guncelle: fn(),
      sil: fn(),
      katil: fn(),
      ayril: fn(),
      uyeEkle: fn(),
      uyeCikar: fn(),
      mesajlar: fn(),
      mesajGonder: fn(),
      mesajSil: fn(),
      okundu: fn(),
      dosyaYukle: fn()
    },
    sohbetEkAPI: {
      baglamOdasi: fn(),
      sabitler: fn(),
      sabitle: fn(),
      sabitleKaldir: fn(),
      okuyanlar: fn(),
      okuyanSayilari: fn(),
      ara: fn(),
      gorevOlustur: fn(),
      hatirlaticiOlustur: fn(),
      baglantilar: fn(),
      gorevTamamla: fn(),
      dosyalar: fn(),
      dosyaArsivle: fn()
    },
    aiConfigAPI: { getConfig: fn() },
    kullaniciAPI: { getAll: fn() },
    calismaAPI: { departmanlar: fn(), sohbettenGorev: fn() }
  }
})

vi.mock('../../api/index.js', () => ({
  ...mocks,
  apiClient: { get: vi.fn(), post: vi.fn(), put: vi.fn(), delete: vi.fn(), patch: vi.fn() },
  sirketAPI: { getAktif: vi.fn(() => Promise.resolve({ data: [] })) }
}))

const mesaj = (id) => ({
  id,
  kullaniciId: 2,
  kullaniciAd: 'Ali Veli',
  mesaj: `Mesaj ${id}`,
  olusturmaTarihi: '2026-12-23T10:00:00'
})

const oda = () => ({
  id: 5,
  ad: 'Satis Ekibi',
  tur: 'DEPARTMAN',
  departmanKodu: 'SATIS',
  ozel: false,
  duyuruModu: false,
  uyeMi: true,
  uyeSayisi: 2,
  olusturanKullaniciId: 99,
  okunmamisSayisi: 0,
  uyeler: []
})

const stubs = {
  Button: {
    props: ['label', 'icon', 'disabled', 'loading'],
    template:
      '<button type="button" v-bind="$attrs" :disabled="disabled" @click="$emit(\'click\')"><slot />{{ label }}</button>'
  },
  InputText: {
    props: ['modelValue', 'disabled', 'readonly'],
    emits: ['update:modelValue', 'keyup', 'input'],
    template:
      '<input v-bind="$attrs" :value="modelValue" :disabled="disabled" :readonly="readonly" @input="$emit(\'update:modelValue\', $event.target.value)" @keyup="$emit(\'keyup\', $event)" />'
  },
  SelectButton: true,
  Dropdown: true,
  MultiSelect: true,
  InputSwitch: true,
  ToggleSwitch: true,
  Tag: { props: ['value'], template: '<span class="tag-stub">{{ value }}</span>' },
  Dialog: true,
  Textarea: true,
  SkeletonLoader: true,
  EmptyState: { props: ['message'], template: '<div class="empty-state-stub">{{ message }}</div>' },
  AppSegment: true,
  RouterLink: { props: ['to'], template: '<a class="router-link-stub"><slot /></a>' }
}

class SahteEventSource {
  static son = null
  constructor(url) {
    this.url = url
    this.kapali = false
    this.dinleyiciler = {}
    this.onerror = null
    SahteEventSource.son = this
  }
  addEventListener(ad, fn) {
    if (!this.dinleyiciler[ad]) this.dinleyiciler[ad] = []
    this.dinleyiciler[ad].push(fn)
  }
  emitToken(parca) {
    for (const fn of this.dinleyiciler.token || []) fn({ data: JSON.stringify(parca) })
  }
  hata() {
    if (this.onerror) this.onerror(new Error('bitti'))
  }
  close() {
    this.kapali = true
  }
}

const varsayilanMocklar = () => {
  mocks.sohbetAPI.sonMesajlar.mockResolvedValue({ data: [] })
  mocks.sohbetAPI.okunmamis.mockResolvedValue({ data: { okunmamis: 0 } })
  mocks.sohbetAPI.okunduGenel.mockResolvedValue({ data: {} })
  mocks.sohbetAPI.aiSorgu.mockResolvedValue({ data: { cevapMetni: 'Kisa cevap' } })
  mocks.sohbetOdaAPI.odalar.mockResolvedValue({ data: [oda()] })
  mocks.sohbetOdaAPI.mesajlar.mockResolvedValue({ data: [mesaj(101), mesaj(102)] })
  mocks.sohbetOdaAPI.okundu.mockResolvedValue({ data: {} })
  mocks.sohbetEkAPI.sabitler.mockResolvedValue({ data: [] })
  mocks.sohbetEkAPI.okuyanSayilari.mockResolvedValue({ data: {} })
  mocks.sohbetEkAPI.baglantilar.mockResolvedValue({ data: { gorevler: [], hatirlaticilar: [] } })
  mocks.aiConfigAPI.getConfig.mockResolvedValue({ data: { durum: 'KAPALI' } })
  mocks.kullaniciAPI.getAll.mockResolvedValue({ data: { content: [] } })
  mocks.calismaAPI.departmanlar.mockResolvedValue({ data: [] })
}

/** jsdom'da olcum alanlarini (scrollHeight/clientHeight/scrollTop) kontrol edilebilir yapar. */
const kutuAyarla = (el, baslangic = {}) => {
  const durum = { scrollTop: 0, scrollHeight: 1000, clientHeight: 200, ...baslangic }
  Object.defineProperty(el, 'scrollHeight', {
    configurable: true,
    get: () => durum.scrollHeight,
    set: (v) => {
      durum.scrollHeight = v
    }
  })
  Object.defineProperty(el, 'clientHeight', {
    configurable: true,
    get: () => durum.clientHeight,
    set: (v) => {
      durum.clientHeight = v
    }
  })
  Object.defineProperty(el, 'scrollTop', {
    configurable: true,
    get: () => durum.scrollTop,
    set: (v) => {
      durum.scrollTop = v
    }
  })
  return durum
}

const kareBekle = async () => {
  await new Promise((resolve) => {
    if (typeof requestAnimationFrame === 'function') requestAnimationFrame(() => resolve())
    else setTimeout(resolve, 16)
  })
  await new Promise((resolve) => setTimeout(resolve, 0))
}

const kur = async (rol = 'ADMIN') => {
  const pinia = createPinia()
  setActivePinia(pinia)
  const auth = useAuthStore()
  auth.kullanici = { id: 1, role: rol, displayName: 'Test Kullanici' }
  auth.sirketId = 1
  const Sohbet = (await import('../Sohbet.vue')).default
  const wrapper = mount(Sohbet, {
    global: {
      stubs,
      plugins: [pinia, ToastService, ConfirmationService, i18n],
      mocks: { $router: undefined }
    }
  })
  await flushPromises()
  // Ilk yuklemenin planladigi kaydirma karelerini testlerden once tuket.
  await kareBekle()
  return wrapper
}

const aiGonder = async (wrapper, metin = 'Merhaba') => {
  await wrapper.find('.mesaj-input').setValue(metin)
  await wrapper.find('.gonder-btn').trigger('click')
  await flushPromises()
}

const aiCevapMetni = (wrapper) => wrapper.find('.ai-cevap .mesaj-icerik').text()

/** SFC kaynagi: yalniz CSS/template sozlesmesini dogrulamak icin. */
const sohbetKaynagi = readFileSync(join(process.cwd(), 'src', 'views', 'Sohbet.vue'), 'utf8')

describe('Sohbet AI kaydirma, streaming ve composer', () => {
  const originalEventSource = globalThis.EventSource

  beforeEach(() => {
    vi.clearAllMocks()
    SahteEventSource.son = null
    varsayilanMocklar()
  })

  afterEach(() => {
    globalThis.EventSource = originalEventSource
  })

  it('AI mesaj kutusu log/aria-live ve aria-busy sozlesmesini tasir', async () => {
    mocks.aiConfigAPI.getConfig.mockResolvedValue({ data: { durum: 'AKTIF' } })
    globalThis.EventSource = SahteEventSource
    const wrapper = await kur()
    const kutu = wrapper.find('.mesaj-kutusu')
    expect(kutu.attributes('role')).toBe('log')
    expect(kutu.attributes('aria-live')).toBe('polite')
    expect(kutu.attributes('aria-relevant')).toBe('additions')
    expect(kutu.attributes('aria-busy')).toBe('false')

    await aiGonder(wrapper)
    await kareBekle()
    expect(wrapper.find('.mesaj-kutusu').attributes('aria-busy')).toBe('true')

    SahteEventSource.son.emitToken('Tamam')
    await kareBekle()
    SahteEventSource.son.hata()
    await flushPromises()
    await kareBekle()
    expect(wrapper.find('.mesaj-kutusu').attributes('aria-busy')).toBe('false')
  })

  it('streaming tokenlari reaktif olarak DOM metnine akar', async () => {
    mocks.aiConfigAPI.getConfig.mockResolvedValue({ data: { durum: 'AKTIF' } })
    globalThis.EventSource = SahteEventSource
    const wrapper = await kur()
    const kutu = wrapper.find('.mesaj-kutusu')
    kutuAyarla(kutu.element)
    await aiGonder(wrapper, 'Ciro nedir?')

    expect(SahteEventSource.son).toBeTruthy()
    expect(aiCevapMetni(wrapper)).toBe('')

    // Ayni karede gelen tokenlar tek seferde uygulanir.
    SahteEventSource.son.emitToken('Bu ay ')
    SahteEventSource.son.emitToken('ciro 100')
    await kareBekle()
    expect(aiCevapMetni(wrapper)).toBe('Bu ay ciro 100')

    SahteEventSource.son.emitToken(' TL oldu.')
    await kareBekle()
    expect(aiCevapMetni(wrapper)).toBe('Bu ay ciro 100 TL oldu.')

    SahteEventSource.son.hata()
    await flushPromises()
  })

  it('composer cevap surerken disabled degil readonly olur; gonderim engellenir', async () => {
    mocks.aiConfigAPI.getConfig.mockResolvedValue({ data: { durum: 'AKTIF' } })
    globalThis.EventSource = SahteEventSource
    const wrapper = await kur()
    kutuAyarla(wrapper.find('.mesaj-kutusu').element)
    await aiGonder(wrapper, 'Soru')

    const input = wrapper.find('.mesaj-input')
    expect(input.attributes('readonly')).toBeDefined()
    expect(input.attributes('disabled')).toBeUndefined()
    expect(wrapper.find('.gonder-btn').attributes('disabled')).toBeDefined()

    // Ikinci gonderim guard'a takilir; yeni mesaj eklenmez.
    await wrapper.find('.mesaj-input').setValue('Ikinci')
    await wrapper.find('.gonder-btn').trigger('click')
    await flushPromises()
    expect(wrapper.findAll('.mesaj')).toHaveLength(2)

    SahteEventSource.son.hata()
    await flushPromises()
    await kareBekle()
    expect(wrapper.find('.mesaj-input').attributes('readonly')).toBeUndefined()
  })

  it('dipteyken gonderimde scrollTop=scrollHeight olur', async () => {
    const wrapper = await kur()
    const durum = kutuAyarla(wrapper.find('.mesaj-kutusu').element, {
      scrollHeight: 1200,
      clientHeight: 300,
      scrollTop: 900
    })
    await aiGonder(wrapper, 'Kisa soru')
    await kareBekle()
    expect(durum.scrollTop).toBe(durum.scrollHeight)
  })

  it('kullanici yukaridayken acik gonderimde mesaj kutusu en alta iner', async () => {
    const wrapper = await kur()
    const kutu = wrapper.find('.mesaj-kutusu')
    const durum = kutuAyarla(kutu.element, { scrollHeight: 2000, clientHeight: 400, scrollTop: 100 })
    await kutu.trigger('scroll')

    await aiGonder(wrapper, 'Yukarida sordum')
    await kareBekle()
    // Acik kullanici gonderimi her zaman en alta kaydirir; kullanici gecmisi
    // yukarida okuyor olsa da yeni soru ve cevabi gorunur olur.
    expect(durum.scrollTop).toBe(durum.scrollHeight)
    // Dipte oldugu icin "En alta in" gorunmez.
    expect(wrapper.find('[data-test="sohbet-en-alta"]').exists()).toBe(false)
  })

  it('uzun AI cevabinda cevabin basi gorunur kalir, takip durur ve En alta in cikar', async () => {
    mocks.aiConfigAPI.getConfig.mockResolvedValue({ data: { durum: 'AKTIF' } })
    globalThis.EventSource = SahteEventSource
    const wrapper = await kur()
    const kutu = wrapper.find('.mesaj-kutusu')
    // Dipte: 1916 - 1616 - 300 = 0
    const durum = kutuAyarla(kutu.element, {
      scrollHeight: 1916,
      clientHeight: 300,
      scrollTop: 1616
    })
    await aiGonder(wrapper, 'Uzun rapor')

    const aiEl = wrapper.find('.ai-cevap').element
    Object.defineProperty(aiEl, 'offsetHeight', { configurable: true, get: () => 900 })
    aiEl.getBoundingClientRect = () => ({ top: 1000 - durum.scrollTop })
    kutu.element.getBoundingClientRect = () => ({ top: 0 })

    // Uzun cevap kontrolu bir sonraki karede calisir.
    await kareBekle()
    expect(durum.scrollTop).toBe(1000)

    const btn = wrapper.find('[data-test="sohbet-en-alta"]')
    expect(btn.exists()).toBe(true)
    expect(btn.attributes('aria-label')).toBe(i18n.global.t('sohbet.enAltaIn'))
    expect(btn.text()).toContain(i18n.global.t('sohbet.enAltaIn'))

    // Cevap buyumeye devam etse de otomatik takip durdu: konum degismez.
    SahteEventSource.son.emitToken('Uzun raporun devami ')
    SahteEventSource.son.emitToken('ve daha fazlasi')
    await kareBekle()
    await kareBekle()
    expect(aiCevapMetni(wrapper)).toContain('Uzun raporun devami')
    expect(durum.scrollTop).toBe(1000)

    // "En alta in" tiklaninca en alta kaydirir, dugme gizlenir ve uzun-cevap
    // kilidi kalkar.
    await btn.trigger('click')
    await flushPromises()
    await kareBekle()
    expect(durum.scrollTop).toBe(durum.scrollHeight)
    expect(wrapper.find('[data-test="sohbet-en-alta"]').exists()).toBe(false)
    expect(wrapper.vm.$.setupState.aiUzunCevap).toBe(false)

    // Kilit kalktiktan sonra gelen token'larda otomatik takip devam eder:
    // cevap yeniden basa sabitlenmez, kutu dipte kalir.
    SahteEventSource.son.emitToken(' ve son cumle.')
    await kareBekle()
    await kareBekle()
    expect(aiCevapMetni(wrapper)).toContain('ve son cumle.')
    expect(durum.scrollTop).toBe(durum.scrollHeight)
    expect(wrapper.vm.$.setupState.aiUzunCevap).toBe(false)
    expect(wrapper.find('[data-test="sohbet-en-alta"]').exists()).toBe(false)

    SahteEventSource.son.hata()
    await flushPromises()
  })

  it('kisa AI sohbetinde mesajlar alta yaslanir (ai-mesaj-kutusu + margin-top: auto)', async () => {
    const wrapper = await kur()
    const kutu = wrapper.find('.mesaj-kutusu')
    // AI kutusu ayri sinifla isaretlenir; ekip modu kutusu bu sinifi almaz.
    expect(kutu.classes()).toContain('ai-mesaj-kutusu')

    // Alta yaslama kurali: ilk mesajin ustundeki serbest alani auto margin yer.
    expect(sohbetKaynagi).toMatch(
      /\.ai-mesaj-kutusu\s*>\s*\.mesaj:first-of-type\s*\{[^}]*margin-top:\s*auto/
    )
    // Kutu flex column + tasan icerikte kaydirma davranisi korunur.
    expect(sohbetKaynagi).toMatch(/\.mesaj-kutusu\s*\{[^}]*flex-direction:\s*column/)
    expect(sohbetKaynagi).toMatch(/\.mesaj-kutusu\s*\{[^}]*overflow-y:\s*auto/)

    wrapper.vm.$.setupState.aktifMod = 'ekip'
    await flushPromises()
    expect(wrapper.find('.mesaj-kutusu').classes()).not.toContain('ai-mesaj-kutusu')
  })

  it('AI <-> Ekip gecisinde yeni mesaj kutusu en sona konumlanir', async () => {
    const wrapper = await kur()
    const eski = kutuAyarla(wrapper.find('.mesaj-kutusu').element, {
      scrollHeight: 1000,
      clientHeight: 200,
      scrollTop: 10
    })
    expect(eski.scrollTop).toBe(10)

    wrapper.vm.$.setupState.aktifMod = 'ekip'
    await flushPromises()

    const yeniKutu = wrapper.find('.mesaj-kutusu')
    expect(yeniKutu.classes()).toContain('mesaj-kutusu')
    const yeniDurum = kutuAyarla(yeniKutu.element, { scrollHeight: 1500, clientHeight: 300, scrollTop: 10 })
    await kareBekle()
    // Yeni kutu (v-if ile eski DOM degisti) en sona kaydirilmis olmali.
    expect(yeniDurum.scrollTop).toBe(1500)
  })

  it('oda secilince oda gecmisi en son mesajdan acilir (force scroll)', async () => {
    const wrapper = await kur()
    wrapper.vm.$.setupState.aktifMod = 'ekip'
    await flushPromises()
    await kareBekle()

    const kutu = wrapper.find('.mesaj-kutusu')
    const durum = kutuAyarla(kutu.element, { scrollHeight: 2400, clientHeight: 400, scrollTop: 50 })
    const odaBtn = wrapper.findAll('.oda-ogesi').find((b) => b.text().includes('Satis Ekibi'))
    expect(odaBtn).toBeTruthy()
    await odaBtn.trigger('click')
    await flushPromises()
    await kareBekle()
    expect(durum.scrollTop).toBe(2400)
  })
})
