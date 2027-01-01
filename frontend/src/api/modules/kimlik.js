import { apiClient } from '../client.js'

// Oturum/kimlik ve sube uclari: yalnizca giris ve kabuk tarafindan kullanilan
// bu API'ler ayri modulde tutulur; boylece ilk yuk paketi sistem.js'in
// tamamini (ajan, anomali, kitap, ...) cekmez.

export const kullaniciAPI = {
  getAll(params) {
    return apiClient.get('/kullanicilar', { params })
  },
  getById(id) {
    return apiClient.get(`/kullanicilar/${id}`)
  },
  create(data) {
    return apiClient.post('/kullanicilar', data)
  },
  update(id, data) {
    return apiClient.put(`/kullanicilar/${id}`, data)
  },
  subeAta(id, data) {
    return apiClient.put(`/kullanicilar/${id}/subeler`, data)
  },
  subeleriGetir(id) {
    return apiClient.get(`/kullanicilar/${id}/subeler`)
  },
  delete(id) {
    return apiClient.delete(`/kullanicilar/${id}`)
  },
  giris(data) {
    return apiClient.post('/kullanicilar/giris', data)
  },
  girisSirketProfili(kod) {
    return apiClient.get('/kullanicilar/giris/sirket-profili', { params: { kod } })
  },
  girisSirket(data) {
    return apiClient.post('/kullanicilar/giris-sirket', data)
  },
  giris2fa(data) {
    return apiClient.post('/kullanicilar/giris-2fa', data)
  },
    sifreDegistir(data) {
      return apiClient.put('/kullanicilar/sifre-degistir', data)
    },
    sifreSifirlamaTalebi(data) {
      return apiClient.post('/kullanicilar/sifre-sifirlama-talebi', data)
    },
    sifreSifirlamaOnayla(data) {
      return apiClient.post('/kullanicilar/sifre-sifirlama-onayla', data)
    },
  ben() {
    return apiClient.get('/kullanicilar/ben')
  },
  cikis() {
    return apiClient.post('/kullanicilar/cikis')
  },
  beniGuncelle(data) {
    return apiClient.put('/kullanicilar/ben', data)
  },
  setup2fa() {
    return apiClient.post('/kullanicilar/setup-2fa')
  },
  twoFactorQr(icerik) {
    return apiClient.get('/kullanicilar/2fa-qr', { params: { icerik }, responseType: 'blob' })
  },
  enable2fa(data) {
    return apiClient.post('/kullanicilar/enable-2fa', data)
  },
  disable2fa(data) {
    return apiClient.post('/kullanicilar/disable-2fa', data)
  },
  aktifOturumlar() {
    return apiClient.get('/kullanicilar/aktif-oturumlar')
  },
  oturumIptal(jti) {
    return apiClient.delete(`/kullanicilar/oturum/${jti}`)
  },
  bildirimTercihleriGetir() {
    return apiClient.get('/kullanicilar/bildirim-tercihleri')
  },
  bildirimTercihleriGuncelle(tercihler) {
    return apiClient.put('/kullanicilar/bildirim-tercihleri', tercihler)
  },
  sirketlerim() {
    return apiClient.get('/kullanicilar/sirketlerim')
  },
  sirketDegistir(sirketId, rememberMe) {
    return apiClient.post('/kullanicilar/sirket-degistir', { sirketId, rememberMe: rememberMe === true })
  },
  oturumUzat() {
    return apiClient.post('/kullanicilar/oturum-uzat')
  }
}

export const sirketAPI = {
  getAll() {
    return apiClient.get('/sirketler')
  },
  getAktif() {
    return apiClient.get('/sirketler/aktif')
  },
  getById(id) {
    return apiClient.get(`/sirketler/${id}`)
  },
  create(data) {
    return apiClient.post('/sirketler', data)
  },
  update(id, data) {
    return apiClient.put(`/sirketler/${id}`, data)
  },
  delete(id) {
    return apiClient.delete(`/sirketler/${id}`)
  },
  updateLogo(id, logoUrl) {
    return apiClient.put(`/sirketler/${id}/logo`, { logoUrl })
  },
  deleteLogo(id) {
    return apiClient.delete(`/sirketler/${id}/logo`)
  },
    getKonsolideOzet(id) {
      return apiClient.get(`/sirketler/${id}/konsolide-ozet`)
    },
    getFaturaSablonu(id) {
      return apiClient.get(`/sirketler/${id}/fatura-sablonu`)
    },
    saveFaturaSablonu(id, sablon) {
      return apiClient.put(`/sirketler/${id}/fatura-sablonu`, { sablon })
    },
    getPosFisAyarlari(id) {
      return apiClient.get(`/sirketler/${id}/pos-fis-ayarlari`)
    },
    savePosFisAyarlari(id, ayarlar) {
      return apiClient.put(`/sirketler/${id}/pos-fis-ayarlari`, { ayarlar })
    }
  }

export const subeAPI = {
  getAll(params, config = {}) {
    return apiClient.get('/subeler', { ...config, ...(params !== undefined ? { params } : {}) })
  },
  ozet() {
    return apiClient.get('/subeler/ozet')
  },
  getAktif(config) {
    return apiClient.get('/subeler/aktif', config)
  },
  getById(id) {
    return apiClient.get(`/subeler/${id}`)
  },
  depolar(id) {
    return apiClient.get(`/subeler/${id}/depolar`)
  },
  create(data) {
    return apiClient.post('/subeler', data)
  },
  update(id, data) {
    return apiClient.put(`/subeler/${id}`, data)
  },
  delete(id) {
    return apiClient.delete(`/subeler/${id}`)
  }
}
