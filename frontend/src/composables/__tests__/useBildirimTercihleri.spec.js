import { describe, it, expect, vi, beforeEach } from 'vitest'
import {
  BILDIRIM_TIPLERI,
  useBildirimTercihleri,
  bildirimTercihleriniSifirla
} from '../useBildirimTercihleri.js'

const { getMock, updateMock } = vi.hoisted(() => ({
  getMock: vi.fn(),
  updateMock: vi.fn()
}))

vi.mock('../../api/index.js', () => ({
  kullaniciAPI: {
    bildirimTercihleriGetir: getMock,
    bildirimTercihleriGuncelle: updateMock
  }
}))

describe('useBildirimTercihleri — tek kaynak', () => {
  beforeEach(() => {
    getMock.mockReset()
    updateMock.mockReset()
    localStorage.clear()
    bildirimTercihleriniSifirla()
  })

  it('10 tercih tipi ve AJANDA dahil tek listeyi sunar', () => {
    expect(BILDIRIM_TIPLERI).toHaveLength(10)
    expect(BILDIRIM_TIPLERI.map((tip) => tip.tur)).toContain('AJANDA')
    expect(BILDIRIM_TIPLERI.map((tip) => tip.tur)).toContain('TAKSILAT')
    const { tipler } = useBildirimTercihleri()
    expect(tipler.value).toHaveLength(10)
    expect(tipler.value.every((tip) => tip.secili)).toBe(true)
    expect(tipler.value[0].label).toBeTruthy()
  })

  it('sunucudan yüklenen seçimleri uygular, dirty durumunu sıfırlar ve ikinci çağrıda tekrar istek atmaz', async () => {
    getMock.mockResolvedValue({ data: ['STOK', 'AJANDA'] })
    const { yukle, tipler, dirty, pasif, yuklendi } = useBildirimTercihleri()

    await yukle()
    expect(getMock).toHaveBeenCalledTimes(1)
    expect(yuklendi.value).toBe(true)
    expect(tipler.value.find((t) => t.tur === 'STOK').secili).toBe(true)
    expect(tipler.value.find((t) => t.tur === 'FATURA').secili).toBe(false)
    expect(dirty.value).toBe(false)
    expect(pasif.value).toBe(true)
    expect(JSON.parse(localStorage.getItem('raspel_bildirim_tercihleri')).STOK).toBe(true)

    await yukle()
    expect(getMock).toHaveBeenCalledTimes(1)
    await yukle({ zorla: true })
    expect(getMock).toHaveBeenCalledTimes(2)
  })

  it('boş sunucu listesini tümü açık kabul eder; hata durumunu ve tekrar denemeyi yönetir', async () => {
    getMock.mockResolvedValue({ data: [] })
    const { yukle, tipler } = useBildirimTercihleri()
    await yukle()
    expect(tipler.value.every((tip) => tip.secili)).toBe(true)

    bildirimTercihleriniSifirla()
    getMock.mockReset()
    getMock.mockRejectedValueOnce(new Error('ağ hatası')).mockResolvedValueOnce({ data: ['STOK'] })
    const { yukle: yukle2, hata, yuklendi, tipler: tipler2 } = useBildirimTercihleri()
    expect(await yukle2()).toBe(false)
    expect(hata.value).toBeTruthy()
    expect(yuklendi.value).toBe(false)
    expect(await yukle2()).toBe(true)
    expect(hata.value).toBe('')
    expect(yuklendi.value).toBe(true)
    expect(tipler2.value.find((t) => t.tur === 'FATURA').secili).toBe(false)
  })

  it('kaydedilmemiş değişiklik varken zorla tazeleme yerel seçimi ezmez', async () => {
    getMock.mockResolvedValue({ data: ['STOK'] })
    const { yukle, tercihAyarla, tipler, dirty } = useBildirimTercihleri()
    await yukle()
    tercihAyarla('FATURA', true)
    expect(dirty.value).toBe(true)
    await yukle({ zorla: true })
    expect(getMock).toHaveBeenCalledTimes(1)
    expect(tipler.value.find((t) => t.tur === 'FATURA').secili).toBe(true)
    expect(dirty.value).toBe(true)
  })

  it('tercihAyarla dirty yapar; kaydet seçili listeyi gönderir ve dirty durumunu temizler', async () => {
    getMock.mockResolvedValue({ data: [] })
    updateMock.mockResolvedValue({ data: {} })
    const { yukle, tercihAyarla, kaydet, dirty, pasif, kaydediliyor } = useBildirimTercihleri()
    await yukle()

    tercihAyarla('STOK', false)
    expect(dirty.value).toBe(true)
    expect(pasif.value).toBe(false)
    expect(await kaydet()).toBe(true)
    expect(updateMock).toHaveBeenCalledTimes(1)
    const gonderilen = updateMock.mock.calls[0][0]
    expect(gonderilen).not.toContain('STOK')
    expect(gonderilen).toContain('AJANDA')
    expect(dirty.value).toBe(false)
    expect(kaydediliyor.value).toBe(false)
  })

  it('kaydetme hatasında dirty durumu korunur ve hata mesajı döner', async () => {
    getMock.mockResolvedValue({ data: [] })
    updateMock.mockRejectedValueOnce(new Error('kayıt hatası'))
    const { yukle, tercihAyarla, kaydet, dirty, kayitHata } = useBildirimTercihleri()
    await yukle()
    tercihAyarla('STOK', false)
    expect(await kaydet()).toBe(false)
    expect(dirty.value).toBe(true)
    expect(kayitHata.value).toBeTruthy()
  })

  it('otomatikKaydet iyimser günceller; hata olursa geri alır (zil hızlı erişim)', async () => {
    getMock.mockResolvedValue({ data: [] })
    updateMock.mockResolvedValueOnce({ data: {} })
    const { yukle, tipler, otomatikKaydet, dirty } = useBildirimTercihleri()
    await yukle()

    await otomatikKaydet('STOK', false)
    expect(updateMock).toHaveBeenCalledTimes(1)
    expect(tipler.value.find((t) => t.tur === 'STOK').secili).toBe(false)
    // Otomatik kayıt sunucuyla eşitlendiği için Ayarlar'da dirty olmaz.
    expect(dirty.value).toBe(false)

    updateMock.mockRejectedValueOnce(new Error('hata'))
    await otomatikKaydet('STOK', true)
    expect(tipler.value.find((t) => t.tur === 'STOK').secili).toBe(false)
  })

  it('iki tüketici aynı paylaşılan durumu görür', async () => {
    getMock.mockResolvedValue({ data: [] })
    const a = useBildirimTercihleri()
    const b = useBildirimTercihleri()
    await a.yukle()
    a.tercihAyarla('FATURA', false)
    expect(b.tipler.value.find((t) => t.tur === 'FATURA').secili).toBe(false)
    expect(b.dirty.value).toBe(true)
  })
})
