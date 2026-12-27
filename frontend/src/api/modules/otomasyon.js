import { apiClient } from '../client.js'

/**
 * Otomasyon Kural Motoru uclari: ozet, kurallar, dry-run, olay kuyrugu,
 * calisma gecmisi ve kullanici listesi.
 */
const TABAN = '/otomasyon'

export const otomasyonAPI = {
  // Ozet / KPI
  ozet() {
    return apiClient.get(`${TABAN}/ozet`)
  },

  // Kurallar
  kurallar(params = {}) {
    return apiClient.get(`${TABAN}/kurallar`, { params })
  },
  kural(id) {
    return apiClient.get(`${TABAN}/kurallar/${id}`)
  },
  kuralOlustur(data) {
    return apiClient.post(`${TABAN}/kurallar`, data)
  },
  kuralGuncelle(id, data) {
    return apiClient.put(`${TABAN}/kurallar/${id}`, data)
  },
  kuralDurumGuncelle(id, data) {
    return apiClient.patch(`${TABAN}/kurallar/${id}/durum`, data)
  },
  kuralSil(id) {
    return apiClient.delete(`${TABAN}/kurallar/${id}`)
  },
  kuralDene(id, data) {
    return apiClient.post(`${TABAN}/kurallar/${id}/dene`, data)
  },

  // Olay kuyrugu
  olaylar(params = {}) {
    return apiClient.get(`${TABAN}/olaylar`, { params })
  },
  olay(id) {
    return apiClient.get(`${TABAN}/olaylar/${id}`)
  },
  olayYayinla(data) {
    return apiClient.post(`${TABAN}/olaylar`, data)
  },
  olaylariIsle(data = {}) {
    return apiClient.post(`${TABAN}/olaylar/isle`, data)
  },

  // Calisma gecmisi
  calismalar(params = {}) {
    return apiClient.get(`${TABAN}/calismalar`, { params })
  },
  calisma(id) {
    return apiClient.get(`${TABAN}/calismalar/${id}`)
  },

  // Kullanici secenekleri (aksiyon hedefleri)
  kullanicilar() {
    return apiClient.get(`${TABAN}/kullanicilar`)
  }
}
