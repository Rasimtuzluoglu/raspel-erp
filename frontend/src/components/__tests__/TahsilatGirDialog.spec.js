import { describe, it, expect, vi, beforeEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import ToastService from 'primevue/toastservice'
import i18n from '../../i18n.js'

// Gerçek zincir test edilir: dialog -> tahsilatAPI -> apiClient.post.
// Idempotency başlığı ve çift tıklama koruması bu katmanda gözlenir.
const post = vi.fn(() => Promise.resolve({ data: {} }))
const get = vi.fn(() => Promise.resolve({ data: [] }))

vi.mock('axios', () => ({
  default: {
    get,
    post,
    create: vi.fn(() => ({
      get,
      post,
      interceptors: { request: { use: vi.fn() }, response: { use: vi.fn() } }
    }))
  }
}))

const stubs = {
  Dialog: { template: '<div><slot /><slot name="footer" /></div>' },
  Button: { template: '<button @click="$emit(\'click\')"><slot /></button>' },
  FormField: { template: '<div><slot /></div>' },
  Select: { template: '<div><slot /></div>' },
  InputNumber: { template: '<div><slot /></div>' },
  DatePicker: { template: '<div><slot /></div>' },
  Textarea: { template: '<div><slot /></div>' }
}

// Borclu cari: negatif bakiye tutar on doldurmasini tetikler (|bakiye|).
const cari = { id: 1, ad: 'Test Cari', bakiye: -500 }

const acVeBul = async () => {
  const TahsilatGirDialog = (await import('../../components/TahsilatGirDialog.vue')).default
  // Diyalog gerçekte visible=false ile mount edilip sonra açılır; formu
  // dolduran watch 'immediate' değil. Test de aynı yaşam döngüsünü izlemeli.
  const wrapper = mount(TahsilatGirDialog, {
    props: { visible: false, cariler: [], cari },
    global: { stubs, plugins: [createPinia(), ToastService, i18n] }
  })
  await wrapper.setProps({ visible: true })
  await flushPromises()
  const btn = wrapper.findAll('button').find((b) => b.attributes('loading') !== undefined)
  return { wrapper, btn }
}

describe('TahsilatGirDialog.vue', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    post.mockClear()
    get.mockClear()
  })

  it('renders payment method buttons (Nakit/Kart/Taksit)', async () => {
    const TahsilatGirDialog = (await import('../../components/TahsilatGirDialog.vue')).default
    const wrapper = mount(TahsilatGirDialog, {
      props: { visible: true, cariler: [] },
      global: { stubs, plugins: [createPinia(), ToastService, i18n] }
    })
    await flushPromises()
    const text = wrapper.text()
    expect(text).toContain('Nakit')
    expect(text).toContain('Kart')
    expect(text).toContain('Taksit')
    expect(wrapper.find('.tahsilat-form').exists()).toBe(true)
  })

  const acVeDegerGoster = async (cariVerisi) => {
    const TahsilatGirDialog = (await import('../../components/TahsilatGirDialog.vue')).default
    const degerStub = {
      props: ['modelValue'],
      template: '<input class="tutar-degeri" :value="modelValue ?? \'\'" />'
    }
    const wrapper = mount(TahsilatGirDialog, {
      props: { visible: false, cariler: [], cari: cariVerisi },
      global: {
        stubs: { ...stubs, InputNumber: degerStub },
        plugins: [createPinia(), ToastService, i18n]
      }
    })
    await wrapper.setProps({ visible: true })
    await flushPromises()
    return wrapper
  }

  it('kasa ve banka seceneklerinde dovizli hesaplari filtreler', async () => {
    get.mockImplementation((url) => {
      if (String(url).startsWith('/kasalar')) {
        return Promise.resolve({
          data: {
            content: [
              { id: 1, ad: 'Merkez TL Kasa', paraBirimi: 'TRY' },
              { id: 2, ad: 'Dolar Kasa', paraBirimi: 'USD' }
            ]
          }
        })
      }
      if (String(url).startsWith('/bankalar')) {
        return Promise.resolve({
          data: {
            content: [
              { id: 3, ad: 'TL Banka' },
              { id: 4, ad: 'Euro Banka', paraBirimi: 'EUR' }
            ]
          }
        })
      }
      return Promise.resolve({ data: [] })
    })
    try {
      const TahsilatGirDialog = (await import('../../components/TahsilatGirDialog.vue')).default
      const wrapper = mount(TahsilatGirDialog, {
        props: { visible: false, cariler: [] },
        global: { stubs, plugins: [createPinia(), ToastService, i18n] }
      })
      await wrapper.setProps({ visible: true })
      await flushPromises()
      expect(wrapper.vm.kasaSecenekleri.map((k) => k.id)).toEqual([1])
      expect(wrapper.vm.bankaSecenekleri.map((b) => b.id)).toEqual([3])
    } finally {
      get.mockImplementation(() => Promise.resolve({ data: [] }))
    }
  })

  it('negatif bakiyede borcun azalacagini, pozitif/sifirda alacagin artacagini gosterir', async () => {
    const borclu = await acVeDegerGoster({ id: 1, ad: 'Borclu Cari', bakiye: -500 })
    expect(borclu.find('.etki-bandi').exists()).toBe(true)
    expect(borclu.find('.etki-bandi').text()).toContain(i18n.global.t('tahsilat.etkiAzalir'))

    const alacakli = await acVeDegerGoster({ id: 1, ad: 'Alacakli Cari', bakiye: 500 })
    expect(alacakli.find('.etki-bandi').text()).toContain(i18n.global.t('tahsilat.etkiAlacagiArtirir'))

    const sifir = await acVeDegerGoster({ id: 1, ad: 'Sifir Cari', bakiye: 0 })
    expect(sifir.find('.etki-bandi').text()).toContain(i18n.global.t('tahsilat.etkiAlacagiArtirir'))
  })

  it('bakiye onizlemesi isaretli tutar ve yeni durum etiketlerini gosterir', async () => {
    const borclu = await acVeDegerGoster({ id: 1, ad: 'Borclu Cari', bakiye: -1000 })
    borclu.vm.form.tutar = 250
    await borclu.vm.$nextTick()
    expect(borclu.find('.etki-bakiye').text()).toContain('-1.000,00 ₺')
    expect(borclu.find('.etki-bakiye').text()).toContain('-750,00 ₺')
    const negatif = borclu.find('[data-test="etki-durum"]')
    expect(negatif.text()).toBe(i18n.global.t('cariHesaplar.bizeBorclu'))
    expect(negatif.classes()).toContain('etki-durum--negatif')

    const alacakli = await acVeDegerGoster({ id: 1, ad: 'Alacakli Cari', bakiye: 500 })
    alacakli.vm.form.tutar = 250
    await alacakli.vm.$nextTick()
    expect(alacakli.find('.etki-bakiye').text()).toContain('+500,00 ₺')
    expect(alacakli.find('.etki-bakiye').text()).toContain('+750,00 ₺')
    const pozitif = alacakli.find('[data-test="etki-durum"]')
    expect(pozitif.text()).toBe(i18n.global.t('cariHesaplar.bizBorcluyuz'))
    expect(pozitif.classes()).toContain('etki-durum--pozitif')

    const kapanan = await acVeDegerGoster({ id: 1, ad: 'Kapanan Cari', bakiye: -500 })
    kapanan.vm.form.tutar = 500
    await kapanan.vm.$nextTick()
    const notr = kapanan.find('[data-test="etki-durum"]')
    expect(notr.text()).toBe(i18n.global.t('cariHesaplar.bakiyeNotr'))
    expect(notr.classes()).toContain('etki-durum--notr')
    expect(kapanan.find('.etki-bakiye').text()).toContain('0,00 ₺')
  })

  it('tutar on doldurma: pozitif/sifir bakiyede bos, negatifte |bakiye|', async () => {
    const pozitif = await acVeDegerGoster({ id: 1, ad: 'Alacakli Cari', bakiye: 500 })
    expect(pozitif.find('.tutar-degeri').element.value).toBe('')

    const sifir = await acVeDegerGoster({ id: 1, ad: 'Sifir Cari', bakiye: 0 })
    expect(sifir.find('.tutar-degeri').element.value).toBe('')

    const negatif = await acVeDegerGoster({ id: 1, ad: 'Borclu Cari', bakiye: -750 })
    expect(negatif.find('.tutar-degeri').element.value).toBe('750')
  })

  /**
   * Cift tiklama korumasi: buton :loading ile kapansa da JS seviyesinde de
   * ikinci cagri reddedilir. Yoksa cari bakiyesi ve kasa iki kez guncellenir.
   */
  it('cift tiklamada tahsilat bir kez gonderilir', async () => {
    // Cevap bilerek bitmez: istek "uçuşta" kalir, ikinci tiklama denenir.
    post.mockImplementation(() => new Promise(() => {}))
    const { btn } = await acVeBul()

    await btn.trigger('click')
    await btn.trigger('click')
    await flushPromises()

    expect(post).toHaveBeenCalledTimes(1)
    post.mockImplementation(() => Promise.resolve({ data: {} }))
  })

  /** Her gonderimde X-Idempotency-Key gonderilir; sunucu mükerrer kaydi reddeder. */
  it('idempotency anahtari gonderilir', async () => {
    const { btn } = await acVeBul()

    await btn.trigger('click')
    await flushPromises()

    expect(post).toHaveBeenCalledTimes(1)
    const [url, , config] = post.mock.calls[0]
    expect(url).toBe('/tahsilat')
    expect(config?.headers?.['X-Idempotency-Key']).toBeTruthy()
  })

  /**
   * Korumanin ise yaramasi icin anahtar form eylemi basina sabit olmali.
   * Hata sonrasi kullanici "tekrar dene" derse ayni anahtar gonderilir;
   * boylece sunucu ikinci tahsilati reddeder.
   */
  it('hata sonrasi tekrar denemede ayni idempotency anahtarini kullanir', async () => {
    post.mockImplementation(() => Promise.reject(new Error('baglanti koptu')))
    const { btn } = await acVeBul()

    await btn.trigger('click')
    await flushPromises()
    await btn.trigger('click')
    await flushPromises()

    expect(post).toHaveBeenCalledTimes(2)
    expect(post.mock.calls[0][2].headers['X-Idempotency-Key'])
      .toBe(post.mock.calls[1][2].headers['X-Idempotency-Key'])
    post.mockImplementation(() => Promise.resolve({ data: {} }))
  })
})