import { apiClient } from '../client.js'

export { kullaniciAPI, sirketAPI, subeAPI } from './kimlik.js'

export const kurulumAPI = {
  durum() {
    return apiClient.get('/kurulum/durum')
  },
  baslat(data) {
    return apiClient.post('/kurulum/baslat', data)
  }
}

// Genel (public) sistem durumu: giriş alt bilgisi ve /durum sayfası kullanır.
// Ayrıntı sızdırmaz; yalnızca { durum, surum, zaman } döner.
export const durumAPI = {
  durum() {
    return apiClient.get('/durum')
  }
}

export const sohbetAPI = {
  sonMesajlar(params) {
    return apiClient.get('/sohbet', { params })
  },
  okunmamis(config = {}) {
    return apiClient.get('/sohbet/okunmamis', config)
  },
  okunduGenel(sonOkunanId) {
    return apiClient.post('/sohbet/okundu', { sonOkunanId })
  },
  gonder(data) {
    return apiClient.post('/sohbet', data)
  },
  mesajSil(id) {
    return apiClient.delete(`/sohbet/${id}`)
  },
  aiSorgu(soru) {
    return apiClient.post('/sohbet/ai-sorgu', { soru })
  },
  aiOcr(gorsel, mimeType) {
    return apiClient.post('/sohbet/ai-ocr', { gorsel, mimeType })
  },
  aiDashboardOzet() {
    return apiClient.get('/sohbet/ai-dashboard-ozet')
  },
  dosya(file) {
    const form = new FormData()
    form.append('file', file)
    return apiClient.post('/sohbet/dosya', form, { headers: { 'Content-Type': 'multipart/form-data' } })
  }
}

export const sohbetOdaAPI = {
  odalar(config = {}) {
    return apiClient.get('/sohbet/odalar', config)
  },
  olustur(data) {
    return apiClient.post('/sohbet/odalar', data)
  },
  guncelle(id, data) {
    return apiClient.put(`/sohbet/odalar/${id}`, data)
  },
  sil(id) {
    return apiClient.delete(`/sohbet/odalar/${id}`)
  },
  katil(id) {
    return apiClient.post(`/sohbet/odalar/${id}/katil`)
  },
  ayril(id) {
    return apiClient.delete(`/sohbet/odalar/${id}/katil`)
  },
  uyeEkle(id, kullaniciId) {
    return apiClient.post(`/sohbet/odalar/${id}/uye`, { kullaniciId })
  },
  uyeCikar(id, kullaniciId) {
    return apiClient.delete(`/sohbet/odalar/${id}/uye/${kullaniciId}`)
  },
  mesajlar(id, params) {
    return apiClient.get(`/sohbet/odalar/${id}/mesajlar`, { params })
  },
  mesajGonder(id, data) {
    return apiClient.post(`/sohbet/odalar/${id}/mesajlar`, data)
  },
  mesajSil(id, mesajId) {
    return apiClient.delete(`/sohbet/odalar/${id}/mesajlar/${mesajId}`)
  },
  okundu(id) {
    return apiClient.post(`/sohbet/odalar/${id}/okundu`)
  },
  dosyaYukle(id, file) {
    const form = new FormData()
    form.append('file', file)
    return apiClient.post(`/sohbet/odalar/${id}/dosya`, form, { headers: { 'Content-Type': 'multipart/form-data' } })
  }
}

/**
 * Genisletilmis sohbet ozellikleri: konu baglami, sabitleme, okundu bilgisi,
 * arama, mesajdan gorev/hatirlatici, dosya merkezi.
 */
