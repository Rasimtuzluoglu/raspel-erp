import { apiClient } from '../client.js'

/**
 * Kalite Yonetimi uclari: ozet, kontrol planlari/noktalari, kontrol kayitlari,
 * NCR (uygunsuzluk) akisi ve atama icin kullanici listesi.
 */
const TABAN = '/kalite'

export const kaliteAPI = {
  // Ozet / KPI
  ozet() {
    return apiClient.get(`${TABAN}/ozet`)
  },

  // Kontrol planlari
  planlar(params = {}) {
    return apiClient.get(`${TABAN}/planlar`, { params })
  },
  planOlustur(data) {
    return apiClient.post(`${TABAN}/planlar`, data)
  },
  plan(id) {
    return apiClient.get(`${TABAN}/planlar/${id}`)
  },
  planGuncelle(id, data) {
    return apiClient.put(`${TABAN}/planlar/${id}`, data)
  },
  planSil(id) {
    return apiClient.delete(`${TABAN}/planlar/${id}`)
  },

  // Kontrol kayitlari
  kayitlar(params = {}) {
    return apiClient.get(`${TABAN}/kayitlar`, { params })
  },
  kayitOlustur(data) {
    return apiClient.post(`${TABAN}/kayitlar`, data)
  },
  kayitSil(id) {
    return apiClient.delete(`${TABAN}/kayitlar/${id}`)
  },

  // NCR (uygunsuzluk raporu)
  ncrListe(params = {}) {
    return apiClient.get(`${TABAN}/ncr`, { params })
  },
  ncrOlustur(data) {
    return apiClient.post(`${TABAN}/ncr`, data)
  },
  ncr(id) {
    return apiClient.get(`${TABAN}/ncr/${id}`)
  },
  ncrGuncelle(id, data) {
    return apiClient.put(`${TABAN}/ncr/${id}`, data)
  },
  ncrDurumGuncelle(id, data) {
    return apiClient.patch(`${TABAN}/ncr/${id}/durum`, data)
  },

  // Atama listesi
  kullanicilar() {
    return apiClient.get(`${TABAN}/kullanicilar`)
  }
}
