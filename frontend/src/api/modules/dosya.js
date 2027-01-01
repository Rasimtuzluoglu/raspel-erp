import { apiClient } from '../client.js'

export const uploadAPI = {
  uploadSirketLogo(file) {
    const formData = new FormData()
    formData.append('file', file)
    return apiClient.post('/upload/sirket-logo', formData, {
      headers: { 'Content-Type': 'multipart/form-data' }
    })
  },
  foto(file) {
    const formData = new FormData()
    formData.append('file', file)
    return apiClient.post('/upload/foto', formData, {
      headers: { 'Content-Type': 'multipart/form-data' }
    })
  }
}

export const backupAPI = {
  manual(type) {
    return apiClient.post(`/backups/manual?type=${type || 'DAILY'}`)
  },
  list() {
    return apiClient.get('/backups')
  },
  download(filename) {
    return apiClient.get(`/backups/download/${filename}`, { responseType: 'blob' })
  },
  delete(filename) {
    return apiClient.delete(`/backups/${filename}`)
  },
  restore(filename, sifre) {
    return apiClient.post(`/backups/restore/${filename}`, { sifre })
  },
  getSchedule() {
    return apiClient.get('/backups/schedule')
  },
  dogrula() {
    return apiClient.get('/backups/dogrula')
  },
  getCloudConfig() {
    return apiClient.get('/backups/cloud-config')
  },
  saveCloudConfig(data) {
    return apiClient.post('/backups/cloud-config', data)
  },
  syncToCloud(filename) {
    return apiClient.post('/backups/cloud-sync', null, { params: { filename } })
  },
  tatbikat(filename) {
    return apiClient.post('/backups/tatbikat', null, {
      params: filename ? { filename } : {}
    })
  }
}

/**
 * Bulut dosya yedegi (rclone) uclari. Yalnizca ADMIN + platform yoneticisi
 * erisebilir; 403 dondugunde arayuz aciklayici uyari gosterir.
 */
export const dosyaYedekAPI = {
  durum() {
    return apiClient.get('/backups/dosya-yedek')
  },
  kaydet(data) {
    return apiClient.post('/backups/dosya-yedek', data)
  },
  testEt(data) {
    return apiClient.post('/backups/dosya-yedek/test', data)
  },
  calistir() {
    return apiClient.post('/backups/dosya-yedek/run')
  }
}

export const excelAPI = {
  dashboard(params) {
    return apiClient.get('/exports/dashboard', { params, responseType: 'blob' })
  },
  cariHesaplar() {
    return apiClient.get('/exports/cari-hesaplar', { responseType: 'blob' })
  },
  faturalar() {
    return apiClient.get('/exports/faturalar', { responseType: 'blob' })
  },
  irsaliyeler(params) {
    return apiClient.get('/exports/irsaliyeler', { params, responseType: 'blob' })
  },
  hareketler() {
    return apiClient.get('/exports/hareketler', { responseType: 'blob' })
  },
  stoklar() {
    return apiClient.get('/exports/stoklar', { responseType: 'blob' })
  },
  siparisTakip(params) {
    return apiClient.get('/exports/siparis-takip', { params, responseType: 'blob' })
  },
  teslimatlar(params) {
    return apiClient.get('/exports/teslimatlar', { params, responseType: 'blob' })
  },
  personel(params) {
    return apiClient.get('/exports/personel', { params, responseType: 'blob' })
  },
  izinler(params) {
    return apiClient.get('/exports/izinler', { params, responseType: 'blob' })
  },
  puantaj(params) {
    return apiClient.get('/exports/puantaj', { params, responseType: 'blob' })
  },
  vardiyalar(params) {
    return apiClient.get('/exports/vardiyalar', { params, responseType: 'blob' })
  },
  masraflar(params) {
    return apiClient.get('/exports/masraflar', { params, responseType: 'blob' })
  },
  taksitler(params) {
    return apiClient.get('/exports/taksitler', { params, responseType: 'blob' })
  },
  ajanda(params) {
    return apiClient.get('/exports/ajanda', { params, responseType: 'blob' })
  },
  butceler(params) {
    return apiClient.get('/exports/butceler', { params, responseType: 'blob' })
  },
  butceGerceklesen(params) {
    return apiClient.get('/exports/butce-gerceklesen', { params, responseType: 'blob' })
  },
  butceMatris(params) {
    return apiClient.get('/exports/butce-matris', { params, responseType: 'blob' })
  },
  bankalar() {
    return apiClient.get('/exports/bankalar', { responseType: 'blob' })
  },
  kasalar() {
    return apiClient.get('/exports/kasalar', { responseType: 'blob' })
  },
  denetimLog(params) {
    return apiClient.get('/exports/denetim-log', { params, responseType: 'blob' })
  },
  bilanco() {
    return apiClient.get('/exports/bilanco', { responseType: 'blob' })
  },
  karZarar(params) {
    return apiClient.get('/exports/kar-zarar', { params, responseType: 'blob' })
  },
  kdvBeyannameExcel(donem) {
    return apiClient.get('/exports/kdv-beyanname', { params: { donem }, responseType: 'blob' })
  },
  baBsExcel(params) {
    return apiClient.get('/exports/ba-bs', { params, responseType: 'blob' })
  },
  uretimEmirleri(params) {
    return apiClient.get('/exports/uretim-emirleri', { params, responseType: 'blob' })
  },
  uretimReceteler(params) {
    return apiClient.get('/exports/uretim-receteler', { params, responseType: 'blob' })
  },
  gorunum360StokKar(params) {
    return apiClient.get('/exports/gorunum360-stok-kar', { params, responseType: 'blob' })
  },
  gorunum360Calisan() {
    return apiClient.get('/exports/gorunum360-calisan', { responseType: 'blob' })
  },
  gorunum360Segment() {
    return apiClient.get('/exports/gorunum360-segment', { responseType: 'blob' })
  },
  donemler() {
    return apiClient.get('/exports/donemler', { responseType: 'blob' })
  },
  donemKapanislari() {
    return apiClient.get('/exports/donem-kapanislar', { responseType: 'blob' })
  },
  stokSayim(params) {
    return apiClient.get('/exports/stok-sayim', { params, responseType: 'blob' })
  },
  stokSeri(params) {
    return apiClient.get('/exports/stok-seri', { params, responseType: 'blob' })
  },
  anomaliler(params) {
    return apiClient.get('/exports/anomaliler', { params, responseType: 'blob' })
  },
  ipWhitelist() {
    return apiClient.get('/exports/ip-whitelist', { responseType: 'blob' })
  },
  subeler(params) {
    return apiClient.get('/exports/subeler', { params, responseType: 'blob' })
  },
  tahsilatGecmis(params) {
    return apiClient.get('/exports/tahsilat-gecmis', { params, responseType: 'blob' })
  },
  tahsilatYaslandirma(params) {
    return apiClient.get('/exports/tahsilat-yaslandirma', { params, responseType: 'blob' })
  },
  cekSenet(params) {
    return apiClient.get('/exports/cek-senet', { params, responseType: 'blob' })
  },
  onaylar(params) {
    return apiClient.get('/exports/onaylar', { params, responseType: 'blob' })
  }
}