export const sohbetEkAPI = {
  baglamOdasi(tur, id) {
    return apiClient.post(`/sohbet/ek/baglam/${encodeURIComponent(tur)}/${id}`)
  },
  sabitler(odaId) {
    return apiClient.get(`/sohbet/ek/odalar/${odaId}/sabitler`)
  },
  sabitle(odaId, mesajId) {
    return apiClient.post(`/sohbet/ek/odalar/${odaId}/sabitler`, { mesajId })
  },
  sabitleKaldir(odaId, mesajId) {
    return apiClient.delete(`/sohbet/ek/odalar/${odaId}/sabitler/${mesajId}`)
  },
  okuyanlar(mesajId) {
    return apiClient.get(`/sohbet/ek/mesajlar/${mesajId}/okuyanlar`)
  },
  okuyanSayilari(odaId, mesajIdler) {
    return apiClient.post('/sohbet/ek/okuyan-sayilari', { odaId, mesajIdler })
  },
  ara(params) {
    return apiClient.get('/sohbet/ek/ara', { params })
  },
  gorevOlustur(mesajId, data) {
    return apiClient.post(`/sohbet/ek/mesajlar/${mesajId}/gorev`, data)
  },
  hatirlaticiOlustur(mesajId, data) {
    return apiClient.post(`/sohbet/ek/mesajlar/${mesajId}/hatirlatici`, data)
  },
  baglantilar(odaId) {
    return apiClient.get('/sohbet/ek/baglantilar', { params: odaId == null ? {} : { odaId } })
  },
  gorevTamamla(gorevId) {
    return apiClient.post(`/sohbet/ek/gorevler/${gorevId}/tamamla`)
  },
  dosyalar(params) {
    return apiClient.get('/sohbet/ek/dosyalar', { params })
  },
  dosyaArsivle(id, arsivli) {
    return apiClient.patch(`/sohbet/ek/dosyalar/${id}/arsiv`, { arsivli })
  }
}

export const ajandaAPI = {
  olaylar(params) {
    return apiClient.get('/ajanda', { params })
  },
  ozet() {
    return apiClient.get('/ajanda/ozet')
  },
  yaklasan(gun) {
    return apiClient.get('/ajanda/yaklasan', { params: { gun } })
  },
  gorevler(config = {}) {
    return apiClient.get('/ajanda/tasks', config)
  },
  gorevOlustur(data) {
    return apiClient.post('/ajanda/tasks', data)
  },
  gorevGuncelle(id, data) {
    return apiClient.put(`/ajanda/tasks/${id}`, data)
  },
  gorevTamamla(id) {
    return apiClient.post(`/ajanda/tasks/${id}/complete`)
  },
  gorevSil(id) {
    return apiClient.delete(`/ajanda/tasks/${id}`)
  },
  hatirlaticilar() {
    return apiClient.get('/ajanda/reminders')
  },
  hatirlaticiOlustur(data) {
    return apiClient.post('/ajanda/reminders', data)
  },
  hatirlaticiSil(id) {
    return apiClient.delete(`/ajanda/reminders/${id}`)
  }
}

export const iletisimAPI = {
  mailGonder(data) {
    return apiClient.post('/iletisim/mail', data)
  },
  whatsapp(cariId) {
    return apiClient.get(`/iletisim/whatsapp/${cariId}`)
  }
}

export const bildirimAPI = {
  liste() {
    return apiClient.get('/bildirimler')
  },
  okunmamis() {
    return apiClient.get('/bildirimler/okunmamis')
  },
  okundu(id) {
    return apiClient.put(`/bildirimler/${id}/okundu`)
  },
  tumuOkundu() {
    return apiClient.put('/bildirimler/tumu-okundu')
  }
}

export const sistemDurumAPI = {
  durum() {
    return apiClient.get('/sistem/durum')
  },
  hataLog() {
    return apiClient.get('/sistem/hata-log')
  },
  hataLogTemizle() {
    return apiClient.delete('/sistem/hata-log')
  },
  guncelleme() {
    return apiClient.get('/sistem/guncelleme')
  }
}

export const apiTokenAPI = {
  listele() {
    return apiClient.get('/api-tokenlar')
  },
  olustur(ad) {
    return apiClient.post('/api-tokenlar', { ad })
  },
  sil(id) {
    return apiClient.delete(`/api-tokenlar/${id}`)
  }
}

export const churnAPI = {
  analiz() {
    return apiClient.get('/churn')
  }
}

// Birlesik onay merkezi. Turler: IZIN / MASRAF / SATINALMA / SIPARIS.
// `bekleyen` tur bos oldugunda tur basina ilk 100 kaydi birlestirir ve
// sayfalamayi yok sayar; tur doluyken sunucu sayfalamasi kullanilir.
export const onaylarAPI = {
  ozet() {
    return apiClient.get('/onaylar/ozet')
  },
  bekleyen(params) {
    return apiClient.get('/onaylar/bekleyen', { params })
  },
  karar(data) {
    return apiClient.post('/onaylar/karar', data)
  },
  toplu(data) {
    return apiClient.post('/onaylar/toplu', data)
  },
  gecmis(params) {
    return apiClient.get('/onaylar/gecmis', { params })
  }
}

