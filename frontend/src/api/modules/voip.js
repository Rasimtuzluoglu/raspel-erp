import { apiClient } from '../client.js'

/**
 * Cagri merkezi / VoIP uclari: ozet, ayar, aramalar, gelen bekleyen
 * aramalar, kullanici ve cari secenekleri.
 */
const TABAN = '/voip'

export const voipAPI = {
  // Ozet / KPI
  ozet() {
    return apiClient.get(`${TABAN}/ozet`)
  },

  // Ayar
  ayar() {
    return apiClient.get(`${TABAN}/ayar`)
  },
  ayarGuncelle(data) {
    return apiClient.put(`${TABAN}/ayar`, data)
  },

  // Cagri kayitlari
  aramalar(params = {}) {
    return apiClient.get(`${TABAN}/aramalar`, { params })
  },
  arama(id) {
    return apiClient.get(`${TABAN}/aramalar/${id}`)
  },
  aramaOlustur(data) {
    return apiClient.post(`${TABAN}/aramalar`, data)
  },
  aramaDurumGuncelle(id, data) {
    return apiClient.patch(`${TABAN}/aramalar/${id}/durum`, data)
  },
  aramaNotGuncelle(id, data) {
    return apiClient.put(`${TABAN}/aramalar/${id}/not`, data)
  },

  // Gelen bekleyen aramalar (polling)
  gelenBekleyen() {
    return apiClient.get(`${TABAN}/gelen-bekleyen`)
  },

  // Secenek listeleri
  kullanicilar() {
    return apiClient.get(`${TABAN}/kullanicilar`)
  },
  cariler(params = {}) {
    return apiClient.get(`${TABAN}/cariler`, { params })
  }
}
