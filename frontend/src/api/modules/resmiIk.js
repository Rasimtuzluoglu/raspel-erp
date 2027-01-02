import { apiClient } from '../client.js'

/**
 * Resmî İK bildirim API'si (SGK işe giriş/çıkış, aylık e-Bildirge, İŞKUR).
 * Doğrudan SGK/İŞKUR entegrasyonu değildir; e-Devlet üzerinden manuel gönderim
 * öncesi hazırlık, çıktı ve durum/dosya takibi sağlar.
 */
export const resmiIkAPI = {
  ayarGetir() {
    return apiClient.get('/resmi-ik/ayar')
  },
  ayarKaydet(data) {
    return apiClient.put('/resmi-ik/ayar', data)
  },
  ozet() {
    return apiClient.get('/resmi-ik/ozet')
  },
  bildirimler(params = {}) {
    return apiClient.get('/resmi-ik/bildirimler', { params })
  },
  bildirimOlustur(data) {
    return apiClient.post('/resmi-ik/bildirimler', data)
  },
  bildirimGuncelle(id, data) {
    return apiClient.put(`/resmi-ik/bildirimler/${id}`, data)
  },
  bildirimSil(id) {
    return apiClient.delete(`/resmi-ik/bildirimler/${id}`)
  },
  durumGuncelle(id, data) {
    return apiClient.post(`/resmi-ik/bildirimler/${id}/durum`, data)
  },
  dosyaYukle(id, file) {
    const formData = new FormData()
    formData.append('file', file)
    return apiClient.post(`/resmi-ik/bildirimler/${id}/dosya`, formData, {
      headers: { 'Content-Type': 'multipart/form-data' }
    })
  },
  dosyaIndir(id) {
    return apiClient.get(`/resmi-ik/bildirimler/${id}/dosya`, { responseType: 'blob' })
  },
  taslaklariTamamla() {
    return apiClient.post('/resmi-ik/taslaklari-tamamla')
  },
  ebildirgeMutabakat(donem, altTur = 'ASIL') {
    return apiClient.get(`/resmi-ik/ebildirge/${encodeURIComponent(donem)}/mutabakat`, {
      params: { altTur }
    })
  },
  ebildirgeOlustur(donem, altTur = 'ASIL') {
    return apiClient.post(`/resmi-ik/ebildirge/${encodeURIComponent(donem)}/olustur`, null, {
      params: { altTur }
    })
  },
  ebildirgeDisaAktar(donem, altTur = 'ASIL', format = 'csv') {
    return apiClient.get(`/resmi-ik/ebildirge/${encodeURIComponent(donem)}/disa-aktar`, {
      params: { altTur, format },
      responseType: 'blob'
    })
  }
}