export const onayAyariAPI = {
  listele() {
    return apiClient.get('/onay-ayarlari')
  },
  kaydet(data) {
    return apiClient.post('/onay-ayarlari', data)
  }
}

export const donemAPI = {
  getAll() {
    return apiClient.get('/donemler')
  },
  getBySirket(sirketId) {
    return apiClient.get(`/donemler/sirket/${sirketId}`)
  },
  getAktif(sirketId) {
    return apiClient.get(`/donemler/sirket/${sirketId}/aktif`)
  },
  getById(id) {
    return apiClient.get(`/donemler/${id}`)
  },
  create(data) {
    return apiClient.post('/donemler', data)
  },
  update(id, data) {
    return apiClient.put(`/donemler/${id}`, data)
  },
    aktifYap(id) {
      return apiClient.put(`/donemler/${id}/aktif`)
    },
    kilitle(id) {
      return apiClient.put(`/donemler/${id}/kilitle`)
    },
    kilidiAc(id) {
      return apiClient.put(`/donemler/${id}/kilit-ac`)
    },
    yilSonuKapat(data) {
      return apiClient.post('/donemler/yil-sonu-kapat', data)
    },
    kapanislar() {
      return apiClient.get('/donemler/kapanislar')
    },
  delete(id) {
    return apiClient.delete(`/donemler/${id}`)
  }
}

export const auditLogAPI = {
  getAll(params) {
    return apiClient.get('/audit-log', { params })
  },
  ozet(params) {
    return apiClient.get('/audit-log/ozet', { params })
  },
  getIslemTipleri() {
    return apiClient.get('/audit-log/islem-tipleri')
  },
  getEntityListesi() {
    return apiClient.get('/audit-log/entity-listesi')
  }
}

export const notAPI = {
  getAll(params, config = {}) {
    return apiClient.get('/notlar', { ...config, params })
  },
  getById(id) {
    return apiClient.get(`/notlar/${id}`)
  },
  cariNotlari(cariHesapId) {
    return apiClient.get(`/notlar/cari/${cariHesapId}`)
  },
  create(data) {
    return apiClient.post('/notlar', data)
  },
  update(id, data) {
    return apiClient.put(`/notlar/${id}`, data)
  },
  delete(id) {
    return apiClient.delete(`/notlar/${id}`)
  }
}

export const projeAPI = {
  getAll(params, config = {}) {
    return apiClient.get('/projeler', { ...config, params })
  },
  /** Proje karlilik raporu: baslangic/bitis (YYYY-MM-DD). */
  karlilik(params = {}) {
    return apiClient.get('/projeler/karlilik', { params })
  },
  getById(id) {
    return apiClient.get(`/projeler/${id}`)
  },
  create(data) {
    return apiClient.post('/projeler', data)
  },
  durumGuncelle(id, durum) {
    return apiClient.put(`/projeler/${id}/durum`, { durum })
  },
  gorevEkle(projeId, data) {
    return apiClient.post(`/projeler/${projeId}/gorevler`, data)
  },
  gorevDurumGuncelle(gorevId, durum) {
    return apiClient.put(`/projeler/gorev/${gorevId}/durum`, { durum })
  },
  delete(id) {
    return apiClient.delete(`/projeler/${id}`)
  }
}

