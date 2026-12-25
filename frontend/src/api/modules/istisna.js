import { apiClient } from '../client.js'

const TABAN = '/istisnalar'
const KURAL_TABAN = '/istisna-kurallari'
const ESKALASYON_TABAN = '/istisna-eskalasyon-politikalari'

const kodla = (deger) => encodeURIComponent(String(deger ?? ''))

/**
 * Istisna Yonetim Merkezi - vaka uclari.
 * `config` kabul eden okuma uclari sessiz hata bayragi tasimak icin kullanilir.
 */
export const istisnaAPI = {
  liste(params = {}) {
    return apiClient.get(TABAN, { params })
  },
  ozet(config) {
    return apiClient.get(`${TABAN}/ozet`, config)
  },
  benim(params = {}) {
    return apiClient.get(`${TABAN}/benim`, { params })
  },
  kullanicilar(config) {
    return apiClient.get(`${TABAN}/kullanicilar`, config)
  },
  roller(config) {
    return apiClient.get(`${TABAN}/roller`, config)
  },
  kaynakVakalari(kaynakTuru, kaynakId) {
    return apiClient.get(`${TABAN}/kaynak/${kodla(kaynakTuru)}/${kodla(kaynakId)}`)
  },
  detay(id) {
    return apiClient.get(`${TABAN}/${kodla(id)}`)
  },
  olustur(data) {
    return apiClient.post(TABAN, data)
  },
  guncelle(id, data) {
    return apiClient.put(`${TABAN}/${kodla(id)}`, data)
  },
  ata(id, data) {
    return apiClient.post(`${TABAN}/${kodla(id)}/ata`, data)
  },
  ustlen(id) {
    return apiClient.post(`${TABAN}/${kodla(id)}/ustlen`)
  },
  durum(id, data) {
    return apiClient.post(`${TABAN}/${kodla(id)}/durum`, data)
  },
  yenidenAc(id, data) {
    return apiClient.post(`${TABAN}/${kodla(id)}/yeniden-ac`, data)
  },
  sonTarih(id, data) {
    return apiClient.post(`${TABAN}/${kodla(id)}/son-tarih`, data)
  },
  adimEkle(id, data) {
    return apiClient.post(`${TABAN}/${kodla(id)}/adim`, data)
  },
  adimGuncelle(id, adimId, data) {
    return apiClient.put(`${TABAN}/${kodla(id)}/adim/${kodla(adimId)}`, data)
  },
  yorumEkle(id, data) {
    return apiClient.post(`${TABAN}/${kodla(id)}/yorum`, data)
  },
  tara() {
    return apiClient.post(`${TABAN}/tara`)
  }
}

/** Istisna kurallari (okuma herkese acik yetkili kullaniciya, yazma ISTISNA_ADMIN). */
export const istisnaKuraliAPI = {
  liste(config) {
    return apiClient.get(KURAL_TABAN, config)
  },
  guncelle(id, data) {
    return apiClient.put(`${KURAL_TABAN}/${kodla(id)}`, data)
  }
}

/** Eskalasyon politikalari (ADMIN veya ISTISNA_ADMIN). */
export const istisnaEskalasyonAPI = {
  liste(config) {
    return apiClient.get(ESKALASYON_TABAN, config)
  },
  olustur(data) {
    return apiClient.post(ESKALASYON_TABAN, data)
  },
  guncelle(id, data) {
    return apiClient.put(`${ESKALASYON_TABAN}/${kodla(id)}`, data)
  },
  sil(id) {
    return apiClient.delete(`${ESKALASYON_TABAN}/${kodla(id)}`)
  }
}
