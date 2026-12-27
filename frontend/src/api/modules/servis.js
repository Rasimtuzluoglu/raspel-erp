import { apiClient } from '../client.js'

/**
 * Teknik Servis uclari: ozet, is emirleri, durum gecisleri, kalemler ve
 * atama icin kullanici listesi.
 */
const TABAN = '/servis'
const IS_EMIRLERI = `${TABAN}/is-emirleri`

export const servisAPI = {
  // Ozet / KPI
  ozet() {
    return apiClient.get(`${TABAN}/ozet`)
  },

  // Is emirleri
  isEmirleri(params = {}) {
    return apiClient.get(IS_EMIRLERI, { params })
  },
  isEmriOlustur(data) {
    return apiClient.post(IS_EMIRLERI, data)
  },
  isEmri(id) {
    return apiClient.get(`${IS_EMIRLERI}/${id}`)
  },
  isEmriGuncelle(id, data) {
    return apiClient.put(`${IS_EMIRLERI}/${id}`, data)
  },
  durumGuncelle(id, data) {
    return apiClient.patch(`${IS_EMIRLERI}/${id}/durum`, data)
  },

  // Kalemler
  kalemEkle(id, data) {
    return apiClient.post(`${IS_EMIRLERI}/${id}/kalemler`, data)
  },
  kalemSil(id, kalemId) {
    return apiClient.delete(`${IS_EMIRLERI}/${id}/kalemler/${kalemId}`)
  },

  // Atama listesi
  kullanicilar() {
    return apiClient.get(`${TABAN}/kullanicilar`)
  }
}
