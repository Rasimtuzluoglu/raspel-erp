import { apiClient } from '../client.js'

const TABAN = '/finans-zekasi'

export const finansZekasiAPI = {
  pozisyon(params = {}) {
    return apiClient.get(`${TABAN}/pozisyon`, { params })
  },
  projeksiyon(params = {}) {
    return apiClient.get(`${TABAN}/projeksiyon`, { params })
  },
  tahsilatSkorlari() {
    return apiClient.get(`${TABAN}/tahsilat-skorlari`)
  },
  riskOzeti() {
    return apiClient.get(`${TABAN}/risk-ozeti`)
  },
  musteriPerformansi(cariId) {
    return apiClient.get(`${TABAN}/musteri-performansi/${cariId}`)
  },
  transferler(durum) {
    return apiClient.get(`${TABAN}/transferler`, {
      params: durum ? { durum } : {}
    })
  },
  transferOlustur(data) {
    return apiClient.post(`${TABAN}/transferler`, data)
  },
  transferKarar(id, data) {
    return apiClient.post(`${TABAN}/transferler/${id}/karar`, data)
  },
  transferIptal(id) {
    return apiClient.post(`${TABAN}/transferler/${id}/iptal`)
  },
  posKurallari() {
    return apiClient.get(`${TABAN}/pos-kurallari`)
  },
  posKuraliKaydet(data) {
    return apiClient.post(`${TABAN}/pos-kurallari`, data)
  },
  posKuraliSil(id) {
    return apiClient.delete(`${TABAN}/pos-kurallari/${id}`)
  },
  posKomisyonHesapla(data) {
    return apiClient.post(`${TABAN}/pos-komisyon-hesapla`, data)
  },
  planKalemleri() {
    return apiClient.get(`${TABAN}/plan-kalemleri`)
  },
  planKalemiKaydet(data) {
    return apiClient.post(`${TABAN}/plan-kalemleri`, data)
  },
  planKalemiSil(id) {
    return apiClient.delete(`${TABAN}/plan-kalemleri/${id}`)
  },
  butceKarsilastirma(params = {}) {
    return apiClient.get(`${TABAN}/butce-karsilastirma`, { params })
  },
  krediDurumu(cariId) {
    return apiClient.get(`${TABAN}/kredi-durumu/${cariId}`)
  },
  krediIstekleri(durum) {
    return apiClient.get(`${TABAN}/kredi-istekleri`, {
      params: durum ? { durum } : {}
    })
  },
  krediIstegiOlustur(data) {
    return apiClient.post(`${TABAN}/kredi-istekleri`, data)
  },
  krediIstegiKarar(id, data) {
    return apiClient.post(`${TABAN}/kredi-istekleri/${id}/karar`, data)
  },
  mutabakatOzeti(bankaId) {
    return apiClient.get(`${TABAN}/mutabakat-ozeti`, { params: { bankaId } })
  }
}
