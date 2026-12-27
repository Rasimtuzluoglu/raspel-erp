import { describe, it, expect, vi, beforeEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import i18n from '../../i18n.js'
import KokpitDovizKurlari from '../dashboard/kokpit/KokpitDovizKurlari.vue'
import { useDovizStore } from '../../stores/dovizStore.js'

const toast = vi.hoisted(() => ({
  basarili: vi.fn(),
  hata: vi.fn(),
  uyari: vi.fn(),
  bilgi: vi.fn()
}))

vi.mock('../../api/index.js', () => ({
  dovizAPI: {
    getKurlar: vi.fn().mockResolvedValue({ data: [] }),
    guncelle: vi.fn().mockResolvedValue({ data: [] })
  }
}))

vi.mock('../../composables/useToastBildirim.js', () => ({
  useToastBildirim: () => toast
}))

const t = (anahtar) => i18n.global.t(anahtar)

const kurVerisi = () => [
  { dovizKodu: 'USD', dovizAdi: 'ABD Doları', alisKuru: 47.35, satisKuru: 47.43, tarih: '2026-12-22' },
  { kod: 'EUR', ad: 'Euro', alisFiyati: 51.2, satisFiyati: 51.3 },
  { kod: 'GBP', ad: 'İngiliz Sterlini', alisFiyati: 60.4, satisFiyati: 60.55 },
  { kod: 'GAU', ad: 'Gram Altın', alisKuru: 4200, satisKuru: 4230 },
  { kod: 'BTC', ad: 'Bitcoin', alisFiyati: 0, satisFiyati: 0 }
]

const mountKart = (props = {}) =>
  mount(KokpitDovizKurlari, {
    global: { plugins: [i18n] },
    props: { ...props }
  })

describe('KokpitDovizKurlari', () => {
  let store

  beforeEach(() => {
    setActivePinia(createPinia())
    store = useDovizStore()
    // Kart testleri API'den basariyla yuklenmis store durumunu varsayar; bayat senaryolari acikca kurulur.
    store.bayat = false
    vi.clearAllMocks()
  })

  it('one cikan dort kuru iki veri bicimini de destekleyerek bicimler', () => {
    store.kurlar = kurVerisi()
    const w = mountKart()

    expect(w.find('[data-test="kokpit-doviz-kurlari"]').exists()).toBe(true)
    expect(w.text()).toContain(t('dashboard.kokpitDovizKurlari'))
    expect(w.findAll('.doviz-satir')).toHaveLength(4)

    const usd = w.find('[data-test="kokpit-doviz-USD"]')
    expect(usd.text()).toContain('ABD Doları')
    expect(usd.text()).toContain('47,35')
    expect(usd.text()).toContain('47,43')
    expect(usd.text()).toContain(t('dashboard.kokpitDovizAlis'))
    expect(usd.text()).toContain(t('dashboard.kokpitDovizSatis'))
    // Kaynak (TCMB) her kur kutusunda degil, kart altinda tek kez gosterilir.
    expect(usd.text()).not.toContain('TCMB')
    expect(w.findAll('[data-test="kokpit-doviz-kaynak"]')).toHaveLength(1)
    expect(w.find('[data-test="kokpit-doviz-kaynak"]').text()).toBe('TCMB')

    // Alis/satis fiyati bicimi (eski/onbellek kaydi) de okunur.
    const eur = w.find('[data-test="kokpit-doviz-EUR"]')
    expect(eur.text()).toContain('51,2')
    expect(eur.text()).toContain('51,3')

    // Gram altin (GAU) sifir olmadigi icin gosterilir.
    const gau = w.find('[data-test="kokpit-doviz-GAU"]')
    expect(gau.exists()).toBe(true)
    expect(gau.text()).toContain('Gram Altın')
    expect(gau.text()).toContain('4.200,00')
    expect(gau.text()).toContain('4.230,00')

    // Tarih alani varsa son guncelleme satirinda gosterilir.
    expect(w.find('[data-test="kokpit-doviz-guncelleme"]').text()).toContain('22.12.2026')
  })

  it('sifir veya gecersiz kurlari gostermez', () => {
    store.kurlar = [
      { kod: 'USD', ad: 'ABD Doları', alisFiyati: 47.35, satisFiyati: 47.43 },
      { kod: 'EUR', ad: 'Euro', alisFiyati: 0, satisFiyati: 0 },
      { kod: 'GBP', ad: 'İngiliz Sterlini', alisKuru: 'abc', satisKuru: null },
      { kod: 'GAU', ad: 'Gram Altın', alisKuru: 0, satisKuru: 0 }
    ]
    const w = mountKart()

    expect(w.findAll('.doviz-satir')).toHaveLength(1)
    expect(w.find('[data-test="kokpit-doviz-USD"]').exists()).toBe(true)
    expect(w.find('[data-test="kokpit-doviz-EUR"]').exists()).toBe(false)
    expect(w.find('[data-test="kokpit-doviz-GBP"]').exists()).toBe(false)
    expect(w.find('[data-test="kokpit-doviz-GAU"]').exists()).toBe(false)
  })

  it('yuklenirken iskelet gosterir', () => {
    store.kurlar = []
    store.loading = true
    const w = mountKart()

    const kart = w.find('[data-test="kokpit-doviz-kurlari"]')
    expect(kart.attributes('aria-busy')).toBe('true')
    expect(w.find('[data-test="kokpit-doviz-iskelet"]').exists()).toBe(true)
    expect(w.findAll('.doviz-iskelet')).toHaveLength(4)
    expect(w.find('[data-test="kokpit-doviz-bos"]').exists()).toBe(false)
  })

  it('bos veride bos durum mesaji gosterir', () => {
    store.kurlar = []
    const w = mountKart()

    const bos = w.find('[data-test="kokpit-doviz-bos"]')
    expect(bos.exists()).toBe(true)
    expect(bos.text()).toContain(t('dashboard.kokpitDovizBos'))
  })

  it('bayat kurlarda uyari gosterir; veri yoksa hata mesaji kullanir', () => {
    store.kurlar = kurVerisi()
    store.bayat = true
    const w = mountKart()
    const uyari = w.find('[data-test="kokpit-doviz-bayat"]')
    expect(uyari.exists()).toBe(true)
    expect(uyari.text()).toContain(t('cmp.dovizBayat'))
    expect(uyari.attributes('role')).toBe('status')

    store.kurlar = []
    const w2 = mountKart()
    expect(w2.find('[data-test="kokpit-doviz-bos"]').text()).toContain(t('dashboard.kokpitDovizHata'))
  })

  it('yenile butonu yalniz yetkili rolde gorunur ve kurlariGuncelle cagirir', async () => {
    store.kurlar = kurVerisi()
    const yetkisiz = mountKart({ yenileyebilir: false })
    expect(yetkisiz.find('[data-test="kokpit-doviz-yenile"]').exists()).toBe(false)
    expect(yetkisiz.find('[data-test="kokpit-doviz-cevirici"]').exists()).toBe(true)

    const w = mountKart({ yenileyebilir: true })
    const yenile = w.find('[data-test="kokpit-doviz-yenile"]')
    expect(yenile.exists()).toBe(true)

    const guncelle = vi.spyOn(store, 'kurlariGuncelle').mockResolvedValue()
    await yenile.trigger('click')
    await flushPromises()
    expect(guncelle).toHaveBeenCalledTimes(1)
    expect(toast.basarili).toHaveBeenCalledWith(t('dashboard.kokpitDovizGuncellendi'))

    guncelle.mockRejectedValueOnce(new Error('ag yok'))
    await yenile.trigger('click')
    await flushPromises()
    expect(toast.hata).toHaveBeenCalledWith(t('dashboard.kokpitDovizGuncellenemedi'))
  })

  it('yenileme bayat kalirsa hata toast i gosterir', async () => {
    store.kurlar = kurVerisi()
    const w = mountKart({ yenileyebilir: true })
    const guncelle = vi.spyOn(store, 'kurlariGuncelle').mockImplementation(async () => {
      store.bayat = true
    })
    await w.find('[data-test="kokpit-doviz-yenile"]').trigger('click')
    await flushPromises()
    expect(guncelle).toHaveBeenCalledTimes(1)
    expect(toast.hata).toHaveBeenCalledWith(t('dashboard.kokpitDovizGuncellenemedi'))
  })

  it('cevirici butonu cevirici olayini yayar', async () => {
    store.kurlar = kurVerisi()
    const w = mountKart()
    await w.find('[data-test="kokpit-doviz-cevirici"]').trigger('click')
    expect(w.emitted('cevirici')).toHaveLength(1)
  })
})
