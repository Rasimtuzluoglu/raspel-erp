import { apiClient } from '../client.js'

/**
 * Yardim Masasi (destek talepleri, SLA, hazir yanitlar) + Canli Destek
 * (web sohbet oturumlari, widget ayari) uclari.
 *
 * Public uclar (portal token / widgetKey) oturum gerektirmez; hata durumunda
 * backend 400/404 doner. Global toast/yonlendirme gurultusu olmasin diye
 * `meta.sessiz` ile isaretlenir ve hata ekranlarda yerel olarak gosterilir.
 */
const DESTEK = '/destek'
const CANLI = '/canli-destek'

const publicGet = (url) => apiClient.get(url, { meta: { sessiz: true } })
const publicPost = (url, data) => apiClient.post(url, data, { meta: { sessiz: true } })

export const destekAPI = {
  // Ozet / KPI
  ozet() {
    return apiClient.get(`${DESTEK}/ozet`)
  },

  // Talepler
  talepler(params = {}) {
    return apiClient.get(`${DESTEK}/talepler`, { params })
  },
  talep(id) {
    return apiClient.get(`${DESTEK}/talepler/${id}`)
  },
  talepOlustur(data) {
    return apiClient.post(`${DESTEK}/talepler`, data)
  },
  talepGuncelle(id, data) {
    return apiClient.patch(`${DESTEK}/talepler/${id}`, data)
  },
  mesajGonder(id, data) {
    return apiClient.post(`${DESTEK}/talepler/${id}/mesaj`, data)
  },

  // Tanimlar
  kullanicilar() {
    return apiClient.get(`${DESTEK}/kullanicilar`)
  },
  slaAyarlari() {
    return apiClient.get(`${DESTEK}/sla`)
  },
  slaGuncelle(liste) {
    return apiClient.put(`${DESTEK}/sla`, liste)
  },
  hazirYanitlar() {
    return apiClient.get(`${DESTEK}/hazir-yanitlar`)
  },
  hazirYanitOlustur(data) {
    return apiClient.post(`${DESTEK}/hazir-yanitlar`, data)
  },
  hazirYanitSil(id) {
    return apiClient.delete(`${DESTEK}/hazir-yanitlar/${id}`)
  },

  // Public musteri portali
  portalTalep(token) {
    return publicGet(`${DESTEK}/public/talep/${encodeURIComponent(token)}`)
  },
  portalMesajGonder(token, icerik) {
    return publicPost(`${DESTEK}/public/talep/${encodeURIComponent(token)}/mesaj`, { icerik })
  }
}

export const canliDestekAPI = {
  // Ajan tarafi
  oturumlar(params = {}) {
    return apiClient.get(`${CANLI}/oturumlar`, { params })
  },
  oturum(id) {
    return apiClient.get(`${CANLI}/oturumlar/${id}`)
  },
  mesajGonder(id, icerik) {
    return apiClient.post(`${CANLI}/oturumlar/${id}/mesaj`, { icerik })
  },
  kapat(id) {
    return apiClient.post(`${CANLI}/oturumlar/${id}/kapat`)
  },

  // Widget ayari
  ayar() {
    return apiClient.get(`${CANLI}/ayar`)
  },
  ayarGuncelle(data) {
    return apiClient.put(`${CANLI}/ayar`, data)
  },
  anahtarYenile() {
    return apiClient.post(`${CANLI}/ayar/anahtar-yenile`)
  },

  // Public ziyaretci uclari
  oturumBaslat(data) {
    return publicPost(`${CANLI}/public/oturum`, data)
  },
  oturumDurum(token) {
    return publicGet(`${CANLI}/public/oturum/${encodeURIComponent(token)}`)
  },
  publicMesajGonder(token, icerik) {
    return publicPost(`${CANLI}/public/oturum/${encodeURIComponent(token)}/mesaj`, { icerik })
  }
}
