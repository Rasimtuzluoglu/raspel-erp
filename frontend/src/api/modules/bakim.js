import { apiClient } from '../client.js'

/**
 * Bakim Yonetimi uclari: ozet, ekipmanlar, bakim emirleri ve kalemleri,
 * arizalar, durum gecisleri ve kullanici listesi.
 */
const TABAN = '/bakim'
const EMIRLER = `${TABAN}/emirler`
const ARIZALAR = `${TABAN}/arizalar`

export const bakimAPI = {
  // Ozet / KPI
  ozet() {
    return apiClient.get(`${TABAN}/ozet`)
  },

  // Ekipmanlar
  ekipmanlar(params = {}) {
    return apiClient.get(`${TABAN}/ekipmanlar`, { params })
  },
  ekipmanOlustur(data) {
    return apiClient.post(`${TABAN}/ekipmanlar`, data)
  },
  ekipman(id) {
    return apiClient.get(`${TABAN}/ekipmanlar/${id}`)
  },
  ekipmanGuncelle(id, data) {
    return apiClient.put(`${TABAN}/ekipmanlar/${id}`, data)
  },
  ekipmanSil(id) {
    return apiClient.delete(`${TABAN}/ekipmanlar/${id}`)
  },

  // Bakim emirleri
  emirler(params = {}) {
    return apiClient.get(EMIRLER, { params })
  },
  emirOlustur(data) {
    return apiClient.post(EMIRLER, data)
  },
  emir(id) {
    return apiClient.get(`${EMIRLER}/${id}`)
  },
  emirDurumGuncelle(id, data) {
    return apiClient.patch(`${EMIRLER}/${id}/durum`, data)
  },
  emirKalemEkle(id, data) {
    return apiClient.post(`${EMIRLER}/${id}/kalemler`, data)
  },
  emirKalemSil(id, kalemId) {
    return apiClient.delete(`${EMIRLER}/${id}/kalemler/${kalemId}`)
  },

  // Arizalar
  arizalar(params = {}) {
    return apiClient.get(ARIZALAR, { params })
  },
  arizaOlustur(data) {
    return apiClient.post(ARIZALAR, data)
  },
  ariza(id) {
    return apiClient.get(`${ARIZALAR}/${id}`)
  },
  arizaDurumGuncelle(id, data) {
    return apiClient.patch(`${ARIZALAR}/${id}/durum`, data)
  },
  arizaBakimEmriOlustur(id) {
    return apiClient.post(`${ARIZALAR}/${id}/bakim-emri`)
  },

  // Atama listesi
  kullanicilar() {
    return apiClient.get(`${TABAN}/kullanicilar`)
  }
}
