import { apiClient } from '../client.js'

/**
 * Performans degerlendirme uclari: ozet, sablonlar, donemler, degerlendirmeler,
 * hedefler ve secim listeleri.
 */
const TABAN = '/performans'

export const performansAPI = {
  // Ozet / KPI
  ozet() {
    return apiClient.get(`${TABAN}/ozet`)
  },

  // Sablonlar
  sablonlar(params = {}) {
    return apiClient.get(`${TABAN}/sablonlar`, { params })
  },
  sablon(id) {
    return apiClient.get(`${TABAN}/sablonlar/${id}`)
  },
  sablonOlustur(data) {
    return apiClient.post(`${TABAN}/sablonlar`, data)
  },
  sablonGuncelle(id, data) {
    return apiClient.put(`${TABAN}/sablonlar/${id}`, data)
  },
  sablonSil(id) {
    return apiClient.delete(`${TABAN}/sablonlar/${id}`)
  },

  // Donemler
  donemler(params = {}) {
    return apiClient.get(`${TABAN}/donemler`, { params })
  },
  donem(id) {
    return apiClient.get(`${TABAN}/donemler/${id}`)
  },
  donemOlustur(data) {
    return apiClient.post(`${TABAN}/donemler`, data)
  },
  donemGuncelle(id, data) {
    return apiClient.put(`${TABAN}/donemler/${id}`, data)
  },
  donemDurumGuncelle(id, data) {
    return apiClient.patch(`${TABAN}/donemler/${id}/durum`, data)
  },
  donemSil(id) {
    return apiClient.delete(`${TABAN}/donemler/${id}`)
  },

  // Degerlendirmeler
  degerlendirmeOlustur(donemId, data) {
    return apiClient.post(`${TABAN}/donemler/${donemId}/degerlendirmeler`, data)
  },
  degerlendirme(id) {
    return apiClient.get(`${TABAN}/degerlendirmeler/${id}`)
  },
  degerlendirmeGuncelle(id, data) {
    return apiClient.put(`${TABAN}/degerlendirmeler/${id}`, data)
  },
  degerlendirmeDurumGuncelle(id, data) {
    return apiClient.patch(`${TABAN}/degerlendirmeler/${id}/durum`, data)
  },
  degerlendirmeSil(id) {
    return apiClient.delete(`${TABAN}/degerlendirmeler/${id}`)
  },

  // Hedefler
  hedefler(params = {}) {
    return apiClient.get(`${TABAN}/hedefler`, { params })
  },
  hedef(id) {
    return apiClient.get(`${TABAN}/hedefler/${id}`)
  },
  hedefOlustur(data) {
    return apiClient.post(`${TABAN}/hedefler`, data)
  },
  hedefGuncelle(id, data) {
    return apiClient.put(`${TABAN}/hedefler/${id}`, data)
  },
  hedefDurumGuncelle(id, data) {
    return apiClient.patch(`${TABAN}/hedefler/${id}/durum`, data)
  },
  hedefSil(id) {
    return apiClient.delete(`${TABAN}/hedefler/${id}`)
  },

  // Secim listeleri
  personeller(params = {}) {
    return apiClient.get(`${TABAN}/personeller`, { params })
  },
  kullanicilar() {
    return apiClient.get(`${TABAN}/kullanicilar`)
  }
}
