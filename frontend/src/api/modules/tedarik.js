import { apiClient } from '../client.js'

/**
 * Tedarik Merkezi uclari: RFQ (teklif talebi) akisi, tedarikci teklif
 * karsilastirma, cerceve anlasmalar, 3'lu eslestirme ve tedarikci puanlari.
 *
 * Public teklif uclari token ile oturumsuz calisir; hata durumunda backend
 * 400/404 doner. Global toast/yonlendirme gurultusu olmasin diye `meta.sessiz`
 * ile isaretlenir ve hata ekranlarda yerel olarak gosterilir.
 */
const TABAN = '/tedarik'
const RFQ = `${TABAN}/rfq`
const CERCEVE = `${TABAN}/cerceve-anlasmalar`
const PUBLIC_TEKLIF = `${TABAN}/public/teklif`

const publicGet = (url) => apiClient.get(url, { meta: { sessiz: true } })
const publicPost = (url, data) => apiClient.post(url, data, { meta: { sessiz: true } })

export const tedarikAPI = {
  // Cari / tedarikci arama
  cariler(params = {}) {
    return apiClient.get(`${TABAN}/cariler`, { params })
  },

  // RFQ
  rfqOzet() {
    return apiClient.get(`${RFQ}/ozet`)
  },
  rfqListe(params = {}) {
    return apiClient.get(RFQ, { params })
  },
  rfqOlustur(data) {
    return apiClient.post(RFQ, data)
  },
  rfqDetay(id) {
    return apiClient.get(`${RFQ}/${id}`)
  },
  rfqGuncelle(id, data) {
    return apiClient.put(`${RFQ}/${id}`, data)
  },
  rfqSil(id) {
    return apiClient.delete(`${RFQ}/${id}`)
  },
  rfqGonder(id) {
    return apiClient.post(`${RFQ}/${id}/gonder`)
  },
  rfqIptal(id) {
    return apiClient.post(`${RFQ}/${id}/iptal`)
  },
  rfqTeklifSec(id, data) {
    return apiClient.post(`${RFQ}/${id}/teklif-sec`, data)
  },
  rfqSipariseDonustur(id, data = {}) {
    return apiClient.post(`${RFQ}/${id}/siparise-donustur`, data)
  },

  // Public tedarikci teklif sayfasi
  publicTeklif(token) {
    return publicGet(`${PUBLIC_TEKLIF}/${encodeURIComponent(token)}`)
  },
  publicTeklifGonder(token, data) {
    return publicPost(`${PUBLIC_TEKLIF}/${encodeURIComponent(token)}`, data)
  },

  // Cerceve anlasmalar
  cerceveAnlasmalar(params = {}) {
    return apiClient.get(CERCEVE, { params })
  },
  cerceveAnlasmaOlustur(data) {
    return apiClient.post(CERCEVE, data)
  },
  cerceveAnlasma(id) {
    return apiClient.get(`${CERCEVE}/${id}`)
  },
  cerceveAnlasmaGuncelle(id, data) {
    return apiClient.put(`${CERCEVE}/${id}`, data)
  },
  cerceveAnlasmaSil(id) {
    return apiClient.delete(`${CERCEVE}/${id}`)
  },
  cerceveKullanimEkle(id, kalemId, data) {
    return apiClient.post(`${CERCEVE}/${id}/kalemler/${kalemId}/kullanim`, data)
  },

  // 3'lu eslestirme
  eslesmeOzet() {
    return apiClient.get(`${TABAN}/eslesme/ozet`)
  },
  eslesmeler(params = {}) {
    return apiClient.get(`${TABAN}/eslesme`, { params })
  },

  // Tedarikci puanlari
  tedarikciler(params = {}) {
    return apiClient.get(`${TABAN}/tedarikciler`, { params })
  },
  tedarikciPuanlari(params = {}) {
    return apiClient.get(`${TABAN}/tedarikci-puanlari`, { params })
  },
  tedarikciPuanOlustur(data) {
    return apiClient.post(`${TABAN}/tedarikci-puanlari`, data)
  }
}
