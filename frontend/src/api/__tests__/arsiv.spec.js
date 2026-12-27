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
import { arsivAPI } from '../modules/arsiv.js'

describe('arsivAPI', () => {
  beforeEach(() => {
    vi.clearAllMocks()
  })

  it('kimlik, ozet ve suresi yaklasan uclarini cagirir', () => {
    arsivAPI.ben()
    expect(apiClient.get).toHaveBeenCalledWith('/arsiv/ben')
    arsivAPI.kullanicilar()
    expect(apiClient.get).toHaveBeenCalledWith('/arsiv/kullanicilar')
    arsivAPI.departmanlar()
    expect(apiClient.get).toHaveBeenCalledWith('/arsiv/departmanlar')
    arsivAPI.ozet()
    expect(apiClient.get).toHaveBeenCalledWith('/arsiv/ozet')
    arsivAPI.suresiYaklasanlar(15)
    expect(apiClient.get).toHaveBeenCalledWith('/arsiv/suresi-yaklasanlar', { params: { gun: 15 } })
    arsivAPI.suresiYaklasanlar()
    expect(apiClient.get).toHaveBeenLastCalledWith('/arsiv/suresi-yaklasanlar', { params: { gun: 30 } })
  })

  it('klasor ve etiket uclarini cagirir', () => {
    arsivAPI.klasorler()
    expect(apiClient.get).toHaveBeenCalledWith('/arsiv/klasorler')
    const govde = { ad: 'Sozlesmeler', ustKlasorId: null, herkeseAcik: true }
    arsivAPI.klasorOlustur(govde)
    expect(apiClient.post).toHaveBeenCalledWith('/arsiv/klasorler', govde)
    arsivAPI.klasorGuncelle(4, govde)
    expect(apiClient.put).toHaveBeenCalledWith('/arsiv/klasorler/4', govde)
    arsivAPI.klasorSil(4)
    expect(apiClient.delete).toHaveBeenCalledWith('/arsiv/klasorler/4')
    arsivAPI.klasorYetkileri(4)
    expect(apiClient.get).toHaveBeenCalledWith('/arsiv/klasorler/4/yetkiler')
    const yetkiler = [{ ozneTur: 'ROL', ozneRol: 'ADMIN', yetki: 'YONETIM', etki: 'IZIN' }]
    arsivAPI.klasorYetkiKaydet(4, yetkiler)
    expect(apiClient.put).toHaveBeenCalledWith('/arsiv/klasorler/4/yetkiler', { yetkiler })

    arsivAPI.etiketler()
    expect(apiClient.get).toHaveBeenCalledWith('/arsiv/etiketler')
    arsivAPI.etiketKaydet({ ad: 'VIP', renk: '#fff' })
    expect(apiClient.post).toHaveBeenCalledWith('/arsiv/etiketler', { ad: 'VIP', renk: '#fff' })
    arsivAPI.etiketSil(9)
    expect(apiClient.delete).toHaveBeenCalledWith('/arsiv/etiketler/9')
  })

  it('belge yukleme multipart formu dosya ve alanlari ekler', () => {
    const dosya = new File(['icerik'], 'sozlesme.pdf', { type: 'application/pdf' })
    const yanit = arsivAPI.belgeYukle(dosya, {
      tur: 'SOZLESME',
      klasorId: 3,
      aciklama: 'Aciklama',
      onayGerekli: 'true',
      etiketIdleri: [1, 2],
      baglantilar: ['CARI_HESAP:5', 'FATURA:9'],
      bosAlan: ''
    })
    expect(yanit).toBeDefined()
    expect(apiClient.post).toHaveBeenCalledTimes(1)
    const [url, formData, ayarlar] = apiClient.post.mock.calls[0]
    expect(url).toBe('/arsiv/belgeler')
    expect(formData).toBeInstanceOf(FormData)
    expect(formData.get('dosya')).toBe(dosya)
    expect(formData.get('tur')).toBe('SOZLESME')
    expect(formData.get('klasorId')).toBe('3')
    expect(formData.get('etiketIdleri')).toBe('1,2')
    expect(formData.get('baglantilar')).toBe('CARI_HESAP:5,FATURA:9')
    expect(formData.get('bosAlan')).toBeNull()
    expect(ayarlar.headers['Content-Type']).toBe('multipart/form-data')
  })

  it('belge listeleme, detay, guncelleme, arsiv ve kalici silme uclarini cagirir', () => {
    arsivAPI.belgeler({ q: 'sözleşme', tur: 'SOZLESME', limit: 50 })
    expect(apiClient.get).toHaveBeenCalledWith('/arsiv/belgeler', {
      params: { q: 'sözleşme', tur: 'SOZLESME', limit: 50 }
    })
    arsivAPI.belge(12)
    expect(apiClient.get).toHaveBeenCalledWith('/arsiv/belgeler/12')
    arsivAPI.belgeGuncelle(12, { dosyaAdi: 'yeni.pdf' })
    expect(apiClient.put).toHaveBeenCalledWith('/arsiv/belgeler/12', { dosyaAdi: 'yeni.pdf' })
    arsivAPI.belgeSil(12)
    expect(apiClient.delete).toHaveBeenCalledWith('/arsiv/belgeler/12', undefined)
    arsivAPI.belgeSil(12, true)
    expect(apiClient.delete).toHaveBeenLastCalledWith('/arsiv/belgeler/12', { params: { kalici: true } })
    arsivAPI.belgeArsivle(12)
    expect(apiClient.post).toHaveBeenCalledWith('/arsiv/belgeler/12/arsivle')
    arsivAPI.belgeGeriAl(12)
    expect(apiClient.post).toHaveBeenCalledWith('/arsiv/belgeler/12/geri-al')
  })

  it('surum, onizleme ve indirme uclarini cagirir', () => {
    const dosya = new File(['v2'], 'v2.pdf', { type: 'application/pdf' })
    arsivAPI.surumEkle(5, dosya, 'Duzeltme')
    const [url, formData] = apiClient.post.mock.calls.at(-1)
    expect(url).toBe('/arsiv/belgeler/5/surumler')
    expect(formData.get('dosya')).toBe(dosya)
    expect(formData.get('degisiklikNotu')).toBe('Duzeltme')

    arsivAPI.surumGeriYukle(5, 8)
    expect(apiClient.post).toHaveBeenCalledWith('/arsiv/belgeler/5/surumler/8/geri-yukle')

    arsivAPI.onizleme(5, 8)
    expect(apiClient.get).toHaveBeenCalledWith('/arsiv/belgeler/5/onizleme', expect.objectContaining({
      params: { surumId: 8 },
      responseType: 'blob'
    }))
    arsivAPI.onizleme(5)
    expect(apiClient.get).toHaveBeenLastCalledWith('/arsiv/belgeler/5/onizleme', expect.objectContaining({
      params: {},
      responseType: 'blob'
    }))
    arsivAPI.indir(5, 8)
    expect(apiClient.get).toHaveBeenCalledWith('/arsiv/belgeler/5/indir', expect.objectContaining({
      params: { surumId: 8 },
      responseType: 'blob'
    }))
  })

  it('baglanti, not, indirme gecmisi ve butunluk uclarini cagirir', () => {
    arsivAPI.baglantiEkle(5, { varlikTuru: 'FATURA', varlikId: 9 })
    expect(apiClient.post).toHaveBeenCalledWith('/arsiv/belgeler/5/baglantilar', {
      varlikTuru: 'FATURA',
      varlikId: 9
    })
    arsivAPI.baglantiKarar(5, 11, true)
    expect(apiClient.post).toHaveBeenCalledWith('/arsiv/belgeler/5/baglantilar/11/karar', { onay: true })
    arsivAPI.baglantiSil(5, 11)
    expect(apiClient.delete).toHaveBeenCalledWith('/arsiv/belgeler/5/baglantilar/11')

    arsivAPI.notEkle(5, { icerik: 'Not', dahili: true })
    expect(apiClient.post).toHaveBeenCalledWith('/arsiv/belgeler/5/notlar', { icerik: 'Not', dahili: true })
    arsivAPI.notGuncelle(5, 7, { icerik: 'Yeni' })
    expect(apiClient.put).toHaveBeenCalledWith('/arsiv/belgeler/5/notlar/7', { icerik: 'Yeni' })
    arsivAPI.notSil(5, 7)
    expect(apiClient.delete).toHaveBeenCalledWith('/arsiv/belgeler/5/notlar/7')

    arsivAPI.indirmeler(5)
    expect(apiClient.get).toHaveBeenCalledWith('/arsiv/belgeler/5/indirmeler')
    arsivAPI.butunlukDogrula(5, 2)
    expect(apiClient.post).toHaveBeenCalledWith('/arsiv/belgeler/5/butunluk-dogrula', null, {
      params: { surumId: 2 }
    })
    arsivAPI.butunlukRaporu()
    expect(apiClient.get).toHaveBeenCalledWith('/arsiv/butunluk/rapor')
  })

  it('yetki, onay ve cari belgeler uclarini cagirir', () => {
    arsivAPI.belgeYetkileri(5)
    expect(apiClient.get).toHaveBeenCalledWith('/arsiv/belgeler/5/yetkiler')
    const yetkiler = [{ ozneTur: 'KULLANICI', ozneId: 2, yetki: 'OKUMA', etki: 'IZIN' }]
    arsivAPI.belgeYetkiKaydet(5, yetkiler)
    expect(apiClient.put).toHaveBeenCalledWith('/arsiv/belgeler/5/yetkiler', { yetkiler })

    arsivAPI.onayaGonder(5, [2, 3])
    expect(apiClient.post).toHaveBeenCalledWith('/arsiv/belgeler/5/onaya-gonder', { onaylayicilar: [2, 3] })
    arsivAPI.onaylar()
    expect(apiClient.get).toHaveBeenCalledWith('/arsiv/onaylar')
    arsivAPI.onayla(14)
    expect(apiClient.post).toHaveBeenCalledWith('/arsiv/onaylar/14/onayla', { gerekce: '' })
    arsivAPI.reddet(14, 'Eksik belge')
    expect(apiClient.post).toHaveBeenCalledWith('/arsiv/onaylar/14/reddet', { gerekce: 'Eksik belge' })

    arsivAPI.cariBelgeler(21)
    expect(apiClient.get).toHaveBeenCalledWith('/arsiv/cari/21/belgeler')
  })

  it('OCR ve e-posta eki uclarini cagirir', () => {
    arsivAPI.ocr(5)
    expect(apiClient.post).toHaveBeenCalledWith('/arsiv/belgeler/5/ocr', null, { timeout: 300000 })

    arsivAPI.ocrTaslak(5, { tur: 'MASRAF', kategori: 'YAKIT' })
    expect(apiClient.post).toHaveBeenCalledWith('/arsiv/belgeler/5/ocr/taslak', {
      tur: 'MASRAF',
      kategori: 'YAKIT'
    })

    const dosya = new File(['ek'], 'fatura.pdf', { type: 'application/pdf' })
    arsivAPI.epostaEkiYukle(dosya, { gonderen: 'a@b.com', konu: 'Fatura', klasorId: 3, bos: '' })
    const [url, formData, ayarlar] = apiClient.post.mock.calls.at(-1)
    expect(url).toBe('/arsiv/eposta-eki')
    expect(formData).toBeInstanceOf(FormData)
    expect(formData.get('dosya')).toBe(dosya)
    expect(formData.get('gonderen')).toBe('a@b.com')
    expect(formData.get('konu')).toBe('Fatura')
    expect(formData.get('klasorId')).toBe('3')
    expect(ayarlar.headers['Content-Type']).toBe('multipart/form-data')
  })
})
