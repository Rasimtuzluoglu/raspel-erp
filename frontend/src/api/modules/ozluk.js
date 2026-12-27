import { apiClient } from '../client.js'

/**
 * Calisan ozluk dosyasi uclari: ozet, dosyalar, belgeler, gorevler,
 * ayrilik islemi, hatirlatmalar ve secim listeleri.
 */
const TABAN = '/ozluk'

export const ozlukAPI = {
  // Ozet / KPI
  ozet() {
    return apiClient.get(`${TABAN}/ozet`)
  },

  // Dosyalar
  dosyalar(params = {}) {
    return apiClient.get(`${TABAN}/dosyalar`, { params })
  },
  dosya(id) {
    return apiClient.get(`${TABAN}/dosyalar/${id}`)
  },
  dosyaOlustur(data) {
    return apiClient.post(`${TABAN}/dosyalar`, data)
  },
  dosyaGuncelle(id, data) {
    return apiClient.put(`${TABAN}/dosyalar/${id}`, data)
  },

  // Belgeler
  belgeEkle(dosyaId, data) {
    return apiClient.post(`${TABAN}/dosyalar/${dosyaId}/belgeler`, data)
  },
  belgeGuncelle(id, data) {
    return apiClient.put(`${TABAN}/belgeler/${id}`, data)
  },
  belgeSil(id) {
    return apiClient.delete(`${TABAN}/belgeler/${id}`)
  },

  // Gorevler
  gorevEkle(dosyaId, data) {
    return apiClient.post(`${TABAN}/dosyalar/${dosyaId}/gorevler`, data)
  },
  gorevDurumGuncelle(id, data) {
    return apiClient.patch(`${TABAN}/gorevler/${id}/durum`, data)
  },
  gorevSil(id) {
    return apiClient.delete(`${TABAN}/gorevler/${id}`)
  },

  // Ayrilik islemi
  ayrilik(dosyaId, data) {
    return apiClient.post(`${TABAN}/dosyalar/${dosyaId}/ayrilik`, data)
  },

  // Hatirlatmalar
  hatirlatmalar() {
    return apiClient.get(`${TABAN}/hatirlatmalar`)
  },

  // Secim listeleri
  personeller(params = {}) {
    return apiClient.get(`${TABAN}/personeller`, { params })
  },
  kullanicilar() {
    return apiClient.get(`${TABAN}/kullanicilar`)
  }
}
