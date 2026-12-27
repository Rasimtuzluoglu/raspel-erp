import { apiClient } from '../client.js'

/**
 * Pazarlama uclari: sablonlar, segmentler, izinler, kampanyalar ve
 * otomasyonlar. Takip linkleri backend tarafindadir.
 */
const TABAN = '/pazarlama'

export const pazarlamaAPI = {
  // Sablonlar
  sablonlar(params = {}) {
    return apiClient.get(`${TABAN}/sablonlar`, { params })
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

  // Segmentler
  segmentler() {
    return apiClient.get(`${TABAN}/segmentler`)
  },
  segmentOlustur(data) {
    return apiClient.post(`${TABAN}/segmentler`, data)
  },
  segmentGuncelle(id, data) {
    return apiClient.put(`${TABAN}/segmentler/${id}`, data)
  },
  segmentSil(id) {
    return apiClient.delete(`${TABAN}/segmentler/${id}`)
  },
  segmentAlicilar(id, params = {}) {
    return apiClient.get(`${TABAN}/segmentler/${id}/alicilar`, { params })
  },

  // Izinler
  izinler(params = {}) {
    return apiClient.get(`${TABAN}/izinler`, { params })
  },
  izinGuncelle(cariId, data) {
    return apiClient.put(`${TABAN}/izinler/${cariId}`, data)
  },

  // Kampanyalar
  kampanyalar(params = {}) {
    return apiClient.get(`${TABAN}/kampanyalar`, { params })
  },
  kampanya(id) {
    return apiClient.get(`${TABAN}/kampanyalar/${id}`)
  },
  kampanyaOlustur(data) {
    return apiClient.post(`${TABAN}/kampanyalar`, data)
  },
  kampanyaGuncelle(id, data) {
    return apiClient.put(`${TABAN}/kampanyalar/${id}`, data)
  },
  kampanyaSil(id) {
    return apiClient.delete(`${TABAN}/kampanyalar/${id}`)
  },
  kampanyaIptal(id) {
    return apiClient.post(`${TABAN}/kampanyalar/${id}/iptal`)
  },
  kampanyaGonder(id) {
    return apiClient.post(`${TABAN}/kampanyalar/${id}/gonder`)
  },

  // Otomasyonlar
  otomasyonlar() {
    return apiClient.get(`${TABAN}/otomasyonlar`)
  },
  otomasyonOlustur(data) {
    return apiClient.post(`${TABAN}/otomasyonlar`, data)
  },
  otomasyonGuncelle(id, data) {
    return apiClient.put(`${TABAN}/otomasyonlar/${id}`, data)
  },
  otomasyonSil(id) {
    return apiClient.delete(`${TABAN}/otomasyonlar/${id}`)
  },
  otomasyonCalistir(id) {
    return apiClient.post(`${TABAN}/otomasyonlar/${id}/calistir`)
  },
  otomasyonGecmis(id, params = {}) {
    return apiClient.get(`${TABAN}/otomasyonlar/${id}/gecmis`, { params })
  }
}
