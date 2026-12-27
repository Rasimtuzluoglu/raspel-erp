import { apiClient } from '../client.js'

/** Bilgi Bankasi / Wiki makale uclari. */
const TABAN = '/bilgi'

export const bilgiAPI = {
  makaleler(params = {}) {
    return apiClient.get(`${TABAN}/makaleler`, { params })
  },
  makale(id) {
    return apiClient.get(`${TABAN}/makaleler/${id}`)
  },
  makaleOlustur(data) {
    return apiClient.post(`${TABAN}/makaleler`, data)
  },
  makaleGuncelle(id, data) {
    return apiClient.put(`${TABAN}/makaleler/${id}`, data)
  },
  makaleSil(id) {
    return apiClient.delete(`${TABAN}/makaleler/${id}`)
  }
}
