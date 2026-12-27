import { apiClient } from '../client.js'

/**
 * Abonelik yonetimi uclari: ozet, planlar, abonelik CRUD, durum islemleri,
 * fatura uretimi ve abonelik icin cari arama.
 *
 * Backend controller'i `/api/abonelikler` tabaninda yasar; abonelik CRUD
 * uclari bu tabanin altinda `/abonelikler/...` olarak yer alir.
 */
const TABAN = '/abonelikler'
const ABONELIK = `${TABAN}/abonelikler`

export const abonelikAPI = {
  // Ozet / KPI
  ozet() {
    return apiClient.get(`${TABAN}/ozet`)
  },

  // Planlar
  planlar() {
    return apiClient.get(`${TABAN}/planlar`)
  },
  planOlustur(data) {
    return apiClient.post(`${TABAN}/planlar`, data)
  },
  planGuncelle(id, data) {
    return apiClient.put(`${TABAN}/planlar/${id}`, data)
  },
  planSil(id) {
    return apiClient.delete(`${TABAN}/planlar/${id}`)
  },

  // Abonelikler
  liste(params = {}) {
    return apiClient.get(ABONELIK, { params })
  },
  detay(id) {
    return apiClient.get(`${ABONELIK}/${id}`)
  },
  olustur(data) {
    return apiClient.post(ABONELIK, data)
  },
  guncelle(id, data) {
    return apiClient.patch(`${ABONELIK}/${id}`, data)
  },
  duraklat(id) {
    return apiClient.post(`${ABONELIK}/${id}/duraklat`)
  },
  devam(id) {
    return apiClient.post(`${ABONELIK}/${id}/devam`)
  },
  iptal(id) {
    return apiClient.post(`${ABONELIK}/${id}/iptal`)
  },
  faturaUret(id) {
    return apiClient.post(`${ABONELIK}/${id}/fatura-uret`)
  },

  // Abonelik olustururken cari arama
  cariler(params = {}) {
    return apiClient.get(`${TABAN}/cariler`, { params })
  }
}
