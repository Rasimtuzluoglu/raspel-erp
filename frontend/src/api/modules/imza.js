import { apiClient } from '../client.js'

/**
 * Dijital Imza uclari: imza zarflari (TASLAK -> GONDERILDI -> TAMAMLANDI /
 * IPTAL / REDDEDILDI) ve public katilimci uclari (`/imza/:token`).
 *
 * Public uclar oturum gerektirmez; hata durumunda backend 400/404 doner.
 * Global toast/yonlendirme gurultusu olmasin diye `meta.sessiz` ile
 * isaretlenir ve hata ekranda yerel olarak gosterilir.
 */
const TABAN = '/imzalar'
const UZUN_TIMEOUT = 300000

const sessizGet = (url, config = {}) => apiClient.get(url, { ...config, meta: { sessiz: true } })
const sessizPost = (url, data) => apiClient.post(url, data, { meta: { sessiz: true } })

export const imzaAPI = {
  // Ozet / KPI
  ozet() {
    return apiClient.get(`${TABAN}/ozet`)
  },

  // Zarflar (yonetim)
  zarflar(params = {}) {
    return apiClient.get(`${TABAN}/zarflar`, { params })
  },
  zarfOlustur(data) {
    return apiClient.post(`${TABAN}/zarflar`, data)
  },
  zarf(id) {
    return apiClient.get(`${TABAN}/zarflar/${id}`)
  },
  zarfGuncelle(id, data) {
    return apiClient.put(`${TABAN}/zarflar/${id}`, data)
  },
  zarfSil(id) {
    return apiClient.delete(`${TABAN}/zarflar/${id}`)
  },
  gonder(id) {
    return apiClient.post(`${TABAN}/zarflar/${id}/gonder`)
  },
  iptal(id) {
    return apiClient.post(`${TABAN}/zarflar/${id}/iptal`)
  },

  // Public katilimci uclari (token ile)
  publicZarf(token) {
    return sessizGet(`${TABAN}/public/${encodeURIComponent(token)}`)
  },
  publicBelge(token) {
    return sessizGet(`${TABAN}/public/${encodeURIComponent(token)}/belge`, {
      responseType: 'blob',
      timeout: UZUN_TIMEOUT
    })
  },
  publicImzala(token, data) {
    return sessizPost(`${TABAN}/public/${encodeURIComponent(token)}/imzala`, data)
  },
  publicReddet(token, neden) {
    return sessizPost(`${TABAN}/public/${encodeURIComponent(token)}/reddet`, { neden })
  }
}
