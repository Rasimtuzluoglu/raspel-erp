import { apiClient } from '../client.js'

/**
 * Ise Alim (ATS) uclari: ozet, ilanlar, basvurular, mulakatlar, teklifler,
 * ise alma ve kullanici listesi.
 */
const TABAN = '/ise-alim'

export const iseAlimAPI = {
  // Ozet / KPI
  ozet() {
    return apiClient.get(`${TABAN}/ozet`)
  },

  // Ilanlar
  ilanlar(params = {}) {
    return apiClient.get(`${TABAN}/ilanlar`, { params })
  },
  ilan(id) {
    return apiClient.get(`${TABAN}/ilanlar/${id}`)
  },
  ilanOlustur(data) {
    return apiClient.post(`${TABAN}/ilanlar`, data)
  },
  ilanGuncelle(id, data) {
    return apiClient.put(`${TABAN}/ilanlar/${id}`, data)
  },
  ilanDurumGuncelle(id, data) {
    return apiClient.patch(`${TABAN}/ilanlar/${id}/durum`, data)
  },
  ilanSil(id) {
    return apiClient.delete(`${TABAN}/ilanlar/${id}`)
  },

  // Basvurular
  basvurular(params = {}) {
    return apiClient.get(`${TABAN}/basvurular`, { params })
  },
  basvuru(id) {
    return apiClient.get(`${TABAN}/basvurular/${id}`)
  },
  basvuruOlustur(data) {
    return apiClient.post(`${TABAN}/basvurular`, data)
  },
  basvuruGuncelle(id, data) {
    return apiClient.put(`${TABAN}/basvurular/${id}`, data)
  },
  basvuruDurumGuncelle(id, data) {
    return apiClient.patch(`${TABAN}/basvurular/${id}/durum`, data)
  },

  // Mulakatlar
  mulakatOlustur(basvuruId, data) {
    return apiClient.post(`${TABAN}/basvurular/${basvuruId}/mulakatlar`, data)
  },
  mulakatGuncelle(id, data) {
    return apiClient.patch(`${TABAN}/mulakatlar/${id}`, data)
  },
  mulakatSil(id) {
    return apiClient.delete(`${TABAN}/mulakatlar/${id}`)
  },

  // Teklifler
  teklifOlustur(basvuruId, data) {
    return apiClient.post(`${TABAN}/basvurular/${basvuruId}/teklif`, data)
  },
  teklifGuncelle(id, data) {
    return apiClient.put(`${TABAN}/teklifler/${id}`, data)
  },
  teklifDurumGuncelle(id, data) {
    return apiClient.patch(`${TABAN}/teklifler/${id}/durum`, data)
  },

  // Ise alma
  iseAl(basvuruId, data) {
    return apiClient.post(`${TABAN}/basvurular/${basvuruId}/ise-al`, data)
  },

  // Kullanicilar (mulakatci secimi)
  kullanicilar() {
    return apiClient.get(`${TABAN}/kullanicilar`)
  }
}
