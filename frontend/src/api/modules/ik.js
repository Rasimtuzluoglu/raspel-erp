import { apiClient } from '../client.js'

export const personelAPI = {
  getAll(params, config = {}) {
    return apiClient.get('/personel', { ...config, params })
  },
  filtreli(params) {
    return apiClient.get('/personel/filtreli', { params })
  },
  departmanlar() {
    return apiClient.get('/personel/departmanlar')
  },
  ozet() {
    return apiClient.get('/personel/ozet')
  },
  getById(id) {
    return apiClient.get(`/personel/${id}`)
  },
  detay(id) {
    return apiClient.get(`/personel/${id}/detay`)
  },
  create(data) {
    return apiClient.post('/personel', data)
  },
  update(id, data) {
    return apiClient.put(`/personel/${id}`, data)
  },
  delete(id) {
    return apiClient.delete(`/personel/${id}`)
  }
}

export const personelIzinAPI = {
  getAll(params = { size: 500 }) {
    return apiClient.get('/personel-izin', { params })
  },
  ozet() {
    return apiClient.get('/personel-izin/ozet')
  },
  filtreli(params) {
    return apiClient.get('/personel-izin/filtreli', { params })
  },
  getById(id) {
    return apiClient.get(`/personel-izin/${id}`)
  },
  getByPersonel(personelId) {
    return apiClient.get(`/personel-izin/personel/${personelId}`)
  },
  create(data) {
    return apiClient.post('/personel-izin', data)
  },
  durumGuncelle(id, durum, onaylayan) {
    return apiClient.put(`/personel-izin/${id}/durum`, { durum, onaylayan })
  },
  delete(id) {
    return apiClient.delete(`/personel-izin/${id}`)
  },
  // Yillik izin bakiyesi: hak + devir - onaylanan. Yil verilmezse sunucu
  // icinde bulunulan yili kullanir.
  hakOzet(personelId, yil) {
    return apiClient.get(`/personel-izin/hak/${personelId}`, { params: { yil } })
  },
  // Yil bazinda hak edis/devir override'i (upsert).
  hakGuncelle(personelId, data) {
    return apiClient.put(`/personel-izin/hak/${personelId}`, data)
  }
}

export const puantajAPI = {
  ozet() {
    return apiClient.get('/personel-puantaj/ozet')
  },
  filtreli(params) {
    return apiClient.get('/personel-puantaj/filtreli', { params })
  },
  getByPersonel(personelId, baslangic, bitis) {
    return apiClient.get(`/personel-puantaj/personel/${personelId}`, { params: { baslangic, bitis } })
  },
  create(data) {
    return apiClient.post('/personel-puantaj', data)
  },
  update(id, data) {
    return apiClient.put(`/personel-puantaj/${id}`, data)
  },
  delete(id) {
    return apiClient.delete(`/personel-puantaj/${id}`)
  }
}

export const maasBordroAPI = {
  getAll(params = { size: 25 }) {
    return apiClient.get('/maas-bordro', { params })
  },
  ozet(params = {}) {
    return apiClient.get('/maas-bordro/ozet', { params })
  },
  getById(id) {
    return apiClient.get(`/maas-bordro/${id}`)
  },
  create(data) {
    return apiClient.post('/maas-bordro', data)
  },
  update(id, data) {
    return apiClient.put(`/maas-bordro/${id}`, data)
  },
  delete(id) {
    return apiClient.delete(`/maas-bordro/${id}`)
  },
  onayla(id, kasaId = null) {
    return apiClient.post(`/maas-bordro/${id}/onayla`, null, { params: kasaId ? { kasaId } : {} })
  },
  onayKaldir(id) {
    return apiClient.post(`/maas-bordro/${id}/onay-kaldir`)
  },
  ode(id, kasaId) {
    return apiClient.post(`/maas-bordro/${id}/ode`, null, { params: { kasaId } })
  },
  ayar(yil) {
    return apiClient.get('/maas-bordro/ayar', { params: { yil } })
  },
  ayarKaydet(data) {
    return apiClient.put('/maas-bordro/ayar', data)
  },
  hesapla(data) {
    return apiClient.post('/maas-bordro/hesapla', data)
  },
  topluUret(yil, ay, personelIds = null) {
    return apiClient.post('/maas-bordro/toplu-uret', personelIds, { params: { yil, ay } })
  },
  topluOnizleme(yil, ay) {
    return apiClient.get('/maas-bordro/toplu-onizleme', { params: { yil, ay } })
  }
}

export const vardiyaAPI = {
  getAll(params = { size: 500 }) {
    return apiClient.get('/vardiyalar', { params })
  },
  ozet() {
    return apiClient.get('/vardiyalar/ozet')
  },
  filtreli(params) {
    return apiClient.get('/vardiyalar/filtreli', { params })
  },
  getByPersonel(personelId) {
    return apiClient.get(`/vardiyalar/personel/${personelId}`)
  },
  create(data) {
    return apiClient.post('/vardiyalar', data)
  },
  update(id, data) {
    return apiClient.put(`/vardiyalar/${id}`, data)
  },
  delete(id) {
    return apiClient.delete(`/vardiyalar/${id}`)
  }
}

export const personelMasrafTalepAPI = {
  getAll(params) {
    return apiClient.get('/personel-masraf-talepler', { params })
  },
  getBekleyenler() {
    return apiClient.get('/personel-masraf-talepler/bekleyenler')
  },
  getKullaniciTalepleri() {
    return apiClient.get('/personel-masraf-talepler/kullanici-talepleri')
  },
  create(data) {
    return apiClient.post('/personel-masraf-talepler', data)
  },
  onayla(id, onayNotu = '') {
    return apiClient.patch(`/personel-masraf-talepler/${id}/onayla`, { onayNotu })
  },
  reddet(id, onayNotu = '') {
    return apiClient.patch(`/personel-masraf-talepler/${id}/reddet`, { onayNotu })
  },
  delete(id) {
    return apiClient.delete(`/personel-masraf-talepler/${id}`)
  }
}