export const anomaliAPI = {
  tara() {
    return apiClient.get('/anomaliler')
  },
  sayfa(params = {}) {
    return apiClient.get('/anomaliler/sayfa', { params })
  },
  ozet() {
    return apiClient.get('/anomaliler/ozet')
  },
  vaka(tur, cariId = null) {
    const params = cariId == null ? { tur } : { tur, cariId }
    return apiClient.get('/anomaliler/vaka', { params })
  },
  kuralAyarlari() {
    return apiClient.get('/anomaliler/kural-ayarlari')
  },
  kuralAyarlariKaydet(yuksekTutarEsik) {
    return apiClient.put('/anomaliler/kural-ayarlari', { yuksekTutarEsik })
  },
  kuralAyarlariDryRun(yuksekTutarEsik) {
    return apiClient.post('/anomaliler/kural-ayarlari/dry-run', { yuksekTutarEsik })
  },
  getIpWhitelist() {
    return apiClient.get('/anomaliler/ip-whitelist')
  },
  addIpWhitelist(data) {
    return apiClient.post('/anomaliler/ip-whitelist', data)
  },
  updateIpWhitelist(id, data) {
    return apiClient.put(`/anomaliler/ip-whitelist/${id}`, data)
  },
  durumGuncelle(anahtar, durum, sebep = null) {
    return apiClient.put(`/anomaliler/${anahtar}/durum`, { durum, sebep })
  },
  sorumlular() {
    return apiClient.get('/anomaliler/sorumlular')
  },
  ata(anahtar, sorumluId) {
    return apiClient.put(`/anomaliler/${anahtar}/ata`, { sorumluId })
  },
  topluAta(anahtarlar, sorumluId) {
    return apiClient.put('/anomaliler/toplu-ata', { anahtarlar, sorumluId })
  },
  topluDurum(anahtarlar, durum, sebep = null) {
    return apiClient.put('/anomaliler/toplu-durum', { anahtarlar, durum, sebep })
  },
  ertele(anahtar, gun) {
    return apiClient.put(`/anomaliler/${anahtar}/ertele`, { gun })
  },
  topluErtele(anahtarlar, gun) {
    return apiClient.put('/anomaliler/toplu-ertele', { anahtarlar, gun })
  },
  deleteIpWhitelist(id) {
    return apiClient.delete(`/anomaliler/ip-whitelist/${id}`)
  }
}

export const aiConfigAPI = {
  getConfig() {
    return apiClient.get('/ai-config')
  },
  saveConfig(data) {
    return apiClient.post('/ai-config', data)
  },
  testConnection() {
    return apiClient.post('/ai-config/test')
  },
  deleteConfig() {
    return apiClient.delete('/ai-config')
  }
}

export const adresDefteriAPI = {
  getAll(params) {
    return apiClient.get('/adres-defteri', { params })
  },
  getById(id) {
    return apiClient.get(`/adres-defteri/${id}`)
  },
  create(data) {
    return apiClient.post('/adres-defteri', data)
  },
  update(id, data) {
    return apiClient.put(`/adres-defteri/${id}`, data)
  },
  delete(id) {
    return apiClient.delete(`/adres-defteri/${id}`)
  }
}

export const onaySayilariAPI = {
  get(config = {}) {
    return apiClient.get('/onay-sayilari', config)
  }
}

// Sifre kasasi. `sifreAc` sifre metnini duz dondurur; sunucu tarafi
// Cache-Control: no-store gonderir ve her cagriyi denetim izine yazar.
export const sifreKasaAPI = {
  getAll(params) {
    return apiClient.get('/sifre-kasa', { params })
  },
  getById(id) {
    return apiClient.get(`/sifre-kasa/${id}`)
  },
  olustur(data) {
    return apiClient.post('/sifre-kasa', data)
  },
  guncelle(id, data) {
    return apiClient.put(`/sifre-kasa/${id}`, data)
  },
  arsivle(id) {
    return apiClient.delete(`/sifre-kasa/${id}`)
  },
  geriAl(id) {
    return apiClient.post(`/sifre-kasa/${id}/geri-al`)
  },
  sifreAc(id) {
    return apiClient.get(`/sifre-kasa/${id}/sifre`)
  },
  ozet(config = {}) {
    return apiClient.get('/sifre-kasa/ozet', config)
  }
}

// Kitaplik: yer imleri + snippet'ler (tek modul, iki sekme). Sir icermez.
export const kitaplikAPI = {
  getAll(params) {
    return apiClient.get('/kitaplik', { params })
  },
  getById(id) {
    return apiClient.get(`/kitaplik/${id}`)
  },
  olustur(data) {
    return apiClient.post('/kitaplik', data)
  },
  guncelle(id, data) {
    return apiClient.put(`/kitaplik/${id}`, data)
  },
  arsivle(id) {
    return apiClient.delete(`/kitaplik/${id}`)
  },
  geriAl(id) {
    return apiClient.post(`/kitaplik/${id}/geri-al`)
  }
}

/**
 * Frontend hata telemetrisi (log + metrik; veritabani yok).
 */
export const telemetriAPI = {
  hata(data) {
    return apiClient.post('/telemetri/hata', data)
  }
}
