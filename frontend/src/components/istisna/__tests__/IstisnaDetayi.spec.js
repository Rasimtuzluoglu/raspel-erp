import { describe, it, expect, vi, beforeEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import i18n from '../../../i18n.js'
import { stubs, authKur, kullanicilar, roller, ornekVaka } from './testYardimci.js'

const api = vi.hoisted(() => ({
  istisnaAPI: {
    detay: vi.fn(),
    kullanicilar: vi.fn(),
    roller: vi.fn(),
    ustlen: vi.fn(),
    ata: vi.fn(),
    durum: vi.fn(),
    yenidenAc: vi.fn(),
    sonTarih: vi.fn(),
    adimEkle: vi.fn(),
    adimGuncelle: vi.fn(),
    yorumEkle: vi.fn()
  }
}))

const toastMocks = vi.hoisted(() => ({
  basarili: vi.fn(),
  hata: vi.fn(),
  uyari: vi.fn(),
  bilgi: vi.fn()
}))

vi.mock('../../../api/index.js', () => api)
vi.mock('../../../composables/useToastBildirim.js', () => ({
  useToastBildirim: () => toastMocks
}))

import IstisnaDetayi from '../IstisnaDetayi.vue'

const kur = (yetki = { role: 'ADMIN' }, ek = {}) => {
  authKur(yetki)
  return mount(IstisnaDetayi, {
    props: { vakaId: 42 },
    global: { plugins: [i18n], stubs },
    ...ek
  })
}

describe('IstisnaDetayi', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    api.istisnaAPI.detay.mockResolvedValue({ data: ornekVaka() })
    api.istisnaAPI.kullanicilar.mockResolvedValue({ data: kullanicilar })
    api.istisnaAPI.roller.mockResolvedValue({ data: roller })
    api.istisnaAPI.ustlen.mockResolvedValue({ data: {} })
    api.istisnaAPI.ata.mockResolvedValue({ data: {} })
    api.istisnaAPI.durum.mockResolvedValue({ data: {} })
    api.istisnaAPI.yenidenAc.mockResolvedValue({ data: {} })
    api.istisnaAPI.sonTarih.mockResolvedValue({ data: {} })
    api.istisnaAPI.adimEkle.mockResolvedValue({ data: {} })
    api.istisnaAPI.adimGuncelle.mockResolvedValue({ data: {} })
    api.istisnaAPI.yorumEkle.mockResolvedValue({ data: {} })
  })

  it('vaka detayini, meta alanlarini, adimlari, kaniti ve zaman cizelgesini gosterir', async () => {
    const w = kur()
    await flushPromises()
    expect(api.istisnaAPI.detay).toHaveBeenCalledWith(42)
    expect(w.text()).toContain('IST-2026-0042')
    expect(w.text()).toContain('Negatif stok tespiti')
    expect(w.text()).toContain('Rol kuyruğu: FINANS')
    expect(w.text()).toContain('3 tekrar')
    expect(w.find('[data-test="istisna-detay-durum"]').text()).toBe('Açık')
    expect(w.find('[data-test="istisna-kaynak-duzeldi"]').exists()).toBe(false)
    expect(w.findAll('[data-test^="istisna-adim-1"]').length).toBeGreaterThan(0)
    expect(w.text()).toContain('Gerekli düzeltmeyi yap ve doğrula')
    expect(w.text()).toContain('Zorunlu')
    expect(w.text()).toContain('Opsiyonel')
    expect(w.find('[data-test="istisna-kanit"] pre').text()).toContain('"esik": 0')
    const gecmis = w.findAll('[data-test="istisna-gecmis"] .ist-zaman-oge')
    expect(gecmis).toHaveLength(2)
    expect(gecmis[0].text()).toContain('DURUM_DEGISTI')
    expect(gecmis[1].text()).toContain('OLUSTURULDU')
    expect(gecmis[0].find('details').exists()).toBe(true)
    expect(w.find('[data-test="istisna-ilgili-kayit"]').exists()).toBe(true)
    expect(w.text()).toContain('corr-42')
  })

  it('kaynakDuzeldi true ise uyari chip gosterir', async () => {
    api.istisnaAPI.detay.mockResolvedValue({ data: ornekVaka({ kaynakDuzeldi: true }) })
    const w = kur()
    await flushPromises()
    expect(w.find('[data-test="istisna-kaynak-duzeldi"]').exists()).toBe(true)
  })

  it('ADMIN tum aktif aksiyonlari gorur; kapat/yeniden ac gizli', async () => {
    const w = kur()
    await flushPromises()
    for (const ad of ['ustlen', 'ata', 'incele', 'beklet', 'cozum', 'yoksay', 'iptal', 'sla-uzat']) {
      expect(w.find(`[data-test="istisna-aksiyon-${ad}"]`).exists(), ad).toBe(true)
    }
    expect(w.find('[data-test="istisna-aksiyon-kapat"]').exists()).toBe(false)
    expect(w.find('[data-test="istisna-aksiyon-yeniden-ac"]').exists()).toBe(false)
  })

  it('salt okunur kullanici aksiyonlari, adim ekleme ve yorum yazmayi gormez', async () => {
    const w = kur({ role: 'USER', yetkiler: ['ISTISNA_READ'] })
    await flushPromises()
    expect(w.find('[data-test="istisna-aksiyon-ustlen"]').exists()).toBe(false)
    expect(w.find('[data-test="istisna-adim-ekle"]').exists()).toBe(false)
    expect(w.find('[data-test="istisna-yorum-ekle"]').exists()).toBe(false)
    expect(w.find('[data-test="istisna-adim-onay-101"]').attributes('disabled')).toBeDefined()
  })

  it('ISTISNA_WRITE varken admin aksiyonlari (SLA) gizli kalir', async () => {
    const w = kur({ role: 'USER', yetkiler: ['ISTISNA_READ', 'ISTISNA_WRITE'] })
    await flushPromises()
    expect(w.find('[data-test="istisna-aksiyon-ata"]').exists()).toBe(true)
    expect(w.find('[data-test="istisna-aksiyon-sla-uzat"]').exists()).toBe(false)
  })

  it('ustlen ve incelemeye al aksiyonlari API cagirir ve detayi yeniler', async () => {
    const w = kur()
    await flushPromises()
    await w.find('[data-test="istisna-aksiyon-ustlen"]').trigger('click')
    await flushPromises()
    expect(api.istisnaAPI.ustlen).toHaveBeenCalledWith(42)
    expect(api.istisnaAPI.detay).toHaveBeenCalledTimes(2)
    expect(toastMocks.basarili).toHaveBeenCalledWith('Vaka üstlenildi.')

    api.istisnaAPI.detay.mockClear()
    await w.find('[data-test="istisna-aksiyon-incele"]').trigger('click')
    await flushPromises()
    expect(api.istisnaAPI.durum).toHaveBeenCalledWith(42, { durum: 'INCELENIYOR' })
    expect(api.istisnaAPI.detay).toHaveBeenCalledTimes(1)
  })

  it('ata dialogu kullaniciya ve role gore dogru govdeyi gonderir', async () => {
    const w = kur()
    await flushPromises()
    await w.find('[data-test="istisna-aksiyon-ata"]').trigger('click')
    await w.find('#istisna-ata-kullanici').setValue('5')
    await w.find('[data-test="istisna-ata-kaydet"]').trigger('click')
    await flushPromises()
    expect(api.istisnaAPI.ata).toHaveBeenLastCalledWith(42, { sorumluKullaniciId: 5 })

    await w.find('[data-test="istisna-aksiyon-ata"]').trigger('click')
    await w.find('[data-test="istisna-ata-mod-rol"]').trigger('click')
    await w.find('#istisna-ata-rol').setValue('FINANS')
    await w.find('[data-test="istisna-ata-kaydet"]').trigger('click')
    await flushPromises()
    expect(api.istisnaAPI.ata).toHaveBeenLastCalledWith(42, {
      sorumluKullaniciId: null,
      sorumluRol: 'FINANS'
    })
  })

  it('ata dialogu hedef secilmeden validasyon uyarisi verir', async () => {
    const w = kur()
    await flushPromises()
    await w.find('[data-test="istisna-aksiyon-ata"]').trigger('click')
    await w.find('[data-test="istisna-ata-kaydet"]').trigger('click')
    expect(toastMocks.uyari).toHaveBeenCalledWith('Kullanıcı seçin.')
    expect(api.istisnaAPI.ata).not.toHaveBeenCalled()
  })

  it('beklemeye al gerekce zorunludur, doluysa durum gonderir', async () => {
    const w = kur()
    await flushPromises()
    await w.find('[data-test="istisna-aksiyon-beklet"]').trigger('click')
    await w.find('[data-test="istisna-beklet-kaydet"]').trigger('click')
    expect(toastMocks.uyari).toHaveBeenCalledWith('Bekleme nedeni zorunludur.')
    expect(api.istisnaAPI.durum).not.toHaveBeenCalled()
    await w.find('#istisna-bekleme-nedeni').setValue('Tedarikci yaniti')
    await w.find('[data-test="istisna-beklet-kaydet"]').trigger('click')
    await flushPromises()
    expect(api.istisnaAPI.durum).toHaveBeenCalledWith(42, {
      durum: 'BEKLEMEDE',
      beklemeNedeni: 'Tedarikci yaniti'
    })
  })

  it('cozuldu dialogu zorunlu adim uyarisini gosterir ve cozum aciklamasini gonderir', async () => {
    const w = kur()
    await flushPromises()
    await w.find('[data-test="istisna-aksiyon-cozum"]').trigger('click')
    expect(w.find('.dialog-stub').text()).toContain('Zorunlu çözüm adımları tamamlanmadan')
    await w.find('[data-test="istisna-cozum-kaydet"]').trigger('click')
    expect(toastMocks.uyari).toHaveBeenCalledWith('Çözüm açıklaması zorunludur.')
    await w.find('#istisna-cozum-aciklamasi').setValue('Stok duzeltildi')
    await w.find('[data-test="istisna-cozum-kaydet"]').trigger('click')
    await flushPromises()
    expect(api.istisnaAPI.durum).toHaveBeenCalledWith(42, {
      durum: 'COZULDU',
      cozumAciklamasi: 'Stok duzeltildi'
    })
  })

  it('cozum backend hatasinda mesaji toast ile gosterir', async () => {
    api.istisnaAPI.durum.mockRejectedValueOnce({ response: { data: { message: 'Zorunlu adim tamamlanmadi' } } })
    const w = kur()
    await flushPromises()
    await w.find('[data-test="istisna-aksiyon-cozum"]').trigger('click')
    await w.find('#istisna-cozum-aciklamasi').setValue('Denedim')
    await w.find('[data-test="istisna-cozum-kaydet"]').trigger('click')
    await flushPromises()
    expect(toastMocks.hata).toHaveBeenCalledWith('Zorunlu adim tamamlanmadi')
  })

  it('COZULDU durumunda kapat aksiyonu gorunur ve kapatma govdesi gonderilir', async () => {
    api.istisnaAPI.detay.mockResolvedValue({ data: ornekVaka({ durum: 'COZULDU' }) })
    const w = kur()
    await flushPromises()
    expect(w.find('[data-test="istisna-aksiyon-kapat"]').exists()).toBe(true)
    expect(w.find('[data-test="istisna-aksiyon-cozum"]').exists()).toBe(false)
    await w.find('[data-test="istisna-aksiyon-kapat"]').trigger('click')
    await w.find('[data-test="istisna-kapat-kaydet"]').trigger('click')
    await flushPromises()
    expect(api.istisnaAPI.durum).toHaveBeenCalledWith(42, { durum: 'KAPATILDI' })
  })

  it('yok say / iptal gerekce ister ve secilen durumu gonderir', async () => {
    const w = kur()
    await flushPromises()
    await w.find('[data-test="istisna-aksiyon-iptal"]').trigger('click')
    expect(w.find('.dialog-stub').text()).toContain('Vakayı İptal Et')
    await w.find('[data-test="istisna-red-kaydet"]').trigger('click')
    expect(toastMocks.uyari).toHaveBeenCalledWith('Gerekçe zorunludur.')
    await w.find('#istisna-red-gerekce').setValue('Mukerrer kayit')
    await w.find('[data-test="istisna-red-kaydet"]').trigger('click')
    await flushPromises()
    expect(api.istisnaAPI.durum).toHaveBeenCalledWith(42, {
      durum: 'IPTAL',
      gerekce: 'Mukerrer kayit'
    })
  })

  it('kapali vakada yeniden ac aksiyonu gorunur ve calisir', async () => {
    api.istisnaAPI.detay.mockResolvedValue({ data: ornekVaka({ durum: 'KAPATILDI' }) })
    const w = kur()
    await flushPromises()
    expect(w.find('[data-test="istisna-aksiyon-yeniden-ac"]').exists()).toBe(true)
    expect(w.find('[data-test="istisna-aksiyon-sla-uzat"]').exists()).toBe(false)
    expect(w.find('[data-test="istisna-adim-ekle"]').exists()).toBe(false)
    await w.find('[data-test="istisna-aksiyon-yeniden-ac"]').trigger('click')
    await w.find('#istisna-yeniden-gerekce').setValue('Yeni bulgu')
    await w.find('[data-test="istisna-yeniden-kaydet"]').trigger('click')
    await flushPromises()
    expect(api.istisnaAPI.yenidenAc).toHaveBeenCalledWith(42, { gerekce: 'Yeni bulgu' })
  })

  it('SLA uzat ek dakika ve tarih modlarini gonderir', async () => {
    const w = kur()
    await flushPromises()
    await w.find('[data-test="istisna-aksiyon-sla-uzat"]').trigger('click')
    await w.find('#istisna-sla-dakika').setValue('90')
    await w.find('#istisna-sla-gerekce').setValue('Ek sure')
    await w.find('[data-test="istisna-sla-kaydet"]').trigger('click')
    await flushPromises()
    expect(api.istisnaAPI.sonTarih).toHaveBeenCalledWith(42, { ekDakika: 90, gerekce: 'Ek sure' })

    await w.find('[data-test="istisna-aksiyon-sla-uzat"]').trigger('click')
    await w.find('[data-test="istisna-sla-mod-tarih"]').trigger('click')
    await w.find('#istisna-sla-tarih').setValue('2026-12-30')
    await w.find('#istisna-sla-gerekce').setValue('Tarih uzatma')
    await w.find('[data-test="istisna-sla-kaydet"]').trigger('click')
    await flushPromises()
    expect(api.istisnaAPI.sonTarih).toHaveBeenLastCalledWith(42, {
      sonTarih: '2026-12-30',
      gerekce: 'Tarih uzatma'
    })
  })

  it('adim tamamlama, not kaydetme ve adim ekleme API cagirir', async () => {
    const w = kur()
    await flushPromises()
    await w.find('[data-test="istisna-adim-onay-101"]').setValue(true)
    await flushPromises()
    expect(api.istisnaAPI.adimGuncelle).toHaveBeenCalledWith(42, 101, { tamamlandi: true })

    const notAlani = w.find('[data-test="istisna-adim-101"] input.input-stub')
    await notAlani.setValue('Duzeltme notu')
    await w.find('[data-test="istisna-adim-101"] .btn-stub').trigger('click')
    await flushPromises()
    expect(api.istisnaAPI.adimGuncelle).toHaveBeenLastCalledWith(42, 101, { not: 'Duzeltme notu' })

    await w.find('[data-test="istisna-adim-ekle"]').trigger('click')
    await w.find('[data-test="istisna-adim-kaydet"]').trigger('click')
    expect(toastMocks.uyari).toHaveBeenCalledWith('Adım başlığı zorunludur.')
    await w.find('#istisna-adim-baslik').setValue('Yeni adim')
    await w.find('[data-test="istisna-adim-kaydet"]').trigger('click')
    await flushPromises()
    expect(api.istisnaAPI.adimEkle).toHaveBeenCalledWith(42, {
      baslik: 'Yeni adim',
      aciklama: undefined,
      zorunlu: false
    })
  })

  it('yorum ekler, bos yorumu engeller', async () => {
    const w = kur()
    await flushPromises()
    await w.find('[data-test="istisna-yorum-ekle"]').trigger('click')
    expect(toastMocks.uyari).toHaveBeenCalledWith('Yorum metni gerekli.')
    await w.find('#istisna-yorum').setValue('Inceleme notu')
    await w.find('[data-test="istisna-yorum-ekle"]').trigger('click')
    await flushPromises()
    expect(api.istisnaAPI.yorumEkle).toHaveBeenCalledWith(42, { not: 'Inceleme notu' })
    expect(toastMocks.basarili).toHaveBeenCalledWith('Yorum eklendi.')
  })

  it('korelasyon id kopyalanir', async () => {
    const w = kur()
    await flushPromises()
    await w.find('[data-test="istisna-korelasyon-kopyala"]').trigger('click')
    await flushPromises()
    expect(navigator.clipboard.writeText).toHaveBeenCalledWith('corr-42')
    expect(toastMocks.basarili).toHaveBeenCalledWith('Korelasyon kimliği kopyalandı.')
  })

  it('yukleme iskeleti, hata durumu ve tekrar deneme', async () => {
    let coz
    api.istisnaAPI.detay.mockReturnValue(new Promise((r) => { coz = r }))
    const w = kur()
    await w.vm.$nextTick()
    expect(w.find('[data-test="istisna-detay-yukleniyor"]').exists()).toBe(true)
    coz({ data: ornekVaka() })
    await flushPromises()
    expect(w.find('[data-test="istisna-detay-yukleniyor"]').exists()).toBe(false)
  })

  it('detay yuklenemezse hata kutusu ve yenile butonu gosterir', async () => {
    api.istisnaAPI.detay.mockRejectedValueOnce({ response: { data: { message: 'Vaka bulunamadi' } } })
    const w = kur()
    await flushPromises()
    const kutu = w.find('[data-test="istisna-detay-hata"]')
    expect(kutu.exists()).toBe(true)
    expect(kutu.attributes('role')).toBe('alert')
    expect(kutu.text()).toContain('Vaka bulunamadi')
    await kutu.find('button').trigger('click')
    await flushPromises()
    expect(api.istisnaAPI.detay).toHaveBeenCalledTimes(2)
  })
})
