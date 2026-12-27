import { apiClient } from '../client.js'

/**
 * Filo yonetimi uclari: ozet, araclar, suruculer, bakimlar, yakitlar,
 * masraflar, sigortalar, raporlar ve personel listesi.
 */
const TABAN = '/filo'

export const filoAPI = {
  // Ozet / KPI
  ozet() {
    return apiClient.get(`${TABAN}/ozet`)
  },

  // Araclar
  araclar(params = {}) {
    return apiClient.get(`${TABAN}/araclar`, { params })
  },
  arac(id) {
    return apiClient.get(`${TABAN}/araclar/${id}`)
  },
  aracOlustur(data) {
    return apiClient.post(`${TABAN}/araclar`, data)
  },
  aracGuncelle(id, data) {
    return apiClient.put(`${TABAN}/araclar/${id}`, data)
  },
  aracDurumGuncelle(id, data) {
    return apiClient.patch(`${TABAN}/araclar/${id}/durum`, data)
  },
  aracSil(id) {
    return apiClient.delete(`${TABAN}/araclar/${id}`)
  },

  // Suruculer
  suruculer(params = {}) {
    return apiClient.get(`${TABAN}/suruculer`, { params })
  },
  surucuOlustur(data) {
    return apiClient.post(`${TABAN}/suruculer`, data)
  },
  surucuGuncelle(id, data) {
    return apiClient.put(`${TABAN}/suruculer/${id}`, data)
  },
  surucuSil(id) {
    return apiClient.delete(`${TABAN}/suruculer/${id}`)
  },

  // Bakimlar
  bakimlar(params = {}) {
    return apiClient.get(`${TABAN}/bakimlar`, { params })
  },
  bakimOlustur(data) {
    return apiClient.post(`${TABAN}/bakimlar`, data)
  },
  bakimGuncelle(id, data) {
    return apiClient.put(`${TABAN}/bakimlar/${id}`, data)
  },
  bakimSil(id) {
    return apiClient.delete(`${TABAN}/bakimlar/${id}`)
  },

  // Yakit
  yakitlar(params = {}) {
    return apiClient.get(`${TABAN}/yakitlar`, { params })
  },
  yakitOlustur(data) {
    return apiClient.post(`${TABAN}/yakitlar`, data)
  },
  yakitGuncelle(id, data) {
    return apiClient.put(`${TABAN}/yakitlar/${id}`, data)
  },
  yakitSil(id) {
    return apiClient.delete(`${TABAN}/yakitlar/${id}`)
  },

  // Masraflar
  masraflar(params = {}) {
    return apiClient.get(`${TABAN}/masraflar`, { params })
  },
  masrafOlustur(data) {
    return apiClient.post(`${TABAN}/masraflar`, data)
  },
  masrafGuncelle(id, data) {
    return apiClient.put(`${TABAN}/masraflar/${id}`, data)
  },
  masrafSil(id) {
    return apiClient.delete(`${TABAN}/masraflar/${id}`)
  },

  // Sigortalar
  sigortalar(params = {}) {
    return apiClient.get(`${TABAN}/sigortalar`, { params })
  },
  sigortaOlustur(data) {
    return apiClient.post(`${TABAN}/sigortalar`, data)
  },
  sigortaGuncelle(id, data) {
    return apiClient.put(`${TABAN}/sigortalar/${id}`, data)
  },
  sigortaSil(id) {
    return apiClient.delete(`${TABAN}/sigortalar/${id}`)
  },

  // Raporlar
  raporlar(params = {}) {
    return apiClient.get(`${TABAN}/raporlar`, { params })
  },

  // Personel listesi
  personeller(params = {}) {
    return apiClient.get(`${TABAN}/personeller`, { params })
  }
}
