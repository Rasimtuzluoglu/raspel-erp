import { apiClient } from '../client.js'

const TABAN = '/sistem'

const kodla = (deger) => encodeURIComponent(String(deger ?? ''))

/**
 * Sistem Merkezi - Denetim (Audit Explorer) uclari.
 */
export const sistemAuditAPI = {
  olaylar(params = {}) {
    return apiClient.get(`${TABAN}/audit`, { params })
  },
  olay(id) {
    return apiClient.get(`${TABAN}/audit/${kodla(id)}`)
  },
  iz(correlationId) {
    return apiClient.get(`${TABAN}/audit/iz/${kodla(correlationId)}`)
  },
  kayit(varlikTuru, varlikId) {
    return apiClient.get(`${TABAN}/audit/kayit/${kodla(varlikTuru)}/${kodla(varlikId)}`)
  },
  degisiklikler(params = {}) {
    return apiClient.get(`${TABAN}/audit/degisiklikler`, { params })
  },
  zincirDogrula() {
    return apiClient.get(`${TABAN}/audit/zincir-dogrula`)
  },
  kullanicilar() {
    return apiClient.get(`${TABAN}/kullanicilar`)
  },
  islemTipleri() {
    return apiClient.get('/audit-log/islem-tipleri')
  },
  entityListesi() {
    return apiClient.get('/audit-log/entity-listesi')
  }
}

/**
 * Sistem Merkezi - Oturumlar, cihazlar, IP gecmisi ve yetki simulasyonu.
 */
export const sistemGuvenlikAPI = {
  oturumlar(params = {}) {
    return apiClient.get(`${TABAN}/oturumlar`, { params })
  },
  oturumSonlandir(jti) {
    return apiClient.delete(`${TABAN}/oturumlar/${kodla(jti)}`)
  },
  cihazlar(params = {}) {
    return apiClient.get(`${TABAN}/cihazlar`, { params })
  },
  cihazGuncelle(id, data) {
    return apiClient.put(`${TABAN}/cihazlar/${kodla(id)}`, data)
  },
  ipGecmisi(params = {}) {
    return apiClient.get(`${TABAN}/ip-gecmisi`, { params })
  },
  yetkiSimulasyonu(params = {}) {
    return apiClient.get(`${TABAN}/yetki-simulasyonu`, { params })
  }
}

/**
 * Sistem Merkezi - Kritik islem ikinci onay akisi.
 */
export const islemOnayAPI = {
  politikalar() {
    return apiClient.get(`${TABAN}/islem-onay/politikalar`)
  },
  politikaKaydet(data) {
    return apiClient.post(`${TABAN}/islem-onay/politikalar`, data)
  },
  politikaSil(id) {
    return apiClient.delete(`${TABAN}/islem-onay/politikalar/${kodla(id)}`)
  },
  talepler(params = {}) {
    return apiClient.get(`${TABAN}/islem-onay/talepler`, { params })
  },
  benimBekleyenler() {
    return apiClient.get(`${TABAN}/islem-onay/benim-bekleyenler`)
  },
  talepOlustur(data) {
    return apiClient.post(`${TABAN}/islem-onay/talepler`, data)
  },
  onayla(id, data = {}) {
    return apiClient.post(`${TABAN}/islem-onay/talepler/${kodla(id)}/onayla`, data)
  },
  reddet(id, data) {
    return apiClient.post(`${TABAN}/islem-onay/talepler/${kodla(id)}/reddet`, data)
  },
  iptal(id) {
    return apiClient.post(`${TABAN}/islem-onay/talepler/${kodla(id)}/iptal`)
  }
}

/**
 * Sistem Merkezi - Supheli islem kurallari ve uyarilari.
 */
export const sistemRiskAPI = {
  kurallar() {
    return apiClient.get(`${TABAN}/risk/kurallar`)
  },
  kuralKaydet(data) {
    return apiClient.post(`${TABAN}/risk/kurallar`, data)
  },
  uyarilar(params = {}) {
    return apiClient.get(`${TABAN}/risk/uyarilar`, { params })
  },
  uyariGuncelle(id, data) {
    return apiClient.put(`${TABAN}/risk/uyarilar/${kodla(id)}`, data)
  },
  tara() {
    return apiClient.post(`${TABAN}/risk/tara`)
  },
  ozet() {
    return apiClient.get(`${TABAN}/risk/ozet`)
  }
}

/**
 * Sistem Merkezi - Saglik izleme.
 */
export const sistemSaglikAPI = {
  durum() {
    return apiClient.get(`${TABAN}/saglik`)
  },
  gecmis(saat = 24) {
    return apiClient.get(`${TABAN}/saglik/gecmis`, { params: { saat } })
  },
  snapshot() {
    return apiClient.post(`${TABAN}/saglik/snapshot`)
  }
}

/**
 * Sistem Merkezi - Hata Merkezi (gruplanmis backend/frontend/job hatalari).
 */
export const sistemHataAPI = {
  liste(params = {}) {
    return apiClient.get(`${TABAN}/hatalar`, { params })
  },
  ozet() {
    return apiClient.get(`${TABAN}/hatalar/ozet`)
  },
  detay(id) {
    return apiClient.get(`${TABAN}/hatalar/${kodla(id)}`)
  },
  guncelle(id, data) {
    return apiClient.put(`${TABAN}/hatalar/${kodla(id)}`, data)
  }
}

/**
 * Sistem Merkezi - Yedekleme (platform yoneticisi gerektirir).
 */
export const sistemYedeklemeAPI = {
  ozet() {
    return apiClient.get(`${TABAN}/yedekleme/ozet`)
  },
  gecmis() {
    return apiClient.get(`${TABAN}/yedekleme/gecmis`)
  },
  manuel(type = 'DAILY') {
    return apiClient.post(`${TABAN}/yedekleme/manuel`, null, { params: { type } })
  },
  dogrula() {
    return apiClient.post(`${TABAN}/yedekleme/dogrula`)
  },
  tatbikat(filename) {
    return apiClient.post(`${TABAN}/yedekleme/tatbikat`, null, {
      params: filename ? { filename } : {}
    })
  },
  restore(filename, data) {
    return apiClient.post(`${TABAN}/yedekleme/restore/${kodla(filename)}`, data)
  },
  sil(filename) {
    return apiClient.delete(`${TABAN}/yedekleme/${kodla(filename)}`)
  },
  indir(filename) {
    return apiClient.get(`${TABAN}/yedekleme/indir/${kodla(filename)}`, { responseType: 'blob' })
  },
  cloudConfig() {
    return apiClient.get(`${TABAN}/yedekleme/cloud-config`)
  },
  cloudConfigKaydet(data) {
    return apiClient.post(`${TABAN}/yedekleme/cloud-config`, data)
  },
  cloudSync(filename) {
    return apiClient.post(`${TABAN}/yedekleme/cloud-sync`, null, {
      params: filename ? { filename } : {}
    })
  }
}

/**
 * Sistem Merkezi - Surum gecmisi ve guncelleme kontrolu.
 */
export const sistemGuncellemeAPI = {
  surumGecmisi() {
    return apiClient.get(`${TABAN}/surum-gecmisi`)
  },
  guncelleme() {
    return apiClient.get(`${TABAN}/guncelleme`)
  }
}