export const importAPI = {
  // Content-Type multipart/form-data zorunlu: apiClient varsayılan olarak
  // application/json gönderir; Axios bu başlıkla FormData'yı JSON'a çevirir
  // (backend multipart beklemez, 500 döner). Tarayıcı adaptörü bu başlığı
  // gönderimden önce kaldırır ve boundary'li multipart'ı kendisi oluşturur.
  stok(file) {
    const formData = new FormData()
    formData.append('file', file)
    return apiClient.post('/import/stok', formData, {
      headers: { 'Content-Type': 'multipart/form-data' }
    })
  },
  cari(file) {
    const formData = new FormData()
    formData.append('file', file)
    return apiClient.post('/import/cari', formData, {
      headers: { 'Content-Type': 'multipart/form-data' }
    })
  },
  alisFatura(file) {
    const formData = new FormData()
    formData.append('file', file)
    return apiClient.post('/import/alis-fatura', formData, {
      headers: { 'Content-Type': 'multipart/form-data' }
    })
  },
  hareket(file) {
    const formData = new FormData()
    formData.append('file', file)
    return apiClient.post('/import/hareket', formData, {
      headers: { 'Content-Type': 'multipart/form-data' }
    })
  }
}

export const pdfAPI = {
  fatura(id) {
    return apiClient.get(`/rapor/fatura/${id}`, { responseType: 'blob' })
  },
  faturaOnizleme(id) {
    return apiClient.get(`/rapor/fatura/${id}/onizleme`, { responseType: 'blob' })
  },
  faturaGorsel(id) {
    return apiClient.get(`/rapor/fatura/${id}/gorsel`, { responseType: 'blob' })
  },
  siparis(id) {
    return apiClient.get(`/rapor/siparis/${id}`, { responseType: 'blob' })
  },
  irsaliye(id) {
    return apiClient.get(`/rapor/irsaliye/${id}`, { responseType: 'blob' })
  }
}

export const belgeAPI = {
  yukle(entityAdi, entityId, file) {
    const formData = new FormData()
    formData.append('file', file)
    formData.append('entityAdi', entityAdi)
    formData.append('entityId', entityId)
    return apiClient.post('/belgeler/yukle', formData, { headers: { 'Content-Type': 'multipart/form-data' } })
  },
  tumBelgeler(params, config = {}) {
    return apiClient.get('/belgeler', { ...config, params })
  },
  kayitBelgeleri(entityAdi, entityId) {
    return apiClient.get(`/belgeler/kayit/${entityAdi}/${entityId}`)
  },
  indir(filename) {
    return apiClient.get(`/belgeler/indir/${filename}`, { responseType: 'blob' })
  },
  sil(id) {
    return apiClient.delete(`/belgeler/${id}`)
  }
}
