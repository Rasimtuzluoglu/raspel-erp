import { apiClient } from '../client.js'

/**
 * e-Belge (e-Defter / e-SMM) uclari: ozet, entegrator ayarlari, e-Defter,
 * e-SMM, gonderim gecmisi ve musteri (cari) listesi.
 */
const TABAN = '/e-belge'

export const eBelgeAPI = {
  // Ozet / KPI
  ozet() {
    return apiClient.get(`${TABAN}/ozet`)
  },

  // Entegrator ayarlari
  ayar() {
    return apiClient.get(`${TABAN}/ayar`)
  },
  ayarGuncelle(data) {
    return apiClient.put(`${TABAN}/ayar`, data)
  },

  // e-Defter
  edefterler(params = {}) {
    return apiClient.get(`${TABAN}/edefterler`, { params })
  },
  edefter(id) {
    return apiClient.get(`${TABAN}/edefterler/${id}`)
  },
  edefterOlustur(data) {
    return apiClient.post(`${TABAN}/edefterler`, data)
  },
  edefterGuncelle(id, data) {
    return apiClient.put(`${TABAN}/edefterler/${id}`, data)
  },
  edefterSil(id) {
    return apiClient.delete(`${TABAN}/edefterler/${id}`)
  },
  edefterGonder(id) {
    return apiClient.post(`${TABAN}/edefterler/${id}/gonder`)
  },

  // e-SMM
  esmmler(params = {}) {
    return apiClient.get(`${TABAN}/esmmler`, { params })
  },
  esmm(id) {
    return apiClient.get(`${TABAN}/esmmler/${id}`)
  },
  esmmOlustur(data) {
    return apiClient.post(`${TABAN}/esmmler`, data)
  },
  esmmGuncelle(id, data) {
    return apiClient.put(`${TABAN}/esmmler/${id}`, data)
  },
  esmmDurumGuncelle(id, data) {
    return apiClient.patch(`${TABAN}/esmmler/${id}/durum`, data)
  },
  esmmSil(id) {
    return apiClient.delete(`${TABAN}/esmmler/${id}`)
  },
  esmmGonder(id) {
    return apiClient.post(`${TABAN}/esmmler/${id}/gonder`)
  },

  // Gonderim gecmisi
  gonderimler(params = {}) {
    return apiClient.get(`${TABAN}/gonderimler`, { params })
  },

  // Musteri (cari) secenekleri
  cariler(params = {}) {
    return apiClient.get(`${TABAN}/cariler`, { params })
  }
}
