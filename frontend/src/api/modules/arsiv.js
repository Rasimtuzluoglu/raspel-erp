import { apiClient } from '../client.js'

const TABAN = '/arsiv'
const UZUN_TIMEOUT = 300000

const multipart = { headers: { 'Content-Type': 'multipart/form-data' }, timeout: UZUN_TIMEOUT }

function formDoldur(formData, alanlar = {}) {
  for (const [anahtar, deger] of Object.entries(alanlar)) {
    if (deger === undefined || deger === null || deger === '') continue
    if (Array.isArray(deger)) {
      if (deger.length) formData.append(anahtar, deger.join(','))
    } else {
      formData.append(anahtar, String(deger))
    }
  }
  return formData
}

export const arsivAPI = {
  // Kullanici / organizasyon
  ben() {
    return apiClient.get(`${TABAN}/ben`)
  },
  kullanicilar() {
    return apiClient.get(`${TABAN}/kullanicilar`)
  },
  departmanlar() {
    return apiClient.get(`${TABAN}/departmanlar`)
  },
  ozet() {
    return apiClient.get(`${TABAN}/ozet`)
  },
  suresiYaklasanlar(gun = 30) {
    return apiClient.get(`${TABAN}/suresi-yaklasanlar`, { params: { gun } })
  },

  // Klasorler
  klasorler() {
    return apiClient.get(`${TABAN}/klasorler`)
  },
  klasorOlustur(data) {
    return apiClient.post(`${TABAN}/klasorler`, data)
  },
  klasorGuncelle(id, data) {
    return apiClient.put(`${TABAN}/klasorler/${id}`, data)
  },
  klasorSil(id) {
    return apiClient.delete(`${TABAN}/klasorler/${id}`)
  },
  klasorYetkileri(id) {
    return apiClient.get(`${TABAN}/klasorler/${id}/yetkiler`)
  },
  klasorYetkiKaydet(id, yetkiler) {
    return apiClient.put(`${TABAN}/klasorler/${id}/yetkiler`, { yetkiler })
  },

  // Etiketler
  etiketler() {
    return apiClient.get(`${TABAN}/etiketler`)
  },
  etiketKaydet(data) {
    return apiClient.post(`${TABAN}/etiketler`, data)
  },
  etiketSil(id) {
    return apiClient.delete(`${TABAN}/etiketler/${id}`)
  },

  // Belgeler
  belgeler(params = {}) {
    return apiClient.get(`${TABAN}/belgeler`, { params })
  },
  belge(id) {
    return apiClient.get(`${TABAN}/belgeler/${id}`)
  },
  belgeYukle(file, alanlar = {}) {
    const formData = new FormData()
    formData.append('dosya', file)
    formDoldur(formData, alanlar)
    return apiClient.post(`${TABAN}/belgeler`, formData, multipart)
  },
  belgeGuncelle(id, data) {
    return apiClient.put(`${TABAN}/belgeler/${id}`, data)
  },
  belgeSil(id, kalici = false) {
    return apiClient.delete(`${TABAN}/belgeler/${id}`, kalici ? { params: { kalici: true } } : undefined)
  },
  belgeArsivle(id) {
    return apiClient.post(`${TABAN}/belgeler/${id}/arsivle`)
  },
  belgeGeriAl(id) {
    return apiClient.post(`${TABAN}/belgeler/${id}/geri-al`)
  },

  // OCR (AI) ve e-posta eki
  ocr(id) {
    return apiClient.post(`${TABAN}/belgeler/${id}/ocr`, null, { timeout: UZUN_TIMEOUT })
  },
  ocrTaslak(id, data) {
    return apiClient.post(`${TABAN}/belgeler/${id}/ocr/taslak`, data)
  },
  epostaEkiYukle(file, { gonderen, konu, klasorId } = {}) {
    const formData = new FormData()
    formData.append('dosya', file)
    formDoldur(formData, { gonderen, konu, klasorId })
    return apiClient.post(`${TABAN}/eposta-eki`, formData, multipart)
  },

  // Surumler
  surumEkle(id, file, degisiklikNotu = '') {
    const formData = new FormData()
    formData.append('dosya', file)
    if (degisiklikNotu) formData.append('degisiklikNotu', degisiklikNotu)
    return apiClient.post(`${TABAN}/belgeler/${id}/surumler`, formData, multipart)
  },
  surumGeriYukle(id, surumId) {
    return apiClient.post(`${TABAN}/belgeler/${id}/surumler/${surumId}/geri-yukle`)
  },

  // Onizleme / indirme
  onizleme(id, surumId) {
    return apiClient.get(`${TABAN}/belgeler/${id}/onizleme`, {
      params: surumId ? { surumId } : {},
      responseType: 'blob',
      timeout: UZUN_TIMEOUT
    })
  },
  indir(id, surumId) {
    return apiClient.get(`${TABAN}/belgeler/${id}/indir`, {
      params: surumId ? { surumId } : {},
      responseType: 'blob',
      timeout: UZUN_TIMEOUT
    })
  },

  // Baglantilar
  baglantiEkle(id, data) {
    return apiClient.post(`${TABAN}/belgeler/${id}/baglantilar`, data)
  },
  baglantiKarar(id, baglantiId, onay) {
    return apiClient.post(`${TABAN}/belgeler/${id}/baglantilar/${baglantiId}/karar`, { onay })
  },
  baglantiSil(id, baglantiId) {
    return apiClient.delete(`${TABAN}/belgeler/${id}/baglantilar/${baglantiId}`)
  },

  // Notlar
  notEkle(id, data) {
    return apiClient.post(`${TABAN}/belgeler/${id}/notlar`, data)
  },
  notGuncelle(id, notId, data) {
    return apiClient.put(`${TABAN}/belgeler/${id}/notlar/${notId}`, data)
  },
  notSil(id, notId) {
    return apiClient.delete(`${TABAN}/belgeler/${id}/notlar/${notId}`)
  },

  // Indirme gecmisi / butunluk
  indirmeler(id) {
    return apiClient.get(`${TABAN}/belgeler/${id}/indirmeler`)
  },
  butunlukDogrula(id, surumId) {
    return apiClient.post(`${TABAN}/belgeler/${id}/butunluk-dogrula`, null, {
      params: surumId ? { surumId } : {}
    })
  },
  butunlukRaporu() {
    return apiClient.get(`${TABAN}/butunluk/rapor`)
  },

  // Yetkiler
  belgeYetkileri(id) {
    return apiClient.get(`${TABAN}/belgeler/${id}/yetkiler`)
  },
  belgeYetkiKaydet(id, yetkiler) {
    return apiClient.put(`${TABAN}/belgeler/${id}/yetkiler`, { yetkiler })
  },

  // Onay akisi
  onayaGonder(id, onaylayicilar) {
    return apiClient.post(`${TABAN}/belgeler/${id}/onaya-gonder`, { onaylayicilar })
  },
  onaylar() {
    return apiClient.get(`${TABAN}/onaylar`)
  },
  onayla(onayId, gerekce = '') {
    return apiClient.post(`${TABAN}/onaylar/${onayId}/onayla`, { gerekce })
  },
  reddet(onayId, gerekce) {
    return apiClient.post(`${TABAN}/onaylar/${onayId}/reddet`, { gerekce })
  },

  // Cari 360
  cariBelgeler(cariId) {
    return apiClient.get(`${TABAN}/cari/${cariId}/belgeler`)
  }
}
