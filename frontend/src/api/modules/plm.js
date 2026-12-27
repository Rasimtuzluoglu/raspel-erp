import { apiClient } from '../client.js'

/**
 * PLM (Urun Yasam Dongusu) uclari: ozet, urun listesi, urun revizyonlari
 * (BOM), degisiklik talepleri (ECR/ECO), teknik dokumanlar ve versiyon gecmisi.
 */
const TABAN = '/plm'
const REVIZYONLAR = `${TABAN}/revizyonlar`
const TALEPLER = `${TABAN}/talepler`
const DOKUMANLAR = `${TABAN}/dokumanlar`

export const plmAPI = {
  // Ozet / KPI
  ozet() {
    return apiClient.get(`${TABAN}/ozet`)
  },

  // Urun listesi (Select aramasi)
  urunler(params = {}) {
    return apiClient.get(`${TABAN}/urunler`, { params })
  },

  // Urun revizyonlari
  revizyonlar(params = {}) {
    return apiClient.get(REVIZYONLAR, { params })
  },
  revizyonOlustur(data) {
    return apiClient.post(REVIZYONLAR, data)
  },
  revizyon(id) {
    return apiClient.get(`${REVIZYONLAR}/${id}`)
  },
  revizyonGuncelle(id, data) {
    return apiClient.put(`${REVIZYONLAR}/${id}`, data)
  },
  revizyonDurumGuncelle(id, data) {
    return apiClient.patch(`${REVIZYONLAR}/${id}/durum`, data)
  },

  // Degisiklik talepleri (ECR/ECO)
  talepler(params = {}) {
    return apiClient.get(TALEPLER, { params })
  },
  talepOlustur(data) {
    return apiClient.post(TALEPLER, data)
  },
  talep(id) {
    return apiClient.get(`${TALEPLER}/${id}`)
  },
  talepGuncelle(id, data) {
    return apiClient.put(`${TALEPLER}/${id}`, data)
  },
  talepDurumGuncelle(id, data) {
    return apiClient.patch(`${TALEPLER}/${id}/durum`, data)
  },

  // Teknik dokumanlar
  dokumanlar(params = {}) {
    return apiClient.get(DOKUMANLAR, { params })
  },
  dokumanOlustur(data) {
    return apiClient.post(DOKUMANLAR, data)
  },
  dokuman(id) {
    return apiClient.get(`${DOKUMANLAR}/${id}`)
  },
  dokumanGuncelle(id, data) {
    return apiClient.put(`${DOKUMANLAR}/${id}`, data)
  },
  dokumanDurumGuncelle(id, data) {
    return apiClient.patch(`${DOKUMANLAR}/${id}/durum`, data)
  },
  dokumanYeniVersiyon(id, data) {
    return apiClient.post(`${DOKUMANLAR}/${id}/yeni-versiyon`, data)
  },
  dokumanGecmis(id) {
    return apiClient.get(`${DOKUMANLAR}/${id}/gecmis`)
  },
  dokumanSil(id) {
    return apiClient.delete(`${DOKUMANLAR}/${id}`)
  },

  // Atama listesi
  kullanicilar() {
    return apiClient.get(`${TABAN}/kullanicilar`)
  }
}
