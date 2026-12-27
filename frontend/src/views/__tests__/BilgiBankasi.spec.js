import { describe, it, expect, vi, beforeEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import PrimeVue from 'primevue/config'
import i18n from '../../i18n.js'

const api = vi.hoisted(() => ({
  bilgiAPI: {
    makaleler: vi.fn(),
    makale: vi.fn(),
    makaleOlustur: vi.fn(),
    makaleGuncelle: vi.fn(),
    makaleSil: vi.fn()
  }
}))
const toast = vi.hoisted(() => ({ basarili: vi.fn(), hata: vi.fn(), uyari: vi.fn(), bilgi: vi.fn() }))

vi.mock('../../api/index.js', () => api)
vi.mock('../../composables/useToastBildirim.js', () => ({ useToastBildirim: () => toast }))

import BilgiBankasi from '../BilgiBankasi.vue'

const LISTE = {
  content: [
    {
      id: 11,
      baslik: 'Iade Sureci',
      ozet: 'Iade adimlari',
      kategori: 'Satis',
      etiketler: ['iade'],
      durum: 'YAYINDA',
      gorunurluk: 'SIRKET',
      guncellemeTarihi: '2026-12-01T09:00:00',
      olusturmaTarihi: '2026-11-01T09:00:00',
      goruntulenme: 12
    }
  ],
  totalElements: 1,
  totalPages: 1,
  number: 0,
  size: 20
}

const DETAY = {
  id: 11,
  baslik: 'Iade Sureci',
  ozet: 'Iade adimlari',
  icerik: '# Iade\n\n**Onemli** adim <script>alert(1)</script>',
  kategori: 'Satis',
  etiketler: ['iade', 'surec'],
  durum: 'YAYINDA',
  gorunurluk: 'SIRKET',
  olusturanAd: 'Ayse',
  guncelleyenAd: 'Mehmet',
  olusturmaTarihi: '2026-11-01T09:00:00',
  guncellemeTarihi: '2026-12-01T09:00:00',
  yayinTarihi: '2026-11-02T09:00:00',
  goruntulenme: 13,
  revizyonlar: [
    {
      id: 1,
      surumNo: 2,
      baslik: 'Iade Sureci',
      degisiklikNotu: 'Ornek eklendi',
      olusturanAd: 'Mehmet',
      olusturmaTarihi: '2026-12-01T09:00:00'
    }
  ]
}

const kur = async () => {
  const wrapper = mount(BilgiBankasi, {
    global: {
      plugins: [PrimeVue, i18n],
      stubs: { teleport: true }
    }
  })
  await flushPromises()
  return wrapper
}

describe('Bilgi Bankasi sayfasi', () => {
  beforeEach(() => {
    i18n.global.locale.value = 'tr'
    vi.clearAllMocks()
    api.bilgiAPI.makaleler.mockResolvedValue({ data: LISTE })
    api.bilgiAPI.makale.mockResolvedValue({ data: DETAY })
    api.bilgiAPI.makaleOlustur.mockResolvedValue({
      data: { ...DETAY, id: 21, baslik: 'Yeni Makale', durum: 'TASLAK', revizyonlar: [] }
    })
    api.bilgiAPI.makaleGuncelle.mockResolvedValue({
      data: { ...DETAY, baslik: 'Iade Sureci Guncel' }
    })
    api.bilgiAPI.makaleSil.mockResolvedValue({ status: 204, data: '' })
  })

  it('makale listesini ve kategorileri yukler', async () => {
    const w = await kur()
    expect(api.bilgiAPI.makaleler).toHaveBeenCalledWith(expect.objectContaining({ sayfa: 0, boyut: 20 }))
    expect(w.find('[data-test="bilgi-makale-11"]').text()).toContain('Iade Sureci')
    expect(w.find('[data-test="bilgi-kategori-Genel"]').exists()).toBe(true)
    expect(w.find('[data-test="bilgi-kategori-Satis"]').exists()).toBe(true)
    w.unmount()
  })

  it('makaleyi okur, guvenli markdown gosterir, revizyonlari listeler ve duzenleyip kaydeder', async () => {
    const w = await kur()
    await w.get('[data-test="bilgi-makale-11"]').trigger('click')
    await flushPromises()
    expect(api.bilgiAPI.makale).toHaveBeenCalledWith(11)
    expect(w.find('[data-test="bilgi-oku-baslik"]').text()).toBe('Iade Sureci')
    const icerik = w.find('[data-test="bilgi-icerik"]')
    expect(icerik.html()).toContain('<strong>Onemli</strong>')
    expect(icerik.html()).not.toContain('<script')
    expect(icerik.html()).toContain('&lt;script&gt;')
    expect(w.find('[data-test="bilgi-revizyonlar"]').text()).toContain('Ornek eklendi')

    await w.get('[data-test="bilgi-duzenle"]').trigger('click')
    await flushPromises()
    const baslik = w.get('[data-test="bilgi-form-baslik"]')
    expect(baslik.element.value).toBe('Iade Sureci')
    await baslik.setValue('Iade Sureci Guncel')
    await w.get('[data-test="bilgi-form-not"]').setValue('Baslik guncellendi')
    await w.get('[data-test="bilgi-form"]').trigger('submit')
    await flushPromises()

    expect(api.bilgiAPI.makaleGuncelle).toHaveBeenCalledWith(
      11,
      expect.objectContaining({
        baslik: 'Iade Sureci Guncel',
        degisiklikNotu: 'Baslik guncellendi',
        etiketler: ['iade', 'surec'],
        durum: 'YAYINDA',
        gorunurluk: 'SIRKET'
      })
    )
    expect(toast.basarili).toHaveBeenCalled()
    expect(w.find('[data-test="bilgi-oku-baslik"]').text()).toBe('Iade Sureci Guncel')
    w.unmount()
  })

  it('yeni makale olusturur ve onizleme gosterir', async () => {
    const w = await kur()
    await w.get('[data-test="bilgi-yeni"]').trigger('click')
    await flushPromises()
    await w.get('[data-test="bilgi-form"]').trigger('submit')
    await flushPromises()
    expect(api.bilgiAPI.makaleOlustur).not.toHaveBeenCalled()

    await w.get('[data-test="bilgi-form-baslik"]').setValue('Yeni Makale')
    await w.get('[data-test="bilgi-form-icerik"]').setValue('## Alt Baslik\n\n- madde')
    await w.get('[data-test="bilgi-sekme-onizleme"]').trigger('click')
    const onizleme = w.find('[data-test="bilgi-onizleme"]')
    expect(onizleme.exists()).toBe(true)
    expect(onizleme.html()).toContain('<h2>Alt Baslik</h2>')
    expect(onizleme.html()).toContain('<li>madde</li>')

    await w.get('[data-test="bilgi-form"]').trigger('submit')
    await flushPromises()
    expect(api.bilgiAPI.makaleOlustur).toHaveBeenCalledWith(
      expect.objectContaining({
        baslik: 'Yeni Makale',
        icerik: '## Alt Baslik\n\n- madde',
        durum: 'TASLAK',
        gorunurluk: 'SIRKET',
        etiketler: []
      })
    )
    expect(toast.basarili).toHaveBeenCalled()
    w.unmount()
  })

  it('makaleyi arsivler', async () => {
    const w = await kur()
    await w.get('[data-test="bilgi-makale-11"]').trigger('click')
    await flushPromises()
    await w.get('[data-test="bilgi-arsivle"]').trigger('click')
    await flushPromises()
    expect(api.bilgiAPI.makaleSil).toHaveBeenCalledWith(11)
    expect(toast.basarili).toHaveBeenCalled()
    expect(w.find('[data-test="bilgi-sec-bos"]').exists()).toBe(true)
    w.unmount()
  })
})
