import { apiClient } from '../client.js'

/**
 * Ozel Alanlar / Form Duzeni uclari: ozet, varlik turleri, alan tanimlari,
 * kayit degerleri ve varlik turu bazli form duzeni.
 */
const TABAN = '/ozel-alanlar'

export const ozelAlanlarAPI = {
  // Ozet / KPI
  ozet() {
    return apiClient.get(`${TABAN}/ozet`)
  },

  // Varlik turleri (CARI, STOK, ...)
  varlikTurleri() {
    return apiClient.get(`${TABAN}/varlik-turleri`)
  },

  // Alan tanimlari (sayfalama yok)
  alanlar(params = {}) {
    return apiClient.get(`${TABAN}/alanlar`, { params })
  },
  alanOlustur(data) {
    return apiClient.post(`${TABAN}/alanlar`, data)
  },
  alanGuncelle(id, data) {
    return apiClient.put(`${TABAN}/alanlar/${id}`, data)
  },
  alanSil(id) {
    return apiClient.delete(`${TABAN}/alanlar/${id}`)
  },

  // Kayit degerleri
  degerler(params = {}) {
    return apiClient.get(`${TABAN}/degerler`, { params })
  },
  degerlerKaydet(data) {
    return apiClient.put(`${TABAN}/degerler`, data)
  },

  // Form duzeni
  formDuzeni(params = {}) {
    return apiClient.get(`${TABAN}/form-duzeni`, { params })
  },
  formDuzeniKaydet(data) {
    return apiClient.put(`${TABAN}/form-duzeni`, data)
  },
  formDuzeniSifirla(varlikTuru) {
    return apiClient.delete(`${TABAN}/form-duzeni`, { params: { varlikTuru } })
  }
}
