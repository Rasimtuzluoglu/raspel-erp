import { vi, describe, it, expect, beforeEach } from 'vitest'

vi.mock('../client.js', () => ({
  apiClient: {
    get: vi.fn(() => Promise.resolve({ data: {} })),
    post: vi.fn(() => Promise.resolve({ data: {} })),
    put: vi.fn(() => Promise.resolve({ data: {} })),
    delete: vi.fn(() => Promise.resolve({ data: {} }))
  }
}))

import { apiClient } from '../client.js'
import { calismaAPI } from '../modules/calisma.js'

describe('calismaAPI', () => {
  beforeEach(() => {
    vi.clearAllMocks()
  })

  it('ben, kullanicilar ve departman uclarini cagirir', () => {
    calismaAPI.ben()
    expect(apiClient.get).toHaveBeenCalledWith('/calisma/ben')

    calismaAPI.kullanicilar()
    expect(apiClient.get).toHaveBeenCalledWith('/calisma/kullanicilar')

    calismaAPI.departmanlar()
    expect(apiClient.get).toHaveBeenCalledWith('/calisma/departmanlar')

    const dep = { ad: 'Satis', kod: 'SATIS', aciklama: '', renk: '#0f766e', aktif: true, yoneticiKullaniciId: 1 }
    calismaAPI.departmanOlustur(dep)
    expect(apiClient.post).toHaveBeenCalledWith('/calisma/departmanlar', dep)

    calismaAPI.departmanGuncelle(3, dep)
    expect(apiClient.put).toHaveBeenCalledWith('/calisma/departmanlar/3', dep)

    calismaAPI.departmanSil(3)
    expect(apiClient.delete).toHaveBeenCalledWith('/calisma/departmanlar/3')
  })

  it('gorev listeleme, detay, olusturma, toplu olusturma, guncelleme ve silme uclarini cagirir', () => {
    calismaAPI.gorevler({ durum: 'ACIK', benim: true })
    expect(apiClient.get).toHaveBeenCalledWith('/calisma/gorevler', {
      params: { durum: 'ACIK', benim: true }
    })
    calismaAPI.gorevler()
    expect(apiClient.get).toHaveBeenLastCalledWith('/calisma/gorevler', { params: {} })

    calismaAPI.gorev(12)
    expect(apiClient.get).toHaveBeenCalledWith('/calisma/gorevler/12')

    const govde = { baslik: 'Gorev', sorumluKullaniciId: 1, oncelik: 'ORTA' }
    calismaAPI.gorevOlustur(govde)
    expect(apiClient.post).toHaveBeenCalledWith('/calisma/gorevler', govde)

    const toplu = { ...govde, altGorevler: [{ baslik: 'Siparis 1' }] }
    calismaAPI.topluGorevOlustur(toplu)
    expect(apiClient.post).toHaveBeenCalledWith('/calisma/gorevler/toplu', toplu)

    calismaAPI.gorevGuncelle(12, { baslik: 'Yeni' })
    expect(apiClient.put).toHaveBeenCalledWith('/calisma/gorevler/12', { baslik: 'Yeni' })

    calismaAPI.gorevSil(12)
    expect(apiClient.delete).toHaveBeenCalledWith('/calisma/gorevler/12')
  })

  it('durum, onay, atama ve alt gorev uclarini cagirir', () => {
    calismaAPI.durumDegistir(5, 'DEVAM_EDIYOR')
    expect(apiClient.put).toHaveBeenCalledWith('/calisma/gorevler/5/durum', { durum: 'DEVAM_EDIYOR' })

    calismaAPI.onayaGonder(5)
    expect(apiClient.post).toHaveBeenCalledWith('/calisma/gorevler/5/onaya-gonder')

    calismaAPI.onayla(5, 'Uygun')
    expect(apiClient.post).toHaveBeenCalledWith('/calisma/gorevler/5/onayla', { gerekce: 'Uygun' })

    calismaAPI.reddet(5, 'Eksik')
    expect(apiClient.post).toHaveBeenCalledWith('/calisma/gorevler/5/reddet', { gerekce: 'Eksik' })

    calismaAPI.yenidenAc(5, 'Tekrar bak')
    expect(apiClient.post).toHaveBeenCalledWith('/calisma/gorevler/5/yeniden-ac', {
      gerekce: 'Tekrar bak'
    })

    const atama = { sorumluKullaniciId: 2, atananKullaniciIdleri: [3, 4] }
    calismaAPI.atamaGuncelle(5, atama)
    expect(apiClient.put).toHaveBeenCalledWith('/calisma/gorevler/5/atama', atama)

    calismaAPI.altGorevOlustur(5, { baslik: 'Alt gorev' })
    expect(apiClient.post).toHaveBeenCalledWith('/calisma/gorevler/5/alt-gorevler', {
      baslik: 'Alt gorev'
    })

    calismaAPI.onaylar()
    expect(apiClient.get).toHaveBeenCalledWith('/calisma/onaylar')
  })

  it('kontrol maddeleri, bagimlilik, yorum, ek ve gecmis uclarini cagirir', () => {
    calismaAPI.kontrolMaddeleri(5)
    expect(apiClient.get).toHaveBeenCalledWith('/calisma/gorevler/5/kontrol-maddeleri')

    calismaAPI.kontrolMaddesiEkle(5, { baslik: 'Madde', sira: 1 })
    expect(apiClient.post).toHaveBeenCalledWith('/calisma/gorevler/5/kontrol-maddeleri', {
      baslik: 'Madde',
      sira: 1
    })

    calismaAPI.kontrolMaddesiGuncelle(5, 9, { tamamlandi: true, baslik: 'Madde' })
    expect(apiClient.put).toHaveBeenCalledWith('/calisma/gorevler/5/kontrol-maddeleri/9', {
      tamamlandi: true,
      baslik: 'Madde'
    })

    calismaAPI.kontrolMaddesiSil(5, 9)
    expect(apiClient.delete).toHaveBeenCalledWith('/calisma/gorevler/5/kontrol-maddeleri/9')

    calismaAPI.bagimlilikEkle(5, 3)
    expect(apiClient.post).toHaveBeenCalledWith('/calisma/gorevler/5/bagimliliklar', {
      oncesiGorevId: 3
    })
    calismaAPI.bagimlilikSil(5, 7)
    expect(apiClient.delete).toHaveBeenCalledWith('/calisma/gorevler/5/bagimliliklar/7')

    calismaAPI.yorumlar(5)
    expect(apiClient.get).toHaveBeenCalledWith('/calisma/gorevler/5/yorumlar')
    calismaAPI.yorumEkle(5, 'Merhaba')
    expect(apiClient.post).toHaveBeenCalledWith('/calisma/gorevler/5/yorumlar', {
      icerik: 'Merhaba'
    })
    calismaAPI.yorumGuncelle(5, 8, 'Guncel')
    expect(apiClient.put).toHaveBeenCalledWith('/calisma/gorevler/5/yorumlar/8', {
      icerik: 'Guncel'
    })
    calismaAPI.yorumSil(5, 8)
    expect(apiClient.delete).toHaveBeenCalledWith('/calisma/gorevler/5/yorumlar/8')

    calismaAPI.ekler(5)
    expect(apiClient.get).toHaveBeenCalledWith('/calisma/gorevler/5/ekler')

    const dosya = new Blob(['icerik'])
    calismaAPI.ekYukle(5, dosya)
    expect(apiClient.post).toHaveBeenCalledWith(
      '/calisma/gorevler/5/ekler',
      expect.any(FormData),
      { headers: { 'Content-Type': 'multipart/form-data' } }
    )

    calismaAPI.ekIndir(5, 2)
    expect(apiClient.get).toHaveBeenCalledWith('/calisma/gorevler/5/ekler/2/indir', {
      responseType: 'blob'
    })

    calismaAPI.ekSil(5, 2)
    expect(apiClient.delete).toHaveBeenCalledWith('/calisma/gorevler/5/ekler/2')

    calismaAPI.gecmis(5)
    expect(apiClient.get).toHaveBeenCalledWith('/calisma/gorevler/5/gecmis')
  })

  it('ozet, gorunum, is yuku, performans ve sohbet uclarini cagirir', () => {
    calismaAPI.ozet()
    expect(apiClient.get).toHaveBeenCalledWith('/calisma/ozet')

    calismaAPI.kanban({ departmanId: 1, benim: true })
    expect(apiClient.get).toHaveBeenCalledWith('/calisma/gorunum/kanban', {
      params: { departmanId: 1, benim: true }
    })

    calismaAPI.takvim({ baslangic: '2026-12-01', bitis: '2027-01-11' })
    expect(apiClient.get).toHaveBeenCalledWith('/calisma/gorunum/takvim', {
      params: { baslangic: '2026-12-01', bitis: '2027-01-11' }
    })

    calismaAPI.gantt({ baslangic: '2026-12-01', bitis: '2026-12-31' })
    expect(apiClient.get).toHaveBeenCalledWith('/calisma/gorunum/gantt', {
      params: { baslangic: '2026-12-01', bitis: '2026-12-31' }
    })

    calismaAPI.isYuku()
    expect(apiClient.get).toHaveBeenCalledWith('/calisma/is-yuku')

    calismaAPI.performans({ baslangic: '2026-12-01', bitis: '2026-12-31', departmanId: 2 })
    expect(apiClient.get).toHaveBeenCalledWith('/calisma/performans', {
      params: { baslangic: '2026-12-01', bitis: '2026-12-31', departmanId: 2 }
    })

    calismaAPI.sohbettenGorev(77, { baslik: 'Sohbetten gorev' })
    expect(apiClient.post).toHaveBeenCalledWith('/calisma/sohbet/mesajlar/77/gorev', {
      baslik: 'Sohbetten gorev'
    })

    calismaAPI.gorevSohbetOdasi(5)
    expect(apiClient.post).toHaveBeenCalledWith('/calisma/gorevler/5/sohbet-odasi')
  })
})
