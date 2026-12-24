import { apiClient } from '../client.js'

const TABAN = '/calisma'

export const calismaAPI = {
  // Kullanici / departman
  ben() {
    return apiClient.get(`${TABAN}/ben`)
  },
  kullanicilar() {
    return apiClient.get(`${TABAN}/kullanicilar`)
  },
  departmanlar() {
    return apiClient.get(`${TABAN}/departmanlar`)
  },
  departmanOlustur(data) {
    return apiClient.post(`${TABAN}/departmanlar`, data)
  },
  departmanGuncelle(id, data) {
    return apiClient.put(`${TABAN}/departmanlar/${id}`, data)
  },
  departmanSil(id) {
    return apiClient.delete(`${TABAN}/departmanlar/${id}`)
  },

  // Gorevler
  gorevler(params = {}) {
    return apiClient.get(`${TABAN}/gorevler`, { params })
  },
  gorev(id) {
    return apiClient.get(`${TABAN}/gorevler/${id}`)
  },
  gorevOlustur(data) {
    return apiClient.post(`${TABAN}/gorevler`, data)
  },
  topluGorevOlustur(data) {
    return apiClient.post(`${TABAN}/gorevler/toplu`, data)
  },
  gorevGuncelle(id, data) {
    return apiClient.put(`${TABAN}/gorevler/${id}`, data)
  },
  gorevSil(id) {
    return apiClient.delete(`${TABAN}/gorevler/${id}`)
  },
  durumDegistir(id, durum) {
    return apiClient.put(`${TABAN}/gorevler/${id}/durum`, { durum })
  },
  onayaGonder(id) {
    return apiClient.post(`${TABAN}/gorevler/${id}/onaya-gonder`)
  },
  onayla(id, gerekce = '') {
    return apiClient.post(`${TABAN}/gorevler/${id}/onayla`, { gerekce })
  },
  reddet(id, gerekce) {
    return apiClient.post(`${TABAN}/gorevler/${id}/reddet`, { gerekce })
  },
  yenidenAc(id, gerekce = '') {
    return apiClient.post(`${TABAN}/gorevler/${id}/yeniden-ac`, { gerekce })
  },
  atamaGuncelle(id, data) {
    return apiClient.put(`${TABAN}/gorevler/${id}/atama`, data)
  },
  altGorevOlustur(id, data) {
    return apiClient.post(`${TABAN}/gorevler/${id}/alt-gorevler`, data)
  },

  // Onaylar
  onaylar() {
    return apiClient.get(`${TABAN}/onaylar`)
  },

  // Kontrol maddeleri
  kontrolMaddeleri(id) {
    return apiClient.get(`${TABAN}/gorevler/${id}/kontrol-maddeleri`)
  },
  kontrolMaddesiEkle(id, data) {
    return apiClient.post(`${TABAN}/gorevler/${id}/kontrol-maddeleri`, data)
  },
  kontrolMaddesiGuncelle(id, maddeId, data) {
    return apiClient.put(`${TABAN}/gorevler/${id}/kontrol-maddeleri/${maddeId}`, data)
  },
  kontrolMaddesiSil(id, maddeId) {
    return apiClient.delete(`${TABAN}/gorevler/${id}/kontrol-maddeleri/${maddeId}`)
  },

  // Bagimliliklar
  bagimlilikEkle(id, oncesiGorevId) {
    return apiClient.post(`${TABAN}/gorevler/${id}/bagimliliklar`, { oncesiGorevId })
  },
  bagimlilikSil(id, bagimlilikId) {
    return apiClient.delete(`${TABAN}/gorevler/${id}/bagimliliklar/${bagimlilikId}`)
  },

  // Yorumlar
  yorumlar(id) {
    return apiClient.get(`${TABAN}/gorevler/${id}/yorumlar`)
  },
  yorumEkle(id, icerik) {
    return apiClient.post(`${TABAN}/gorevler/${id}/yorumlar`, { icerik })
  },
  yorumGuncelle(id, yorumId, icerik) {
    return apiClient.put(`${TABAN}/gorevler/${id}/yorumlar/${yorumId}`, { icerik })
  },
  yorumSil(id, yorumId) {
    return apiClient.delete(`${TABAN}/gorevler/${id}/yorumlar/${yorumId}`)
  },

  // Ekler
  ekler(id) {
    return apiClient.get(`${TABAN}/gorevler/${id}/ekler`)
  },
  ekYukle(id, dosya) {
    const form = new FormData()
    form.append('dosya', dosya)
    return apiClient.post(`${TABAN}/gorevler/${id}/ekler`, form, {
      headers: { 'Content-Type': 'multipart/form-data' }
    })
  },
  ekIndir(id, ekId) {
    return apiClient.get(`${TABAN}/gorevler/${id}/ekler/${ekId}/indir`, {
      responseType: 'blob'
    })
  },
  ekSil(id, ekId) {
    return apiClient.delete(`${TABAN}/gorevler/${id}/ekler/${ekId}`)
  },

  // Gecmis
  gecmis(id) {
    return apiClient.get(`${TABAN}/gorevler/${id}/gecmis`)
  },

  // Ozet ve gorunumler
  ozet() {
    return apiClient.get(`${TABAN}/ozet`)
  },
  kanban(params = {}) {
    return apiClient.get(`${TABAN}/gorunum/kanban`, { params })
  },
  takvim(params = {}) {
    return apiClient.get(`${TABAN}/gorunum/takvim`, { params })
  },
  gantt(params = {}) {
    return apiClient.get(`${TABAN}/gorunum/gantt`, { params })
  },
  isYuku() {
    return apiClient.get(`${TABAN}/is-yuku`)
  },
  performans(params = {}) {
    return apiClient.get(`${TABAN}/performans`, { params })
  },

  // Sohbet entegrasyonu
  sohbettenGorev(mesajId, data) {
    return apiClient.post(`${TABAN}/sohbet/mesajlar/${mesajId}/gorev`, data)
  },
  gorevSohbetOdasi(id) {
    return apiClient.post(`${TABAN}/gorevler/${id}/sohbet-odasi`)
  }
}
