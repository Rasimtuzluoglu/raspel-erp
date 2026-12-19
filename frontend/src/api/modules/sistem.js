import { apiClient } from '../client.js'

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
  okunmamis() {
    return apiClient.get('/sohbet/okunmamis')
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
  odalar() {
    return apiClient.get('/sohbet/odalar')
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
  gorevler() {
    return apiClient.get('/ajanda/tasks')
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
  getAll() {
    return apiClient.get('/subeler')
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
  getAll(params) {
    return apiClient.get('/notlar', { params })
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
  getAll(params) {
    return apiClient.get('/projeler', { params })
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
  get() {
    return apiClient.get('/onay-sayilari')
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
  ozet() {
    return apiClient.get('/sifre-kasa/ozet')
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
